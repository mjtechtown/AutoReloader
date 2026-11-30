package com.mjtechtown.autoreloader;

import android.app.Activity;
import android.content.Context;

/** Every screen extends this so it shows in the chosen language. */
public abstract class BaseActivity extends Activity {
    private String createdLang;

    @Override
    protected void attachBaseContext(Context newBase) {
        createdLang = LocaleHelper.lang(newBase);
        super.attachBaseContext(LocaleHelper.wrap(newBase));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (createdLang != null && !createdLang.equals(LocaleHelper.lang(this))) {
            recreate();
        }
    }
}
