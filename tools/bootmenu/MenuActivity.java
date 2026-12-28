package de.lokal.bootmenu;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MenuActivity extends Activity {
    private static final String TARGET = "com.smart.setting.ejian.BootStartActivity";

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        int height = getResources().getDisplayMetrics().heightPixels;
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setBackgroundColor(Color.rgb(16, 27, 45));

        TextView message = new TextView(this);
        message.setTextColor(Color.WHITE);
        message.setGravity(Gravity.CENTER);
        message.setTextSize(TypedValue.COMPLEX_UNIT_PX, height / 23f);
        message.setPadding(height / 10, 0, height / 10, height / 16);
        message.setText("X3 Startmenü\n\nPrüfe zuerst die bisherige Auswahl.\n"
            + "Im Herstellermenü kann OK die Start-App sofort ändern.");
        layout.addView(message);

        Button open = new Button(this);
        open.setAllCaps(false);
        open.setText("Start-App auswählen …");
        open.setTextSize(TypedValue.COMPLEX_UNIT_PX, height / 24f);
        open.setOnClickListener(view -> {
            try {
                startActivity(new Intent(TARGET).setClassName("com.smart.setting", TARGET));
            } catch (ActivityNotFoundException e) {
                message.setText("Android findet das Startmenü nicht. Es fehlt oder ist deaktiviert.");
            } catch (SecurityException e) {
                message.setText("Android verweigert den Zugriff auf das Startmenü.");
            }
        });
        layout.addView(open);
        setContentView(layout);
        open.requestFocus();
    }
}
