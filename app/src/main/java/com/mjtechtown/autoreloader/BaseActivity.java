package com.mjtechtown.autoreloader;

import android.app.Activity;
import android.content.Context;

/** Every screen extends this so it shows in the chosen language and theme. */
public abstract class BaseActivity extends Activity {
    private String createdLang;
    private String createdTheme;

    @Override
    protected void attachBaseContext(Context newBase) {
        createdLang = LocaleHelper.lang(newBase);
        createdTheme = Themes.id(newBase);
        super.attachBaseContext(LocaleHelper.wrap(newBase));
    }

    @Override
    public void onContentChanged() {
        super.onContentChanged();
        Themes.apply(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!LocaleHelper.lang(this).equals(createdLang) || !Themes.id(this).equals(createdTheme)) {
            recreate();
        }
    }
}
