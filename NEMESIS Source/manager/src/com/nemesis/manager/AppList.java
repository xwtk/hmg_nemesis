package com.nemesis.manager;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Launchable apps, as {package, name}. */
final class AppList {
    private AppList() {
    }

    /** all, for Auto-launch: with those on the system image, and the Manager first. For the drawer without them. */
    static List<String[]> load(Context c, boolean all) {
        PackageManager pm = c.getPackageManager();
        Intent main = new Intent(Intent.ACTION_MAIN);
        main.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> found = pm.queryIntentActivities(main, 0);
        List<String[]> apps = new ArrayList<String[]>();
        ArrayList<String> seen = new ArrayList<String>();
        int sys = ApplicationInfo.FLAG_SYSTEM | ApplicationInfo.FLAG_UPDATED_SYSTEM_APP;
        for (int i = 0; i < found.size(); i++) {
            ResolveInfo ri = found.get(i);
            String pkg = ri.activityInfo.packageName;
            if (seen.contains(pkg) || c.getPackageName().equals(pkg)) continue;
            if (!all && (ri.activityInfo.applicationInfo.flags & sys) != 0) continue;
            seen.add(pkg);
            apps.add(new String[] {pkg, String.valueOf(ri.loadLabel(pm))});
        }
        Collections.sort(apps, new Comparator<String[]>() {
            public int compare(String[] a, String[] b) {
                return a[1].compareToIgnoreCase(b[1]);
            }
        });
        // The query never finds it: MainActivity has no launcher category.
        if (all) apps.add(0, new String[] {c.getPackageName(), c.getString(R.string.manager_name)});
        return apps;
    }

    /** Those of apps (load's) that the shortcut of the installed NEMESIS package id, called name, opens already: one it
     *  brought under its own name, or whose main screen is all it opens. Not on the main thread. */
    static List<String> opened(Context c, String id, String name, List<String[]> apps) {
        List<String> out = new ArrayList<String>();
        if (!DrawerConfig.validId(id)) return out;
        PackageManager pm = c.getPackageManager();
        String dir = DrawerConfig.APPS.getPath() + "/" + id + "/";
        java.io.File data = new java.io.File(dir + "NEMESIS.data");
        Map<String, Map<String, String>> ini = StoreList.parseIni(Queue.read(data, (int) data.length()));
        Map<String, String> screens = DrawerConfig.screens(ini);
        List<String> brought = new ArrayList<String>(screens.keySet());
        boolean runs = DrawerConfig.runs(ini);
        if (runs) for (String apk : DrawerConfig.unnamed(ini)) {
            PackageInfo file = pm.getPackageArchiveInfo(dir + apk, 0);
            if (file != null) brought.add(file.packageName);
        }
        for (String[] a : apps) {
            if (!brought.contains(a[0])) continue;
            if (a[1].trim().equalsIgnoreCase(name.trim())
                    || !runs && screens.size() == 1 && main(pm, a[0], screens.get(a[0]))) out.add(a[0]);
        }
        return out;
    }

    /** Whether screen is the one Android opens for the app; "" always is. */
    private static boolean main(PackageManager pm, String pkg, String screen) {
        if (screen.length() == 0) return true;
        Intent i = pm.getLaunchIntentForPackage(pkg);
        return i != null && i.getComponent().equals(ComponentName.unflattenFromString(screen));
    }

    /** The app an installed NEMESIS package brought and that can be opened by itself: its Android package
     *  name, or null. From the package's own descriptor. Runs the CLI: not on the main thread. */
    static String of(Context c, String id) {
        if (!DrawerConfig.validId(id)) return null;
        String text = Cli.run("root", "-c", "cat " + DrawerConfig.APPS.getPath() + "/" + id + "/NEMESIS.data");
        Map<String, Map<String, String>> ini = StoreList.parseIni(text);
        for (int n = 0; ini.containsKey("app." + n); n++) {
            Map<String, String> app = ini.get("app." + n);
            String pkg = app.get("package"), comp = app.get("component");
            if (pkg == null && comp != null && comp.indexOf('/') > 0) pkg = comp.substring(0, comp.indexOf('/'));
            if (pkg != null && c.getPackageManager().getLaunchIntentForPackage(pkg) != null) return pkg;
        }
        return null;
    }
}
