package ioniq6.cpclimate;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * CarPlay video, stage 2: the phone's playback messages. The native /command hook (hooks.c
 * cpc_command_hook) answers them 200 instead of DiPO's 451 and passes each one here as a datagram
 * on 127.0.0.1:PORT: "CPV1", the session token (16 bytes), the X-Apple-StreamID (8 bytes, big-endian),
 * the request body. The body is a plist {params: {data: bplist(message)}}; the message is what DiPlay's
 * VideoInCar reads (type insertPlayQueueItem, setRate, seek, stop, getProperty, ...). The log names the
 * message's type only: what is played (addresses, titles) stays out of it.
 *
 * The token (files/cpc-video-token, 0600, a new one each session) is in every datagram both ways; one
 * without it is dropped. Only DiPO (and root) can read the file, so another app on the head unit can't
 * pass itself off as either side.
 *
 * Stage 3: requests (kind=request: playbackInfo, seek, property) are answered the way DiPlay's
 * VideoInCar answers them (from Apple's AirPlay web app), with no player yet: playbackInfo says
 * "loading". Each answer goes to the native sender (hooks.c video_sender) as a datagram on
 * 127.0.0.1:OUT_PORT: "CPV2", the token, the stream id (8 bytes, big-endian), the body {params: {data: bplist}}.
 */
final class VideoMessages extends Thread {
    static final int PORT = 7136, OUT_PORT = 7137;
    static final int MAX_SHOWN = 600;
    static final int TOKEN = 16, HEAD = 4 + TOKEN + 8;
    static volatile byte[] token;

    final VsChannel.Log out;
    int count, answered, refused;
    /** the uuid of the item the phone queued last (insertPlayQueueItem) */
    Object itemUuid;
    DatagramSocket answers;

    VideoMessages(VsChannel.Log out) {
        super("cp-climate-video-messages");
        this.out = out;
        setDaemon(true);
        instance = this;
    }

    // ---- the video engine (a separate build; absent from this package) ----

    static volatile VideoMessages instance;
    static volatile Method engineMessage, engineShow, engineSessionEnded;

    /** a new random token, in files/cpc-video-token (written whole, then renamed over the old one) */
    static synchronized void newToken(java.io.File dir, VsChannel.Log out) {
        byte[] t = new byte[TOKEN];
        new java.security.SecureRandom().nextBytes(t);
        java.io.File f = new java.io.File(dir, "cpc-video-token"), tmp = new java.io.File(dir, "cpc-video-token.tmp");
        try {
            java.io.FileOutputStream o = new java.io.FileOutputStream(tmp);
            try {
                o.write(t);
            } finally {
                o.close();
            }
            // DiPO's files are already its own (umask 077); made sure of here
            tmp.setReadable(false, false);
            tmp.setReadable(true, true);
            tmp.setWritable(false, false);
            tmp.setWritable(true, true);
            if (!tmp.renameTo(f)) throw new java.io.IOException("rename failed");
            token = t;
        } catch (Exception e) {
            tmp.delete();
            if (out != null) out.log("video: no session token (" + e + "): the playback messages won't pass");
        }
    }

    /** the session ended: the engine stops its video and forgets the phone's proxy */
    static void sessionEnded() {
        Method m = engineSessionEnded;
        if (m == null) return;
        try {
            m.invoke(null);
        } catch (Throwable ignored) {
        }
    }

    static boolean tokenMatches(byte[] b, int n) {
        byte[] t = token;
        if (t == null || n < HEAD) return false;
        int diff = 0;
        for (int i = 0; i < TOKEN; i++) diff |= t[i] ^ b[4 + i];
        return diff == 0;
    }

    /** loads the engine if this build has it: Video.init(context); false if not */
    static boolean startEngine(Object context) {
        try {
            Class<?> v = Class.forName("ioniq6.cpclimate.video.Video", true, VideoMessages.class.getClassLoader());
            v.getMethod("init", android.content.Context.class).invoke(null, context);
            engineMessage = v.getMethod("onMessage", long.class, Map.class);
            engineShow = v.getMethod("onShowRequested");
            engineSessionEnded = v.getMethod("onSessionEnded");
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        } catch (Throwable t) {
            VsChannel.Log o = instance != null ? instance.out : null;
            if (o != null) o.log("video: engine not started: " + t);
            return false;
        }
    }

    /** the engine's answer or notification to the phone */
    static void engineSend(long sid, Map<String, Object> message) {
        VideoMessages v = instance;
        if (v != null) v.sendAnswer(sid, message);
    }

    static void engineLog(String m) {
        VideoMessages v = instance;
        if (v != null) v.out.log(m);
    }

    @Override
    public void run() {
        try {
            DatagramSocket s = new DatagramSocket(null);
            s.setReuseAddress(true);
            s.bind(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), PORT));
            out.log("video: playback messages listening on 127.0.0.1:" + PORT + " (experiment)");
            byte[] buf = new byte[65536];
            while (true) {
                DatagramPacket p = new DatagramPacket(buf, buf.length);
                s.receive(p);
                try {
                    int n = p.getLength();
                    if (!tokenMatches(buf, n)) {
                        if (++refused <= 10) out.log("video: a datagram without the session token: dropped");
                        continue;
                    }
                    ++count;
                    Map<?, ?> m = message(buf, n);
                    // playbackInfo comes every second: logged for the first few, then every 30th
                    boolean info = m != null && "playbackInfo".equals(m.get("type"));
                    if (!info || count < 10 || count % 30 == 0) out.log(describe(m, n, count));
                    if (m != null) {
                        Method e = engineMessage;
                        if (e != null) e.invoke(null, sid(buf), m);
                        else answer(sid(buf), m);
                    }
                } catch (Exception e) {
                    out.log("video: message " + count + " not read: " + e);
                }
            }
        } catch (Throwable t) {
            out.log("video: playback messages listener stopped: " + t);
        }
    }

    static long sid(byte[] b) {
        long sid = 0;
        for (int i = 4 + TOKEN; i < HEAD; i++) sid = sid << 8 | (b[i] & 0xff);
        return sid;
    }

    /** the phone's message in a datagram from the native hook, or null */
    static Map<?, ?> message(byte[] b, int n) {
        if (n < HEAD || b[0] != 'C' || b[1] != 'P' || b[2] != 'V' || b[3] != '1') return null;
        byte[] body = new byte[n - HEAD];
        System.arraycopy(b, HEAD, body, 0, body.length);
        Object outer = Bplist.decode(body);
        Object data = outer instanceof Map ? ((Map<?, ?>) outer).get("params") : null;
        data = data instanceof Map ? ((Map<?, ?>) data).get("data") : null;
        if (!(data instanceof byte[])) return null;
        Object m = Bplist.decode((byte[]) data);
        return m instanceof Map ? (Map<?, ?>) m : null;
    }

    /** answers the phone's requests (and remembers its item) */
    void answer(long sid, Map<?, ?> m) {
        Object type = m.get("type");
        if ("insertPlayQueueItem".equals(type) && m.get("item") instanceof Map) itemUuid = ((Map<?, ?>) m.get("item")).get("uuid");
        Map<String, Object> reply = reply(m, itemUuid);
        if (reply == null) return;
        sendAnswer(sid, reply);
    }

    /**
     * One message to the phone through the native sender. Queued and sent from a thread of its own: the engine
     * answers from the main thread (ExoPlayer's looper), where Android refuses sockets
     * (NetworkOnMainThreadException, 2026-11-10).
     */
    void sendAnswer(long sid, Map<String, Object> reply) {
        synchronized (outbox) {
            if (sender == null) {
                sender = new Thread("cp-climate-video-answers") {
                    @Override
                    public void run() {
                        while (true) {
                            Object[] next;
                            try {
                                next = outbox.take();
                            } catch (InterruptedException e) {
                                return;
                            }
                            @SuppressWarnings("unchecked")
                            Map<String, Object> m = (Map<String, Object>) next[1];
                            sendNow((Long) next[0], m);
                        }
                    }
                };
                sender.setDaemon(true);
                sender.start();
            }
        }
        if (!outbox.offer(new Object[] { sid, reply })) out.log("video: answer dropped, queue full");
    }

    final java.util.concurrent.LinkedBlockingQueue<Object[]> outbox = new java.util.concurrent.LinkedBlockingQueue<Object[]>(256);
    Thread sender;

    private void sendNow(long sid, Map<String, Object> reply) {
        try {
            if (answers == null) answers = new DatagramSocket();
            byte[] d = datagram(sid, reply);
            answers.send(new DatagramPacket(d, d.length, InetAddress.getByName("127.0.0.1"), OUT_PORT));
            if (++answered <= 10 || answered % 30 == 0) out.log("video: answer " + answered + " (" + reply.get("type") + ", messageID " + reply.get("messageID") + ") to stream " + sid);
        } catch (Exception e) {
            out.log("video: answer not sent: " + e);
        }
    }

    /** "CPV2", the token, the stream id, the event-channel body {params: {data: bplist(answer)}} */
    static byte[] datagram(long sid, Map<String, Object> answer) {
        Map<String, Object> params = new LinkedHashMap<String, Object>();
        params.put("data", Bplist.encode(answer));
        Map<String, Object> outer = new LinkedHashMap<String, Object>();
        outer.put("params", params);
        byte[] body = Bplist.encode(outer);
        byte[] d = new byte[HEAD + body.length];
        d[0] = 'C'; d[1] = 'P'; d[2] = 'V'; d[3] = '2';
        byte[] t = token;
        if (t != null) System.arraycopy(t, 0, d, 4, TOKEN);
        for (int i = 0; i < 8; i++) d[4 + TOKEN + i] = (byte) (sid >>> (56 - 8 * i));
        System.arraycopy(body, 0, d, HEAD, body.length);
        return d;
    }

    /**
     * The answer to a request (DiPlay VideoInCar playbackInfoResponse / seekResponse / propertyResponse),
     * with no player: loading, nothing seekable or loaded. Null for messages that aren't requests.
     */
    static Map<String, Object> reply(Map<?, ?> m, Object itemUuid) {
        if (!"request".equals(m.get("kind"))) return null;
        Object type = m.get("type"), id = m.get("messageID");
        Map<String, Object> r = new LinkedHashMap<String, Object>();
        if ("playbackInfo".equals(type)) {
            Map<String, Object> info = new LinkedHashMap<String, Object>();
            if (itemUuid != null) {
                Map<String, Object> item = new LinkedHashMap<String, Object>();
                item.put("uuid", itemUuid);
                info.put("item", item);
            }
            info.put("rate", 0.0);
            info.put("readyToPlay", Boolean.FALSE);
            info.put("playbackLikelyToKeepUp", Boolean.FALSE);
            info.put("droppedVideoFrames", 0L);
            info.put("totalVideoFrames", 0L);
            info.put("decodedFrameCount", 0L);
            info.put("playbackState", "loading");
            info.put("interstitialInfo", new LinkedHashMap<String, Object>());
            r.put("info", info);
            r.put("kind", "response");
            r.put("type", "playbackInfo");
        } else if ("seek".equals(type)) {
            r.put("type", "seek");
            r.put("kind", "response");
        } else if ("property".equals(type) || "getProperty".equals(type)) {
            Object key = m.get("key");
            if (key == null) key = m.get("property");
            if (key != null) r.put("key", key);
            if ("hasEnabledAudio".equals(key)) r.put("value", Boolean.TRUE);
            else if ("muted".equals(key)) r.put("value", Boolean.FALSE);
            r.put("kind", "response");
            r.put("type", "property");
        } else {
            // a request this player doesn't know: an empty answer, so the phone doesn't wait on it
            r.put("type", type);
            r.put("kind", "response");
        }
        if (id != null) r.put("messageID", id);
        return r;
    }

    /** one log line for a message from the phone: its type and kind only (what is played stays out of the log) */
    static String describe(Map<?, ?> m, int n, int index) {
        if (m == null) return "video: message " + index + ": unreadable (" + n + " bytes)";
        Object kind = m.get("kind");
        return "video: message " + index + ": " + m.get("type") + (kind != null ? " (" + kind + ")" : "");
    }
}
