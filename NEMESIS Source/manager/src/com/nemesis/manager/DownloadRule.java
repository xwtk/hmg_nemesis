package com.nemesis.manager;

/** What is kept of a download that was cut off, for how long, and when it is tried again. No Android. */
final class DownloadRule {
    /** A stopped download's files go after this long, or when the partition they are on has less room than ROOM. */
    static final long KEEP_MS = 3L * 24 * 60 * 60 * 1000;
    static final long ROOM = 200L << 20;
    /** Between tries while there is a connection. Nothing tells when the phone behind a hotspot has its signal back. */
    private static final int[] PAUSES = {3, 10, 30, 60, 60, 60};
    private static final String PART = ".part";

    private DownloadRule() {
    }

    /** The file name's download is written to until it is whole. It names the content, so that one half is never
     *  continued with the other half of another version. */
    static String part(String name, String sha256) {
        return name + "." + (sha256 == null ? "" : sha256.trim().toLowerCase(java.util.Locale.US)) + PART;
    }

    /** file is name's half, of any version. */
    static boolean partOf(String file, String name) {
        return file.startsWith(name + ".") && file.endsWith(PART);
    }

    /** One that part named: the others belong to a single try. */
    static boolean lasting(String file) {
        return file.matches(".*\\.[0-9a-f]{64}\\.part");
    }

    /** The server can send the rest of a file, so a half is worth its room. */
    static boolean continues(int code, String acceptRanges) {
        return code == 206 || "bytes".equalsIgnoreCase(acceptRanges == null ? "" : acceptRanges.trim());
    }

    /** Whether a 206 answer goes on where the had bytes end. */
    static boolean fits(String contentRange, long had) {
        return contentRange != null && contentRange.trim().startsWith("bytes " + had + "-");
    }

    /** Whether a stopped download's file may stay. Without the time of day its age is not known. */
    static boolean keep(long nowWall, long modified, long free) {
        return free >= ROOM && (!UpdateRule.clockSane(nowWall) || Math.abs(nowWall - modified) < KEEP_MS);
    }

    /** How long to wait after that many tries in a row that got no further, or -1 to give up. */
    static long pause(int tries) {
        return tries < PAUSES.length ? PAUSES[tries] * 1000L : -1;
    }
}
