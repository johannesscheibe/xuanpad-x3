package de.lokal.beamerbackup;

import java.io.*;
import java.security.*;

final class Backup {
    static String copy(File source, File dest) throws IOException {
        MessageDigest hash;
        try {
            hash = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new AssertionError(e);
        }
        File part = new File(dest.getPath() + ".part");
        try (InputStream in = new FileInputStream(source);
             FileOutputStream out = new FileOutputStream(part)) {
            byte[] buf = new byte[131072];
            int n;
            while ((n = in.read(buf)) != -1) {
                hash.update(buf, 0, n);
                out.write(buf, 0, n);
            }
            out.getFD().sync();
        }
        if (part.length() != source.length() || !part.renameTo(dest)) throw new IOException();
        StringBuilder hex = new StringBuilder();
        for (byte b : hash.digest()) hex.append(String.format("%02x", b & 255));
        return hex + "  " + dest.getName();
    }
}
