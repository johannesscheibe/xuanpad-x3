package de.lokal.beamerbackup;
import java.io.*;
class BackupTest {
    public static void main(String[] args) throws IOException {
        File dir = java.nio.file.Files.createTempDirectory("backup-test").toFile();
        File dest = new File(dir,"test.apk");
        try {
            Backup.copy(new File(dir,"missing.apk"), dest);
            throw new AssertionError();
        } catch (FileNotFoundException expected) {}
        File src = new File("local/apks/BeamerCheck-USB.apk");
        if (!Backup.copy(src,dest).equals("5d4ca93cdd676bf1d56d5829a38326f9a978a82b0d9174fa2839d78f85fb2cf5  test.apk")
            || java.nio.file.Files.mismatch(src.toPath(),dest.toPath()) != -1) throw new AssertionError();
    }
}
