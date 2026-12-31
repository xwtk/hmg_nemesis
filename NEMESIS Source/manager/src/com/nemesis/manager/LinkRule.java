package com.nemesis.manager;

import java.io.IOException;
import java.net.NoRouteToHostException;
import java.net.UnknownHostException;
import java.security.GeneralSecurityException;
import java.security.cert.CertPathBuilder;
import java.security.cert.CertStore;
import java.security.cert.CertificateException;
import java.security.cert.CollectionCertStoreParameters;
import java.security.cert.PKIXBuilderParameters;
import java.security.cert.TrustAnchor;
import java.security.cert.X509CertSelector;
import java.security.cert.X509Certificate;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.Set;

import javax.net.ssl.X509TrustManager;

/** Whom the Manager's connections trust, also while the car's date is wrong, and why one failed. No Android. */
final class LinkRule {
    static final int SILENT = 0, DATE = 1, NO_NET = 2;

    private static final String SERVER_AUTH = "1.3.6.1.5.5.7.3.1";

    private LinkRule() {
    }

    /** The certificate is good, but only from a day on that the car has not reached: its date is wrong. */
    static final class ClockBehind extends CertificateException {
        ClockBehind(Throwable why) {
            super("the car's date is before the certificate's", why);
        }
    }

    /** Built.AT in ms, or 0, with which no clock is before it. */
    static long built(String at) {
        try {
            return Long.parseLong(at.substring(at.indexOf(':') + 1)) * 1000;
        } catch (RuntimeException e) {
            return 0;
        }
    }

    /** What to tell of a request that failed with t. SILENT when it is not certain. */
    static int reason(Throwable t) {
        for (int i = 0; t != null && i < 20; i++, t = t.getCause()) {
            if (t instanceof ClockBehind) return DATE;
            if (t instanceof UnknownHostException || t instanceof NoRouteToHostException
                    || t instanceof IOException && String.valueOf(t.getMessage()).contains("ENETUNREACH")) return NO_NET;
        }
        return SILENT;
    }

    /**
     * The system's roots, then the bundled ones. A certificate that both refuse gets one more look when the clock is
     * before the day this Manager was built, so certainly wrong: then all but the dates is checked again, against the
     * bundled roots only, as of the build or the certificate's first day, whichever is later. So one that ended before
     * the build is still refused; one that ended since is not, as the unit cannot know. The host's name is not checked
     * here but by HttpsURLConnection, always.
     */
    static class Trust implements X509TrustManager {
        private final X509TrustManager system, bundled;
        private final long built;

        Trust(X509TrustManager system, X509TrustManager bundled, long built) {
            this.system = system;
            this.bundled = bundled;
            this.built = built;
        }

        long now() {
            return System.currentTimeMillis();
        }

        /** A server was trusted although the clock is wrong. */
        void clockWrong() {
        }

        public void checkClientTrusted(X509Certificate[] chain, String auth) throws CertificateException {
            system.checkClientTrusted(chain, auth);
        }

        public void checkServerTrusted(X509Certificate[] chain, String auth) throws CertificateException {
            try {
                system.checkServerTrusted(chain, auth);
            } catch (CertificateException e) {
                try {
                    bundled.checkServerTrusted(chain, auth);
                } catch (CertificateException refused) {
                    again(chain, refused);
                }
            }
        }

        private void again(X509Certificate[] chain, CertificateException refused) throws CertificateException {
            long now = now(), from = chain[0].getNotBefore().getTime();
            if (now >= built && now >= from) throw refused;
            try {
                check(chain, bundled.getAcceptedIssuers(), new Date(Math.max(built, from)));
            } catch (GeneralSecurityException other) {
                throw refused;
            }
            // Not before the build: the dates still count, and this only says what is wrong.
            if (now >= built) throw new ClockBehind(refused);
            clockWrong();
        }

        public X509Certificate[] getAcceptedIssuers() {
            return system.getAcceptedIssuers();
        }
    }

    /** chain is a server's, leads to one of roots and is valid at that time. */
    private static void check(X509Certificate[] chain, X509Certificate[] roots, Date at) throws GeneralSecurityException {
        Set<TrustAnchor> anchors = new HashSet<TrustAnchor>();
        for (X509Certificate r : roots) anchors.add(new TrustAnchor(r, null));
        X509CertSelector server = new X509CertSelector();
        server.setCertificate(chain[0]);
        try {
            server.setExtendedKeyUsage(Collections.singleton(SERVER_AUTH));
        } catch (IOException e) {
            throw new CertificateException(e);
        }
        PKIXBuilderParameters p = new PKIXBuilderParameters(anchors, server);
        p.addCertStore(CertStore.getInstance("Collection", new CollectionCertStoreParameters(Arrays.asList(chain))));
        p.setRevocationEnabled(false); // as in Android's own check
        p.setDate(at);
        CertPathBuilder.getInstance("PKIX").build(p);
    }
}
