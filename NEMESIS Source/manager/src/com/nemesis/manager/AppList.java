package com.nemesis.manager;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;

import java.io.File;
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

    /** The screen Launch opens for an installed package, as pkg-launch opens it, when that screen is all Launch does
     *  and Android has its app. null for a script, an instance service, a second screen, an app pkg-launch installs
     *  first, or a descriptor that can't be read here. */
    static Intent screen(Context c, String id) {
        if (!DrawerConfig.validId(id)) return null;
        File meta = new File(new File(DrawerConfig.APPS, id), "NEMESIS.data");
        long size = meta.length();
        if (size > META_CAP) return null;
        Map<String, Map<String, String>> ini = StoreList.parseNative(Queue.read(meta, (int) size + 1));
        if (ini == null) return null;
        PackageManager pm = c.getPackageManager();
        Intent screen = null;
        for (int n = 0; n < 32; n++) {
            Map<String, String> svc = ini.get("service." + n);
            if (svc != null && "instance".equals(svc.get("kind")) && set(svc.get("name"))) return null;
            Map<String, String> app = ini.get("app." + n);
            if (app == null) continue;
            String kind = app.get("kind"), comp = app.get("component"), pkg = app.get("package");
            if (!set(comp) && !set(pkg)) {
                if ("sh".equals(kind) && set(app.get("path"))) return null;
                continue;
            }
            if (screen != null) return null;
            String apk = set(pkg) ? pkg : comp.indexOf('/') > 0 ? comp.substring(0, comp.indexOf('/')) : null;
            if ("apk".equals(kind) && set(app.get("path")) && !has(pm, apk)) return null;
            if (set(comp)) {
                ComponentName cn = ComponentName.unflattenFromString(comp);
                if (cn == null) return null;
                screen = new Intent().setComponent(cn);
                if (pm.resolveActivity(screen, 0) == null) return null;
            } else {
                // As monkey opens it: one of the app's launcher screens.
                Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(pkg);
                List<ResolveInfo> found = pm.queryIntentActivities(main, 0);
                if (found.isEmpty()) return null;
                ActivityInfo a = found.get(0).activityInfo;
                screen = main.setPackage(null).setClassName(a.packageName, a.name)
                        .addFlags(Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            }
            screen.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        }
        return screen;
    }

    /** A longer descriptor is left to pkg-launch. */
    private static final int META_CAP = 64 * 1024;

    private static boolean set(String s) {
        return s != null && s.length() > 0;
    }

    private static boolean has(PackageManager pm, String pkg) {
        if (pkg == null) return false;
        try {
            pm.getApplicationInfo(pkg, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }
}
