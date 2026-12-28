package de.lokal.homecheck;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.util.TypedValue;
import android.widget.TextView;

public class CheckActivity extends Activity {
    @Override protected void onResume() {
        super.onResume();
        PackageManager pm = getPackageManager();
        Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        StringBuilder report = new StringBuilder("X3 Homecheck\n\nAndroid wählt für HOME\n");
        ComponentName target = home.resolveActivity(pm);
        report.append(target == null ? "Kein Ziel" : target.flattenToShortString());
        report.append("\n\nVerfügbare Startbildschirme\n");
        for (ResolveInfo match : pm.queryIntentActivities(home, PackageManager.MATCH_DEFAULT_ONLY)) {
            report.append(new ComponentName(match.activityInfo.packageName,
                match.activityInfo.name).flattenToShortString()).append('\n');
        }
        TextView text = new TextView(this);
        int height = getResources().getDisplayMetrics().heightPixels;
        text.setPadding(height / 12, height / 12, height / 12, height / 12);
        text.setTextSize(TypedValue.COMPLEX_UNIT_PX, height / 22f);
        text.setTextColor(Color.WHITE);
        text.setBackgroundColor(Color.rgb(16, 27, 45));
        text.setText(report);
        setContentView(text);
    }
}
