package com.mjtechtown.autoreloader;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Gets the result from the system installer and shows its "Update" screen. */
public class UpdateReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        Updater.handleResult(context, intent);
    }
}
