package com.mjtechtown.autoreloader;

import android.app.ActivityManager;
import android.app.AlarmManager;
import android.app.KeyguardManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.net.Uri;
import android.provider.Browser;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Foreground service that runs the reload cycle.
 * Timing uses AlarmManager "alarm clock" alarms so it keeps working
 * when the screen is off and the phone is in Doze.
 */
public class ReloadService extends Service {

    public static final String ACTION_START = "com.mjtechtown.autoreloader.START";
    public static final String ACTION_RESUME = "com.mjtechtown.autoreloader.RESUME";
    public static final String ACTION_STOP = "com.mjtechtown.autoreloader.STOP";
    public static final String ACTION_TICK = "com.mjtechtown.autoreloader.TICK";

    private static final String CHANNEL_ID = "reloader";
    private static final int NOTIF_ID = 7;

    // Step timings (ms)
    private static final long HOME_TO_KILL = 900;
    private static final long KILL_TO_LAUNCH = 700;
    private static final long LAUNCH_TO_SWIPE = 3500;
    private static final long BEFORE_SCREEN_OFF = 4000;

    private static PowerManager.WakeLock tickLock;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private PowerManager.WakeLock screenLock;
    private boolean cycleRunning = false;

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.wrap(newBase));
    }

    /** Called by AlarmReceiver so the CPU stays awake until the service takes over. */
    public static synchronized void acquireTickLock(Context c) {
        if (tickLock == null) {
            PowerManager pm = (PowerManager) c.getApplicationContext().getSystemService(POWER_SERVICE);
            tickLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "AutoReloader:tick");
            tickLock.setReferenceCounted(false);
        }
        tickLock.acquire(60_000L);
    }

    private static synchronized void releaseTickLock() {
        if (tickLock != null && tickLock.isHeld()) tickLock.release();
    }

    public static void start(Context c, String action) {
        Intent i = new Intent(c, ReloadService.class).setAction(action);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) c.startForegroundService(i);
        else c.startService(i);
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? null : intent.getAction();

        if (ACTION_STOP.equals(action)) {
            stopEverything();
            return START_NOT_STICKY;
        }

        goForeground(buildNotification());

        if (ACTION_START.equals(action)) {
            Prefs.setRunning(this, true);
            Prefs.setCount(this, 0);
            Prefs.setLastError(this, null);
            scheduleNext();
            ReloadTileService.refresh(this);
        } else if (ACTION_TICK.equals(action)) {
            if (!Prefs.running(this)) { stopEverything(); return START_NOT_STICKY; }
            if (Prefs.allowedAt(this, System.currentTimeMillis())) runCycle();
            else { scheduleNext(); releaseTickLock(); }
        } else {
            // RESUME (boot / app update) or system restarted the service
            if (Prefs.running(this)) {
                if (Prefs.nextAt(this) <= System.currentTimeMillis() + 1000) scheduleNext();
                else scheduleAt(Prefs.nextAt(this));
            } else {
                stopEverything();
                return START_NOT_STICKY;
            }
        }
        return START_STICKY;
    }

    // ---------------------------------------------------------------- cycle

    private void runCycle() {
        if (cycleRunning) return;
        cycleRunning = true;
        acquireTickLock(this);

        final String pkg = Prefs.pkg(this);
        final int method = Prefs.method(this);
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        final boolean wasScreenOff = !pm.isInteractive();

        final boolean link = Prefs.isLink(this);
        if (!Prefs.hasTarget(this)) { finishCycle(getString(R.string.err_no_app)); return; }

        wakeScreen();

        long t = 300;
        if (method == Prefs.METHOD_RESTART && !link) {
            handler.postDelayed(this::goHome, t);
            t += HOME_TO_KILL;
            handler.postDelayed(() -> killApp(pkg), t);
            t += KILL_TO_LAUNCH;
        }

        final boolean fresh = method == Prefs.METHOD_RESTART && !link;
        handler.postDelayed(() -> openTarget(fresh), t);

        if (method == Prefs.METHOD_SWIPE) {
            t += LAUNCH_TO_SWIPE;
            handler.postDelayed(() -> {
                ReloadAccessibilityService a = ReloadAccessibilityService.get();
                if (a == null || !a.swipeDown()) {
                    Prefs.setLastError(this, getString(R.string.err_swipe));
                }
            }, t);
        }

        t += BEFORE_SCREEN_OFF;
        handler.postDelayed(() -> {
            if (wasScreenOff && Prefs.screenOffAfter(this)) {
                ReloadAccessibilityService a = ReloadAccessibilityService.get();
                if (a != null) a.lockScreen();
            }
            releaseScreen();
            finishCycle(null);
        }, t);
    }

    private void finishCycle(String error) {
        if (error != null) Prefs.setLastError(this, error);
        Prefs.setCount(this, Prefs.count(this) + 1);
        cycleRunning = false;
        if (Prefs.running(this)) scheduleNext();
        releaseTickLock();
    }

    /** Launch target app. If screen is off / locked, go through WakeActivity first. */
    private void openTarget(boolean fresh) {
        KeyguardManager km = (KeyguardManager) getSystemService(KEYGUARD_SERVICE);
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        try {
            if (km.isKeyguardLocked() || !pm.isInteractive()) {
                Intent w = new Intent(this, WakeActivity.class)
                        .putExtra(WakeActivity.EXTRA_FRESH, fresh)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                                | Intent.FLAG_ACTIVITY_NO_ANIMATION
                                | Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS);
                startActivity(w);
            } else if (!launchTarget(this, fresh)) {
                Prefs.setLastError(this, getString(R.string.err_open_failed));
            }
        } catch (Exception e) {
            Prefs.setLastError(this, getString(R.string.err_open, e.getMessage()));
        }
    }

    /** Opens the selected app. fresh = clear its old screens (restart). */
    public static boolean launchTarget(Context c, boolean fresh) {
        if (Prefs.isLink(c)) {
            String url = Prefs.url(c);
            if (!url.startsWith("http")) return false;
            Intent v = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            v.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            // Same app id = Chrome and most browsers reuse the same tab, so the page reloads
            v.putExtra(Browser.EXTRA_APPLICATION_ID, c.getPackageName());
            c.startActivity(v);
            return true;
        }
        String pkg = Prefs.pkg(c);
        if (pkg == null) return false;
        Intent li = c.getPackageManager().getLaunchIntentForPackage(pkg);
        if (li == null) return false;
        li.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (fresh) li.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK);
        else li.addFlags(Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        c.startActivity(li);
        return true;
    }

    private void goHome() {
        try {
            Intent home = new Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_HOME)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(home);
        } catch (Exception ignored) { }
    }

    private void killApp(String pkg) {
        try {
            ActivityManager am = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
            am.killBackgroundProcesses(pkg);
        } catch (Exception ignored) { }
    }

    @SuppressWarnings("deprecation")
    private void wakeScreen() {
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        if (screenLock == null) {
            screenLock = pm.newWakeLock(PowerManager.SCREEN_BRIGHT_WAKE_LOCK
                    | PowerManager.ACQUIRE_CAUSES_WAKEUP
                    | PowerManager.ON_AFTER_RELEASE, "AutoReloader:screen");
            screenLock.setReferenceCounted(false);
        }
        screenLock.acquire(20_000L);
    }

    private void releaseScreen() {
        if (screenLock != null && screenLock.isHeld()) screenLock.release();
    }

    // ------------------------------------------------------------- schedule

    private void scheduleNext() {
        scheduleAt(Prefs.nextAllowed(this, System.currentTimeMillis() + Prefs.nextDelayMs(this)));
    }

    private void scheduleAt(long at) {
        AlarmManager am = (AlarmManager) getSystemService(ALARM_SERVICE);
        PendingIntent pi = alarmIntent(this);
        boolean canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms();
        if (canExact) {
            PendingIntent show = PendingIntent.getActivity(this, 1,
                    new Intent(this, MainActivity.class),
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            am.setAlarmClock(new AlarmManager.AlarmClockInfo(at, show), pi);
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        }
        Prefs.setNextAt(this, at);
        updateNotification();
    }

    private static PendingIntent alarmIntent(Context c) {
        return PendingIntent.getBroadcast(c, 0, new Intent(c, AlarmReceiver.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    private void stopEverything() {
        Prefs.setRunning(this, false);
        Prefs.setNextAt(this, 0);
        AlarmManager am = (AlarmManager) getSystemService(ALARM_SERVICE);
        am.cancel(alarmIntent(this));
        handler.removeCallbacksAndMessages(null);
        cycleRunning = false;
        releaseScreen();
        releaseTickLock();
        ReloadTileService.refresh(this);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) stopForeground(STOP_FOREGROUND_REMOVE);
        else stopForeground(true);
        stopSelf();
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        releaseScreen();
        super.onDestroy();
    }

    // --------------------------------------------------------- notification

    private void goForeground(Notification n) {
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(NOTIF_ID, n);
        }
    }

    private void updateNotification() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        nm.notify(NOTIF_ID, buildNotification());
    }

    private Notification buildNotification() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && nm.getNotificationChannel(CHANNEL_ID) == null) {
            NotificationChannel ch = new NotificationChannel(CHANNEL_ID, "Auto Reloader",
                    NotificationManager.IMPORTANCE_LOW);
            ch.setShowBadge(false);
            nm.createNotificationChannel(ch);
        }

        String label = Prefs.isLink(this) ? Prefs.url(this)
                : Prefs.appLabel(this) == null ? "-" : Prefs.appLabel(this);
        long next = Prefs.nextAt(this);
        String nextStr = next > 0
                ? new SimpleDateFormat("hh:mm:ss a", Locale.getDefault()).format(new Date(next))
                : "-";
        String text = getString(R.string.notif_text, Prefs.count(this), nextStr);

        PendingIntent open = PendingIntent.getActivity(this, 2,
                new Intent(this, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        PendingIntent stop = PendingIntent.getService(this, 3,
                new Intent(this, ReloadService.class).setAction(ACTION_STOP),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        Notification.Builder b = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);
        b.setSmallIcon(R.drawable.ic_notif)
                .setContentTitle(getString(R.string.notif_running, label))
                .setContentText(text)
                .setContentIntent(open)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .addAction(new Notification.Action.Builder(null, getString(R.string.notif_stop), stop).build());
        return b.build();
    }
}
