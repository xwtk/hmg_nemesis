package com.nemesis.manager;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.StrictMode;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.DatagramSocket;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.Socket;
import java.net.URL;
import java.net.URLEncoder;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.cert.CertificateException;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.TrustManagerFactory;
import javax.net.ssl.X509TrustManager;

/** xwtk.Portal over HTTPS. Endpoints are described on the wiki: https://github.com/xwtk/hmg_nemesis/wiki/Cloud-Store-API. */
final class Portal {
    private static final String NET_PREFS = "network";
    private static final String KEY_TELEMATICS = "use_telematics";
    static final String BASE_URL = "https://portal.xwtk.cloud/nemesis/v1";
    static final String PATH_UPDATE = "/update/latest";
    static final String PATH_CATALOG = "/store/catalog";
    static final String PATH_SECTIONS = "/store/sections";
    static final String PATH_PACKAGE = "/store/packages/";
    static final String PATH_FEEDBACK = "/feedback";
    private static final int CONNECT_MS = 15000;
    private static final int READ_MS = 30000;
    /** For all but a download: the portal has long begun to answer by then. */
    private static final int ASK_MS = 10000;
    private static final int MAX_JSON = 2 * 1024 * 1024;

    static final class Update {
        String version;
        String url;
        String sha256;
    }

    private static SSLSocketFactory factory;

    private Portal() {
    }

    /** Newer update for this unit, or null when it is up to date. Throws when unreachable. */
    static Update latestUpdate(Context c, String current, String os, String model) throws Exception {
        JSONObject o = new JSONObject(getText(c, BASE_URL + PATH_UPDATE
                + "?current=" + enc(current) + "&os=" + enc(os) + "&model=" + enc(model)));
        if (!o.optBoolean("update", false)) return null;
        Update u = new Update();
        u.version = o.getString("version");
        u.url = o.getString("url");
        u.sha256 = o.getString("sha256");
        if (UpdateRule.compare(u.version, current) <= 0) return null;
        return u;
    }

    static List<StoreList.Entry> catalog(Context c) throws Exception {
        JSONObject o = new JSONObject(getText(c, BASE_URL + PATH_CATALOG));
        JSONArray a = o.getJSONArray("packages");
        List<StoreList.Entry> out = new ArrayList<StoreList.Entry>();
        for (int i = 0; i < a.length(); i++) {
            JSONObject p = a.optJSONObject(i);
            // One bad entry costs that package only.
            if (p == null || text(p, "id", "").length() == 0) continue;
            StoreList.Entry e = new StoreList.Entry();
            e.id = text(p, "id", "");
            e.name = text(p, "name", e.id);
            StoreList.rememberName(e.id, e.name);
            e.shortDesc = text(p, "short-desc", "");
            e.published = text(p, "published", "");
            e.added = text(p, "first-published", e.published);
            e.version = text(p, "package-version", "");
            e.os = text(p, "os", "any");
            e.models = text(p, "models", "any");
            e.depends = text(p, "depends", "");
            e.needsDescriptor = !p.has("depends");
            e.legacy = StoreList.isLegacy(text(p, "descriptor", ""));
            e.changelog = text(p, "changelog", "");
            e.iconUrl = text(p, "favicon", "");
            e.downloads = p.optLong("downloads", 0);
            JSONObject f = p.optJSONObject("feedback"), why = f == null ? null : f.optJSONObject("reasons");
            if (f != null) {
                e.up = f.optLong("up", 0);
                e.down = f.optLong("down", 0);
            }
            if (why != null) for (int k = 0; k < e.why.length; k++) e.why[k] = why.optLong(FeedbackRule.REASONS[k], 0);
            e.community = p.optBoolean("community", false);
            e.livepatch = p.optBoolean("livepatch", false);
            out.add(e);
        }
        KEPT.clear();
        return out;
    }

    /** The Store's sections, in their order. None is an answer too: then only the list of all packages is left. */
    static List<StoreList.Section> sections(Context c) throws Exception {
        JSONArray a = new JSONObject(getText(c, BASE_URL + PATH_SECTIONS)).getJSONArray("sections");
        List<StoreList.Section> out = new ArrayList<StoreList.Section>();
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            JSONObject title = o == null ? null : o.optJSONObject("title");
            JSONArray ids = o == null ? null : o.optJSONArray("packages");
            // One bad entry costs that section only.
            if (title == null || ids == null) continue;
            StoreList.Section s = new StoreList.Section();
            s.id = text(o, "id", "");
            // The Manager is in English.
            s.title = text(title, "en", "");
            s.list = text(o, "list", "");
            s.view = text(o, "view", "");
            s.count = o.optInt("count", ids.length());
            for (int k = 0; k < ids.length(); k++) s.packages.add(ids.optString(k));
            out.add(s);
        }
        return out;
    }

    /** o's key, or other when it has none: optString turns a null into the word. */
    static String text(JSONObject o, String key, String other) {
        String s = o.isNull(key) ? "" : o.optString(key, "");
        return s.length() > 0 ? s : other;
    }

    private static final int MAX_ICON = 256 * 1024;

    /** One catalog icon into `out`. No disconnect() after a good read, so the next reuses the connection. */
    static void icon(Context c, String url, File out) throws Exception {
        HttpURLConnection h = ask(c, url);
        if (h.getResponseCode() != 200) {
            h.disconnect();
            throw new IOException("HTTP " + h.getResponseCode());
        }
        InputStream in = h.getInputStream();
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                if (bos.size() + n > MAX_ICON) throw new IOException("icon too large");
                bos.write(buf, 0, n);
            }
        } finally {
            in.close();
        }
        out.getParentFile().mkdirs();
        File tmp = new File(out.getPath() + ".part");
        OutputStream os = new FileOutputStream(tmp);
        try {
            bos.writeTo(os);
        } finally {
            os.close();
        }
        if (!tmp.renameTo(out)) throw new IOException("rename failed");
    }

    /** One screenshot. No disconnect() here either. */
    static byte[] picture(Context c, String url) throws Exception {
        HttpURLConnection h = ask(c, url);
        if (h.getResponseCode() != 200) {
            h.disconnect();
            throw new IOException("HTTP " + h.getResponseCode());
        }
        InputStream in = h.getInputStream();
        try {
            return ShotRule.read(in, ShotRule.MAX_BYTES);
        } finally {
            in.close();
        }
    }

    /** Descriptors read since the last catalog, by id. */
    private static final Map<String, JSONObject> KEPT = new ConcurrentHashMap<String, JSONObject>();

    /** The descriptor-by-id endpoint: os, models, depends, package-version, url, sha256. One read since the last
     *  catalog is given again, so a package's page and its install need no second answer; fresh: not then. */
    static JSONObject descriptor(Context c, String id, boolean fresh) throws Exception {
        checkNetwork(c);
        JSONObject d = fresh ? null : KEPT.get(id);
        if (d != null) return d;
        d = new JSONObject(getText(c, BASE_URL + PATH_PACKAGE + enc(id)));
        KEPT.put(id, d);
        return d;
    }

    /** A request failed for want of an answer, so the next one would too, after the whole timeout; not when the
     *  portal only said that it has no such package. */
    static boolean silent(Throwable t) {
        return !String.valueOf(t.getMessage()).startsWith("HTTP 4");
    }

    /** id's download failed: its address may have changed. */
    static void forget(String id) {
        KEPT.remove(id);
    }

    private static String enc(String s) throws Exception {
        return URLEncoder.encode(s == null ? "" : s, "UTF-8");
    }

    static boolean useTelematics(Context c) {
        return c.getSharedPreferences(NET_PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY_TELEMATICS, false);
    }

    static void setUseTelematics(Context c, boolean on) {
        c.getSharedPreferences(NET_PREFS, Context.MODE_PRIVATE).edit()
                .putBoolean(KEY_TELEMATICS, on).commit();
    }

    /** The one gate for all of Manager's traffic: anything but the built-in modem, and that one with Use built-in modem
     *  for network services. */
    private static void checkNetwork(Context c) throws IOException {
        if (!connected(c)) throw new IOException(BLOCKED);
    }

    private static final String BLOCKED = "blocked by network policy";

    /** t only says no connection may be used: network.log has that already. */
    static boolean blocked(Throwable t) {
        return t instanceof IOException && BLOCKED.equals(t.getMessage());
    }

    /** There is a connection this traffic may use. The modem does not say, so with it allowed this is true. */
    static boolean connected(Context c) {
        if (useTelematics(c)) return true;
        int type = -1;
        String modem = null;
        try {
            ConnectivityManager cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
            NetworkInfo n = cm.getActiveNetworkInfo();
            if (n != null && n.isConnected()) type = n.getType();
            // Hidden in Android 4.4.
            Object lp = ConnectivityManager.class.getMethod("getLinkProperties", int.class)
                    .invoke(cm, ConnectivityManager.TYPE_MOBILE);
            if (lp != null) modem = (String) lp.getClass().getMethod("getInterfaceName").invoke(lp);
        } catch (Throwable ignored) {
        }
        String iface = way();
        boolean ok = UpdateRule.networkAllowed(false, type, iface, modem);
        // Only changes, or a daily check on a blocked unit would fill the log.
        String seen = (ok ? "allowed" : "blocked") + " type=" + type + " iface=" + iface;
        if (!seen.equals(lastNetwork)) {
            lastNetwork = seen;
            CrashLog.note("network.log", seen);
        }
        String now = ok ? String.valueOf(iface) : "", was = over;
        over = now;
        if (!now.equals(was) && was.length() > 0) drop();
        return ok;
    }

    /** The interface that traffic goes over, "" for none. */
    private static volatile String over = "";
    /** For what is asked for with ask. */
    private static Lines lines;

    /** All but a download, which can live through a short gap: what waits for an answer when the connection goes ends
     *  with it (drop). */
    private static HttpURLConnection ask(Context c, String url) throws Exception {
        HttpsURLConnection h = (HttpsURLConnection) open(c, url);
        h.setConnectTimeout(ASK_MS);
        h.setReadTimeout(ASK_MS);
        synchronized (Portal.class) {
            if (lines == null) lines = new Lines(socketFactory(c));
            h.setSSLSocketFactory(lines);
        }
        return h;
    }

    /** The connection is gone. An answer that was still to come over it would only fail after its whole timeout, and all
     *  who wait for the same one with it. Nor is a line that Android kept open for the next request used again. */
    private static synchronized void drop() {
        final Lines old = lines;
        lines = null;
        if (old != null) new Thread(new Runnable() {
            public void run() {
                old.end();
            }
        }).start();
    }

    private static volatile String lastNetwork;

    /** A public address that nothing is sent to: a root name server's. */
    private static final byte[] PUBLIC = { (byte) 198, 41, 0, 4 };

    /** The interface that Manager's own traffic goes out on, null for none. The kernel is asked, as a package can bring a
     *  connection that Android does not know and that is not in the main routing table. Connecting a UDP socket only picks
     *  the way: nothing is sent and there is nothing to wait for, so it may run on the main thread. */
    private static String way() {
        StrictMode.ThreadPolicy was = StrictMode.getThreadPolicy();
        StrictMode.setThreadPolicy(StrictMode.ThreadPolicy.LAX);
        DatagramSocket s = null;
        try {
            s = new DatagramSocket();
            s.connect(InetAddress.getByAddress(PUBLIC), 443);
            return NetworkInterface.getByInetAddress(s.getLocalAddress()).getName();
        } catch (Exception e) {
            return null;
        } finally {
            if (s != null) s.close();
            StrictMode.setThreadPolicy(was);
        }
    }

    private static HttpsURLConnection open(Context c, String url) throws Exception {
        if (!url.startsWith("https://")) throw new IOException("not https: " + url);
        checkNetwork(c);
        HttpsURLConnection h = (HttpsURLConnection) new URL(url).openConnection();
        h.setSSLSocketFactory(socketFactory(c));
        h.setConnectTimeout(CONNECT_MS);
        h.setReadTimeout(READ_MS);
        h.setRequestProperty("User-Agent", "NEMESIS/" + Ui.versionName(c));
        return h;
    }

    private static String getText(Context c, String url) throws Exception {
        HttpURLConnection h = ask(c, url);
        try {
            if (h.getResponseCode() != 200) throw new IOException("HTTP " + h.getResponseCode());
            InputStream in = h.getInputStream();
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                if (bos.size() + n > MAX_JSON) throw new IOException("reply too large");
                bos.write(buf, 0, n);
            }
            return bos.toString("UTF-8");
        } finally {
            h.disconnect();
        }
    }

    /** POST /feedback with Feedback.sync's JSON; 200 is the only answer that counts. */
    static void sendFeedback(Context c, String body) throws Exception {
        HttpURLConnection h = open(c, BASE_URL + PATH_FEEDBACK);
        try {
            h.setRequestMethod("POST");
            h.setDoOutput(true);
            h.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            byte[] data = (body == null ? "" : body).getBytes("UTF-8");
            h.setFixedLengthStreamingMode(data.length);
            OutputStream os = h.getOutputStream();
            try {
                os.write(data);
            } finally {
                os.close();
            }
            int code = h.getResponseCode();
            if (code != 200) throw new IOException("HTTP " + code);
            InputStream in = h.getInputStream();
            try {
                byte[] buf = new byte[4096];
                while (in.read(buf) > 0) {
                }
            } finally {
                in.close();
            }
        } finally {
            h.disconnect();
        }
    }

    /** A download as the screen sees it, and the way to stop it. */
    static final class Fetch {
        volatile long got;
        /** All of it in bytes, -1 when unknown. */
        volatile long size = -1;
        volatile boolean stop;
        /** Of NEMESIS's own update: what is on its way. */
        volatile String version;
        private File part;
        private OutputStream os;
        private Tls12Factory line;
        /** part is of use to a later try. */
        private boolean lasts;

        /** Nothing is written from here on, also when it still waits for the server. forGood: no later try either, so
         *  what it has goes at once. */
        synchronized void end(boolean forGood) {
            stop = true;
            rest(lasts && !forGood);
            if (line != null) line.cut();
        }

        /** For the next try, which says how far this one got when it can go on from there. */
        synchronized Fetch next() {
            Fetch f = new Fetch();
            if (lasts) f.got = got;
            return f;
        }

        /** It ended by itself. */
        private synchronized void rest(boolean keep) {
            try {
                if (os != null) os.close();
            } catch (IOException ignored) {
            }
            os = null;
            if (!keep && part != null) part.delete();
        }

        /** f is what it goes on with, or is going to write. */
        private synchronized void take(File f) throws IOException {
            if (stop) throw new Cancelled();
            part = f;
            lasts = f.isFile();
        }

        private synchronized void on(Tls12Factory l) throws IOException {
            if (stop) throw new Cancelled();
            line = l;
        }

        private synchronized void begin(boolean more, boolean lasting) throws IOException {
            if (stop) throw new Cancelled();
            lasts = lasting;
            os = new FileOutputStream(part, more);
        }

        private synchronized void write(byte[] b, int n) throws IOException {
            if (stop) throw new Cancelled();
            os.write(b, 0, n);
            got += n;
        }

        private synchronized void wrong() throws IOException {
            if (stop) throw new Cancelled();
            rest(false);
        }

        private synchronized void whole(File out) throws IOException {
            if (stop) throw new Cancelled();
            rest(true);
            if (!part.renameTo(out)) throw new IOException("rename failed");
            part = null;
        }
    }

    /** Thrown out of download when it was stopped. */
    static final class Cancelled extends IOException {
    }

    /** Made by nemesis (storage.c), ours alone: downloads go to NEMESIS storage instead of /data. */
    static final String STORAGE_DL = "/data/nemesis/storage/downloads";

    /** Where downloads go: NEMESIS storage, or the cache on /data while that folder is missing. */
    static File downloadDir(Context c) {
        File d = new File(STORAGE_DL);
        return d.isDirectory() && d.canWrite() ? d : c.getCacheDir();
    }

    /** Who writes to which half file, by the file's name. */
    private static final Map<String, Fetch> WRITERS = new java.util.HashMap<String, Fetch>();

    /** That half file is being written right now. */
    static boolean writing(String file) {
        synchronized (WRITERS) {
            Fetch w = WRITERS.get(file);
            return w != null && !w.stop;
        }
    }

    /** name as an earlier download left it, or null. One that is not whole is deleted. */
    static File whole(Context c, String name, String sha256) throws Exception {
        File f = new File(downloadDir(c), name);
        if (!f.isFile()) return null;
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        digest(f, md);
        if (same(md, sha256)) return f;
        f.delete();
        return null;
    }

    /** Download into a folder only the Manager writes (downloadDir), so no other app can swap the
     *  file between the hash check and the install. Null when the hash is wrong. watch: a Fetch, or null.
     *  What an earlier try left is continued when the server can do that, else it starts anew. */
    static File download(Context c, String url, String sha256, String name, Fetch watch) throws Exception {
        if (watch == null) watch = new Fetch();
        File dir = downloadDir(c), out = new File(dir, name);
        boolean mine = true;
        File part;
        synchronized (WRITERS) {
            for (String f : WRITERS.keySet()) if (DownloadRule.partOf(f, name) && writing(f)) mine = false;
            // A second one at the same time gets a file of its own, for this try only.
            part = new File(dir, DownloadRule.part(name, mine ? sha256 : String.valueOf(System.nanoTime())));
            WRITERS.put(part.getName(), watch);
        }
        boolean cut = false;
        try {
            watch.take(part);
            if (mine) dropParts(c, name); // another version's
            while (true) {
                MessageDigest md = MessageDigest.getInstance("SHA-256");
                long had = part.length();
                if (had > 0) digest(part, md);
                receive(c, url, had, mine, md, watch);
                if (same(md, sha256)) {
                    watch.whole(out);
                    dropParts(c, name); // of one that was cut off meanwhile
                    return out;
                }
                watch.wrong();
                if (had == 0) return null;
                // The two halves are not of one file: once more, from the start.
            }
        } catch (IOException e) {
            if (watch.stop) throw new Cancelled();
            cut = !String.valueOf(e.getMessage()).contains("ENOSPC");
            throw e;
        } finally {
            synchronized (watch) {
                if (!watch.stop) watch.rest(cut && watch.lasts);
            }
            synchronized (WRITERS) {
                if (WRITERS.get(part.getName()) == watch) WRITERS.remove(part.getName());
            }
        }
    }

    /** Deletes name's half files, but for those being written right now. */
    static void dropParts(Context c, String name) {
        synchronized (WRITERS) {
            String[] all = downloadDir(c).list();
            if (all != null) for (String f : all)
                if (DownloadRule.partOf(f, name) && !writing(f)) new File(downloadDir(c), f).delete();
        }
    }

    /** Adds to watch's file, which has had bytes, what is missing, or writes all of it anew. md knows what it has. */
    private static void receive(Context c, String url, long had, boolean mine, MessageDigest md, Fetch watch) throws Exception {
        HttpsURLConnection h = open(c, url);
        Tls12Factory line = new Tls12Factory(socketFactory(c));
        h.setSSLSocketFactory(line);
        watch.on(line);
        try {
            // As it is: a part of a packed answer would not be a part of the file.
            h.setRequestProperty("Accept-Encoding", "identity");
            if (had > 0) h.setRequestProperty("Range", "bytes=" + had + "-");
            int code = h.getResponseCode();
            boolean more = had > 0 && code == 206;
            // Nothing is missing, or it is another part: md tells which.
            if (had > 0 && code == 416 || more && !DownloadRule.fits(h.getHeaderField("Content-Range"), had)) return;
            if (code != 200 && !more) throw new IOException("HTTP " + code);
            if (!more) md.reset();
            watch.begin(more, mine && DownloadRule.continues(code, h.getHeaderField("Accept-Ranges")));
            watch.got = more ? had : 0;
            long len = h.getContentLength();
            if (len > 0) watch.size = watch.got + len;
            InputStream in = h.getInputStream();
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) {
                watch.write(buf, n);
                md.update(buf, 0, n);
                Watch.tell();
            }
        } finally {
            line.cut();
            h.disconnect();
        }
    }

    private static void digest(File f, MessageDigest md) throws IOException {
        InputStream in = new java.io.FileInputStream(f);
        try {
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
        } finally {
            in.close();
        }
    }

    private static boolean same(MessageDigest md, String sha256) {
        return hex(md.digest()).equalsIgnoreCase(sha256 == null ? "" : sha256.trim());
    }

    static String hex(byte[] b) {
        StringBuilder sb = new StringBuilder(b.length * 2);
        for (int i = 0; i < b.length; i++) {
            sb.append(Character.forDigit((b[i] >> 4) & 15, 16));
            sb.append(Character.forDigit(b[i] & 15, 16));
        }
        return sb.toString();
    }

    private static synchronized SSLSocketFactory socketFactory(Context c) throws Exception {
        if (factory != null) return factory;
        SSLContext ctx = SSLContext.getInstance("TLSv1.2");
        ctx.init(null, new TrustManager[] { new RootsTrust(c) }, null);
        factory = new Tls12Factory(ctx.getSocketFactory());
        return factory;
    }

    private static X509TrustManager trustFor(KeyStore ks) throws Exception {
        TrustManagerFactory f = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        f.init(ks);
        TrustManager[] all = f.getTrustManagers();
        for (int i = 0; i < all.length; i++) {
            if (all[i] instanceof X509TrustManager) return (X509TrustManager) all[i];
        }
        throw new IllegalStateException("no X509TrustManager");
    }

    /** The system store first, then the roots bundled in the APK: HTTPS works
     *  before cacerts-install has run, and after a stock image restores /system. */
    private static final class RootsTrust implements X509TrustManager {
        private final X509TrustManager system;
        private final X509TrustManager bundled;

        RootsTrust(Context c) throws Exception {
            system = trustFor(null);
            KeyStore ks = KeyStore.getInstance(KeyStore.getDefaultType());
            ks.load(null, null);
            CertificateFactory cf = CertificateFactory.getInstance("X.509");
            String[] parts = readRoots(c).split("-----END CERTIFICATE-----");
            int n = 0;
            for (int i = 0; i < parts.length; i++) {
                int at = parts[i].indexOf("-----BEGIN CERTIFICATE-----");
                if (at < 0) continue;
                String pem = parts[i].substring(at) + "-----END CERTIFICATE-----\n";
                ks.setCertificateEntry("root" + n++,
                        cf.generateCertificate(new ByteArrayInputStream(pem.getBytes("US-ASCII"))));
            }
            bundled = trustFor(ks);
        }

        private static String readRoots(Context c) throws IOException {
            InputStream in = c.getResources().openRawResource(R.raw.nemesis_roots);
            try {
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
                return bos.toString("US-ASCII");
            } finally {
                in.close();
            }
        }

        public void checkClientTrusted(X509Certificate[] chain, String auth) throws CertificateException {
            system.checkClientTrusted(chain, auth);
        }

        public void checkServerTrusted(X509Certificate[] chain, String auth) throws CertificateException {
            try {
                system.checkServerTrusted(chain, auth);
            } catch (CertificateException e) {
                bundled.checkServerTrusted(chain, auth);
            }
        }

        public X509Certificate[] getAcceptedIssuers() {
            return system.getAcceptedIssuers();
        }
    }

    /** Knows its connections, to end them all. */
    private static final class Lines extends Tls12Factory {
        private final Map<Socket, Boolean> open = new WeakHashMap<Socket, Boolean>();
        private boolean ended;

        Lines(SSLSocketFactory d) {
            super(d);
        }

        @Override
        public Socket createSocket(Socket s, String host, int port, boolean autoClose) throws IOException {
            synchronized (this) {
                if (ended) throw new IOException("the connection is gone");
                open.put(s, true);
            }
            return super.createSocket(s, host, port, autoClose);
        }

        synchronized void end() {
            ended = true;
            for (Socket s : open.keySet()) {
                try {
                    s.close();
                } catch (IOException ignored) {
                }
            }
        }
    }

    /** KitKat supports TLS 1.2 but leaves it off by default. */
    private static class Tls12Factory extends SSLSocketFactory {
        private final SSLSocketFactory d;
        private volatile Socket under;

        /** Ends the connection now. Android reads what is still to come before it closes one: all that is left of a
         *  download that was cancelled. For a factory with one connection only. */
        void cut() {
            try {
                if (under != null) under.close();
            } catch (IOException ignored) {
            }
        }

        Tls12Factory(SSLSocketFactory d) {
            this.d = d;
        }

        private Socket on(Socket s) {
            if (s instanceof SSLSocket) {
                ((SSLSocket) s).setEnabledProtocols(new String[] { "TLSv1.2" });
            }
            return s;
        }

        public String[] getDefaultCipherSuites() {
            return d.getDefaultCipherSuites();
        }

        public String[] getSupportedCipherSuites() {
            return d.getSupportedCipherSuites();
        }

        public Socket createSocket(Socket s, String host, int port, boolean autoClose) throws IOException {
            under = s;
            return on(d.createSocket(s, host, port, autoClose));
        }

        public Socket createSocket(String host, int port) throws IOException {
            return on(d.createSocket(host, port));
        }

        public Socket createSocket(String host, int port, InetAddress la, int lp) throws IOException {
            return on(d.createSocket(host, port, la, lp));
        }

        public Socket createSocket(InetAddress host, int port) throws IOException {
            return on(d.createSocket(host, port));
        }

        public Socket createSocket(InetAddress host, int port, InetAddress la, int lp) throws IOException {
            return on(d.createSocket(host, port, la, lp));
        }
    }
}
