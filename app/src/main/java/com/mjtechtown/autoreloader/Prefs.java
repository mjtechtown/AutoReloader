package com.mjtechtown.autoreloader;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Random;

/** All saved settings in one place. */
public final class Prefs {

    public static final String MODE_FIXED = "fixed";
    public static final String MODE_RANDOM = "random";

    public static final int UNIT_SECONDS = 0;
    public static final int UNIT_MINUTES = 1;

    public static final int METHOD_RESTART = 0; // close app + open fresh
    public static final int METHOD_SWIPE = 1;   // open app + pull-down refresh gesture
    public static final int METHOD_OPEN = 2;    // just bring app to front

    /** Below this the reload steps would overlap. */
    public static final long MIN_DELAY_MS = 5_000L;

    private static final Random RANDOM = new Random();

    private Prefs() {}

    public static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences("settings", Context.MODE_PRIVATE);
    }

    public static String pkg(Context c) { return sp(c).getString("pkg", null); }
    public static String appLabel(Context c) { return sp(c).getString("label", null); }
    public static String mode(Context c) { return sp(c).getString("mode", MODE_FIXED); }
    public static long fixedValue(Context c) { return sp(c).getLong("fixedValue", 30); }
    public static int fixedUnit(Context c) { return sp(c).getInt("fixedUnit", UNIT_SECONDS); }
    public static long minValue(Context c) { return sp(c).getLong("minValue", 1); }
    public static long maxValue(Context c) { return sp(c).getLong("maxValue", 5); }
    public static int rangeUnit(Context c) { return sp(c).getInt("rangeUnit", UNIT_MINUTES); }
    public static int method(Context c) { return sp(c).getInt("method", METHOD_RESTART); }
    public static boolean screenOffAfter(Context c) { return sp(c).getBoolean("screenOffAfter", true); }
    public static boolean running(Context c) { return sp(c).getBoolean("running", false); }
    public static int count(Context c) { return sp(c).getInt("count", 0); }
    public static long nextAt(Context c) { return sp(c).getLong("nextAt", 0); }
    public static String lastError(Context c) { return sp(c).getString("lastError", null); }

    public static void setRunning(Context c, boolean v) { sp(c).edit().putBoolean("running", v).apply(); }
    public static void setCount(Context c, int v) { sp(c).edit().putInt("count", v).apply(); }
    public static void setNextAt(Context c, long v) { sp(c).edit().putLong("nextAt", v).apply(); }
    public static void setLastError(Context c, String v) { sp(c).edit().putString("lastError", v).apply(); }

    public static long unitMs(int unit) {
        return unit == UNIT_MINUTES ? 60_000L : 1_000L;
    }

    /** Next wait time in ms, based on Fixed or Random mode. */
    public static long nextDelayMs(Context c) {
        long delay;
        if (MODE_RANDOM.equals(mode(c))) {
            long u = unitMs(rangeUnit(c));
            long lo = minValue(c) * u;
            long hi = maxValue(c) * u;
            if (hi < lo) { long t = lo; lo = hi; hi = t; }
            delay = lo + (long) (RANDOM.nextDouble() * (hi - lo + 1));
        } else {
            delay = fixedValue(c) * unitMs(fixedUnit(c));
        }
        return Math.max(MIN_DELAY_MS, delay);
    }
}
