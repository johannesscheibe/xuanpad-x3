package de.lokal.plus;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Environment;
import android.os.storage.StorageManager;
import android.os.storage.StorageVolume;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;

final class UsbUpdate {
    static final String FILE_NAME = "X3-Plus.apk";

    static final class Rejected extends Exception {
        Rejected(String message) {
            super(message);
        }
    }

    private UsbUpdate() {}

    static File cachedApk(Context context) {
        return new File(context.getCacheDir(), FILE_NAME);
    }

    /** Checks a private copy, so swapping the stick cannot change what Android installs. */
    static void prepare(Context context) throws Rejected {
        File source = findOnStick(context);
        File pending = null;
        try {
            pending = File.createTempFile("update-", ".apk", context.getCacheDir());
            Files.copy(source.toPath(), pending.toPath(), StandardCopyOption.REPLACE_EXISTING);
            verify(context, pending);
            Files.move(pending.toPath(), cachedApk(context).toPath(), StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            throw new Rejected("Kopieren fehlgeschlagen. Prüfe den Stick und den freien Speicher.");
        } finally {
            if (pending != null) pending.delete();
        }
    }

    static java.util.List<File> roots(Context context) {
        StorageManager storage = context.getSystemService(StorageManager.class);
        java.util.List<File> roots = new java.util.ArrayList<>();
        for (File dir : context.getExternalFilesDirs(null)) {
            if (dir == null) continue;
            StorageVolume volume = storage.getStorageVolume(dir);
            if (volume == null || !volume.isRemovable()) continue;
            String state = volume.getState();
            if (!Environment.MEDIA_MOUNTED.equals(state)
                    && !Environment.MEDIA_MOUNTED_READ_ONLY.equals(state)) continue;
            String path = dir.getPath();
            int rootEnd = path.lastIndexOf("/Android/data/");
            if (rootEnd <= 0) continue;
            roots.add(new File(path.substring(0, rootEnd)));
        }
        return roots;
    }

    private static File findOnStick(Context context) throws Rejected {
        java.util.List<File> roots = roots(context);
        File apk = null;
        for (File root : roots) {
            File candidate = new File(root, FILE_NAME);
            if (!candidate.isFile()) continue;
            if (apk != null) {
                throw new Rejected("Mehrere Sticks enthalten " + FILE_NAME + ". Lass nur einen stecken.");
            }
            apk = candidate;
        }
        if (roots.isEmpty()) {
            throw new Rejected("Kein lesbarer USB-Stick gefunden. Stecke ihn ein und warte kurz.");
        }
        if (apk == null) throw new Rejected(FILE_NAME + " fehlt im Hauptordner des Sticks.");
        return apk;
    }

    static void verify(Context context, File apk) throws Rejected {
        PackageManager packages = context.getPackageManager();
        // Android 9 fills archive signatures only for GET_SIGNATURES, not GET_SIGNING_CERTIFICATES.
        PackageInfo update = packages.getPackageArchiveInfo(
            apk.getPath(), PackageManager.GET_SIGNATURES);
        if (update == null) {
            throw new Rejected(FILE_NAME + " ist beschädigt oder passt nicht zu Android 9.");
        }
        if (!context.getPackageName().equals(update.packageName)) {
            throw new Rejected(FILE_NAME + " enthält eine andere App. Nichts wurde installiert.");
        }
        PackageInfo installed = installed(context, PackageManager.GET_SIGNATURES);
        if (installed.signatures == null || installed.signatures.length == 0
                || !Arrays.equals(installed.signatures, update.signatures)) {
            throw new Rejected("Die Signatur weicht ab. Installiere diese Datei nicht.");
        }
        if (update.getLongVersionCode() == installed.getLongVersionCode()) {
            throw new Rejected("Version " + update.versionName + " ist schon installiert.");
        }
        if (update.getLongVersionCode() < installed.getLongVersionCode()) {
            throw new Rejected("Auf dem Stick liegt die ältere Version " + update.versionName + ".");
        }
    }

    static PackageInfo installed(Context context, int flags) {
        try {
            return context.getPackageManager().getPackageInfo(context.getPackageName(), flags);
        } catch (PackageManager.NameNotFoundException e) {
            throw new IllegalStateException(e);
        }
    }
}
