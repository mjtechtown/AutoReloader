package com.mjtechtown.autoreloader;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Phone restart / app update হলে আগের মতো চলতে থাকবে। */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        String a = intent.getAction();
        if (!Intent.ACTION_BOOT_COMPLETED.equals(a) && !Intent.ACTION_MY_PACKAGE_REPLACED.equals(a)) return;
        if (!Prefs.running(context)) return;
        try {
            ReloadService.start(context, ReloadService.ACTION_RESUME);
        } catch (Exception ignored) { }
    }
}
