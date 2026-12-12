package com.nemesis.manager;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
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

    /** userOnly drops apps on the system image (Tools, the drawer); Auto-launch lists them all. */
    static List<String[]> load(Context c, boolean withManager, boolean userOnly) {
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
            if (userOnly && (ri.activityInfo.applicationInfo.flags & sys) != 0) continue;
            seen.add(pkg);
            apps.add(new String[] {pkg, String.valueOf(ri.loadLabel(pm))});
        }
        Collections.sort(apps, new Comparator<String[]>() {
            public int compare(String[] a, String[] b) {
                return a[1].compareToIgnoreCase(b[1]);
            }
        });
        if (withManager) apps.add(0, manager(c));
        return apps;
    }

    /** The Manager itself, which the query never finds: MainActivity has no launcher category. */
    static String[] manager(Context c) {
        return new String[] {c.getPackageName(), c.getString(R.string.manager_name)};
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
