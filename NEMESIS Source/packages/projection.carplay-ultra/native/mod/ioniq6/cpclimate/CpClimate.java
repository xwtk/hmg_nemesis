package ioniq6.cpclimate;

import epp.ultra.Mod;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * CarPlay climate, milestone 1: DiPO tells the iPhone it speaks the vehicle state protocol
 * (the native code adds vehicleStateProtocolInfo and displayPanels to /info and echoes the
 * feature in the SETUP reply) and logs the phone's SETUP requests, to see whether it then
 * asks for the vehicle state data streams. M2 accepts those streams (VsChannel); M3 answers
 * them as LIVI does (VehicleState). M4 puts the car's own climate on CarPlay both ways
 * (CarClimate): the car's state mirrored to the phone, the phone's changes sent to the car.
 *
 * Crash guard: each DiPO start that patches is recorded; after GUARD_STARTS starts within
 * GUARD_MS the patch is left out until a CarPlay session has run HEALTHY_MS.
 *
 * Based on LIVI by Lasse Heitgres (https://github.com/f-io/LIVI).
 */
public final class CpClimate {
    static final String DIPO = "com.daudio.app.dipo";
    static final String GUARD_FILE = "cp-climate-guard";
    static final int GUARD_STARTS = 2;
    static final long GUARD_MS = 10 * 60 * 1000L;
    static final long HEALTHY_MS = 60 * 1000L;
    /** the session's stream SETUPs come in after it has started */
    static final long COPY_DELAY_MS = 5000;
    static final int MAX_LINES = 600;
    /** log entries copied into the saved log: the patched SETUP log, ours, DiPO's stream refusals */
    static final String[] MARKS = { "Setting up session", "CarPlay Ultra", "Unsupported stream type",
            "Command '", "Request accessory UI", "ChangeModeBorrow", "ChangeModeUnborrow", "Modes changed" };

    static Mod mod;
    static File guard;
    static volatile File filesDir;
    static volatile boolean videoOn;

    static VsChannel.Log log(final Mod m) {
        return new VsChannel.Log() {
            @Override
            public void log(String msg) {
                m.log(msg);
            }
        };
    }

    /** the seat controls setting (extras_layout): off, c or d; 1.0.x's a and b, and its extra_seats switch, become d */
    static String seatLayout(Mod m) {
        String v = m.settingString("extras_layout", "d");
        if ("off".equals(v) || "c".equals(v)) return v;
        return "d";
    }
    static final Set<String> copied = new HashSet<String>();
    static boolean busy;

    /** files/cpc-vspi.bplist: VehicleState.vspi for the native /info hook (removed if it can't be built) */
    static void writeVspi(File dir, VsChannel.Log log) {
        File to = new File(dir, "cpc-vspi.bplist"), tmp = new File(dir, "cpc-vspi.bplist.tmp");
        try {
            byte[] b = new VehicleState(new VsChannel.Log() {
                @Override
                public void log(String m) {
                }
            }).vspi();
            java.io.FileOutputStream out = new java.io.FileOutputStream(tmp);
            try {
                out.write(b);
            } finally {
                out.close();
            }
            if (!tmp.renameTo(to)) throw new java.io.IOException("rename failed");
            log.log("vehicleStateProtocolInfo for /info written (" + b.length + " bytes, accessory versions " + VehicleState.changedVersions + ")");
        } catch (Throwable t) {
            to.delete();
            tmp.delete();
            log.log("vehicleStateProtocolInfo for /info not written, LIVI's is used: " + t);
        }
    }

    public void appLoaded(Mod m, Mod app) {
        if (!DIPO.equals(app.packageName)) return;
        mod = m;
        File dir = app.context != null ? app.context.getFilesDir() : new File("/data/data/" + DIPO + "/files");
        guard = new File(dir, GUARD_FILE);
        ClimateMap.loadSetpoints(new File(dir, "cpc-setpoints"));
        List<Long> starts = recentStarts();
        if (starts.size() >= GUARD_STARTS) {
            m.error("crash guard: DiPO started " + starts.size() + " times in " + GUARD_MS / 60000
                    + " min with the patch on, so it stays off this time (delete " + guard + " to retry)", null);
        } else {
            starts.add(System.currentTimeMillis());
            save(starts);
            // keys and the phone's proxy parameters a session before this process left behind
            Secrets.clear(dir, 0, log(m));
            // 1.1.8: the settings were cut to what owners pick (CarPlay Ultra, rear defrost, the seat and wheel
            // controls, the vent card, video and its log); the test settings of 1.0.4-1.1.7 are fixed at what
            // worked in the car (Ioniq 6, 2026-11-10 to 11-12).
            boolean ultra = m.settingBoolean("carplay_ultra", true);
            writeSize(dir, "100");
            writeDock(dir, "1");                                  // the bottom dock with the climate bar
            writeVersion(dir, "950");                             // receiver version 950.7.1 in /info
            writeFlag(dir, "cpc-extras", true, "LIVI display extras");
            writeCluster(dir, "full");                            // the instrument panel with its plugin (climate overlay)
            writeWide(dir, "0");
            writeUltra(dir, ultra ? 2 : 0);                       // virtual cluster + the theme's display names
            writeFlag(dir, "cpc-iap", false, "iAPChannel");       // iAP over CarPlay: the experiment was removed in 1.1.8
            // the theme's vehicle: the Aston Martin DBX (the vehicle_variant test of 1.0.4 is gone; the Climate
            // app's car picture needed /info's vehicle description, 1.0.6, not another model)
            VehicleState.variant = ultra ? "DBX" : "";
            m.log("vehicle variant " + (VehicleState.variant.isEmpty() ? "none" : VehicleState.variant));
            boolean uiSync = ultra;                               // the theme's layouts, palettes and wallpapers
            writeFlag(dir, "cpc-uisync", uiSync, "uiSync (CarPlay theme layouts and palettes)");
            writeFeatures(dir, ultra ? "livi_all" : "off");
            writeFlag(dir, "cpc-xfeat", ultra, "/info enhancedRequestCarUI");
            // bit 1 = videoPlayback (the phone's AirPlay video while parked), bit 2 = hevc; both only when the phone offers them
            // off unless the owner turns it on (1.1.8); and even then only while parked (ParkGuard)
            int extraBits = m.settingBoolean("video_playback", false) ? 1 : 0;
            writeNumber(dir, "cpc-xenable", extraBits, extraBits != 0 ? "SETUP extra features: videoPlayback" : "SETUP extra features off");
            writeNumber(dir, "cpc-hid", 0, "LIVI input devices in /info");   // on, iOS drew a knob-focus box
            // M2: the vehicle state data streams the native SETUP handler sends the phone to;
            // M3: answered from one VehicleState the two lanes share
            VsChannel.Log log = new VsChannel.Log() {
                @Override
                public void log(String msg) {
                    mod.log(msg);
                }
            };
            VehicleState[] state = new VehicleState[1];
            VsChannel[] lanes = new VsChannel[2];
            for (int lane = 0; lane < 2; lane++) lanes[lane] = new VsChannel(lane, dir, log, state, lanes);
            for (VsChannel ch : lanes) ch.start();
            // M4: the car's climate on CarPlay both ways (CarClimate reads it and sends the phone's changes)
            CarClimate.rearDefrost = m.settingBoolean("rear_defrost", true);
            // fixed since 1.1.8: no ambient light test, no per-seat power buttons (CarPlay drew them over AUTO),
            // a temperature still shown while climate is off (the phone ignored "no value"), seat cooling as a four-step bar
            VehicleState.ambientTest = CarClimate.ambientTest = false;
            VehicleState.zonePower = false;
            ClimateMap.blankWhenOff = false;
            VehicleState.coolingMin = -4;
            VehicleState.rearZone = true;
            // the rear and ventilated seats: off, the rear row as one seat (layout C) or rear left and right (D).
            // Layouts A and B of 1.0.x are gone; a saved A or B (or the old extra_seats switch) becomes D.
            String layout = seatLayout(m);
            VehicleState.extras = ClimateMap.extras = !"off".equals(layout);
            VehicleState.coolingLayout = VehicleState.extras;
            VehicleState.rowRear = "c".equals(layout);
            VehicleState.twoRear = "d".equals(layout);
            m.log("seat controls: " + ("off".equals(layout) ? "off" : "c".equals(layout) ? "rear row as one seat" : "rear left and right"));
            // the wheel heater fits since the vent buttons can go on the passenger's card (1.1.4)
            VehicleState.wheelHeater = m.settingBoolean("wheel_heater", true);
            VehicleState.ventCard = "driver".equals(m.settingString("vent_card", "passenger")) ? "driver" : "passenger";
            // /info's copy of the car (the phone builds its car from it): cp-climate's description, not LIVI's
            writeVspi(dir, log);
            CarClimate car = new CarClimate(state, lanes, log);
            VsChannel.car = car;
            car.start();
            // the Ultra experiment: the virtual cluster's video goes here and is thrown away
            if (ultra) new ClusterSink(log).start();
            if ((extraBits & 1) != 0) new ClusterSink(log, 7134, "videoPlayback").start();
            // the test files of 1.1.4-1.1.7 (sound only, picture only): picture only is now the engine's own choice
            new File(dir, "cpc-video-nopicture").delete();
            new File(dir, "cpc-video-nosound").delete();
            // video stage 2: the playback messages the native /command hook answers and passes on
            if ((extraBits & 1) != 0) {
                // what was played (sites, file names) goes in the log only with the video_debug_log setting on
                writeFlag(dir, "cpc-video-debug", m.settingBoolean("video_debug_log", false), "video: detailed log");
                // the token the native hooks and VideoMessages put in each datagram (a new one each session)
                VideoMessages.newToken(dir, log);
                ParkGuard.start(app.context, log);
                new VideoMessages(log).start();
                // the video engine (ExoPlayer through the phone's proxy), when this build has it
                boolean engine = app.context != null && VideoMessages.startEngine(app.context);
                log.log(engine ? "video: engine loaded" : "video: no engine in this build (answers only)");
            }
            // video stage 1: requestUI("videoplayback:") kept from DiPO (no jump to the launcher), screen borrowed as LIVI does
            VideoUi.out = log;
            VideoUi.enabled = (extraBits & 1) != 0;
            filesDir = dir;
            videoOn = (extraBits & 1) != 0;
            // the uiSync experiment: the theme's layout/palette channel, answered by UiSync
            // the car asks for no layout, so the phone keeps what was picked on its Themes page
            if (uiSync) new UiSyncChannel(dir, log, UiSync.layout("off")).start();
        }
        m.log("M4 in " + app.processName + " (guard " + guard + ", " + starts.size() + " recent start(s))");
    }

    /** after CarPlayService.onSessionStarted (the patched method calls it) */
    public static void sessionStarted(Object service, ClassLoader loader) {
        if (videoOn && filesDir != null) VideoMessages.newToken(filesDir, log(mod));
        VideoUi.install(service, loader);
        copyLater(COPY_DELAY_MS, false);
        copyLater(HEALTHY_MS, true);
    }

    /** after CarPlayService.onSessionFinalized: the session is over, its keys and the phone's proxy parameters go
     * (files the next session's SETUP may already have written, within the last seconds, stay), the phone is
     * forgotten, the video stops */
    public static void sessionFinalized() {
        Peers.sessionEnded();
        if (filesDir != null) Secrets.clear(filesDir, Secrets.KEEP_NEWER_MS, log(mod));
        VideoMessages.sessionEnded();
        copyLater(COPY_DELAY_MS, false);
    }

    /** the CarPlay size setting, for the native /info hook (files/cpc-size, 50-100 %) */
    static void writeSize(File dir, String size) {
        File f = new File(dir, "cpc-size");
        try {
            int pct = Integer.parseInt(size.trim());
            if (pct < 50 || pct > 100) pct = 100;
            FileWriter w = new FileWriter(f);
            try {
                w.write(pct + "\n");
            } finally {
                w.close();
            }
            mod.log("CarPlay size " + pct + " %");
        } catch (Exception e) {
            f.delete();
            mod.log("CarPlay size: real size (" + e + ")");
        }
    }

    /** the dock position setting, for the native /info hook (files/cpc-dock: 0 auto, 1 bottom, 2 side) */
    static void writeDock(File dir, String dock) {
        File f = new File(dir, "cpc-dock");
        try {
            int edge = Integer.parseInt(dock.trim());
            if (edge < 0 || edge > 4) edge = 1;
            FileWriter w = new FileWriter(f);
            try {
                w.write(edge + "\n");
            } finally {
                w.close();
            }
            mod.log("CarPlay dock edge " + edge);
        } catch (Exception e) {
            f.delete();
            mod.log("CarPlay dock: bottom (" + e + ")");
        }
    }

    /** the receiver version experiment, for the native /info hook (files/cpc-version: 1 for 950.7.1) */
    static void writeVersion(File dir, String version) {
        File f = new File(dir, "cpc-version");
        if (!"950".equals(version.trim())) {
            f.delete();
            return;
        }
        try {
            FileWriter w = new FileWriter(f);
            try {
                w.write("1\n");
            } finally {
                w.close();
            }
            mod.log("CarPlay receiver version 950.7.1 in /info (experiment)");
        } catch (Exception e) {
            f.delete();
        }
    }

    /** an on/off experiment for the native /info hook: the file holds 1 while on */
    static void writeFlag(File dir, String name, boolean on, String what) {
        File f = new File(dir, name);
        if (!on) {
            f.delete();
            return;
        }
        try {
            FileWriter w = new FileWriter(f);
            try {
                w.write("1\n");
            } finally {
                w.close();
            }
            mod.log(what + " on (experiment)");
        } catch (Exception e) {
            f.delete();
        }
    }

    /** LIVI's /info feature bits that DiPO's lacks, without its audio ones (CARPLAY_AUDIO_FEATURES: bits 9, 11, 18, 20, 22, 26, 40) */
    static final long LIVI_NON_AUDIO = 0x205203a462L;
    /** all of LIVI's bits that DiPO's lacks, audio ones too */
    static final long LIVI_ALL = 0x615653aee2L & ~0x4104040280L;

    /** the /info feature bits experiment (files/cpc-feat, hex): livi_nonaudio, livi_all or bit_N; off deletes it */
    static void writeFeatures(File dir, String value) {
        File f = new File(dir, "cpc-feat");
        String v = value.trim();
        long bits = 0;
        if ("livi_nonaudio".equals(v)) bits = LIVI_NON_AUDIO;
        else if ("livi_all".equals(v)) bits = LIVI_ALL;
        else if (v.startsWith("bit_")) {
            try {
                int bit = Integer.parseInt(v.substring(4));
                if (bit >= 0 && bit < 63) bits = 1L << bit;
            } catch (NumberFormatException e) {
                bits = 0;
            }
        }
        if (bits == 0) {
            f.delete();
            return;
        }
        try {
            FileWriter w = new FileWriter(f);
            try {
                w.write(Long.toHexString(bits) + "\n");
            } finally {
                w.close();
            }
            mod.log("/info feature bits 0x" + Long.toHexString(bits) + " (" + v + ") on (experiment)");
        } catch (Exception e) {
            f.delete();
        }
    }

    /** a small number for the native hooks; 0 deletes the file */
    static void writeNumber(File dir, String name, int value, String what) {
        File f = new File(dir, name);
        if (value == 0) {
            f.delete();
            return;
        }
        try {
            FileWriter w = new FileWriter(f);
            try {
                w.write(value + "\n");
            } finally {
                w.close();
            }
            mod.log(what + " on (experiment)");
        } catch (Exception e) {
            f.delete();
        }
    }

    /** the Ultra experiment for the native hooks (files/cpc-ultra: 1 virtual cluster, 2 with the theme's display ids) */
    static void writeUltra(File dir, int mode) {
        File f = new File(dir, "cpc-ultra");
        if (mode == 0) {
            f.delete();
            return;
        }
        try {
            FileWriter w = new FileWriter(f);
            try {
                w.write(mode + "\n");
            } finally {
                w.close();
            }
            mod.log("CarPlay Ultra virtual cluster on" + (mode == 2 ? ", with the theme's display ids" : "") + " (experiment)");
        } catch (Exception e) {
            f.delete();
        }
    }

    /** the Apple widescreen view areas experiment (files/cpc-wide: 1 start whole, 2 start right) */
    static void writeWide(File dir, String value) {
        File f = new File(dir, "cpc-wide");
        String v = value.trim();
        if (!"1".equals(v) && !"2".equals(v)) {
            f.delete();
            return;
        }
        try {
            FileWriter w = new FileWriter(f);
            try {
                w.write(v + "\n");
            } finally {
                w.close();
            }
            mod.log("Apple widescreen view areas, start " + ("2".equals(v) ? "right" : "whole") + " (experiment)");
        } catch (Exception e) {
            f.delete();
        }
    }

    /** the instrument panel experiment (files/cpc-nocluster: 1 off, 2 no showsInstruments, 3 no plugin) */
    static void writeCluster(File dir, Object value) {
        File f = new File(dir, "cpc-nocluster");
        String v = value == null ? "full" : String.valueOf(value);
        // an older version saved this setting as a toggle: false meant off
        int code = "off".equals(v) || "false".equals(v) ? 1 : "no_instruments".equals(v) ? 2 : "no_plugin".equals(v) ? 3
                : "plugin_main".equals(v) ? 4 : "plugin_stream".equals(v) ? 5 : 0;
        if (code == 0) {
            f.delete();
            return;
        }
        try {
            FileWriter w = new FileWriter(f);
            try {
                w.write(code + "\n");
            } finally {
                w.close();
            }
            mod.log("instrument panel: " + v + " (experiment)");
        } catch (Exception e) {
            f.delete();
        }
    }

    static List<Long> recentStarts() {
        List<Long> out = new ArrayList<Long>();
        long now = System.currentTimeMillis();
        try {
            BufferedReader in = new BufferedReader(new FileReader(guard));
            try {
                String l;
                while ((l = in.readLine()) != null) {
                    try {
                        long t = Long.parseLong(l.trim());
                        if (now - t < GUARD_MS && t <= now) out.add(t);
                    } catch (NumberFormatException e) {
                        // a damaged line: skipped
                    }
                }
            } finally {
                in.close();
            }
        } catch (Exception e) {
            // no file yet
        }
        return out;
    }

    static void save(List<Long> starts) {
        try {
            FileWriter w = new FileWriter(guard);
            try {
                for (Long t : starts) w.write(t + "\n");
            } finally {
                w.close();
            }
        } catch (Exception e) {
            mod.error("crash guard: can't write " + guard, e);
        }
    }

    static synchronized void copyLater(final long delay, final boolean healthy) {
        if (busy && !healthy) return;
        if (!healthy) busy = true;
        new Thread("cp-climate") {
            @Override
            public void run() {
                try {
                    Thread.sleep(delay);
                    copy();
                    if (healthy && guard.delete()) mod.log("crash guard: CarPlay ran " + delay / 1000 + " s, starts cleared");
                } catch (Throwable t) {
                    mod.error("copying the CarPlay lines", t);
                } finally {
                    if (!healthy) {
                        synchronized (CpClimate.class) {
                            busy = false;
                        }
                    }
                }
            }
        }.start();
    }

    /** DiPO's own TccCarPlay lines: an entry spans several lines that share one header */
    static synchronized void copy() throws Exception {
        Process p = Runtime.getRuntime().exec(new String[] { "logcat", "-d", "-v", "threadtime", "-s", "TccCarPlay:*" });
        List<String> lines = new ArrayList<String>();
        BufferedReader in = new BufferedReader(new InputStreamReader(p.getInputStream()));
        try {
            String l;
            while ((l = in.readLine()) != null) lines.add(l);
        } finally {
            in.close();
            p.destroy();
        }
        int sent = 0, entries = 0;
        boolean streams130 = false;
        for (int i = 0; i < lines.size() && sent < MAX_LINES; i++) {
            String l = lines.get(i);
            if (!marked(l)) continue;
            String head = header(l);
            if (head == null || !copied.add(head)) continue;
            entries++;
            for (int j = i; j < lines.size() && sent < MAX_LINES && head.equals(header(lines.get(j))); j++) {
                String body = lines.get(j).substring(head.length());
                if (body.contains("\"type\" : 130") || body.contains("stream type: 130")) streams130 = true;
                mod.log("CP " + body);
                sent++;
            }
        }
        if (entries > 0) {
            mod.log("CP copied " + entries + " entr" + (entries == 1 ? "y" : "ies") + ", " + sent + " line(s); type 130 streams "
                    + (streams130 ? "ASKED FOR" : "not seen"));
        }
    }

    static boolean marked(String l) {
        for (String m : MARKS) if (l.contains(m)) return true;
        return false;
    }

    /** "11-07 12:44:01.930  1363  1363 " from a threadtime line, or null */
    static String header(String l) {
        if (l.length() < 31 || l.charAt(2) != '-' || l.charAt(5) != ' ') return null;
        int k = 18;
        for (int f = 0; f < 2; f++) {
            while (k < l.length() && l.charAt(k) == ' ') k++;
            while (k < l.length() && Character.isDigit(l.charAt(k))) k++;
        }
        return k < l.length() ? l.substring(0, k + 1) : null;
    }
}
