package com.mjtechtown.autoreloader;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.Context;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.WindowManager;

/**
 * Invisible screen that turns the display on, removes a swipe/none lock screen,
 * then opens the selected app and closes itself.
 */
public class WakeActivity extends Activity {

    public static final String EXTRA_FRESH = "fresh";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean done = false;

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.wrap(newBase));
    }

    @SuppressWarnings("deprecation")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD);

        KeyguardManager km = (KeyguardManager) getSystemService(KEYGUARD_SERVICE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && km.isKeyguardLocked()) {
            km.requestDismissKeyguard(this, new KeyguardManager.KeyguardDismissCallback() {
                @Override public void onDismissSucceeded() { handler.postDelayed(WakeActivity.this::go, 250); }
                @Override public void onDismissError() { go(); }
                @Override public void onDismissCancelled() { go(); }
            });
            handler.postDelayed(this::go, 2500); // safety fallback
        } else {
            handler.postDelayed(this::go, 400);
        }
    }

    private void go() {
        if (done) return;
        done = true;
        try {
            boolean fresh = getIntent().getBooleanExtra(EXTRA_FRESH, false);
            if (!ReloadService.launchTarget(this, fresh)) {
                Prefs.setLastError(this, getString(R.string.err_open_failed));
            }
        } catch (Exception e) {
            Prefs.setLastError(this, getString(R.string.err_open, e.getMessage()));
        }
        finish();
        overridePendingTransition(0, 0);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
