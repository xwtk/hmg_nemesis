package com.nemesis.manager;

/** Host driver for DrawerConfig. Not packaged into the Manager APK. */
public class DrawerLogicRun {
    private static int failed;

    public static void main(String[] args) {
        defaults();
        aNewInstallStartsWithTheManager();
        roundTrip();
        badValuesKeepDefaults();
        sixAtMostNoTwiceValidIds();
        movesKeepTheRest();
        movesStopAtTheEnds();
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

    private static void aNewInstallStartsWithTheManager() {
        String m = "com.nemesis.manager";
        DrawerConfig c = DrawerConfig.load(null, m);
        check(m.equals(ids(c)), "nothing saved: the Manager only: " + ids(c));
        // unticked in one version: the next keeps the empty list
        c.shortcuts.remove(m);
        check(ids(DrawerConfig.load(c.format(), m)).isEmpty(), "an emptied list stays empty");
        check("a,b".equals(ids(DrawerConfig.load("shortcuts=a,b\n", m))), "a saved list is kept");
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
