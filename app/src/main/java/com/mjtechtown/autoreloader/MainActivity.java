package com.mjtechtown.autoreloader;

import android.Manifest;
import android.app.AlertDialog;
import android.app.Dialog;
import android.app.StatusBarManager;
import android.app.TimePickerDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Icon;
import android.view.Window;
import android.widget.RadioButton;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.text.DateFormat;
import java.util.Calendar;

public class MainActivity extends BaseActivity {

    private static final int REQ_PICK = 10;
    private static final int REQ_NOTIF = 11;
    public static final String EXTRA_AUTOSTART = "autostart";

    private ImageView appIcon;
    private TextView appName, tvStatus;
    private RadioGroup rgMode, rgMethod;
    private LinearLayout layoutFixed, layoutRandom;
    private EditText etFixed, etMin, etMax;
    private Spinner spFixedUnit, spRangeUnit;
    private CheckBox cbScreenOff;
    private Button btnAcc, btnOverlay, btnBattery, btnNotif, btnStartStop;
    private RadioGroup rgTarget;
    private LinearLayout layoutApp, layoutLink;
    private EditText etUrl;
    private final CheckBox[] schedCb = new CheckBox[Prefs.SCHEDULES];
    private final Button[] schedStartBtn = new Button[Prefs.SCHEDULES];
    private final Button[] schedEndBtn = new Button[Prefs.SCHEDULES];
    private final int[] schedStart = new int[Prefs.SCHEDULES];
    private final int[] schedEnd = new int[Prefs.SCHEDULES];
    private boolean loadingUi = false;
    private View[] pages;
    private LinearLayout[] navItems;
    private Updater updater;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            refreshStatus();
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        appIcon = findViewById(R.id.appIcon);
        appName = findViewById(R.id.appName);
        tvStatus = findViewById(R.id.tvStatus);
        rgMode = findViewById(R.id.rgMode);
        rgMethod = findViewById(R.id.rgMethod);
        layoutFixed = findViewById(R.id.layoutFixed);
        layoutRandom = findViewById(R.id.layoutRandom);
        etFixed = findViewById(R.id.etFixed);
        etMin = findViewById(R.id.etMin);
        etMax = findViewById(R.id.etMax);
        spFixedUnit = findViewById(R.id.spFixedUnit);
        spRangeUnit = findViewById(R.id.spRangeUnit);
        cbScreenOff = findViewById(R.id.cbScreenOff);
        btnAcc = findViewById(R.id.btnAcc);
        btnOverlay = findViewById(R.id.btnOverlay);
        btnBattery = findViewById(R.id.btnBattery);
        btnNotif = findViewById(R.id.btnNotif);
        btnStartStop = findViewById(R.id.btnStartStop);
        rgTarget = findViewById(R.id.rgTarget);
        layoutApp = findViewById(R.id.layoutApp);
        layoutLink = findViewById(R.id.layoutLink);
        etUrl = findViewById(R.id.etUrl);

        rgTarget.setOnCheckedChangeListener((g, id) -> {
            updateTargetViews();
            if (id == R.id.rbTargetLink && !loadingUi) {
                showDisclaimer(null, () -> rgTarget.check(R.id.rbTargetApp));
            }
        });
        buildScheduleRows();

        String[] units = {getString(R.string.unit_sec), getString(R.string.unit_min)};
        spFixedUnit.setAdapter(makeAdapter(units));
        spRangeUnit.setAdapter(makeAdapter(units));

        findViewById(R.id.btnPick).setOnClickListener(v ->
                startActivityForResult(new Intent(this, AppPickerActivity.class), REQ_PICK));

        rgMode.setOnCheckedChangeListener((g, id) -> updateModeViews());

        setupNav();
        setupThemePage();
        setupSettingsPage();

        btnAcc.setOnClickListener(v -> showAccessibilityDisclosure());
        btnOverlay.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName())));
            }
        });
        btnBattery.setOnClickListener(v -> requestBatteryExemption());
        btnNotif.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= 33) {
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIF);
            }
        });

        btnStartStop.setOnClickListener(v -> {
            if (Prefs.running(this)) {
                ReloadService.start(this, ReloadService.ACTION_STOP);
                handler.postDelayed(this::refreshStatus, 300);
            } else {
                startReloading();
            }
        });

        loadSettingsIntoUi();
        if (savedInstanceState == null && !getIntent().getBooleanExtra(EXTRA_AUTOSTART, false)) showSplash();
        handleAutoStart(getIntent());
        updater.autoCheck();
    }

    private ArrayAdapter<String> makeAdapter(String[] items) {
        return new ThemedAdapter(this, items);
    }

    /** The notification-bar switch opens us with this when it could not start by itself. */
    private void handleAutoStart(Intent i) {
        if (i != null && i.getBooleanExtra(EXTRA_AUTOSTART, false) && !Prefs.running(this)) {
            i.removeExtra(EXTRA_AUTOSTART);
            startReloading();
        }
    }

    // ------------------------------------------------------------ splash

    /** Blue opening screen: "Auto Reloader" / "By MJ Tech Town", then fades into the app. */
    @SuppressWarnings("deprecation")
    private void showSplash() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setBackground(getDrawable(R.drawable.bg_liquid));
        box.setClickable(true);

        TextView title = new TextView(this);
        title.setText(R.string.app_name);
        title.setTextSize(36);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        box.addView(title);

        TextView by = new TextView(this);
        by.setText("By MJ Tech Town");
        by.setTextSize(17);
        by.setGravity(Gravity.CENTER);
        by.setPadding(0, Themes.dp(this, 6), 0, 0);
        box.addView(by);

        addContentView(box, new android.view.ViewGroup.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.MATCH_PARENT));
        // addContentView repaints with the app theme; restore tab colors and keep the splash's own colors
        selectTab(Prefs.sp(this).getInt("tab", 0));
        box.setBackground(getDrawable(R.drawable.bg_liquid));
        title.setTextColor(0xFFFFFFFF);
        by.setTextColor(0xFFCCE0FF);
        getWindow().setStatusBarColor(0xFF0A1466);
        getWindow().setNavigationBarColor(0xFF2A1A8C);
        View decor = getWindow().getDecorView();
        int lightFlags = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) lightFlags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        decor.setSystemUiVisibility(decor.getSystemUiVisibility() & ~lightFlags);

        box.animate().alpha(0f).setStartDelay(1200).setDuration(350).withEndAction(() -> {
            android.view.ViewParent p = box.getParent();
            if (p instanceof android.view.ViewGroup) ((android.view.ViewGroup) p).removeView(box);
            Themes.applyBars(this);
        }).start();
    }

    // ------------------------------------------------------------ bottom bar

    private void setupNav() {
        pages = new View[]{findViewById(R.id.pageHome), findViewById(R.id.pageTheme),
                findViewById(R.id.pagePerm), findViewById(R.id.pageSettings)};
        navItems = new LinearLayout[]{findViewById(R.id.navHome), findViewById(R.id.navTheme),
                findViewById(R.id.navPerm), findViewById(R.id.navSettings)};
        for (int i = 0; i < navItems.length; i++) {
            final int idx = i;
            navItems[i].setOnClickListener(v -> selectTab(idx));
        }
        selectTab(Prefs.sp(this).getInt("tab", 0));
    }

    private void selectTab(int idx) {
        if (idx < 0 || idx >= pages.length) idx = 0;
        Prefs.sp(this).edit().putInt("tab", idx).apply();
        Themes.T t = Themes.current(this);
        for (int i = 0; i < pages.length; i++) {
            boolean sel = i == idx;
            pages[i].setVisibility(sel ? View.VISIBLE : View.GONE);
            ImageView icon = (ImageView) navItems[i].getChildAt(0);
            TextView label = (TextView) navItems[i].getChildAt(1);
            icon.setBackground(sel ? Themes.navPill(this) : null);
            icon.setColorFilter(sel ? t.navSelIcon : t.sub);
            label.setTextColor(sel ? t.navSelText : t.sub);
            label.setTypeface(null, sel ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        }
        if (idx == 2) refreshPermissionButtons();
    }

    // ------------------------------------------------------------ theme page

    private void setupThemePage() {
        RadioGroup rg = findViewById(R.id.rgTheme);
        int[] names = {R.string.theme_light, R.string.theme_crimson, R.string.theme_blue, R.string.theme_purple,
                R.string.theme_orange, R.string.theme_mono};
        String cur = Themes.id(this);
        for (int i = 0; i < Themes.IDS.length; i++) {
            RadioButton rb = new RadioButton(this);
            rb.setId(View.generateViewId());
            rb.setText(names[i]);
            rb.setTextSize(16);
            rb.setPadding(Themes.dp(this, 8), Themes.dp(this, 12), Themes.dp(this, 8), Themes.dp(this, 12));
            rb.setCompoundDrawablesRelativeWithIntrinsicBounds(null, null, Themes.swatch(this, Themes.IDS[i]), null);
            rb.setTag(Themes.IDS[i]);
            rg.addView(rb, new RadioGroup.LayoutParams(RadioGroup.LayoutParams.MATCH_PARENT,
                    RadioGroup.LayoutParams.WRAP_CONTENT));
            if (Themes.IDS[i].equals(cur)) rb.setChecked(true);
        }
        Themes.paint(rg, Themes.current(this));
        // paint() reads tags; theme ids are not style tags, so re-tint radios
        for (int i = 0; i < rg.getChildCount(); i++) {
            RadioButton rb = (RadioButton) rg.getChildAt(i);
            rb.setButtonTintList(android.content.res.ColorStateList.valueOf(Themes.current(this).accent));
            rb.setTextColor(Themes.current(this).text);
        }
        rg.setOnCheckedChangeListener((group, id) -> {
            View rb = group.findViewById(id);
            if (rb == null) return;
            String chosen = (String) rb.getTag();
            if (!chosen.equals(Themes.id(this))) {
                saveSettingsFromUiIfIdle();
                Themes.setId(this, chosen);
                recreate();
            }
        });
    }

    private void saveSettingsFromUiIfIdle() {
        if (!Prefs.running(this)) saveSettingsFromUi(false);
    }

    // --------------------------------------------------------- settings page

    private void setupSettingsPage() {
        RadioGroup rg = findViewById(R.id.rgLang);
        switch (LocaleHelper.lang(this)) {
            case "en": rg.check(R.id.rbEn); break;
            case "hi": rg.check(R.id.rbHi); break;
            case "ur": rg.check(R.id.rbUr); break;
            default: rg.check(R.id.rbBn); break;
        }
        rg.setOnCheckedChangeListener((group, id) -> {
            String lang = id == R.id.rbEn ? "en" : id == R.id.rbHi ? "hi" : id == R.id.rbUr ? "ur" : "bn";
            if (!lang.equals(LocaleHelper.lang(this))) {
                saveSettingsFromUiIfIdle();
                LocaleHelper.setLang(this, lang);
                recreate();
            }
        });

        findViewById(R.id.btnAddTile).setOnClickListener(v -> addTile());

        findViewById(R.id.socialFacebook).setOnClickListener(v -> openUrl(Links.FACEBOOK));
        findViewById(R.id.socialYoutube).setOnClickListener(v -> openUrl(Links.YOUTUBE));
        findViewById(R.id.socialTelegram).setOnClickListener(v -> openUrl(Links.TELEGRAM));
        findViewById(R.id.btnShare).setOnClickListener(v -> showShareSheet());
        updater = new Updater(this);
        findViewById(R.id.btnUpdate).setOnClickListener(v -> updater.check(true));

        String ver = "1.0";
        try { ver = getPackageManager().getPackageInfo(getPackageName(), 0).versionName; }
        catch (Exception ignored) { }
        ((TextView) findViewById(R.id.tvVersion)).setText("Auto Reloader • " + getString(R.string.version, ver));
    }

    private void openUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Exception e) {
            Toast.makeText(this, url, Toast.LENGTH_LONG).show();
        }
    }

    private void addTile() {
        if (Build.VERSION.SDK_INT >= 33) {
            StatusBarManager sbm = getSystemService(StatusBarManager.class);
            sbm.requestAddTileService(
                    new ComponentName(this, ReloadTileService.class),
                    getString(R.string.tile_label),
                    Icon.createWithResource(this, R.drawable.ic_notif),
                    getMainExecutor(),
                    result -> {
                        if (result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED
                                || result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED) {
                            Toast.makeText(this, R.string.add_tile_done, Toast.LENGTH_SHORT).show();
                        } else if (result != StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_NOT_ADDED) {
                            Toast.makeText(this, R.string.add_tile_manual, Toast.LENGTH_LONG).show();
                        }
                    });
        } else {
            Toast.makeText(this, R.string.add_tile_manual, Toast.LENGTH_LONG).show();
        }
    }

    // ------------------------------------------------------------ share sheet

    private void showShareSheet() {
        Themes.T t = Themes.current(this);
        Dialog d = new Dialog(this);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = Themes.dp(this, 20);
        box.setPadding(p, p, p, Themes.dp(this, 28));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(t.popup | 0xFF000000);
        float r = Themes.dp(this, 26);
        bg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        bg.setStroke(Themes.dp(this, 1), t.cardStroke);
        box.setBackground(bg);

        TextView title = new TextView(this);
        title.setText(R.string.share_title);
        title.setTextSize(18);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setTextColor(t.text);
        box.addView(title);

        TextView link = new TextView(this);
        link.setText(Links.DOWNLOAD);
        link.setTextSize(12.5f);
        link.setTextColor(t.sub);
        link.setPadding(0, Themes.dp(this, 4), 0, Themes.dp(this, 14));
        box.addView(link);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.addView(shareOption(R.drawable.ic_copy, t.accent, R.string.share_copy, t, () -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("Auto Reloader", Links.DOWNLOAD));
            Toast.makeText(this, R.string.link_copied, Toast.LENGTH_SHORT).show();
            d.dismiss();
        }));
        row.addView(shareOption(R.drawable.ic_chat, 0xFF25D366, R.string.share_whatsapp, t, () -> {
            shareTo(new String[]{"com.whatsapp", "com.whatsapp.w4b"});
            d.dismiss();
        }));
        row.addView(shareOption(R.drawable.ic_forum, 0xFF0084FF, R.string.share_messenger, t, () -> {
            shareTo(new String[]{"com.facebook.orca", "com.facebook.mlite"});
            d.dismiss();
        }));
        box.addView(row);

        d.setContentView(box);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
            w.setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setGravity(Gravity.BOTTOM);
        }
        d.show();
    }

    private View shareOption(int icon, int color, int label, Themes.T t, Runnable action) {
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER_HORIZONTAL);
        item.setPadding(0, Themes.dp(this, 6), 0, Themes.dp(this, 6));
        android.util.TypedValue tv = new android.util.TypedValue();
        getTheme().resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, tv, true);
        item.setBackgroundResource(tv.resourceId);

        ImageView iv = new ImageView(this);
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(color);
        iv.setBackground(circle);
        iv.setImageResource(icon);
        iv.setColorFilter(0xFFFFFFFF);
        int pad = Themes.dp(this, 14);
        iv.setPadding(pad, pad, pad, pad);
        item.addView(iv, new LinearLayout.LayoutParams(Themes.dp(this, 56), Themes.dp(this, 56)));

        TextView tvl = new TextView(this);
        tvl.setText(label);
        tvl.setTextColor(t.text);
        tvl.setTextSize(13);
        tvl.setPadding(0, Themes.dp(this, 6), 0, 0);
        item.addView(tvl);

        item.setOnClickListener(v -> action.run());
        item.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        return item;
    }

    /** Opens WhatsApp / Messenger with the invite text; falls back to the normal share menu. */
    private void shareTo(String[] packages) {
        String text = getString(R.string.share_message, Links.DOWNLOAD);
        for (String pkg : packages) {
            Intent i = new Intent(Intent.ACTION_SEND).setType("text/plain")
                    .putExtra(Intent.EXTRA_TEXT, text).setPackage(pkg);
            if (i.resolveActivity(getPackageManager()) != null) {
                try { startActivity(i); return; } catch (Exception ignored) { }
            }
        }
        Intent any = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text);
        startActivity(Intent.createChooser(any, getString(R.string.share_app)));
    }

    // ------------------------------------------------------------ dialogs

    /** Must be accepted every time an app or link is chosen. */
    private void showDisclaimer(Runnable onAgree, Runnable onCancel) {
        new AlertDialog.Builder(this, Themes.dialogTheme(this))
                .setTitle(R.string.disclaimer_title)
                .setMessage(R.string.disclaimer_text)
                .setCancelable(false)
                .setPositiveButton(R.string.disclaimer_agree, (dlg, w) -> { if (onAgree != null) onAgree.run(); })
                .setNegativeButton(R.string.cancel, (dlg, w) -> { if (onCancel != null) onCancel.run(); })
                .show();
    }

    private void showAccessibilityDisclosure() {
        new AlertDialog.Builder(this, Themes.dialogTheme(this))
                .setTitle(R.string.acc_disclosure_title)
                .setMessage(R.string.acc_disclosure_text)
                .setPositiveButton(R.string.continue_btn, (dlg, w) -> {
                    Toast.makeText(this, R.string.acc_toast, Toast.LENGTH_LONG).show();
                    startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    // ------------------------------------------------------------ schedule rows

    private void buildScheduleRows() {
        LinearLayout box = findViewById(R.id.scheduleRows);
        for (int i = 0; i < Prefs.SCHEDULES; i++) {
            final int idx = i;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, Themes.dp(this, 4), 0, Themes.dp(this, 4));

            CheckBox cb = new CheckBox(this);
            cb.setText(getString(R.string.schedule_n, i + 1));
            cb.setTextSize(15);
            row.addView(cb, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            Button bs = timeButton();
            Button be = timeButton();
            TextView dash = new TextView(this);
            dash.setText(" – ");
            dash.setTextSize(16);
            row.addView(bs);
            row.addView(dash);
            row.addView(be);

            bs.setOnClickListener(v -> pickTime(idx, true));
            be.setOnClickListener(v -> pickTime(idx, false));

            schedCb[i] = cb;
            schedStartBtn[i] = bs;
            schedEndBtn[i] = be;
            box.addView(row);
        }
        Themes.paint(box, Themes.current(this));
    }

    private Button timeButton() {
        Button b = new Button(this);
        b.setTag("btn");
        b.setAllCaps(false);
        b.setTextSize(13.5f);
        b.setStateListAnimator(null);
        b.setMinWidth(0);
        b.setMinimumWidth(Themes.dp(this, 92));
        b.setPadding(Themes.dp(this, 10), 0, Themes.dp(this, 10), 0);
        b.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, Themes.dp(this, 44)));
        return b;
    }

    private void pickTime(int i, boolean start) {
        int mins = start ? schedStart[i] : schedEnd[i];
        new TimePickerDialog(this, Themes.dialogTheme(this), (view, h, m) -> {
            if (start) schedStart[i] = h * 60 + m; else schedEnd[i] = h * 60 + m;
            schedCb[i].setChecked(true);
            showScheduleTimes();
        }, mins / 60, mins % 60, android.text.format.DateFormat.is24HourFormat(this)).show();
    }

    private String fmtMinutes(int mins) {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, mins / 60);
        c.set(Calendar.MINUTE, mins % 60);
        return DateFormat.getTimeInstance(DateFormat.SHORT).format(c.getTime());
    }

    private void showScheduleTimes() {
        for (int i = 0; i < Prefs.SCHEDULES; i++) {
            schedStartBtn[i].setText(fmtMinutes(schedStart[i]));
            schedEndBtn[i].setText(fmtMinutes(schedEnd[i]));
        }
    }

    private void updateTargetViews() {
        boolean link = rgTarget.getCheckedRadioButtonId() == R.id.rbTargetLink;
        layoutLink.setVisibility(link ? View.VISIBLE : View.GONE);
        layoutApp.setVisibility(link ? View.GONE : View.VISIBLE);
    }

    private static String normalizeUrl(String raw) {
        String u = raw.trim();
        if (u.isEmpty()) return u;
        if (!u.startsWith("http://") && !u.startsWith("https://")) u = "https://" + u;
        return u;
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshPermissionButtons();
        handler.post(ticker);
        if (updater != null) updater.onResume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(ticker);
        if (!Prefs.running(this)) saveSettingsFromUi(false);
    }

    // ------------------------------------------------------------ settings

    private void loadSettingsIntoUi() {
        loadingUi = true;
        showSelectedApp();
        rgTarget.check(Prefs.isLink(this) ? R.id.rbTargetLink : R.id.rbTargetApp);
        etUrl.setText(Prefs.url(this));
        updateTargetViews();
        for (int i = 0; i < Prefs.SCHEDULES; i++) {
            schedCb[i].setChecked(Prefs.schedOn(this, i));
            schedStart[i] = Prefs.schedStart(this, i);
            schedEnd[i] = Prefs.schedEnd(this, i);
        }
        showScheduleTimes();
        rgMode.check(Prefs.MODE_RANDOM.equals(Prefs.mode(this)) ? R.id.rbRandom : R.id.rbFixed);
        etFixed.setText(String.valueOf(Prefs.fixedValue(this)));
        spFixedUnit.setSelection(Prefs.fixedUnit(this));
        etMin.setText(String.valueOf(Prefs.minValue(this)));
        etMax.setText(String.valueOf(Prefs.maxValue(this)));
        spRangeUnit.setSelection(Prefs.rangeUnit(this));
        int m = Prefs.method(this);
        rgMethod.check(m == Prefs.METHOD_SWIPE ? R.id.rbSwipe
                : m == Prefs.METHOD_OPEN ? R.id.rbOpen : R.id.rbRestart);
        cbScreenOff.setChecked(Prefs.screenOffAfter(this));
        updateModeViews();
        loadingUi = false;
    }

    /** @return error message, or null if everything is valid */
    private String saveSettingsFromUi(boolean validate) {
        boolean random = rgMode.getCheckedRadioButtonId() == R.id.rbRandom;
        long fixed = parse(etFixed), min = parse(etMin), max = parse(etMax);
        int fixedUnit = spFixedUnit.getSelectedItemPosition();
        int rangeUnit = spRangeUnit.getSelectedItemPosition();
        int checked = rgMethod.getCheckedRadioButtonId();
        int method = checked == R.id.rbSwipe ? Prefs.METHOD_SWIPE
                : checked == R.id.rbOpen ? Prefs.METHOD_OPEN : Prefs.METHOD_RESTART;

        boolean link = rgTarget.getCheckedRadioButtonId() == R.id.rbTargetLink;
        String url = normalizeUrl(etUrl.getText().toString());

        if (validate) {
            if (link) {
                if (url.length() < 12 || !url.contains(".") || url.contains(" ")) return getString(R.string.err_url);
            } else if (Prefs.pkg(this) == null) {
                return getString(R.string.err_no_app);
            }
            for (int i = 0; i < Prefs.SCHEDULES; i++) {
                if (schedCb[i].isChecked() && schedStart[i] == schedEnd[i]) {
                    return getString(R.string.err_sched_same, i + 1);
                }
            }
            if (random) {
                if (min <= 0 || max <= 0) return getString(R.string.err_random_values);
                if (min >= max) return getString(R.string.err_min_lt_max);
                if (min * Prefs.unitMs(rangeUnit) < Prefs.MIN_DELAY_MS) return getString(R.string.err_min5);
            } else {
                if (fixed <= 0) return getString(R.string.err_fixed_value);
                if (fixed * Prefs.unitMs(fixedUnit) < Prefs.MIN_DELAY_MS) return getString(R.string.err_min5);
            }
        }

        SharedPreferences.Editor e = Prefs.sp(this).edit();
        e.putString("mode", random ? Prefs.MODE_RANDOM : Prefs.MODE_FIXED);
        if (fixed > 0) e.putLong("fixedValue", fixed);
        if (min > 0) e.putLong("minValue", min);
        if (max > 0) e.putLong("maxValue", max);
        e.putInt("fixedUnit", Math.max(0, fixedUnit));
        e.putInt("rangeUnit", Math.max(0, rangeUnit));
        e.putInt("method", method);
        e.putBoolean("screenOffAfter", cbScreenOff.isChecked());
        e.putString("target", link ? Prefs.TARGET_LINK : Prefs.TARGET_APP);
        e.putString("url", url);
        for (int i = 0; i < Prefs.SCHEDULES; i++) {
            e.putBoolean("sched" + i + "On", schedCb[i].isChecked());
            e.putInt("sched" + i + "Start", schedStart[i]);
            e.putInt("sched" + i + "End", schedEnd[i]);
        }
        e.apply();
        return null;
    }

    private long parse(EditText et) {
        try { return Long.parseLong(et.getText().toString().trim()); }
        catch (Exception ex) { return -1; }
    }

    private void updateModeViews() {
        boolean random = rgMode.getCheckedRadioButtonId() == R.id.rbRandom;
        layoutFixed.setVisibility(random ? View.GONE : View.VISIBLE);
        layoutRandom.setVisibility(random ? View.VISIBLE : View.GONE);
    }

    private void showSelectedApp() {
        String pkg = Prefs.pkg(this);
        if (pkg == null) {
            appName.setText(R.string.no_app);
            appIcon.setImageResource(R.drawable.ic_launcher);
            return;
        }
        appName.setText(Prefs.appLabel(this) + "\n" + pkg);
        try {
            appIcon.setImageDrawable(getPackageManager().getApplicationIcon(pkg));
        } catch (PackageManager.NameNotFoundException e) {
            appIcon.setImageResource(R.drawable.ic_launcher);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK && resultCode == RESULT_OK && data != null) {
            String pkg = data.getStringExtra(AppPickerActivity.RESULT_PKG);
            String label = data.getStringExtra(AppPickerActivity.RESULT_LABEL);
            showDisclaimer(() -> {
                Prefs.sp(this).edit().putString("pkg", pkg).putString("label", label).apply();
                showSelectedApp();
            }, null);
        }
    }

    // --------------------------------------------------------------- start

    private void startReloading() {
        String err = saveSettingsFromUi(true);
        if (err != null) { Toast.makeText(this, err, Toast.LENGTH_LONG).show(); return; }

        boolean acc = ReloadAccessibilityService.isEnabled(this);
        int method = Prefs.method(this);
        if (method == Prefs.METHOD_SWIPE && !acc) {
            Toast.makeText(this, R.string.need_acc_swipe, Toast.LENGTH_LONG).show();
            selectTab(2);
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && !acc && !canOverlay()) {
            Toast.makeText(this, R.string.need_acc_or_overlay, Toast.LENGTH_LONG).show();
            selectTab(2);
            return;
        }
        if (Prefs.screenOffAfter(this) && !acc) {
            Toast.makeText(this, R.string.note_no_acc_screen_off, Toast.LENGTH_LONG).show();
        }

        ReloadService.start(this, ReloadService.ACTION_START);
        handler.postDelayed(this::refreshStatus, 300);
    }

    // ---------------------------------------------------------- permissions

    private boolean canOverlay() {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(this);
    }

    private boolean batteryExempt() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true;
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        return pm.isIgnoringBatteryOptimizations(getPackageName());
    }

    private boolean notifAllowed() {
        return Build.VERSION.SDK_INT < 33
                || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
    }

    private void requestBatteryExemption() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return;
        try {
            startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:" + getPackageName())));
        } catch (Exception e) {
            startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
        }
    }

    private void refreshPermissionButtons() {
        setPerm(btnAcc, ReloadAccessibilityService.isEnabled(this));
        setPerm(btnOverlay, canOverlay());
        setPerm(btnBattery, batteryExempt());
        setPerm(btnNotif, notifAllowed());
    }

    private void setPerm(Button b, boolean ok) {
        b.setText(ok ? R.string.perm_on : R.string.turn_on);
        b.setEnabled(!ok);
        b.setAlpha(ok ? 0.75f : 1f);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        refreshPermissionButtons();
    }

    // -------------------------------------------------------------- status

    private void refreshStatus() {
        boolean running = Prefs.running(this);
        btnStartStop.setText(running ? R.string.stop : R.string.start);
        Themes.startStop(btnStartStop, running);

        StringBuilder sb = new StringBuilder();
        if (running) {
            sb.append(getString(R.string.status_running)).append('\n');
            sb.append(getString(R.string.total_reloads, Prefs.count(this))).append('\n');
            long left = (Prefs.nextAt(this) - System.currentTimeMillis()) / 1000;
            if (left >= 3600) {
                sb.append(getString(R.string.next_at, DateFormat.getTimeInstance(DateFormat.SHORT)
                        .format(new java.util.Date(Prefs.nextAt(this)))));
            } else if (left >= 0) {
                sb.append(getString(R.string.next_in, (int) (left / 60), (int) (left % 60)));
            } else {
                sb.append(getString(R.string.next_now));
            }
        } else {
            sb.append(getString(R.string.status_stopped));
        }
        String err = Prefs.lastError(this);
        if (err != null) sb.append("\n⚠ ").append(err);
        tvStatus.setText(sb.toString());

        // Lock inputs while running
        boolean editable = !running;
        rgMode.setEnabled(editable);
        for (int i = 0; i < rgMode.getChildCount(); i++) rgMode.getChildAt(i).setEnabled(editable);
        for (int i = 0; i < rgMethod.getChildCount(); i++) rgMethod.getChildAt(i).setEnabled(editable);
        etFixed.setEnabled(editable);
        etMin.setEnabled(editable);
        etMax.setEnabled(editable);
        spFixedUnit.setEnabled(editable);
        spRangeUnit.setEnabled(editable);
        cbScreenOff.setEnabled(editable);
        findViewById(R.id.btnPick).setEnabled(editable);
        for (int i = 0; i < rgTarget.getChildCount(); i++) rgTarget.getChildAt(i).setEnabled(editable);
        etUrl.setEnabled(editable);
        for (int i = 0; i < Prefs.SCHEDULES; i++) {
            schedCb[i].setEnabled(editable);
            schedStartBtn[i].setEnabled(editable);
            schedEndBtn[i].setEnabled(editable);
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        refreshStatus();
        handleAutoStart(intent);
    }
}
