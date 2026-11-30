package com.mjtechtown.autoreloader;

import android.os.Bundle;
import android.widget.RadioGroup;

public class SettingsActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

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
    }
}
