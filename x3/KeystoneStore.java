package de.lokal.plus;

final class KeystoneStore {
    interface Port {
        String get(String key);
        boolean pending();
        boolean begin(Keystone values);
        boolean finish(Keystone newBackup);
        String recovery();
        boolean clearProbe();
        void connect(boolean vendor) throws ReflectiveOperationException;
        void write(String key, String value, boolean vendor) throws ReflectiveOperationException;
    }

    private static final String SYS = "persist.sys.keystone.";
    private static final String HISI = "persist.hisi.keystone.";

    static Keystone read(Port port) {
        StringBuilder values = new StringBuilder();
        for (String corner : Keystone.CORNERS) {
            String pair = port.get(SYS + corner);
            if (!pair.equals(port.get(HISI + corner)))
                throw new IllegalStateException("Eckwerte stimmen nicht überein");
            if (values.length() > 0) values.append(';');
            values.append(pair);
        }
        return new Keystone(values.toString());
    }

    private static void write(Port port, Keystone target) throws ReflectiveOperationException {
        for (String group : new String[]{SYS, HISI}) {
            for (int i : new int[]{2, 3, 1, 0}) {
                String key = group + Keystone.CORNERS[i];
                String value = target.pair(i);
                if (value.equals(port.get(key))) continue;
                try {
                    port.write(key, value, HISI.equals(group));
                } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                    throw new IllegalStateException(key, e);
                }
                if (!value.equals(port.get(key))) throw new IllegalStateException(key);
            }
        }
        port.write(SYS + "update", "true", false);
        port.write(HISI + "update", "true", false);
        if (!target.encode().equals(read(port).encode())) throw new IllegalStateException();
    }

    static String apply(Port port, Keystone original, Keystone target, boolean restoring) {
        try {
            if (!restoring && port.pending()) return "Zuerst die Sicherung wiederherstellen.";
            if (!restoring && original == null) return "Ausgangswerte fehlen. Keine Änderung.";
            if (original != null && !original.encode().equals(read(port).encode()))
                return "Eckwerte haben sich geändert. Bitte neu prüfen.";
            if (port.recovery() != null) return "Zuerst den Testwert zurücksetzen.";
            port.connect(false);
            port.connect(true);
            if (!restoring && !port.begin(original)) return "Sicherung fehlgeschlagen. Keine Änderung.";
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            String detail = e instanceof IllegalStateException ? e.getMessage() : e.getClass().getSimpleName();
            return "Keine Änderung.\n" + detail;
        }
        try {
            write(port, target);
            if (!port.finish(restoring ? null : original)) return "Werte gelesen. Sicherungsstatus prüfen.";
            return "Eckwerte bestätigt. Bitte Projektion prüfen.";
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            String detail = e instanceof IllegalStateException && e.getMessage() != null
                    ? e.getMessage() : "Aktualisierung";
            if (original == null) return "Wiederherstellung fehlgeschlagen. Sicherung bleibt erhalten. " + detail;
            try {
                boolean unchanged;
                try {
                    unchanged = read(port).encode().equals(original.encode());
                } catch (IllegalArgumentException | IllegalStateException partial) {
                    unchanged = false;
                }
                if (!unchanged) write(port, original);
                if (restoring) return "Wiederherstellung fehlgeschlagen · " + detail
                        + "\nAusgangswerte bestätigt. Sicherung bleibt erhalten.";
                if (port.finish(null)) return "Speichern fehlgeschlagen · " + detail + "\nAusgangswerte bestätigt.";
            } catch (ReflectiveOperationException | RuntimeException | LinkageError rollback) {
                // Keep the saved corners for an explicit recovery attempt.
            }
            return "Ausgangswerte nicht bestätigt. Sicherung wiederherstellen oder Herstellermenü nutzen.";
        }
    }
}
