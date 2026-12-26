package de.lokal.beamerhardware;
import java.io.*;
class BoardTest {
    public static void main(String[] args) throws Exception {
        String cpu = Board.cpu(new StringReader("Hardware : bigfish\nCPU part : 12\nSerial : dummy\nCPU part : 12\n"));
        if (!cpu.equals("Hardware: bigfish\nCPU part: 12")) throw new AssertionError();
        if (!Board.first("hardware/missing").equals("nicht verfügbar")) throw new AssertionError();
        File sample = File.createTempFile("boardtest", ".txt");
        sample.deleteOnExit();
        try (FileWriter out = new FileWriter(sample)) { out.write("chip\0board\0"); }
        if (!Board.first("hardware/missing",sample.getPath()).equals("chip board")) throw new AssertionError();
    }
}
