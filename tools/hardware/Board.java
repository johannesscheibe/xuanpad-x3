package de.lokal.beamerhardware;

import java.io.*;
import java.util.*;

final class Board {
    static String read(String path) {
        try (Reader r = new InputStreamReader(new FileInputStream(path), "UTF-8")) {
            char[] buf = new char[2048];
            int n = 0;
            while (n < buf.length) {
                int count = r.read(buf, n, buf.length - n);
                if (count < 0) break;
                n += count;
            }
            return new String(buf, 0, n).replace('\0', ' ').trim();
        } catch (IOException | SecurityException e) {
            return "";
        }
    }

    static String first(String... paths) {
        for (String path : paths) {
            String value = read(path);
            if (!value.isEmpty()) return value;
        }
        return "nicht verfügbar";
    }

    static String cpu(Reader source) throws IOException {
        Set<String> details = new LinkedHashSet<>();
        BufferedReader reader = new BufferedReader(source);
        String line;
        while ((line = reader.readLine()) != null) {
            String[] pair = line.split(":", 2);
            if (pair.length == 2 && pair[0].trim().matches("Hardware|Revision|model name|CPU part|CPU implementer|CPU architecture|CPU revision"))
                details.add(pair[0].trim() + ": " + pair[1].trim());
        }
        return details.isEmpty() ? "nicht verfügbar" : String.join("\n", details);
    }
}
