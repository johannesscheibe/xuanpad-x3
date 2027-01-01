package de.lokal.plus;

import java.util.HashMap;
import java.util.Map;

public final class KeystoneStoreTest implements KeystoneStore.Port {
    private static final Keystone START = new Keystone("32,702;1248,702;41,24;1239,24");
    private static final Keystone TARGET = START.move(0, 1, 0, false);
    private final Map<String,String> values = new HashMap<>();
    private boolean pending, deny, ignoreVendor, missingVendor, failRestore;
    private int writes;
    private Keystone backup;

    KeystoneStoreTest() {
        for (String prefix : new String[]{"persist.sys.keystone.", "persist.hisi.keystone."})
            for (int i = 0; i < 4; i++) values.put(prefix + Keystone.CORNERS[i], START.pair(i));
    }

    public String get(String key) { return values.get(key); }
    public boolean pending() { return pending; }
    public boolean save(Keystone value) { backup = value; pending = true; return true; }
    public boolean finish() { pending = false; return true; }
    private String record;
    public String recovery() { return record; }
    public boolean record(String value) { record = value; return true; }
    public void connect(boolean vendor) throws ClassNotFoundException {
        if (vendor && missingVendor) throw new ClassNotFoundException();
        if (deny && !vendor) throw new SecurityException();
    }
    public void write(String key, String value, boolean vendor) {
        if (backup == null && record == null) throw new AssertionError("Missing backup");
        if (vendor != (key.startsWith("persist.hisi.") && !key.endsWith("update")))
            throw new AssertionError(key);
        if (record != null && key.endsWith("update")) throw new AssertionError(key);
        if (failRestore && value.equals(START.pair(0))) throw new SecurityException();
        writes++;
        if (!vendor || !ignoreVendor) values.put(key, value);
    }

    public static void main(String[] args) {
        KeystoneStoreTest test = new KeystoneStoreTest();
        test.missingVendor = true;
        String report = KeystoneProbe.run(test);
        if (test.writes != 2 || !report.contains("ClassNotFoundException") || test.record != null
                || !KeystoneStore.read(test).encode().equals(START.encode())) throw new AssertionError(report);
        test.missingVendor = false;
        test.deny = true;
        report = KeystoneProbe.run(test);
        if (test.writes != 4 || !report.contains("SecurityException") || test.record != null)
            throw new AssertionError(report);
        test.deny = false;
        test.failRestore = true;
        report = KeystoneProbe.run(test);
        if (test.record == null || !report.contains("ausgelassen")) throw new AssertionError(report);
        test.failRestore = false;
        KeystoneProbe.run(test);
        if (test.record != null || !KeystoneStore.read(test).encode().equals(START.encode()))
            throw new AssertionError();
        KeystoneStoreTest port = new KeystoneStoreTest();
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
        KeystoneStore.apply(port, TARGET, port.backup, true);
        if (!KeystoneStore.read(port).encode().equals(START.encode())) throw new AssertionError();
    }
}
