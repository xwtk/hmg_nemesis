package hmgapi.hook;

import android.content.Context;

public final class LoadedApp {
    public final String packageName;
    public final String processName;
    public final ClassLoader classLoader;
    public final Context context;

    LoadedApp(String packageName, String processName, ClassLoader classLoader, Context context) {
        this.packageName = packageName;
        this.processName = processName;
        this.classLoader = classLoader;
        this.context = context;
    }
}
