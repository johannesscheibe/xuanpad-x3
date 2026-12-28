package de.lokal.plus;

import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.TypedValue;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import de.lokal.x3home.HomeActivity;

public class PlusActivity extends HomeActivity {
    private Button test;
    private TextView message;
    private long deadline;
    private final Runnable expire = () -> stopTest("Test beendet. Kein Home-Signal empfangen.");
    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            if (deadline == 0 || !Intent.ACTION_CLOSE_SYSTEM_DIALOGS.equals(intent.getAction())
                    || !"homekey".equals(intent.getStringExtra("reason"))) return;
            if (SystemClock.elapsedRealtime() >= deadline) {
                expire.run();
                return;
            }
            stopTest("Home-Signal empfangen. Test beendet.");
            content.postDelayed(() -> launch(new Intent(PlusActivity.this, PlusActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP)), 450);
        }
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout row = new LinearLayout(this);
        content.addView(row);
        button(row, "HDMI / Quellen").setOnClickListener(v -> launch(
            new Intent("project.action.source").setPackage("com.smart.mware")));
        button(row, "Bild & Start").setOnClickListener(v -> settingsMenu());
        button(row, "Apps verwalten").setOnClickListener(v -> launch(
            new Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS)));
        test = button(row, "Home testen");
        test.setOnClickListener(v -> {
            if (deadline != 0) {
                stopTest("Test abgebrochen.");
                return;
            }
            registerReceiver(receiver, new IntentFilter(Intent.ACTION_CLOSE_SYSTEM_DIALOGS));
            deadline = SystemClock.elapsedRealtime() + 120000;
            test.postDelayed(expire, 120000);
            test.setText("Test stoppen");
            message.setText("Jetzt USB-Medien öffnen und Home drücken. Ein Rückruf innerhalb von 2 Minuten.");
        });
        message = new TextView(this);
        message.setTextSize(TypedValue.COMPLEX_UNIT_PX, unitSize());
        message.setTextColor(0xFFFFC247);
        message.setMinLines(2);
        message.setText("↓ Quellen, Bild, Apps und einmaliger Home-Test");
        content.addView(message);
    }

    private float unitSize() {
        return getResources().getDisplayMetrics().heightPixels / 31f;
    }

    private Button button(LinearLayout row, String label) {
        Button button = new Button(this);
        button.setAllCaps(false);
        button.setTextSize(TypedValue.COMPLEX_UNIT_PX, unitSize());
        button.setText(label);
        row.addView(button, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        return button;
    }

    private void settingsMenu() {
        String[] labels = {"Bildmodus", "Trapezkorrektur", "Start-App", "Originalmenü"};
        Intent[] targets = {
            new Intent("project.setting.action.picture_mode").setPackage("com.smart.setting"),
            new Intent("project.setting.action.MANUAL_CORRECTION").setPackage("com.smart.setting"),
            new Intent("com.smart.setting.ejian.BootStartActivity").setPackage("com.smart.setting"),
            new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                .setClassName("com.launcher", "com.launcher.MainActivity")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        };
        new AlertDialog.Builder(this).setTitle("Bild und Start")
            .setItems(labels, (dialog, index) -> launch(targets[index])).show();
    }

    private void launch(Intent intent) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException | SecurityException e) {
            message.setText("Menü fehlt oder Zugriff gesperrt. Nutze das Originalmenü oder die Quellentaste.");
        }
    }

    private void stopTest(String result) {
        if (deadline == 0) return;
        deadline = 0;
        test.removeCallbacks(expire);
        unregisterReceiver(receiver);
        test.setText("Home testen");
        message.setText(result);
    }

    @Override protected void onDestroy() {
        stopTest("");
        super.onDestroy();
    }
}
