package com.mjtechtown.autoreloader;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * In-app updates from GitHub Releases (no Play Store).
 * Only talks to GitHub: reads the latest release info and downloads the APK.
 */
public final class Updater {

    private static final String API = "https://api.github.com/repos/mjtechtown/AutoReloader/releases/latest";
    private static final long AUTO_CHECK_EVERY = 12L * 60 * 60 * 1000;

    private final Activity act;
    private final Handler main = new Handler(Looper.getMainLooper());
    private String pendingApkUrl; // remembered while the user grants "install unknown apps"

    public Updater(Activity a) { this.act = a; }

    /** Silent check when the app opens (at most every 12 hours). */
    public void autoCheck() {
        long last = Prefs.sp(act).getLong("lastUpdateCheck", 0);
        if (System.currentTimeMillis() - last < AUTO_CHECK_EVERY) return;
        check(false);
    }

    /** userAsked = show "up to date" / errors too. */
    public void check(boolean userAsked) {
        if (userAsked) Toast.makeText(act, R.string.checking, Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            try {
                JSONObject rel = new JSONObject(get(API));
                Prefs.sp(act).edit().putLong("lastUpdateCheck", System.currentTimeMillis()).apply();
                String tag = rel.optString("tag_name", "");
                int remote = buildNumber(tag);
                int local = localBuild();
                String apk = null;
                JSONArray assets = rel.optJSONArray("assets");
                if (assets != null) {
                    for (int i = 0; i < assets.length(); i++) {
                        JSONObject a = assets.getJSONObject(i);
                        if (a.optString("name").endsWith(".apk")) { apk = a.optString("browser_download_url"); break; }
                    }
                }
                final String apkUrl = apk;
                final String notes = rel.optString("body", "");
                main.post(() -> {
                    if (act.isFinishing()) return;
                    if (remote > local && apkUrl != null) showAvailable(tag, notes, apkUrl);
                    else if (userAsked) Toast.makeText(act, R.string.up_to_date, Toast.LENGTH_LONG).show();
                });
            } catch (Exception e) {
                if (userAsked) main.post(() -> Toast.makeText(act, R.string.update_failed, Toast.LENGTH_LONG).show());
            }
        }).start();
    }

    /** Tags look like v2.0.12 -> 12 (same number as the app's versionCode). */
    static int buildNumber(String tag) {
        try {
            String t = tag.replaceAll("[^0-9.]", "");
            return Integer.parseInt(t.substring(t.lastIndexOf('.') + 1));
        } catch (Exception e) { return -1; }
    }

    @SuppressWarnings("deprecation")
    private int localBuild() {
        try { return act.getPackageManager().getPackageInfo(act.getPackageName(), 0).versionCode; }
        catch (Exception e) { return 0; }
    }

    private void showAvailable(String tag, String notes, String apkUrl) {
        String msg = act.getString(R.string.update_available_msg, tag);
        if (!notes.isEmpty()) msg += "\n\n" + notes.replace("**", "");
        new AlertDialog.Builder(act, Themes.dialogTheme(act))
                .setTitle(R.string.update_available_title)
                .setMessage(msg)
                .setPositiveButton(R.string.update_now, (d, w) -> startUpdate(apkUrl))
                .setNegativeButton(R.string.later, null)
                .show();
    }

    private void startUpdate(String apkUrl) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                && !act.getPackageManager().canRequestPackageInstalls()) {
            pendingApkUrl = apkUrl;
            Toast.makeText(act, R.string.allow_install_toast, Toast.LENGTH_LONG).show();
            act.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:" + act.getPackageName())));
            return;
        }
        download(apkUrl);
    }

    /** Call from onResume: continues after the user allowed "install unknown apps". */
    public void onResume() {
        if (pendingApkUrl == null) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                && act.getPackageManager().canRequestPackageInstalls()) {
            String u = pendingApkUrl;
            pendingApkUrl = null;
            download(u);
        }
    }

    private void download(String apkUrl) {
        LinearLayout box = new LinearLayout(act);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = Themes.dp(act, 22);
        box.setPadding(p, p / 2, p, 0);
        ProgressBar bar = new ProgressBar(act, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        TextView pct = new TextView(act);
        pct.setText("0%");
        box.addView(bar);
        box.addView(pct);
        AlertDialog dlg = new AlertDialog.Builder(act, Themes.dialogTheme(act))
                .setTitle(R.string.downloading)
                .setView(box)
                .setCancelable(false)
                .show();

        new Thread(() -> {
            try {
                HttpURLConnection c = open(apkUrl);
                int total = c.getContentLength();
                PackageInstaller pi = act.getPackageManager().getPackageInstaller();
                PackageInstaller.SessionParams params =
                        new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
                params.setAppPackageName(act.getPackageName());
                int sessionId = pi.createSession(params);
                try (PackageInstaller.Session session = pi.openSession(sessionId)) {
                    try (InputStream in = c.getInputStream();
                         OutputStream out = session.openWrite("AutoReloader.apk", 0, total > 0 ? total : -1)) {
                        byte[] buf = new byte[16 * 1024];
                        long done = 0;
                        int n;
                        while ((n = in.read(buf)) > 0) {
                            out.write(buf, 0, n);
                            done += n;
                            if (total > 0) {
                                int percent = (int) (done * 100 / total);
                                main.post(() -> { bar.setProgress(percent); pct.setText(percent + "%"); });
                            }
                        }
                        session.fsync(out);
                    }

                    int flags = PendingIntent.FLAG_UPDATE_CURRENT;
                    if (Build.VERSION.SDK_INT >= 31) flags |= PendingIntent.FLAG_MUTABLE;
                    PendingIntent done2 = PendingIntent.getBroadcast(act, 77,
                            new Intent(act, UpdateReceiver.class), flags);
                    session.commit(done2.getIntentSender());
                }
                main.post(dlg::dismiss);
            } catch (Exception e) {
                main.post(() -> {
                    dlg.dismiss();
                    Toast.makeText(act, R.string.update_failed, Toast.LENGTH_LONG).show();
                });
            }
        }).start();
    }

    // ------------------------------------------------------------- http

    private static HttpURLConnection open(String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(30000);
        c.setInstanceFollowRedirects(true);
        c.setRequestProperty("User-Agent", "AutoReloader-Android");
        c.setRequestProperty("Accept", url.contains("api.github.com") ? "application/vnd.github+json" : "*/*");
        int code = c.getResponseCode();
        // follow a redirect by hand if it changes host (Java does not always)
        for (int i = 0; i < 5 && code >= 300 && code < 400; i++) {
            String loc = c.getHeaderField("Location");
            c.disconnect();
            c = (HttpURLConnection) new URL(loc).openConnection();
            c.setConnectTimeout(15000);
            c.setReadTimeout(30000);
            c.setRequestProperty("User-Agent", "AutoReloader-Android");
            code = c.getResponseCode();
        }
        if (code != 200) throw new Exception("HTTP " + code);
        return c;
    }

    private static String get(String url) throws Exception {
        HttpURLConnection c = open(url);
        try (InputStream in = c.getInputStream()) {
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            return bo.toString("UTF-8");
        } finally {
            c.disconnect();
        }
    }

    /** Lets other code know the installer reported a result. */
    public static void handleResult(Context c, Intent intent) {
        int status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            Intent confirm = intent.getParcelableExtra(Intent.EXTRA_INTENT);
            if (confirm != null) {
                confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                c.startActivity(confirm);
            }
        } else if (status != PackageInstaller.STATUS_SUCCESS) {
            Toast.makeText(c, LocaleHelper.wrap(c).getString(R.string.update_failed), Toast.LENGTH_LONG).show();
        }
    }
}
