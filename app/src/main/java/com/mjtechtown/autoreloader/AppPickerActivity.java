package com.mjtechtown.autoreloader;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Shows every installed app that has an icon in the launcher. */
public class AppPickerActivity extends BaseActivity {

    public static final String RESULT_PKG = "pkg";
    public static final String RESULT_LABEL = "label";

    static class AppItem {
        String pkg; String label; Drawable icon;
    }

    private final List<AppItem> all = new ArrayList<>();
    private final List<AppItem> shown = new ArrayList<>();
    private AppAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_picker);

        ListView list = findViewById(R.id.list);
        EditText search = findViewById(R.id.search);
        ProgressBar progress = findViewById(R.id.progress);

        adapter = new AppAdapter();
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, view, position, id) -> {
            AppItem it = shown.get(position);
            Intent r = new Intent().putExtra(RESULT_PKG, it.pkg).putExtra(RESULT_LABEL, it.label);
            setResult(RESULT_OK, r);
            finish();
        });

        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) { filter(s.toString()); }
        });

        Handler main = new Handler(Looper.getMainLooper());
        new Thread(() -> {
            List<AppItem> loaded = loadApps();
            main.post(() -> {
                all.clear();
                all.addAll(loaded);
                progress.setVisibility(View.GONE);
                filter(search.getText().toString());
            });
        }).start();
    }

    private List<AppItem> loadApps() {
        PackageManager pm = getPackageManager();
        Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> infos = pm.queryIntentActivities(main, 0);
        Set<String> seen = new HashSet<>();
        List<AppItem> out = new ArrayList<>();
        for (ResolveInfo ri : infos) {
            String pkg = ri.activityInfo.packageName;
            if (pkg.equals(getPackageName()) || !seen.add(pkg)) continue;
            AppItem it = new AppItem();
            it.pkg = pkg;
            it.label = String.valueOf(ri.loadLabel(pm));
            it.icon = ri.loadIcon(pm);
            out.add(it);
        }
        Collections.sort(out, (a, b) -> a.label.compareToIgnoreCase(b.label));
        return out;
    }

    private void filter(String q) {
        String query = q.trim().toLowerCase(Locale.ROOT);
        shown.clear();
        for (AppItem it : all) {
            if (query.isEmpty()
                    || it.label.toLowerCase(Locale.ROOT).contains(query)
                    || it.pkg.toLowerCase(Locale.ROOT).contains(query)) {
                shown.add(it);
            }
        }
        adapter.notifyDataSetChanged();
    }

    private class AppAdapter extends BaseAdapter {
        @Override public int getCount() { return shown.size(); }
        @Override public Object getItem(int i) { return shown.get(i); }
        @Override public long getItemId(int i) { return i; }

        @Override
        public View getView(int i, View v, ViewGroup parent) {
            if (v == null) {
                v = LayoutInflater.from(AppPickerActivity.this).inflate(R.layout.item_app, parent, false);
            }
            AppItem it = shown.get(i);
            ((ImageView) v.findViewById(R.id.icon)).setImageDrawable(it.icon);
            TextView name = v.findViewById(R.id.name);
            TextView pkg = v.findViewById(R.id.pkg);
            name.setText(it.label);
            pkg.setText(it.pkg);
            name.setTextColor(Themes.textColor(AppPickerActivity.this));
            pkg.setTextColor(Themes.subColor(AppPickerActivity.this));
            return v;
        }
    }
}
