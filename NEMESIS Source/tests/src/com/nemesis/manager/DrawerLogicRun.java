package com.nemesis.manager;

/** Host driver for DrawerConfig. Not packaged into the Manager APK. */
public class DrawerLogicRun {
    private static int failed;

    public static void main(String[] args) throws java.io.IOException {
        defaults();
        roundTrip();
        badValuesKeepDefaults();
        sixAtMostNoTwiceValidIds();
        movesKeepTheRest();
        movesStopAtTheEnds();
        installedIdsFromPkgList();
        goneOnlyTheUninstalled();
        goneAndroidAppsOnlyWhenJudged();
        screensAsLaunchOpensThem();
        whatElseLaunchRuns();
        onePackageAndItsAppListedOnce();
        if (failed != 0) {
            System.err.println("FAIL: " + failed + " drawer checks");
            System.exit(1);
        }
        System.out.println("ALL DRAWER TESTS PASSED");
    }

    private static void defaults() {
        DrawerConfig c = DrawerConfig.parse(null);
        check(c.on, "on for a new install");
        check(DrawerConfig.parse("shortcuts=a\n").on, "on when an older save has no on= line");
        check(!DrawerConfig.parse("on=0\n").on, "off once turned off");
        check(c.shortcuts.isEmpty(), "no shortcuts");
        check("top".equals(c.edge) && "center".equals(c.area) && !c.handle && c.close == 8, "top, middle, no bar, 8 s");
    }

    private static void roundTrip() {
        DrawerConfig c = new DrawerConfig();
        c.on = false;
        c.add("eq.engine");
        c.add("wireless.projection");
        c.edge = "bottom";
        c.area = "full";
        c.handle = true;
        c.close = 0;
        DrawerConfig d = DrawerConfig.parse(c.format());
        check(!d.on && d.handle && d.close == 0 && d.bottom() && "full".equals(d.area), "settings survive format/parse");
        check(d.shortcuts.size() == 2 && "eq.engine".equals(d.shortcuts.get(0)), "order survives format/parse");
    }

    private static void badValuesKeepDefaults() {
        DrawerConfig c = DrawerConfig.parse("edge=side\narea=top\nclose=5\nshortcuts=a,,../x,-y,b,a\njunk\n=1\n");
        check("top".equals(c.edge) && "center".equals(c.area) && c.close == 8, "unknown values keep the defaults");
        check(c.shortcuts.size() == 2 && "a".equals(c.shortcuts.get(0)) && "b".equals(c.shortcuts.get(1)),
                "bad and repeated ids dropped: " + c.shortcuts);
    }

    private static void sixAtMostNoTwiceValidIds() {
        DrawerConfig c = new DrawerConfig();
        for (int i = 0; i < DrawerConfig.MAX; i++) check(c.add("p" + i), "add " + i);
        check(!c.add("p9"), "a seventh is refused");
        check(!c.add("p0"), "no id twice");
        check(!c.add("a,b") && !c.add("a\nb") && !c.add(""), "commas, newlines, empty refused");
        DrawerConfig d = DrawerConfig.parse("shortcuts=app:com.example.maps,com.example.maps,app:,app:a,b,app:../x\n");
        check("app:com.example.maps,com.example.maps,app:a,b".equals(ids(d)),
                "an Android app and a package of the same name are both kept; bad app ids dropped: " + ids(d));
    }

    private static void movesKeepTheRest() {
        DrawerConfig c = DrawerConfig.parse("shortcuts=a,b,c,d\n");
        check(c.move("c", -1) && "a,c,b,d".equals(ids(c)), "c up one: " + ids(c));
        check(c.move("a", 1) && "c,a,b,d".equals(ids(c)), "a down one: " + ids(c));
        check(c.move("d", -1) && "c,a,d,b".equals(ids(c)), "d up one: " + ids(c));
        check("c,a,d,b".equals(ids(DrawerConfig.parse(c.format()))), "the new order is saved");
    }

    private static void movesStopAtTheEnds() {
        DrawerConfig c = DrawerConfig.parse("shortcuts=a,b,c\n");
        check(!c.move("a", -1), "the first cannot go up");
        check(!c.move("c", 1), "the last cannot go down");
        check(!c.move("x", -1) && !c.move("b", 0), "an id not in, or no move, changes nothing");
        check("a,b,c".equals(ids(c)), "order unchanged: " + ids(c));
    }

    private static void installedIdsFromPkgList() {
        java.util.Set<String> s = DrawerConfig.installed(
                "usb-handler|USB Handler|1|service|||\r\neq.engine|EQ Engine|0|application|1.2|An equalizer|/x.png\n"
                        + "nemesis: warning\n\nwifi|Wi%7CFi|0|application\n");
        check(s != null && s.size() == 3 && s.contains("usb-handler") && s.contains("eq.engine") && s.contains("wifi"),
                "every listed id, the core ones too: " + s);
        check(DrawerConfig.installed(null) == null && DrawerConfig.installed("") == null
                && DrawerConfig.installed("nemesis: not found\n") == null && DrawerConfig.installed("a|b\n") == null,
                "no line at all is a failed read");
    }

    private static void goneOnlyTheUninstalled() throws java.io.IOException {
        java.io.File apps = java.nio.file.Files.createTempDirectory("apps").toFile();
        new java.io.File(apps, "misread").mkdir();
        java.util.Set<String> listed = new java.util.HashSet<String>(java.util.Arrays.asList("kept", "core"));
        java.util.Set<String> known = new java.util.HashSet<String>(java.util.Arrays.asList("app:com.example.maps"));
        DrawerConfig c = DrawerConfig.parse("shortcuts=kept,gone,app:com.example.maps,misread,also.gone\n");
        java.util.Set<String> gone = DrawerConfig.gone(c.shortcuts, listed, known, apps);
        check("[gone, also.gone]".equals(gone.toString()),
                "only the unlisted with no folder; not a known Android app or a listed one: " + gone);
        check(c.shortcuts.removeAll(gone) && "kept,app:com.example.maps,misread".equals(ids(c)),
                "the rest keep their order: " + ids(c));
        check(DrawerConfig.gone(c.shortcuts, listed, known, apps).isEmpty(), "nothing more the second time");
        listed.add("gone");
        check("[also.gone]".equals(DrawerConfig.gone(java.util.Arrays.asList("gone", "also.gone"), listed, known, apps).toString()),
                "listed again on the second read: it stays");
        check(c.add("p1") && c.add("p2"), "the freed places take new shortcuts");
        new java.io.File(apps, "misread").delete();
        apps.delete();
    }

    private static void goneAndroidAppsOnlyWhenJudged() {
        java.io.File apps = new java.io.File("/nonexistent-nemesis-apps");
        java.util.Set<String> listed = new java.util.HashSet<String>(java.util.Arrays.asList("tilepad"));
        java.util.Set<String> known = new java.util.HashSet<String>(java.util.Arrays.asList("app:com.tilepad"));
        java.util.List<String> ticked = java.util.Arrays.asList("tilepad", "app:com.tilepad", "app:com.example.maps");
        check("[app:com.example.maps]".equals(DrawerConfig.gone(ticked, listed, known, apps).toString()),
                "an Android app Android does not know goes; a known one and the package of the same name stay: "
                        + DrawerConfig.gone(ticked, listed, known, apps));
        check(DrawerConfig.gone(ticked, listed, null, apps).isEmpty(),
                "no verdict on apps (package work running): every Android app stays");
        listed.remove("tilepad");
        check("[tilepad]".equals(DrawerConfig.gone(ticked, listed, null, apps).toString()),
                "no verdict on apps still lets an uninstalled package go");
        java.util.Set<String> first = DrawerConfig.gone(ticked, listed, java.util.Collections.<String>emptySet(), apps);
        first.retainAll(DrawerConfig.gone(ticked, listed, null, apps));
        check("[tilepad]".equals(first.toString()), "an app missed on the first read but not judged on the second stays: "
                + first);
    }

    private static java.util.Map<String, String> app(String... kv) {
        java.util.Map<String, String> m = new java.util.HashMap<String, String>();
        for (int i = 0; i < kv.length; i += 2) m.put(kv[i], kv[i + 1]);
        return m;
    }

    private static void screensAsLaunchOpensThem() {
        java.util.Map<String, java.util.Map<String, String>> ini = new java.util.HashMap<String, java.util.Map<String, String>>();
        check(DrawerConfig.screens(ini).isEmpty(), "a package without [app.N] opens none");
        ini.put("nemesis", app("id", "a", "package", "not.an.app"));
        ini.put("app.0", app("kind", "sh", "path", "bin/open.sh"));
        ini.put("app.1", app("kind", "apk", "path", "app/a.apk"));
        check(DrawerConfig.screens(ini).isEmpty(), "a script, and an app only installed: no screen of Launch's own");
        ini.put("app.2", app("kind", "apk", "path", "app/a2.apk", "package", "", "component", ""));
        check("[app/a.apk, app/a2.apk]".equals(DrawerConfig.unnamed(ini).toString()),
                "the apks only installed, not the script: " + DrawerConfig.unnamed(ini));
        ini.put("app.3", app("kind", "apk", "path", "app/b.apk", "package", "com.b", "component", "com.b/.Main"));
        check(DrawerConfig.unnamed(ini).size() == 2, "a named app is not among them");
        check("{com.b=com.b/.Main}".equals(DrawerConfig.screens(ini).toString()),
                "the component of the one that has it: " + DrawerConfig.screens(ini));
        ini.put("app.4", app("package", "com.c"));
        ini.put("app.6", app("package", "com.e", "component", "broken"));
        ini.put("app.32", app("package", "com.d"));
        check("{com.b=com.b/.Main, com.c=}".equals(DrawerConfig.screens(ini).toString()),
                "a package name alone is its main screen; a broken component and a number native does not read are none: "
                        + DrawerConfig.screens(ini));
    }

    private static void whatElseLaunchRuns() {
        java.util.Map<String, java.util.Map<String, String>> ini = new java.util.HashMap<String, java.util.Map<String, String>>();
        ini.put("app.0", app("kind", "apk", "path", "app/a.apk"));
        ini.put("service.0", app("kind", "sh", "path", "svc/a.sh", "name", "a"));
        check(!DrawerConfig.runs(ini), "an app only installed and a service of its own: Launch runs nothing");
        ini.put("app.1", app("kind", "sh", "path", "bin/open.sh", "component", "com.a/.Main"));
        ini.put("app.2", app("kind", "sh"));
        ini.put("service.1", app("kind", "instance", "path", "com.a/.Main"));
        check(!DrawerConfig.runs(ini), "a section with a component is a screen; no path or no name is nothing");
        ini.put("service.2", app("kind", "instance", "path", "com.a/.Main", "name", "b"));
        check(DrawerConfig.runs(ini), "an instance service");
        ini.remove("service.2");
        ini.put("app.3", app("kind", "sh", "path", "bin/open.sh"));
        check(DrawerConfig.runs(ini), "a script");
    }

    private static void onePackageAndItsAppListedOnce() {
        java.util.Map<String, String> twins = app("app:com.tilepad", "tilepad");
        DrawerConfig c = new DrawerConfig();
        check(c.offers("tilepad", twins) && !c.offers("app:com.tilepad", twins), "of the two, the package");
        check(c.offers("app:com.tweaks", twins) && c.offers("eq.engine", twins), "others are listed");
        check(c.add("app:com.tilepad") && !c.offers("tilepad", twins) && !c.offers("app:com.tilepad", twins),
                "the app ticked before: it stays, and the package is not listed next to it");
        check(c.shortcuts.remove("app:com.tilepad") && c.offers("tilepad", twins), "unticked: the package is back");
        check(c.add("tilepad") && !c.offers("tilepad", twins) && !c.offers("app:com.tilepad", twins),
                "the package ticked: neither is listed again");
    }

    private static String ids(DrawerConfig c) {
        StringBuilder sb = new StringBuilder();
        for (String id : c.shortcuts) sb.append(sb.length() > 0 ? "," : "").append(id);
        return sb.toString();
    }

    private static void check(boolean ok, String what) {
        if (ok) return;
        failed++;
        System.err.println("FAIL: " + what);
    }
}
