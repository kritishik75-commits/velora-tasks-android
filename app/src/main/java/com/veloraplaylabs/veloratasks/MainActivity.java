package com.veloraplaylabs.veloratasks;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.MobileAds;

import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Velora Tasks - a simple offline to-do list.
 * Tasks are stored only on this device (SharedPreferences).
 * The app itself collects no personal data. It shows a Google AdMob
 * banner (real AdMob IDs - see AdsConfig).
 */
public class MainActivity extends Activity {

    private static final int PURPLE = Color.parseColor("#5B2EE5");
    private static final int TEAL = Color.parseColor("#00B8A9");
    private static final int BG = Color.parseColor("#F4F2FB");
    private static final int INK = Color.parseColor("#1D1B2E");
    private static final int MUTED = Color.parseColor("#7A7694");

    private static class Task {
        String title;
        boolean done;
        Task(String title, boolean done) { this.title = title; this.done = done; }
    }

    private final List<Task> tasks = new ArrayList<>();
    private int filter = 0; // 0 = all, 1 = active, 2 = done
    private TaskAdapter adapter;
    private TextView countView;
    private TextView emptyView;
    private Button[] chips;
    private AdView adView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        loadTasks();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);

        // Header
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(dp(20), dp(28), dp(20), dp(18));
        GradientDrawable grad = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{PURPLE, Color.parseColor("#8B3DFF"), TEAL});
        header.setBackground(grad);

        TextView title = new TextView(this);
        title.setText("Velora Tasks");
        title.setTextColor(Color.WHITE);
        title.setTextSize(28);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        header.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Plan your day, one task at a time");
        subtitle.setTextColor(Color.parseColor("#E6E0FF"));
        subtitle.setTextSize(14);
        header.addView(subtitle);

        countView = new TextView(this);
        countView.setTextColor(Color.WHITE);
        countView.setTextSize(13);
        countView.setPadding(0, dp(8), 0, 0);
        header.addView(countView);
        root.addView(header);

        // Add-task row
        LinearLayout addRow = new LinearLayout(this);
        addRow.setOrientation(LinearLayout.HORIZONTAL);
        addRow.setPadding(dp(16), dp(16), dp(16), dp(4));
        addRow.setGravity(Gravity.CENTER_VERTICAL);

        final EditText input = new EditText(this);
        input.setHint("Write a new task…");
        input.setSingleLine(true);
        input.setImeOptions(EditorInfo.IME_ACTION_DONE);
        input.setBackground(rounded(Color.WHITE, dp(14)));
        input.setPadding(dp(16), dp(12), dp(16), dp(12));
        input.setTextColor(INK);
        input.setHintTextColor(MUTED);
        LinearLayout.LayoutParams inputLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        inputLp.rightMargin = dp(10);
        addRow.addView(input, inputLp);

        Button addBtn = new Button(this);
        addBtn.setText("Add");
        addBtn.setTextColor(Color.WHITE);
        addBtn.setTypeface(Typeface.DEFAULT_BOLD);
        addBtn.setBackground(rounded(PURPLE, dp(14)));
        addBtn.setPadding(dp(20), dp(10), dp(20), dp(10));
        addRow.addView(addBtn);
        root.addView(addRow);

        View.OnClickListener addAction = v -> {
            String text = input.getText().toString().trim();
            if (text.isEmpty()) {
                Toast.makeText(this, "Please write a task first", Toast.LENGTH_SHORT).show();
                return;
            }
            tasks.add(0, new Task(text, false));
            input.setText("");
            saveTasks();
            refresh();
        };
        addBtn.setOnClickListener(addAction);
        input.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) { addAction.onClick(v); return true; }
            return false;
        });

        // Filter chips
        LinearLayout chipRow = new LinearLayout(this);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        chipRow.setPadding(dp(16), dp(10), dp(16), dp(6));
        String[] labels = {"All", "Active", "Done"};
        chips = new Button[3];
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            Button chip = new Button(this);
            chip.setText(labels[i]);
            chip.setAllCaps(false);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = dp(8);
            chipRow.addView(chip, lp);
            chip.setOnClickListener(v -> { filter = idx; refresh(); });
            chips[i] = chip;
        }
        root.addView(chipRow);

        emptyView = new TextView(this);
        emptyView.setText("No tasks here yet.\nAdd your first task above.");
        emptyView.setTextColor(MUTED);
        emptyView.setTextSize(15);
        emptyView.setGravity(Gravity.CENTER);
        emptyView.setPadding(dp(20), dp(40), dp(20), dp(20));
        root.addView(emptyView);

        ListView list = new ListView(this);
        list.setDivider(null);
        list.setPadding(dp(16), dp(4), dp(16), dp(12));
        list.setClipToPadding(false);
        adapter = new TaskAdapter();
        list.setAdapter(adapter);
        root.addView(list, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // AdMob banner (real IDs in AdsConfig; never click own ads)
        if (AdsConfig.ADS_ENABLED) {
            try {
                MobileAds.initialize(this, status -> { });
                adView = new AdView(this);
                adView.setAdUnitId(AdsConfig.BANNER_AD_UNIT_ID);
                adView.setAdSize(AdSize.BANNER);
                LinearLayout adBox = new LinearLayout(this);
                adBox.setGravity(Gravity.CENTER);
                adBox.setBackgroundColor(Color.WHITE);
                adBox.addView(adView);
                root.addView(adBox);
                adView.loadAd(new AdRequest.Builder().build());
            } catch (Exception ignored) {
                // Ads must never break the app.
                adView = null;
            }
        }

        setContentView(root);
        refresh();
    }

    @Override protected void onPause() { if (adView != null) adView.pause(); super.onPause(); }
    @Override protected void onResume() { super.onResume(); if (adView != null) adView.resume(); }
    @Override protected void onDestroy() { if (adView != null) adView.destroy(); super.onDestroy(); }

    private List<Task> visible() {
        List<Task> out = new ArrayList<>();
        for (Task t : tasks) {
            if (filter == 1 && t.done) continue;
            if (filter == 2 && !t.done) continue;
            out.add(t);
        }
        return out;
    }

    private void refresh() {
        int done = 0;
        for (Task t : tasks) if (t.done) done++;
        countView.setText(tasks.isEmpty()
                ? "No tasks yet - add one below"
                : done + " of " + tasks.size() + " tasks done");
        for (int i = 0; i < chips.length; i++) {
            boolean selected = i == filter;
            chips[i].setBackground(rounded(selected ? PURPLE : Color.WHITE, dp(20)));
            chips[i].setTextColor(selected ? Color.WHITE : INK);
        }
        emptyView.setVisibility(visible().isEmpty() ? View.VISIBLE : View.GONE);
        adapter.notifyDataSetChanged();
    }

    private void editTask(Task task) {
        final EditText edit = new EditText(this);
        edit.setText(task.title);
        edit.setSelection(edit.getText().length());
        new AlertDialog.Builder(this)
                .setTitle("Edit task")
                .setView(edit)
                .setPositiveButton("Save", (d, w) -> {
                    String text = edit.getText().toString().trim();
                    if (!text.isEmpty()) {
                        task.title = text;
                        saveTasks();
                        refresh();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private class TaskAdapter extends BaseAdapter {
        @Override public int getCount() { return visible().size(); }
        @Override public Object getItem(int pos) { return visible().get(pos); }
        @Override public long getItemId(int pos) { return pos; }

        @Override
        public View getView(int pos, View convertView, ViewGroup parent) {
            final Task task = visible().get(pos);
            LinearLayout row = new LinearLayout(MainActivity.this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(rounded(Color.WHITE, dp(14)));
            row.setPadding(dp(12), dp(10), dp(8), dp(10));
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rowLp.bottomMargin = dp(10);
            row.setLayoutParams(rowLp);

            CheckBox check = new CheckBox(MainActivity.this);
            check.setChecked(task.done);
            check.setOnCheckedChangeListener((btn, isChecked) -> {
                task.done = isChecked;
                saveTasks();
                refresh();
            });
            row.addView(check);

            TextView label = new TextView(MainActivity.this);
            label.setText(task.title);
            label.setTextSize(16);
            label.setTextColor(task.done ? MUTED : INK);
            if (task.done) label.setPaintFlags(label.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            label.setPadding(dp(6), 0, dp(6), 0);
            row.addView(label, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            label.setOnLongClickListener(v -> { editTask(task); return true; });

            Button del = new Button(MainActivity.this);
            del.setText("✕");
            del.setTextColor(Color.parseColor("#E5484D"));
            del.setBackgroundColor(Color.TRANSPARENT);
            del.setOnClickListener(v -> {
                tasks.remove(task);
                saveTasks();
                refresh();
                Toast.makeText(MainActivity.this, "Task deleted", Toast.LENGTH_SHORT).show();
            });
            row.addView(del);
            return row;
        }
    }

    private GradientDrawable rounded(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        return d;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void saveTasks() {
        StringBuilder sb = new StringBuilder();
        for (Task t : tasks) {
            try {
                sb.append(t.done ? "1" : "0").append('|')
                  .append(URLEncoder.encode(t.title, StandardCharsets.UTF_8.name()))
                  .append('\n');
            } catch (Exception ignored) { }
        }
        getSharedPreferences("velora_tasks", MODE_PRIVATE)
                .edit().putString("tasks", sb.toString()).apply();
    }

    private void loadTasks() {
        tasks.clear();
        String raw = getSharedPreferences("velora_tasks", MODE_PRIVATE)
                .getString("tasks", "");
        if (raw == null || raw.isEmpty()) {
            // Friendly first-run examples (user can delete them).
            tasks.add(new Task("Welcome to Velora Tasks", false));
            tasks.add(new Task("Tap the box when a task is done", false));
            tasks.add(new Task("Long-press a task to edit it", true));
            return;
        }
        for (String line : raw.split("\n")) {
            int sep = line.indexOf('|');
            if (sep < 1) continue;
            try {
                boolean done = line.charAt(0) == '1';
                String title = URLDecoder.decode(line.substring(sep + 1), StandardCharsets.UTF_8.name());
                if (!title.trim().isEmpty()) tasks.add(new Task(title, done));
            } catch (Exception ignored) { }
        }
    }
}
