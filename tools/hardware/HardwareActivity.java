package de.lokal.beamerhardware;

import android.app.*;
import android.os.*;
import android.widget.*;
import java.io.*;

public class HardwareActivity extends Activity {
    private String report;
    private Button save;
    private TextView status;

    public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = (int)(24 * getResources().getDisplayMetrics().density);
        root.setPadding(pad,pad,pad,pad);
        save = new Button(this);
        save.setText("Hardwarebericht auf USB speichern");
        save.setEnabled(false);
        root.addView(save);
        status = new TextView(this);
        status.setText("Lese Hardwareangaben …");
        root.addView(status);
        ScrollView scroll = new ScrollView(this);
        TextView display = new TextView(this);
        display.setTextSize(18);
        scroll.addView(display);
        root.addView(scroll, new LinearLayout.LayoutParams(-1,0,1));
        setContentView(root);
        save.setOnClickListener(v -> {
            save.setEnabled(false);
            status.setText("Schreibe Bericht …");
            new Thread(() -> {
                String result = export();
                runOnUiThread(() -> {
                    status.setText(result);
                    save.setEnabled(true);
                    save.requestFocus();
                });
            }).start();
        });
        new Thread(() -> {
            String result = collect();
            runOnUiThread(() -> {
                report = result;
                display.setText(result);
                status.setText("Bereit · Nur einen USB-Stick anschließen");
                save.setEnabled(true);
                save.requestFocus();
            });
        }).start();
    }

    private String collect() {
        StringBuilder out = new StringBuilder("BeamerCheck Hardware 1.0\n");
        out.append("Board: ").append(Build.BOARD).append(" · Hardware: ").append(Build.HARDWARE);
        for (String key : new String[]{"model","compatible"}) {
            out.append("\nDevice Tree ").append(key).append(": ").append(Board.first(
                "/sys/firmware/devicetree/base/" + key, "/proc/device-tree/" + key));
        }
        for (String key : new String[]{"machine","family","soc_id","revision"}) {
            out.append("\nSoC ").append(key).append(": ").append(Board.first(
                "/sys/devices/soc0/" + key, "/sys/bus/soc/devices/soc0/" + key));
        }
        out.append("\n\nHersteller: ").append(Build.MANUFACTURER).append(" · Marke: ").append(Build.BRAND)
           .append("\nModell: ").append(Build.MODEL).append(" · Produkt: ").append(Build.PRODUCT)
           .append("\nGerät: ").append(Build.DEVICE).append("\nBootloader: ").append(Build.BOOTLOADER)
           .append("\nAndroid: ").append(Build.VERSION.RELEASE).append(" · SDK ").append(Build.VERSION.SDK_INT)
           .append("\nBuild: ").append(Build.DISPLAY).append("\nKernel: ").append(System.getProperty("os.version"))
           .append("\nABI: ").append(String.join(", ",Build.SUPPORTED_ABIS));
        out.append("\nCPU-Angaben (Revision ist keine bestätigte PCB-Revision)\n");
        try (Reader r = new FileReader("/proc/cpuinfo")) {
            out.append(Board.cpu(r));
        } catch (IOException | SecurityException e) {
            out.append("nicht verfügbar");
        }
        ActivityManager.MemoryInfo info = new ActivityManager.MemoryInfo();
        getSystemService(ActivityManager.class).getMemoryInfo(info);
        out.append("\nRAM für Android: ").append(info.totalMem >> 20).append(" MiB")
           .append("\nDatenpartition: ").append(Environment.getDataDirectory().getTotalSpace() >> 20).append(" MiB")
           .append("\nMMC-Modell: ").append(Board.first("/sys/block/mmcblk0/device/name"))
           .append("\nGrafiktreiber (Framebuffer): ").append(Board.first("/sys/class/graphics/fb0/name"));
        return out.toString();
    }

    private String export() {
        try {
            File target = null;
            for (File dir : getExternalFilesDirs(null)) {
                if (dir == null || !Environment.MEDIA_MOUNTED.equals(Environment.getExternalStorageState(dir))
                        || !Environment.isExternalStorageRemovable(dir)) continue;
                if (target != null) return "Bitte nur einen Stick anschließen.";
                target = dir;
            }
            if (target == null) return "Kein Wechselmedium verfügbar.";
            File file = File.createTempFile("Hardware-", ".txt", target);
            byte[] data = report.getBytes(java.nio.charset.StandardCharsets.UTF_8);
            try (FileOutputStream stream = new FileOutputStream(file)) {
                stream.write(data);
                stream.getFD().sync();
            }
            if (file.length() != data.length) return "Bericht unvollständig.";
            return "Gespeichert · " + file.getAbsolutePath();
        } catch (IOException | RuntimeException e) {
            return "Schreiben fehlgeschlagen. Bitte Stick prüfen.";
        }
    }
}
