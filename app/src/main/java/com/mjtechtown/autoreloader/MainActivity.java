package com.mjtechtown.autoreloader;

import android.Manifest;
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

public class MainActivity extends BaseActivity {

    private static final int REQ_PICK = 10;
    private static final int REQ_NOTIF = 11;

    private ImageView appIcon;
    private TextView appName, tvStatus;
    private RadioGroup rgMode, rgMethod;
    private LinearLayout layoutFixed, layoutRandom;
    private EditText etFixed, etMin, etMax;
    private Spinner spFixedUnit, spRangeUnit;
    private CheckBox cbScreenOff;
    private Button btnAcc, btnOverlay, btnBattery, btnNotif, btnStartStop;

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

        String[] units = {getString(R.string.unit_sec), getString(R.string.unit_min)};
        spFixedUnit.setAdapter(makeAdapter(units));
        spRangeUnit.setAdapter(makeAdapter(units));

        findViewById(R.id.btnPick).setOnClickListener(v ->
                startActivityForResult(new Intent(this, AppPickerActivity.class), REQ_PICK));

        rgMode.setOnCheckedChangeListener((g, id) -> updateModeViews());

        findViewById(R.id.btnSettings).setOnClickListener(v ->
                startActivity(new Intent(this, SettingsActivity.class)));

        btnAcc.setOnClickListener(v -> {
            Toast.makeText(this, R.string.acc_toast, Toast.LENGTH_LONG).show();
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
        });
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
    }

    private ArrayAdapter<String> makeAdapter(String[] items) {
        ArrayAdapter<String> a = new ArrayAdapter<>(this, R.layout.spinner_item, items);
        a.setDropDownViewResource(R.layout.spinner_item);
        return a;
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshPermissionButtons();
        handler.post(ticker);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(ticker);
        if (!Prefs.running(this)) saveSettingsFromUi(false);
    }

    // ------------------------------------------------------------ settings

    private void loadSettingsIntoUi() {
        showSelectedApp();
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

        if (validate) {
            if (Prefs.pkg(this) == null) return getString(R.string.err_no_app);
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
            Prefs.sp(this).edit()
                    .putString("pkg", data.getStringExtra(AppPickerActivity.RESULT_PKG))
                    .putString("label", data.getStringExtra(AppPickerActivity.RESULT_LABEL))
                    .apply();
            showSelectedApp();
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
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && !acc && !canOverlay()) {
            Toast.makeText(this, R.string.need_acc_or_overlay, Toast.LENGTH_LONG).show();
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
        setPerm(btnAcc, ReloadAccessibilityService.isEnabled(this), getString(R.string.perm_acc));
        setPerm(btnOverlay, canOverlay(), getString(R.string.perm_overlay));
        setPerm(btnBattery, batteryExempt(), getString(R.string.perm_battery));
        setPerm(btnNotif, notifAllowed(), getString(R.string.perm_notif));
    }

    private void setPerm(Button b, boolean ok, String label) {
        b.setText((ok ? "✅  " : "❌  ") + label);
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
        btnStartStop.setBackgroundResource(running ? R.drawable.btn_stop : R.drawable.btn_start);

        StringBuilder sb = new StringBuilder();
        if (running) {
            sb.append(getString(R.string.status_running)).append('\n');
            sb.append(getString(R.string.total_reloads, Prefs.count(this))).append('\n');
            long left = (Prefs.nextAt(this) - System.currentTimeMillis()) / 1000;
            if (left >= 0) {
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
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        refreshStatus();
    }
}
