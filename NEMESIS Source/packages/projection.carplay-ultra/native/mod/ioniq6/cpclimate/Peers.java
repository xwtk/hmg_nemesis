package ioniq6.cpclimate;

import java.net.InetAddress;
import java.net.Socket;
import java.util.Arrays;

/**
 * The phone of the current CarPlay session, so the streams the phone opens on the hotspot (cluster, video
 * data, uiSync) are taken from it only. Wireless CarPlay shares the hotspot with any other device on it, so
 * listening on one interface doesn't single the phone out; its address does. The phone's address is the
 * one its vehicle state connection came from once a frame on it decrypted with the session's keys (which
 * only the phone and DiPO have). The iPhone uses one link-local address per session and a new one the
 * next time, so a connection from an address that isn't (yet) the phone's waits a little for a new
 * session's vehicle state to name it.
 */
final class Peers {
    /** how long a stream from an address that isn't (yet) the phone's waits for the phone to be named */
    static volatile long WAIT_MS = 15000;
    private static final Object lock = new Object();
    private static InetAddress phone;

    private Peers() {
    }

    /** a vehicle state connection from a authenticated: a is the phone */
    static void phoneIs(InetAddress a) {
        if (a == null) return;
        synchronized (lock) {
            phone = a;
            lock.notifyAll();
        }
    }

    /** the session ended: no phone until the next one authenticates */
    static void sessionEnded() {
        synchronized (lock) {
            phone = null;
        }
    }

    /** sock's address is the session's phone (no waiting) */
    static boolean isPhone(InetAddress a) {
        synchronized (lock) {
            return a != null && phone != null && same(phone, a);
        }
    }

    static InetAddress phone() {
        synchronized (lock) {
            return phone;
        }
    }

    /** true if sock comes from the session's phone; waits up to waitMs for the phone's address to be known */
    static boolean fromPhone(Socket sock, long waitMs) {
        InetAddress a = sock.getInetAddress();
        if (a == null) return false;
        long end = System.currentTimeMillis() + waitMs;
        synchronized (lock) {
            while (true) {
                if (phone != null && same(phone, a)) return true;
                long left = end - System.currentTimeMillis();
                if (left <= 0) return false;
                try {
                    lock.wait(left);
                } catch (InterruptedException e) {
                    return false;
                }
            }
        }
    }

    /** the same address (an IPv6 link-local address's interface scope left aside) */
    static boolean same(InetAddress a, InetAddress b) {
        return Arrays.equals(a.getAddress(), b.getAddress());
    }
}
