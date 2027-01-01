package de.lokal.plus;

import java.lang.reflect.InvocationTargetException;

final class KeystoneProbe {
    private static String key(boolean vendor) {
        return vendor ? "persist.hisi.keystone.lt" : "persist.sys.keystone.lt";
    }

    private static String error(Throwable e) {
        if (e instanceof InvocationTargetException && e.getCause() != null) e = e.getCause();
        return e instanceof IllegalStateException && e.getMessage() != null
                ? e.getMessage() : e.getClass().getSimpleName();
    }

    static String run(KeystoneStore.Port port) {
        if (port.recovery() != null) return restore(port);
        if (port.pending()) return "Zuerst die Trapezsicherung wiederherstellen.";
        String android = test(port, false);
        String hisi = port.recovery() == null ? test(port, true) : "ausgelassen";
        return "Android · " + android + "\nHiSilicon · " + hisi + "\n"
                + (port.recovery() == null ? "Kein offener Testwert." : "Testwert offen. Bitte zurücksetzen.");
    }

    private static String test(KeystoneStore.Port port, boolean vendor) {
        String result;
        try {
            port.connect(vendor);
            Keystone start = KeystoneStore.read(port);
            String key = key(vendor);
            String before = start.pair(0);
            String after = start.move(0, start.x(0) == 320 ? -1 : 1, 0, false).pair(0);
            if (!before.equals(port.get(key))) return "Startwert geändert";
            if (!port.record((vendor ? "hisi;" : "sys;") + before + ";" + after))
                return "Sicherung fehlgeschlagen";
            port.write(key, after, vendor);
            result = after.equals(port.get(key)) ? "Schreiben bestätigt" : "Wert nicht bestätigt";
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            result = error(e);
        }
        if (port.recovery() != null) result += " · " + restore(port);
        return result;
    }

    private static String restore(KeystoneStore.Port port) {
        String[] parts = port.recovery().split(";", -1);
        boolean vendor = parts[0].equals("hisi");
        if (parts.length != 3 || (!vendor && !parts[0].equals("sys"))
                || !parts[1].matches("[0-9]{1,3},[0-9]{1,3}")) return "Sicherung unlesbar";
        String key = key(vendor);
        try {
            String current = port.get(key);
            if (parts[2].equals(current)) {
                port.connect(vendor);
                port.write(key, parts[1], vendor);
            }
            if (!parts[1].equals(port.get(key))) return "Ausgangswert unbestätigt";
            return port.record(null) ? "Ausgangswert bestätigt" : "Sicherung noch offen";
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return "Rücksetzen fehlgeschlagen · " + error(e);
        }
    }
}
