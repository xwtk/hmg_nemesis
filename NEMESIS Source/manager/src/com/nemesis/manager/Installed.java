package com.nemesis.manager;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** The installed packages, from pkg-list: id|name|locked|types|version|short-desc|favicon, its texts percent-encoded.
 *  Locked ones are NEMESIS's own and stay hidden. */
final class Installed {
    private Installed() {
    }

    /** As {id, name, short-desc, favicon}. Their names and icons are remembered for screens that only know an id. */
    static List<String[]> parse(String pkgList) {
        List<String[]> out = new ArrayList<String[]>();
        for (String[] p : lines(pkgList)) {
            String[] row = {p[0], name(p), text(p, 5), text(p, 6)};
            // With a version, its descriptor was read: no favicon then means it has none
            if (row[3].length() == 0 && p.length > 4 && p[4].length() > 0) Icons.forget(p[0]);
            else Icons.remember(p[0], row[3]);
            StoreList.rememberName(p[0], row[1]);
            out.add(row);
        }
        return out;
    }

    /** Those with something to open, as {id, name, favicon}: what the shortcut drawer can hold. */
    static List<String[]> withApp(String pkgList) {
        List<String[]> out = new ArrayList<String[]>();
        for (String[] p : lines(pkgList))
            if (p.length > 3 && Arrays.asList(p[3].split(",")).contains("application")) out.add(new String[] {p[0], name(p), text(p, 6)});
        return out;
    }

    private static List<String[]> lines(String pkgList) {
        List<String[]> out = new ArrayList<String[]>();
        for (String line : (pkgList == null ? "" : pkgList).split("\n")) {
            String[] p = line.trim().split("\\|", -1);
            if (p.length >= 3 && p[0].length() > 0 && !line.startsWith("nemesis:") && !"1".equals(p[2])) out.add(p);
        }
        return out;
    }

    private static String name(String[] p) {
        return p[1].length() > 0 ? StoreList.unescape(p[1]) : p[0];
    }

    private static String text(String[] p, int at) {
        return p.length > at ? StoreList.unescape(p[at]) : "";
    }
}
