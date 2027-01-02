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

    static String restore(KeystoneStore.Port port) {
        String recovery = port.recovery();
        if (recovery == null) return "Kein offener Testwert.";
        String[] parts = recovery.split(";", -1);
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
            return port.clearProbe() ? "Ausgangswert bestätigt" : "Sicherung noch offen";
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return "Rücksetzen fehlgeschlagen · " + error(e);
        }
    }
}
