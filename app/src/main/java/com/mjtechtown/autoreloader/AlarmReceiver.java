package com.mjtechtown.autoreloader;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Fires at each scheduled reload time. */
public class AlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (!Prefs.running(context)) return;
        ReloadService.acquireTickLock(context);
        try {
            ReloadService.start(context, ReloadService.ACTION_TICK);
        } catch (Exception e) {
            Prefs.setLastError(context, LocaleHelper.wrap(context).getString(R.string.err_service, e.getMessage()));
        }
    }
}
