package de.lokal.plus;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

public final class UsbFilesTest {
    public static void main(String[] args) throws IOException {
        Path root = Files.createTempDirectory("x3-video");
        root.toFile().deleteOnExit();
        File folder = Files.createDirectory(root.resolve("Z")).toFile();
        folder.deleteOnExit();
        for (String name : new String[]{"z.mp4", "A.MKV", "Film #1 100%.mp4", "notes.txt", "._a.mp4", "test.mp4.apk"})
            Files.createFile(root.resolve(name)).toFile().deleteOnExit();
        Files.createSymbolicLink(root.resolve("loop"), root).toFile().deleteOnExit();
        List<File> actual = UsbFiles.list(root.toFile());
        if (!actual.equals(Arrays.asList(folder, root.resolve("A.MKV").toFile(),
                root.resolve("Film #1 100%.mp4").toFile(), root.resolve("z.mp4").toFile())))
            throw new AssertionError(actual);
        if (!UsbFiles.list(folder).isEmpty()) throw new AssertionError();
        if (UsbFiles.seek(2000, 90000, false) != 0
                || UsbFiles.seek(2000, 90000, true) != 12000
                || UsbFiles.seek(89500, 90000, true) != 89999
                || UsbFiles.seek(27000, -1, true) != -1 || UsbFiles.seek(27000, 0, false) != -1
                || UsbFiles.seek(-1, 90000, true) != -1) throw new AssertionError();
    }
}
