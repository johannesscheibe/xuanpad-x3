package de.lokal.plus;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.StateListDrawable;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class UsbActivity extends Activity {
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private File root, folder;
    private boolean multiple;
    private ListView list;
    private TextView title;
    private int generation;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(0xff06182b);
        int inset = getResources().getDisplayMetrics().heightPixels / 16;
        page.setPadding(inset, inset, inset, inset);
        title = new TextView(this);
        title.setTextSize(28);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Color.WHITE);
        title.setSingleLine();
        page.addView(title);
        list = new ListView(this);
        list.setSelector(android.R.color.transparent);
        list.setDividerHeight(6);
        page.addView(list, new LinearLayout.LayoutParams(-1, 0, 1));
        TextView help = new TextView(this);
        help.setText("OK öffnet   ·   OK halten für zweiten Player   ·   ↑ im Video für Bild und Ton");
        help.setTextSize(18);
        help.setTextColor(0xff9cebda);
        page.addView(help);
        setContentView(page);
        checkAccess();
    }

    private void checkAccess() {
        if (checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE}, 1);
        else browse(null, null);
    }

    @Override public void onRequestPermissionsResult(int request, String[] permissions, int[] results) {
        if (results.length == 0 || results[0] != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "USB-Videos brauchen Lesezugriff.", Toast.LENGTH_LONG).show();
            finish();
        } else browse(null, null);
    }

    private void browse(File target, File selected) {
        int token = ++generation;
        File requestedDrive = root;
        title.setText("USB   ·   Suche Videos …");
        list.setEnabled(false);
        worker.execute(() -> {
            try {
                List<File> sticks = UsbUpdate.roots(this);
                File base = target == null ? null : requestedDrive;
                File current = target;
                if (target == null && sticks.size() == 1) current = base = sticks.get(0);
                if (base != null && !sticks.contains(base)) throw new IOException();
                List<File> entries = current == null ? sticks : UsbFiles.list(current);
                List<String> names = new ArrayList<>();
                for (File file : entries)
                    names.add((file.isDirectory() ? "Ordner    " : "▶    ") + file.getName());
                File drive = base, dir = current;
                runOnUiThread(() -> {
                    if (token != generation) return;
                    multiple = sticks.size() > 1;
                    show(token, drive, dir, entries, names, selected, null);
                });
            } catch (IOException | SecurityException | IllegalArgumentException e) {
                runOnUiThread(() -> show(token, null, null, new ArrayList<>(), new ArrayList<>(), null, "Stick nicht lesbar"));
            }
        });
    }

    private void show(int token, File drive, File dir, List<File> entries, List<String> names, File selected, String error) {
        if (token != generation || isDestroyed() || isFinishing()) return;
        root = drive;
        folder = dir;
        String label = dir == null ? "Stick wählen" : dir.equals(root) ? "Videos" : dir.getName();
        if (entries.isEmpty()) label = dir == null ? "Kein Stick gefunden" : "Keine Videos im Ordner";
        title.setText("USB   ·   " + (error == null ? label : error));
        names.add("Neu einlesen");
        names.add("Bild und Ton mit Testbild");
        list.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, names) {
            @Override public View getView(int position, View recycled, ViewGroup parent) {
                TextView row = (TextView) super.getView(position, recycled, parent);
                row.setSingleLine();
                row.setTextSize(21);
                row.setGravity(Gravity.CENTER_VERTICAL);
                StateListDrawable colors = new StateListDrawable();
                colors.addState(new int[]{android.R.attr.state_selected}, new ColorDrawable(0xff1f62b0));
                colors.addState(new int[]{}, new ColorDrawable(0xff102f49));
                row.setBackground(colors);
                row.setTextColor(Color.WHITE);
                return row;
            }
        });
        list.setOnItemLongClickListener((parent, view, index, id) -> {
            if (index < 0 || index >= entries.size() || !entries.get(index).isFile()) return false;
            startActivity(new Intent(this, StudioActivity.class)
                    .putExtra("video", entries.get(index).getPath()).putExtra("texture", true));
            return true;
        });
        list.setOnItemClickListener((parent, view, index, id) -> {
            if (index == entries.size()) { browse(folder, null); return; }
            if (index > entries.size()) {
                startActivity(new Intent(this, StudioActivity.class));
                return;
            }
            File file = entries.get(index);
            if (file.isDirectory()) {
                if (folder == null) root = file;
                browse(file, null);
            } else {
                startActivity(new Intent(this, StudioActivity.class).putExtra("video", file.getPath()));
            }
        });
        list.setEnabled(true);
        list.requestFocus();
        list.setSelection(Math.max(0, entries.indexOf(selected)));
    }

    @Override public void onBackPressed() {
        if (folder != null && multiple && folder.equals(root)) browse(null, root);
        else if (folder == null || folder.equals(root)) finish();
        else browse(folder.getParentFile(), folder);
    }

    @Override protected void onDestroy() {
        worker.shutdownNow();
        super.onDestroy();
    }
}
