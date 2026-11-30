package com.mjtechtown.autoreloader;

import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

/** The on/off switch in the notification bar (Quick Settings panel). */
public class ReloadTileService extends TileService {

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.wrap(newBase));
    }

    /** Ask the system to redraw the tile after the state changed. */
    public static void refresh(Context c) {
        try {
            TileService.requestListeningState(c, new ComponentName(c, ReloadTileService.class));
        } catch (Exception ignored) { }
    }

    @Override
    public void onStartListening() {
        super.onStartListening();
        updateTile();
    }

    @Override
    public void onClick() {
        super.onClick();
        if (Prefs.running(this)) {
            ReloadService.start(this, ReloadService.ACTION_STOP);
        } else if (!Prefs.hasTarget(this)) {
            openApp(false); // nothing chosen yet - open the app
            return;
        } else {
            try {
                ReloadService.start(this, ReloadService.ACTION_START);
            } catch (Exception e) {
                // Some phones block starting from the tile: open the app, it starts from there
                openApp(true);
                return;
            }
        }
        new Handler(Looper.getMainLooper()).postDelayed(this::updateTile, 400);
    }

    @SuppressWarnings("deprecation")
    private void openApp(boolean autoStart) {
        Intent i = new Intent(this, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra(MainActivity.EXTRA_AUTOSTART, autoStart);
        if (Build.VERSION.SDK_INT >= 34) {
            PendingIntent pi = PendingIntent.getActivity(this, 5, i,
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            startActivityAndCollapse(pi);
        } else {
            startActivityAndCollapse(i);
        }
    }

    private void updateTile() {
        Tile tile = getQsTile();
        if (tile == null) return;
        boolean on = Prefs.running(this);
        tile.setState(on ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        tile.setLabel(getString(R.string.tile_label));
        tile.setIcon(Icon.createWithResource(this, R.drawable.ic_notif));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.setSubtitle(getString(on ? R.string.tile_on : R.string.tile_off));
        }
        tile.updateTile();
    }
}
