package de.lokal.plus;

import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;
import android.util.TypedValue;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import de.lokal.x3home.HomeActivity;

public class PlusActivity extends HomeActivity {
    private Button homeButton;
    private TextView message;
    private int delay;
    private final Handler handler = new Handler();
    private final Runnable returnHome = () -> launch(new Intent(this, PlusActivity.class)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP));
    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            if (delay > 0 && Intent.ACTION_CLOSE_SYSTEM_DIALOGS.equals(intent.getAction())
                    && "homekey".equals(intent.getStringExtra("reason"))) {
                handler.removeCallbacks(returnHome);
                handler.postDelayed(returnHome, delay);
            }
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
        homeButton = button(row, "Home");
        homeButton.setOnClickListener(v -> {
            int[] delays = {100, 450, 0};
            new AlertDialog.Builder(this).setTitle("Rückkehr nach Home")
                .setItems(new String[]{"100 ms", "450 ms", "Aus"}, (dialog, index) -> {
                    setDelay(delays[index]);
                    getPreferences(MODE_PRIVATE).edit().putInt("delay", delay).apply();
                }).show();
        });
        message = new TextView(this);
        message.setTextSize(TypedValue.COMPLEX_UNIT_PX, unitSize());
        message.setTextColor(0xFFFFC247);
        message.setMinLines(2);
        setDelay(getPreferences(MODE_PRIVATE).getInt("delay", 100));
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

    private void setDelay(int next) {
        handler.removeCallbacks(returnHome);
        if (delay == 0 && next > 0) {
            registerReceiver(receiver, new IntentFilter(Intent.ACTION_CLOSE_SYSTEM_DIALOGS));
        } else if (delay > 0 && next == 0) {
            unregisterReceiver(receiver);
        }
        delay = next;
        homeButton.setText(next == 0 ? "Home aus" : "Home " + next + " ms");
        message.setText(next == 0 ? "Home öffnet das Originalmenü."
            : "Home holt X3 Plus zurück. Unter Bild & Start erreichst du das Originalmenü.");
    }

    @Override protected void onDestroy() {
        handler.removeCallbacks(returnHome);
        if (delay > 0) unregisterReceiver(receiver);
        super.onDestroy();
    }
}
