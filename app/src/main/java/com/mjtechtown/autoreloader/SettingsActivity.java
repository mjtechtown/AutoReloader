package com.mjtechtown.autoreloader;

import android.app.StatusBarManager;
import android.content.ComponentName;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.Toast;

public class SettingsActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        // ---- language
        RadioGroup rg = findViewById(R.id.rgLang);
        switch (LocaleHelper.lang(this)) {
            case "en": rg.check(R.id.rbEn); break;
            case "hi": rg.check(R.id.rbHi); break;
            case "ur": rg.check(R.id.rbUr); break;
            default: rg.check(R.id.rbBn); break;
        }
        rg.setOnCheckedChangeListener((group, id) -> {
            String lang = id == R.id.rbEn ? "en"
                    : id == R.id.rbHi ? "hi"
                    : id == R.id.rbUr ? "ur" : "bn";
            if (!lang.equals(LocaleHelper.lang(this))) {
                LocaleHelper.setLang(this, lang);
                recreate();
            }
        });

        // ---- theme dropdown
        Spinner sp = findViewById(R.id.spTheme);
        String[] names = {
                getString(R.string.theme_blue), getString(R.string.theme_purple),
                getString(R.string.theme_orange), getString(R.string.theme_mono)};
        sp.setAdapter(new ThemedAdapter(this, names));
        String cur = Themes.id(this);
        for (int i = 0; i < Themes.IDS.length; i++) if (Themes.IDS[i].equals(cur)) sp.setSelection(i);
        sp.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                String chosen = Themes.IDS[pos];
                if (!chosen.equals(Themes.id(SettingsActivity.this))) {
                    Themes.setId(SettingsActivity.this, chosen);
                    recreate();
                }
            }
            @Override public void onNothingSelected(AdapterView<?> p) { }
        });

        // ---- notification bar switch
        findViewById(R.id.btnAddTile).setOnClickListener(v -> addTile());
    }

    private void addTile() {
        if (Build.VERSION.SDK_INT >= 33) {
            StatusBarManager sbm = getSystemService(StatusBarManager.class);
            sbm.requestAddTileService(
                    new ComponentName(this, ReloadTileService.class),
                    getString(R.string.tile_label),
                    Icon.createWithResource(this, R.drawable.ic_notif),
                    getMainExecutor(),
                    result -> {
                        if (result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED
                                || result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED) {
                            Toast.makeText(this, R.string.add_tile_done, Toast.LENGTH_SHORT).show();
                        } else if (result != StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_NOT_ADDED) {
                            Toast.makeText(this, R.string.add_tile_manual, Toast.LENGTH_LONG).show();
                        }
                    });
        } else {
            Toast.makeText(this, R.string.add_tile_manual, Toast.LENGTH_LONG).show();
        }
    }
}
