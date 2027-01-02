package de.lokal.plus;

import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import dalvik.system.PathClassLoader;
import java.lang.reflect.Method;

final class KeystoneDevice implements KeystoneStore.Port {
    private final SharedPreferences prefs;
    private Method set, vendorSet;
    private Object service;

    private final PackageManager packages;

    KeystoneDevice(SharedPreferences prefs, PackageManager packages) {
        this.prefs = prefs;
        this.packages = packages;
    }

    public String get(String key) { return Diagnostics.property(key); }
    public boolean pending() { return prefs.getBoolean("pending", false); }
    public Keystone backup() {
        String saved = prefs.getString("beforeWrite", prefs.getString("backup", null));
        return saved == null ? null : new Keystone(saved);
    }

    public boolean begin(Keystone values) {
        return prefs.edit().putString("beforeWrite", values.encode()).putBoolean("pending", true).commit();
    }

    public boolean finish(Keystone newBackup) {
        SharedPreferences.Editor edit = prefs.edit().remove("beforeWrite").putBoolean("pending", false);
        if (newBackup != null) edit.putString("backup", newBackup.encode());
        return edit.commit();
    }

    public String recovery() { return prefs.getString("probe", null); }

    public boolean clearProbe() {
        return prefs.edit().remove("probe").commit();
    }

    public void connect(boolean vendor) throws ReflectiveOperationException {
        if (!vendor) {
            set = Class.forName("android.os.SystemProperties").getMethod("set", String.class, String.class);
            return;
        }
        if (service != null) return;
        ApplicationInfo settings;
        try {
            settings = packages.getApplicationInfo("com.smart.setting", 0);
        } catch (PackageManager.NameNotFoundException e) {
            throw new IllegalStateException("Hersteller-App fehlt", e);
        }
        if ((settings.flags & ApplicationInfo.FLAG_SYSTEM) == 0
                || !settings.sourceDir.startsWith("/system/priv-app/"))
            throw new SecurityException("Keine vorinstallierte Einstellungs-App");
        PathClassLoader loader = new PathClassLoader(settings.sourceDir, getClass().getClassLoader());
        Class<?> api = loader.loadClass("vendor.hisilicon.hardware.hwsysmanager.V1_0.IHwSysManager");
        vendorSet = api.getMethod("hiPropertySet", String.class, String.class);
        service = api.getMethod("getService", boolean.class).invoke(null, false);
        if (service == null) throw new IllegalStateException("Dienst fehlt");
    }

    public void write(String key, String value, boolean vendor) throws ReflectiveOperationException {
        if (vendor) vendorSet.invoke(service, key, value);
        else set.invoke(null, key, value);
    }

    Keystone read() { return KeystoneStore.read(this); }
    String apply(Keystone original, Keystone target, boolean restoring) {
        return KeystoneStore.apply(this, original, target, restoring);
    }
}
