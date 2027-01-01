package de.lokal.plus;

public final class KeystoneTest {
    private static void expect(Keystone value, String expected) {
        if (!expected.equals(value.encode())) throw new AssertionError(value.encode());
    }

    public static void main(String[] args) {
        String start = "32,702;1248,702;41,24;1239,24";
        Keystone k = new Keystone(start);
        expect(k.move(0, 1, 0, false), "33,702;1248,702;41,24;1239,24");
        expect(k.move(1, -1, 0, true), "33,702;1247,702;41,24;1239,24");
        expect(k.move(2, 0, 1, true), "32,701;1248,702;41,25;1239,24");
        expect(k.move(3, 0, -1, false), "32,702;1248,702;41,24;1239,23");
        expect(k.move(0, 0, 19, true), start);
        expect(k.move(3, 42, 0, false), start);
        expect(k, start);
        for (String invalid : new String[]{"", "0,720;1280,720;0,0", start+";", "900,2;2,1;3,4;5,6"}) {
            try {
                new Keystone(invalid);
                throw new AssertionError(invalid);
            } catch (IllegalArgumentException expected) {}
        }
    }
}
