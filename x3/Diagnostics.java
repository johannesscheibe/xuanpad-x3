package de.lokal.plus;

import android.content.Context;
import android.os.Build;
import android.os.Environment;
import android.os.UserManager;
import android.provider.Settings;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

final class Diagnostics {
    private static final String UNKNOWN = "unbekannt";
    private static final String UNREADABLE = "nicht lesbar";
    final String usb;
    final String setup;
    final String system;
    final String sources;

    Diagnostics(Context context) {
        usb = "USB-Gerätecontroller · " + controllers()
            + "\nsys.usb.config · " + property("sys.usb.config")
            + "\nsys.usb.state · " + property("sys.usb.state")
            + "\ninit.svc.adbd · " + property("init.svc.adbd")
            + "\nadb_enabled · " + setting(context, "adb_enabled", false);
        StringBuilder values = new StringBuilder();
        for (String key : new String[]{"device_provisioned", "development_settings_enabled"}) {
            values.append(key).append(" · ").append(setting(context, key, false)).append('\n');
        }
        for (String key : new String[]{"user_setup_complete", "tv_user_setup_complete", "setup_wizard_succ"}) {
            values.append(key).append(" · ").append(setting(context, key, true)).append('\n');
        }
        for (String key : new String[]{"persist.sys.boot.user_setup_complete",
                "persist.sys.device.provisioned", "ro.sys.support_wizard"}) {
            values.append(key).append(" · ").append(property(key)).append('\n');
        }
        UserManager users = context.getSystemService(UserManager.class);
        values.append("Systembenutzer · ").append(users.isSystemUser() ? "ja" : "nein");
        values.append("\nDebugging per Richtlinie gesperrt · ");
        try {
            values.append(users.hasUserRestriction(UserManager.DISALLOW_DEBUGGING_FEATURES) ? "ja" : "nein");
        } catch (SecurityException e) {
            values.append(UNREADABLE);
        }
        setup = values.toString();
        sources = sourceStatus();
        system = "X3 Plus · " + UsbUpdate.installed(context, 0).versionName
            + "\nModell · " + Build.MODEL
            + "\nBoard · " + Build.BOARD
            + "\nHardware · " + Build.HARDWARE
            + "\nAndroid · " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")"
            + "\nSicherheitspatch · " + Build.VERSION.SECURITY_PATCH
            + "\nBuild · " + Build.DISPLAY
            + "\nBuild-Revision · " + Build.VERSION.INCREMENTAL
            + "\nHardware-Revision · " + property("ro.product.hwversion")
            + "\nFirmware-Builddatum · " + property("ro.firmware.build.date")
            + "\nKernel · " + System.getProperty("os.version");
    }

    private static String sourceStatus() {
        StringBuilder text = new StringBuilder("HiSilicon-Rohwerte beim Öffnen der Diagnose");
        try {
            Class<?> manager = Class.forName("com.hisilicon.android.tvapi.HitvManager");
            Object tv = manager.getMethod("getInstance").invoke(null);
            java.lang.reflect.Method getter = manager.getMethod("getSourceManager");
            Object source = getter.invoke(tv);
            for (String name : new String[]{"getSelectSourceId", "getBootSource", "getSignalStatus",
                    "getVideoDefinition", "getSourceList", "getAvailSourceList"}) {
                text.append("\n").append(name).append(" · ");
                try {
                    Object value = getter.getReturnType().getMethod(name).invoke(source);
                    if (value instanceof Integer) text.append(value);
                    else if (value instanceof java.util.List) {
                        java.util.List<?> list = (java.util.List<?>) value;
                        if (list.stream().allMatch(Integer.class::isInstance)) text.append(list);
                        else text.append("Anzahl ").append(list.size());
                    } else text.append(UNKNOWN);
                } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
                    text.append(UNREADABLE);
                }
            }
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            return "Quellen nicht lesbar.";
        }
        return text.toString();
    }

    private static String controllers() {
        try {
            String[] names = new File("/sys/class/udc").list();
            if (names == null) return UNREADABLE;
            return names.length == 0 ? "keiner sichtbar" : String.join(", ", names);
        } catch (SecurityException e) {
            return UNREADABLE;
        }
    }

    private static String setting(Context context, String key, boolean secure) {
        try {
            String value = secure ? Settings.Secure.getString(context.getContentResolver(), key)
                                  : Settings.Global.getString(context.getContentResolver(), key);
            return value == null ? UNKNOWN : value;
        } catch (SecurityException e) {
            return UNREADABLE;
        }
    }

    private static String property(String key) {
        try {
            Process process = new ProcessBuilder("/system/bin/getprop", key).start();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                if (!process.waitFor(1, TimeUnit.SECONDS) || process.exitValue() != 0) return UNREADABLE;
                String value = reader.readLine();
                return value == null || value.isEmpty() ? UNKNOWN : value;
            } finally {
                process.destroy();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return UNREADABLE;
        } catch (IOException | SecurityException e) {
            return UNREADABLE;
        }
    }

    String export(Context context) {
        try {
            File target = null;
            for (File dir : context.getExternalFilesDirs(null)) {
                if (dir == null || !Environment.MEDIA_MOUNTED.equals(Environment.getExternalStorageState(dir))
                        || !Environment.isExternalStorageRemovable(dir)) continue;
                if (target != null) return "Bitte nur einen Stick anschließen.";
                target = dir;
            }
            if (target == null) return "Kein beschreibbarer USB-Stick gefunden.";
            String report = "USB und ADB\n" + usb + "\n\nAndroid-Einrichtung\n" + setup
                + "\n\nSysteminformationen\n" + system + "\n\nHDMI und Quellen\n" + sources + "\n";
            return writeReport(target, report);
        } catch (IOException | SecurityException | IllegalArgumentException e) {
            return "Export fehlgeschlagen. Prüfe den Stick und den freien Speicher.";
        }
    }

    static String writeReport(File target, String report) throws IOException {
        byte[] data = report.getBytes(StandardCharsets.UTF_8);
        File file = File.createTempFile("X3-Diagnose-", ".txt", target);
        try {
            try (FileOutputStream stream = new FileOutputStream(file)) {
                stream.write(data);
                stream.getFD().sync();
            }
            if (!Arrays.equals(data, java.nio.file.Files.readAllBytes(file.toPath()))) {
                throw new IOException("Unvollständige Kopie");
            }
            return "Gespeichert unter\n" + file.getAbsolutePath();
        } catch (IOException | SecurityException e) {
            file.delete();
            throw e;
        }
    }
}
