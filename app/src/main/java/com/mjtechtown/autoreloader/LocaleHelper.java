package com.mjtechtown.autoreloader;

import android.content.Context;
import android.content.res.Configuration;

import java.util.Locale;

/** Applies the language chosen in Settings (bn / en / hi / ur). */
public final class LocaleHelper {
    public static final String DEFAULT_LANG = "bn";

    private LocaleHelper() {}

    public static String lang(Context c) {
        return c.getSharedPreferences("settings", Context.MODE_PRIVATE).getString("lang", DEFAULT_LANG);
    }

    public static void setLang(Context c, String lang) {
        c.getSharedPreferences("settings", Context.MODE_PRIVATE).edit().putString("lang", lang).apply();
    }

    public static Context wrap(Context base) {
        Locale locale = new Locale(lang(base));
        Locale.setDefault(locale);
        Configuration config = new Configuration(base.getResources().getConfiguration());
        config.setLocale(locale);
        config.setLayoutDirection(locale);
        return base.createConfigurationContext(config);
    }
}
