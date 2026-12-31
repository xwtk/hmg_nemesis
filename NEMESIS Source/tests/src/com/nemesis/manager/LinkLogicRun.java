package com.nemesis.manager;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ConnectException;
import java.net.NoRouteToHostException;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.net.UnknownHostException;
import java.security.KeyStore;
import java.security.cert.CertificateException;
import java.security.cert.PKIXBuilderParameters;
import java.security.cert.X509CertSelector;
import java.security.cert.X509Certificate;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

import javax.net.ssl.CertPathTrustManagerParameters;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLHandshakeException;
import javax.net.ssl.SSLServerSocket;
import javax.net.ssl.TrustManager;
import javax.net.ssl.TrustManagerFactory;
import javax.net.ssl.X509TrustManager;

/** LinkRule with real certificates (link_logic_test.py makes them) and a clock of its own; and HTTPS to this PC. */
public final class LinkLogicRun {
    private static final char[] PASS = "nemesis".toCharArray();
    private static final String BUILT = "2026-12-31", BEFORE = "2025-12-31", RIGHT = "2027-01-05";
    private static File dir;
    private static int failed;

    private static long day(String s) throws Exception {
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        f.setTimeZone(TimeZone.getTimeZone("UTC"));
        return f.parse(s).getTime();
    }

    private static KeyStore store(String name) throws Exception {
        KeyStore k = KeyStore.getInstance("JKS");
        InputStream in = new FileInputStream(new File(dir, name + ".jks"));
        k.load(in, PASS);
        in.close();
        return k;
    }

    /** Trusts root as a unit whose clock says now does. */
    private static X509TrustManager strict(String root, long now) throws Exception {
        KeyStore only = KeyStore.getInstance("JKS");
        only.load(null, null);
        only.setCertificateEntry("r", store(root).getCertificate(root));
        PKIXBuilderParameters p = new PKIXBuilderParameters(only, new X509CertSelector());
        p.setRevocationEnabled(false);
        p.setDate(new Date(now));
        TrustManagerFactory f = TrustManagerFactory.getInstance("PKIX");
        f.init(new CertPathTrustManagerParameters(p));
        return (X509TrustManager) f.getTrustManagers()[0];
    }

    private static final class Unit extends LinkRule.Trust {
        final long now;
        int told;

        Unit(long now, String system, String bundled, long built) throws Exception {
            super(strict(system, now), strict(bundled, now), built);
            this.now = now;
        }

        @Override
        long now() {
            return now;
        }

        @Override
        void clockWrong() {
            told++;
        }
    }

    private static X509Certificate[] chain(String name) throws Exception {
        java.security.cert.Certificate[] c = store(name).getCertificateChain(name);
        X509Certificate[] x = new X509Certificate[c.length];
        for (int i = 0; i < c.length; i++) x[i] = (X509Certificate) c[i];
        return x;
    }

    private static void is(String what, Object want, Object got) {
        if (want.equals(got)) return;
        failed++;
        System.err.println("FAIL: " + what + ": " + got + ", not " + want);
    }

    private static String verdict(Unit u, X509Certificate[] chain) {
        try {
            u.checkServerTrusted(chain, "RSA");
            return u.told > 0 ? "ok, clock wrong" : "ok";
        } catch (LinkRule.ClockBehind e) {
            return "clock behind";
        } catch (CertificateException e) {
            return "refused";
        }
    }

    private static void judge(String what, String clock, String cert, String want) throws Exception {
        is(what, want, verdict(new Unit(day(clock), "other", "root", day(BUILT)), chain(cert)));
    }

    /** What a GET gets from this PC, which shows cert. */
    private static String get(String cert, Unit u) throws Exception {
        KeyManagerFactory k = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        k.init(store(cert), PASS);
        SSLContext there = SSLContext.getInstance("TLSv1.2"), here = SSLContext.getInstance("TLSv1.2");
        there.init(k.getKeyManagers(), null, null);
        here.init(null, new TrustManager[] {u}, null);
        final SSLServerSocket s = (SSLServerSocket) there.getServerSocketFactory()
                .createServerSocket(0, 5, java.net.InetAddress.getByName("127.0.0.1"));
        Thread t = new Thread(new Runnable() {
            public void run() {
                try {
                    while (true) {
                        Socket c = s.accept();
                        try {
                            c.getInputStream().read(new byte[4096]);
                            OutputStream o = c.getOutputStream();
                            o.write("HTTP/1.1 200 OK\r\nContent-Length: 2\r\nConnection: close\r\n\r\nhi".getBytes("US-ASCII"));
                            o.flush();
                        } catch (IOException refused) {
                            // The client did not want the certificate.
                        }
                        c.close();
                    }
                } catch (IOException ended) {
                    // s.close()
                }
            }
        });
        t.setDaemon(true);
        t.start();
        try {
            HttpsURLConnection h = (HttpsURLConnection) new URL("https://127.0.0.1:" + s.getLocalPort() + "/").openConnection(java.net.Proxy.NO_PROXY);
            h.setSSLSocketFactory(here.getSocketFactory());
            h.setConnectTimeout(10000);
            h.setReadTimeout(10000);
            return "HTTP " + h.getResponseCode();
        } catch (SSLHandshakeException e) {
            return LinkRule.reason(e) == LinkRule.DATE ? "date" : String.valueOf(e).contains("name") ? "name" : "refused: " + e;
        } finally {
            s.close();
        }
    }

    public static void main(String[] a) throws Exception {
        dir = new File(a[0]);

        // The certificate "good" runs from 27 December 2026 to 27 March 2027; the Manager was built on the 31st.
        judge("right clock, valid certificate", RIGHT, "good", "ok");
        judge("right clock, expired certificate", "2027-06-01", "good", "refused");
        judge("right clock, wrong issuer", RIGHT, "foreign", "refused");
        judge("a year behind, valid certificate", BEFORE, "good", "ok, clock wrong");
        judge("before the unit has real time", "2015-01-01", "good", "ok, clock wrong");
        judge("a year behind, certificate from after the build", BEFORE, "later", "ok, clock wrong");
        judge("a year behind, wrong issuer", BEFORE, "foreign", "refused");
        judge("a year behind, made by itself", BEFORE, "self", "refused");
        judge("a year behind, not a server's certificate", BEFORE, "client", "refused");
        judge("a year behind, issued by a server's certificate", BEFORE, "sub", "refused");
        judge("a year behind, ended before the build", BEFORE, "ended", "refused");
        judge("on the day of the build the dates count: valid", BUILT, "good", "ok");
        judge("on the day of the build the dates count: from later", BUILT, "later", "clock behind");
        judge("clock behind the certificate, not the build", RIGHT, "later", "clock behind");
        judge("clock behind the certificate, wrong issuer: no word of the date", "2026-12-31", "laterforeign", "refused");

        // Another chain's signature, on the right name
        X509Certificate[] mixed = {chain("foreign")[0], chain("good")[1], chain("good")[2]};
        is("a year behind, a chain that does not fit", "refused", verdict(new Unit(day(BEFORE), "other", "root", day(BUILT)), mixed));
        X509Certificate[] alone = {chain("good")[0]};
        is("a year behind, the issuer in between is missing", "refused",
                verdict(new Unit(day(BEFORE), "other", "root", day(BUILT)), alone));
        // Changed after it was signed
        byte[] der = chain("good")[0].getEncoded();
        der[der.length - 5] ^= 1;
        X509Certificate[] forged = chain("good");
        forged[0] = (X509Certificate) java.security.cert.CertificateFactory.getInstance("X.509")
                .generateCertificate(new ByteArrayInputStream(der));
        is("a year behind, broken signature", "refused", verdict(new Unit(day(BEFORE), "other", "root", day(BUILT)), forged));
        // Only the Manager's own roots get the second look.
        is("a year behind, only the unit knows the issuer", "refused",
                verdict(new Unit(day(BEFORE), "root", "other", day(BUILT)), chain("good")));
        is("right clock, only the unit knows the issuer", "ok",
                verdict(new Unit(day(RIGHT), "root", "other", day(BUILT)), chain("good")));
        // No build date: never trusted without the dates
        is("no build date", "clock behind", verdict(new Unit(day(BEFORE), "other", "root", 0), chain("good")));

        is("HTTPS, right clock", "HTTP 200", get("good", new Unit(day(RIGHT), "other", "root", day(BUILT))));
        is("HTTPS, a year behind", "HTTP 200", get("good", new Unit(day(BEFORE), "other", "root", day(BUILT))));
        is("HTTPS, a year behind, another host's name", "name", get("elsewhere", new Unit(day(BEFORE), "other", "root", day(BUILT))));
        is("HTTPS, right clock, another host's name", "name", get("elsewhere", new Unit(day(RIGHT), "other", "root", day(BUILT))));
        is("HTTPS, behind the certificate, not the build", "date", get("later", new Unit(day(RIGHT), "other", "root", day(BUILT))));

        is("built", 1798700000000L, LinkRule.built("built:1798700000"));
        is("built, none", 0L, LinkRule.built("built:"));
        is("reason: certificate", LinkRule.SILENT, LinkRule.reason(new SSLHandshakeException("Trust anchor not found")));
        is("reason: expired", LinkRule.SILENT, LinkRule.reason(new IOException(new java.security.cert.CertificateExpiredException())));
        is("reason: no such host", LinkRule.NO_NET, LinkRule.reason(new UnknownHostException("portal")));
        is("reason: no route", LinkRule.NO_NET, LinkRule.reason(new IOException(new NoRouteToHostException())));
        is("reason: no network", LinkRule.NO_NET,
                LinkRule.reason(new ConnectException("failed to connect: ENETUNREACH (Network is unreachable)")));
        is("reason: refused", LinkRule.SILENT, LinkRule.reason(new ConnectException("ECONNREFUSED (Connection refused)")));
        is("reason: timeout", LinkRule.SILENT, LinkRule.reason(new SocketTimeoutException()));
        is("reason: HTTP", LinkRule.SILENT, LinkRule.reason(new IOException("HTTP 503")));

        if (failed > 0) System.exit(1);
        System.out.println("OK: link logic");
    }
}
