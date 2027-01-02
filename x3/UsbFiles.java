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
        if (duration <= 0 || current < 0) return -1;
        return (int) Math.max(0, Math.min(duration - 1L, current + (forward ? 10000L : -10000L)));
    }

    private static final Pattern VIDEO = Pattern.compile(".*\\.(mp4|m4v|mkv|mov|avi|webm|mpg|mpeg|ts|m2ts|3gp)", Pattern.CASE_INSENSITIVE);

    static List<File> list(File folder) throws IOException {
        File[] entries = folder.listFiles();
        if (entries == null) throw new IOException();
        List<File> folders = new ArrayList<>();
        List<File> videos = new ArrayList<>();
        for (File file : entries) {
            if (file.isHidden() || Files.isSymbolicLink(file.toPath())) continue;
            if (file.isDirectory()) folders.add(file);
            else if (VIDEO.matcher(file.getName()).matches() && file.isFile()) videos.add(file);
        }
        Comparator<File> byName = Comparator.comparing(File::getName, String.CASE_INSENSITIVE_ORDER);
        folders.sort(byName);
        videos.sort(byName);
        folders.addAll(videos);
        return folders;
    }
}
