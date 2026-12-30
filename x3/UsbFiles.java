package de.lokal.plus;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;

final class UsbFiles {
    static int seek(int current, int duration, boolean forward) {
        return (int) Math.max(0, Math.min(duration - 1L, current + (forward ? 10000L : -10000L)));
    }

    private static final Pattern VIDEO = Pattern.compile(".*\\.(mp4|m4v|mkv|mov|avi|webm|mpg|mpeg|ts|m2ts|3gp)", Pattern.CASE_INSENSITIVE);

    static List<File> list(File folder) throws IOException {
        File[] entries = folder.listFiles();
        if (entries == null) throw new IOException();
        List<File> files = new ArrayList<>();
        for (File file : entries) {
            if (file.isHidden() || Files.isSymbolicLink(file.toPath())) continue;
            if (file.isDirectory() || (VIDEO.matcher(file.getName()).matches() && file.isFile()))
                files.add(file);
        }
        files.sort(Comparator.comparing(File::isFile).thenComparing(File::getName, String.CASE_INSENSITIVE_ORDER));
        return files;
    }
}
