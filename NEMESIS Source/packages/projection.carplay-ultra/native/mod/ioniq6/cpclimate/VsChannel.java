package ioniq6.cpclimate;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.List;

/**
 * One vehicle state data stream (lane 0, or 1 for high priority): the port the native SETUP
 * handler gave the phone, the keys it saved, every message the phone sends logged and handed to
 * the VehicleState both lanes share (M3), and its answers sent back as async "cmnd" packages on
 * the lane they belong to (LIVI iap_tunnel.rs duplex). A "sync" package also gets an empty reply.
 *
 * Package: size (4, big-endian, header included), kind (4), 8 zero bytes, message type (4),
 * reply token (8), 4 zero bytes, then the body. Based on LIVI by Lasse Heitgres (https://github.com/f-io/LIVI).
 */
final class VsChannel extends Thread {
    static final int PORT = 7130;
    static final int HEADER = 32;
    static final int MAX_PACKAGE = 4 * 1024 * 1024;
    static final int SYNC = 0x73796e63, ASYNC = 0x6173796e, REPLY = 0x72706c79;
    static final int COMMAND = 0x636d6e64;
    static final long SESSION_PAIRING_MS = 5000;
    /** the real car (CarClimate), attached to each session's VehicleState; null in tests without one */
    static volatile VehicleState.Car car;
    static final int MAX_LOGGED = 200;
    /**
     * A connection must decrypt a frame with the session's keys within this time, and only then does it take
     * the lane over from the one before; until then at most MAX_PENDING wait. (Before 1.1.8 any connection on
     * the hotspot closed the phone's at once.)
     */
    static volatile int AUTH_TIMEOUT_MS = 15000;
    static final int MAX_PENDING = 4;
    static final int AUTH_POLL_MS = 250;
    static final int MAX_TEXT = 1500;

    /** where the log goes: CpClimate's Mod on the car, stdout in tests */
    interface Log {
        void log(String m);
    }

    final int lane;
    final File dir;
    final Log out;
    final VehicleState[] state;
    final VsChannel[] lanes;
    private volatile Socket current;
    private final java.util.concurrent.atomic.AtomicInteger pending = new java.util.concurrent.atomic.AtomicInteger();
    private Writer writer;
    volatile ServerSocket server;

    /** the open connection's sending half; one at a time, as the cipher counts its frames */
    static final class Writer {
        final OutputStream os;
        final ChaChaPoly cipher;
        final Socket sock;

        Writer(Socket sock, OutputStream os, ChaChaPoly cipher) {
            this.sock = sock;
            this.os = os;
            this.cipher = cipher;
        }

        synchronized void send(byte[] p) throws java.io.IOException {
            os.write(cipher.seal(p));
        }
    }

    /**
     * state[0] is the VehicleState both lanes share (a new one for each CarPlay session, set by
     * whoever starts the session); lanes[n] is the channel of lane n, for answers on the other lane.
     */
    VsChannel(int lane, File dir, Log out, VehicleState[] state, VsChannel[] lanes) {
        super("cp-climate-vs" + lane);
        this.lane = lane;
        this.dir = dir;
        this.out = out;
        this.state = state;
        this.lanes = lanes;
        setDaemon(true);
    }

    /** true while the phone is connected on this lane */
    synchronized boolean isOpen() {
        return writer != null;
    }

    /** sends one message to the phone on this lane; false if the lane has no connection */
    boolean send(byte[] message) {
        Writer w;
        synchronized (this) {
            w = writer;
        }
        if (w == null) return false;
        try {
            w.send(pack(ASYNC, COMMAND, 0, message));
            return true;
        } catch (Exception e) {
            out.log("VS" + lane + " send failed: " + e);
            close(w.sock);
            return false;
        }
    }

    /** answers go on their own lane, or on the other one if that is all that's open (as LIVI does) */
    void deliver(List<VehicleState.Out> answers) {
        for (VehicleState.Out a : answers) {
            VsChannel to = lanes[a.lane], other = lanes[1 - a.lane];
            if ((to == null || !to.send(a.message)) && (other == null || !other.send(a.message))) {
                out.log("VS no stream left to answer on");
            }
        }
    }

    /**
     * A session's two lanes connect within moments of each other, so a connection while the other
     * lane is closed, or has been open a while, starts a new session with a fresh VehicleState.
     */
    void startSession() {
        long now = System.currentTimeMillis();
        // one decision for both lanes, under the shared state's lock: the phone opens them within
        // milliseconds, so whichever comes second joins the session the first one started
        synchronized (state) {
            VehicleState current = state[0];
            if (current != null && now - current.startedAt < SESSION_PAIRING_MS) {
                out.log("VS" + lane + " joins the session's vehicle state");
                return;
            }
            VehicleState vs = new VehicleState(out);
            vs.car = car;
            vs.startedAt = now;
            state[0] = vs;
            out.log("VS" + lane + " new session: fresh vehicle state");
        }
    }

    @Override
    public void run() {
        try {
            ServerSocket s = new ServerSocket();
            s.setReuseAddress(true);
            s.bind(new InetSocketAddress(PORT + lane));
            server = s;
            out.log("VS" + lane + " listening on port " + (PORT + lane));
            while (true) {
                final Socket sock = s.accept();
                if (pending.incrementAndGet() > MAX_PENDING) {
                    pending.decrementAndGet();
                    out.log("VS" + lane + " too many connections waiting to authenticate: one closed");
                    close(sock);
                    continue;
                }
                new Thread("cp-climate-vs" + lane + "-conn") {
                    @Override
                    public void run() {
                        serve(sock);
                    }
                }.start();
            }
        } catch (Throwable t) {
            out.log("VS" + lane + " listener stopped: " + t);
        }
    }

    void serve(Socket sock) {
        String who = String.valueOf(sock.getRemoteSocketAddress());
        out.log("VS" + lane + " connection from " + who);
        int logged = 0;
        boolean authenticated = false;
        try {
            byte[] keys = readKeys();
            if (keys == null) {
                out.log("VS" + lane + " no keys from the SETUP: closed");
                return;
            }
            byte[] rd = new byte[32], wr = new byte[32];
            System.arraycopy(keys, 8, rd, 0, 32);
            System.arraycopy(keys, 40, wr, 0, 32);
            ChaChaPoly cipher = new ChaChaPoly(rd, wr);
            InputStream in = sock.getInputStream();
            OutputStream os = sock.getOutputStream();
            Writer w = new Writer(sock, os, cipher);
            // until it authenticates, the connection is polled: the phone sends on lane 1 only and keeps lane 0
            // quiet (2026-11-13, 1.1.8 closed it), so a connection from the address the phone authenticated from on
            // the other lane counts as the phone too
            sock.setSoTimeout(AUTH_POLL_MS);
            long connectedAt = System.currentTimeMillis();
            byte[] sealed = new byte[64 * 1024];
            int have = 0;
            ByteArrayOutputStream plain = new ByteArrayOutputStream();
            while (true) {
                if (have == sealed.length) sealed = java.util.Arrays.copyOf(sealed, sealed.length * 2);
                if (!authenticated && Peers.isPhone(sock.getInetAddress())) {
                    authenticated = true;
                    pending.decrementAndGet();
                    sock.setSoTimeout(0);
                    takeOver(sock, w, false);
                }
                int n;
                try {
                    n = in.read(sealed, have, sealed.length - have);
                } catch (java.net.SocketTimeoutException te) {
                    if (authenticated || System.currentTimeMillis() - connectedAt >= AUTH_TIMEOUT_MS) throw te;
                    continue;
                }
                if (n < 0) break;
                have += n;
                int used = cipher.open(sealed, have, plain);
                if (used < 0) {
                    out.log("VS" + lane + " a frame didn't authenticate: closed");
                    return;
                }
                if (used > 0 && !authenticated) {
                    // the phone: it takes the lane over, starts (or joins) the session and names the phone's address
                    authenticated = true;
                    pending.decrementAndGet();
                    sock.setSoTimeout(0);
                    Peers.phoneIs(sock.getInetAddress());
                    takeOver(sock, w, true);
                }
                System.arraycopy(sealed, used, sealed, 0, have - used);
                have -= used;
                byte[] p = plain.toByteArray();
                int at = 0;
                while (p.length - at >= HEADER) {
                    int size = be32(p, at);
                    if (size < HEADER || size > MAX_PACKAGE) {
                        out.log("VS" + lane + " implausible package size " + size + ": closed");
                        return;
                    }
                    if (p.length - at < size) break;
                    int kind = be32(p, at + 4), type = be32(p, at + 16);
                    long token = (long) be32(p, at + 20) << 32 | (be32(p, at + 24) & 0xffffffffL);
                    byte[] body = java.util.Arrays.copyOfRange(p, at + HEADER, at + size);
                    if (kind == SYNC) w.send(pack(REPLY, 0, token, new byte[0]));
                    if (logged++ < MAX_LOGGED) out.log("VS" + lane + " " + tag(kind) + "/" + tag(type) + " " + body.length + " B: " + text(body));
                    VehicleState vs = state[0];
                    if (kind != REPLY && vs != null) deliver(vs.handle(lane, body));
                    at += size;
                }
                plain.reset();
                plain.write(p, at, p.length - at);
            }
            out.log("VS" + lane + " connection closed by the phone after " + logged + " message(s)");
        } catch (java.net.SocketTimeoutException t) {
            out.log("VS" + lane + " nothing authenticated in " + AUTH_TIMEOUT_MS / 1000 + " s: closed");
        } catch (Throwable t) {
            out.log("VS" + lane + " connection ended: " + t);
        } finally {
            if (!authenticated) pending.decrementAndGet();
            synchronized (this) {
                if (writer != null && writer.sock == sock) writer = null;
            }
            close(sock);
        }
    }

    /**
     * The phone's connection takes the lane over. byFrame: it sent a frame that decrypted (starts or joins the
     * session, as connecting did before 1.1.8); else it comes from the phone's address and joins the session
     * the other lane started (a new one only if there is none).
     */
    void takeOver(Socket sock, Writer w, boolean byFrame) {
        Socket old = current;
        current = sock;
        if (old != null && old != sock) close(old);
        if (byFrame || state[0] == null) startSession();
        else out.log("VS" + lane + " the phone's (by address)");
        synchronized (this) {
            writer = w;
        }
    }

    byte[] readKeys() {
        File f = new File(dir, "cpc-vs-" + lane + ".key");
        byte[] b = new byte[72];
        try {
            InputStream in = new FileInputStream(f);
            try {
                int got = 0;
                while (got < b.length) {
                    int n = in.read(b, got, b.length - got);
                    if (n < 0) return null;
                    got += n;
                }
                return b;
            } finally {
                in.close();
            }
        } catch (Exception e) {
            return null;
        }
    }

    static byte[] pack(int kind, int type, long token, byte[] body) {
        byte[] p = new byte[HEADER + body.length];
        put32(p, 0, p.length);
        put32(p, 4, kind);
        put32(p, 16, type);
        put32(p, 20, (int) (token >>> 32));
        put32(p, 24, (int) token);
        System.arraycopy(body, 0, p, HEADER, body.length);
        return p;
    }

    static String text(byte[] body) {
        String s = body.length > 0 ? Opack.show(body) : "";
        if (s == null) s = "<" + body.length + " bytes, not OPACK>";
        return s.length() > MAX_TEXT ? s.substring(0, MAX_TEXT) + "..." : s;
    }

    static String tag(int v) {
        char[] c = { (char) (v >>> 24 & 0xff), (char) (v >>> 16 & 0xff), (char) (v >>> 8 & 0xff), (char) (v & 0xff) };
        for (char x : c) if (x < 0x20 || x > 0x7e) return Integer.toHexString(v);
        return new String(c);
    }

    static int be32(byte[] b, int at) {
        return (b[at] & 0xff) << 24 | (b[at + 1] & 0xff) << 16 | (b[at + 2] & 0xff) << 8 | (b[at + 3] & 0xff);
    }

    static void put32(byte[] b, int at, int v) {
        b[at] = (byte) (v >>> 24); b[at + 1] = (byte) (v >>> 16); b[at + 2] = (byte) (v >>> 8); b[at + 3] = (byte) v;
    }

    static void close(Socket s) {
        try {
            s.close();
        } catch (Exception e) {
            // already closed
        }
    }
}
