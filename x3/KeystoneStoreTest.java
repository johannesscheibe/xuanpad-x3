package de.lokal.plus;

import java.util.HashMap;
import java.util.Map;

public final class KeystoneStoreTest implements KeystoneStore.Port {
    private static final Keystone START = new Keystone("32,702;1248,702;41,24;1239,24");
    private static final Keystone TARGET = START.move(0, 1, 0, false);
    private final Map<String,String> values = new HashMap<>();
    private boolean pending, deny, ignoreVendor, missingVendor, failRestore;
    private int writes;
    private Keystone backup, beforeWrite;

    KeystoneStoreTest() {
        for (String prefix : new String[]{"persist.sys.keystone.", "persist.hisi.keystone."})
            for (int i = 0; i < 4; i++) values.put(prefix + Keystone.CORNERS[i], START.pair(i));
    }

    public String get(String key) { return values.get(key); }
    public boolean pending() { return pending; }
    public boolean begin(Keystone value) { beforeWrite = value; pending = true; return true; }
    public boolean finish(Keystone newBackup) {
        if (newBackup != null) backup = newBackup;
        beforeWrite = null;
        pending = false;
        return true;
    }
    private String record;
    public String recovery() { return record; }
    public boolean clearProbe() { record = null; return true; }
    public void connect(boolean vendor) throws ClassNotFoundException {
        if (vendor && missingVendor) throw new ClassNotFoundException();
        if (deny && !vendor) throw new SecurityException();
    }
    public void write(String key, String value, boolean vendor) {
        if (backup == null && beforeWrite == null && record == null) throw new AssertionError("Missing backup");
        if (vendor != (key.startsWith("persist.hisi.") && !key.endsWith("update")))
            throw new AssertionError(key);
        if (record != null && key.endsWith("update")) throw new AssertionError(key);
        if (failRestore && value.equals(START.pair(0))) throw new SecurityException();
        writes++;
        if (!vendor || !ignoreVendor) values.put(key, value);
    }

    public static void main(String[] args) {
        KeystoneStoreTest test = new KeystoneStoreTest();
        for (String group : new String[]{"sys", "hisi"}) {
            String key = "persist." + group + ".keystone.lt";
            test.record = group + ";32,702;33,702";
            test.values.put(key, "34,702");
            KeystoneProbe.restore(test);
            if (test.record == null || !"34,702".equals(test.get(key))) throw new AssertionError("Foreign change");
            test.values.put(key, "33,702");
            test.failRestore = true;
            KeystoneProbe.restore(test);
            if (test.record == null) throw new AssertionError("Lost probe");
            test.failRestore = false;
            KeystoneProbe.restore(test);
            if (test.record != null || !KeystoneStore.read(test).encode().equals(START.encode()))
                throw new AssertionError();
        }
        KeystoneStoreTest port = new KeystoneStoreTest();
        port.missingVendor = true;
        KeystoneStore.apply(port, START, TARGET, false);
        if (port.writes != 0 || port.pending) throw new AssertionError();
        port.missingVendor = false;
        port.deny = true;
        KeystoneStore.apply(port, START, TARGET, false);
        if (port.writes != 0 || port.pending) throw new AssertionError();
        port.deny = false;
        KeystoneStore.apply(port, TARGET, START, false);
        if (port.writes != 0) throw new AssertionError();
        port.ignoreVendor = true;
        KeystoneStore.apply(port, START, TARGET, false);
        if (port.pending || !KeystoneStore.read(port).encode().equals(START.encode())) throw new AssertionError();
        port.ignoreVendor = false;
        KeystoneStore.apply(port, START, TARGET, false);
        if (!KeystoneStore.read(port).encode().equals(TARGET.encode()) || port.pending
                || !"true".equals(port.get("persist.hisi.keystone.update"))
                || !"true".equals(port.get("persist.sys.keystone.update"))) throw new AssertionError();
        port.ignoreVendor = true;
        KeystoneStore.apply(port, TARGET, TARGET.move(1, -1, 0, false), false);
        if (port.pending || port.backup != START || !KeystoneStore.read(port).encode().equals(TARGET.encode()))
            throw new AssertionError("Failed change replaced last usable backup");
        port.ignoreVendor = false;
        int writes = port.writes;
        KeystoneStore.apply(port, START, port.backup, true);
        if (port.writes != writes) throw new AssertionError("Stale restore");
        port.ignoreVendor = true;
        String report = KeystoneStore.apply(port, TARGET, port.backup, true);
        if (!KeystoneStore.read(port).encode().equals(TARGET.encode()) || port.backup != START
                || !report.contains("fehlgeschlagen")) throw new AssertionError(report);
        port.ignoreVendor = false;
        KeystoneStore.apply(port, TARGET, port.backup, true);
        if (!KeystoneStore.read(port).encode().equals(START.encode())) throw new AssertionError();
        port.ignoreVendor = true;
        port.failRestore = true;
        KeystoneStore.apply(port, START, TARGET, false);
        if (!port.pending || port.beforeWrite != START) throw new AssertionError("Lost recovery point");
        writes = port.writes;
        KeystoneStore.apply(port, TARGET, START, false);
        if (port.writes != writes) throw new AssertionError("Overwrote interrupted change");
        port.failRestore = false;
        port.ignoreVendor = false;
        KeystoneStore.apply(port, null, port.beforeWrite, true);
        if (port.pending || !KeystoneStore.read(port).encode().equals(START.encode())) throw new AssertionError();
    }
}
