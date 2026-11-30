package com.mjtechtown.autoreloader;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;

/**
 * The 4 app themes. Every screen is painted in code from these colors,
 * using android:tag on views: card, btn, circle, field, title, sub, note, warn.
 */
public final class Themes {

    public static final String[] IDS = {"light", "crimson", "blue", "purple", "orange", "mono"};

    public static final class T {
        int[] bg, blobs;
        int cardTop, cardBottom, cardStroke, shine;
        int text, sub, note, warn, accent, titleAccent;
        int btnTop, btnBottom, btnStroke, btnText, ripple;
        int startTop, startBottom, startText, stopTop, stopBottom, stopText;
        int statusBar, navBar, popup, icon, divider;
        int navBg, navStroke, navPill, navSelIcon, navSelText;
        int swatch; // shown next to the theme name
        boolean light;
    }

    private Themes() {}

    public static String id(Context c) {
        return c.getSharedPreferences("settings", Context.MODE_PRIVATE).getString("theme", "light");
    }

    public static void setId(Context c, String id) {
        c.getSharedPreferences("settings", Context.MODE_PRIVATE).edit().putString("theme", id).apply();
    }

    public static T current(Context c) { return get(id(c)); }

    public static T get(String id) {
        T t = new T();
        switch (id) {
            case "light":
                t.bg = new int[]{0xFFFFFFFF, 0xFFFAFAFB, 0xFFF3F4F6};
                t.blobs = new int[]{0x00FFFFFF, 0x00FFFFFF, 0x00FFFFFF};
                t.cardTop = 0xFFFFFFFF; t.cardBottom = 0xFFFFFFFF; t.cardStroke = 0x1F000000; t.shine = 0x00FFFFFF;
                t.text = 0xFF1F2328; t.sub = 0xFF6B7280; t.note = 0xFF878D96; t.warn = 0xFFC0392B;
                t.accent = 0xFF263445; t.titleAccent = 0xFF1F2328;
                t.btnTop = 0xFFF5F6F8; t.btnBottom = 0xFFEDEFF2; t.btnStroke = 0x29000000; t.btnText = 0xFF263445; t.ripple = 0x1F263445;
                t.startTop = 0xFF34445A; t.startBottom = 0xFF263445; t.startText = 0xFFFFFFFF;
                t.stopTop = 0xFFEB4D5F; t.stopBottom = 0xFFCC2F42; t.stopText = 0xFFFFFFFF;
                t.statusBar = 0xFFFFFFFF; t.navBar = 0xFFF7F8FA; t.popup = 0xFCFFFFFF; t.icon = 0xFF263445; t.divider = 0x14000000;
                t.navBg = 0xFFF7F8FA; t.navStroke = 0x1F000000; t.navPill = 0xFF263445; t.navSelIcon = 0xFFFF5A5F; t.navSelText = 0xFF263445;
                t.swatch = 0xFF263445;
                t.light = true;
                break;
            case "crimson":
                t.bg = new int[]{0xFF141416, 0xFF17171A, 0xFF1C1B20};
                t.blobs = new int[]{0x26E8384F, 0x14E8384F, 0x1FB0203A};
                t.cardTop = 0xFF202126; t.cardBottom = 0xFF1B1C20; t.cardStroke = 0x99C8374E; t.shine = 0x00FFFFFF;
                t.text = 0xFFF2F2F5; t.sub = 0xFFA9A9B3; t.note = 0xFF9A9AA5; t.warn = 0xFFFF8A9B;
                t.accent = 0xFFFF4D6D; t.titleAccent = 0xFFFF4D6D;
                t.btnTop = 0x14FF4D6D; t.btnBottom = 0x0AFF4D6D; t.btnStroke = 0xFFE0485E; t.btnText = 0xFFFF6B81; t.ripple = 0x33FF4D6D;
                t.startTop = 0xFFF0435E; t.startBottom = 0xFFD72F4A; t.startText = 0xFFFFFFFF;
                t.stopTop = 0xFF3A3B42; t.stopBottom = 0xFF2C2D33; t.stopText = 0xFFFF6B81;
                t.statusBar = 0xFF141416; t.navBar = 0xFF111113; t.popup = 0xFA222328; t.icon = 0xFFFF4D6D; t.divider = 0x33FFFFFF;
                t.navBg = 0xFF111113; t.navStroke = 0x33FFFFFF; t.navPill = 0xFFE8384F; t.navSelIcon = 0xFFFFFFFF; t.navSelText = 0xFFFF4D6D;
                t.swatch = 0xFFE8384F;
                t.light = false;
                break;
            case "purple":
                t.bg = new int[]{0xFF07020F, 0xFF1B0533, 0xFF3A0A6B};
                t.blobs = new int[]{0xB39B30FF, 0x80D14BFF, 0x996A1BFF};
                t.cardTop = 0x66561A9C; t.cardBottom = 0x26200A3D; t.cardStroke = 0xB3C36BFF; t.shine = 0xCCE3B8FF;
                t.text = 0xFFFFFFFF; t.sub = 0xFFD9C2FF; t.note = 0xFFC7A8FF; t.warn = 0xFFFFC2E8;
                t.accent = 0xFFD58CFF; t.titleAccent = 0xFFFFFFFF;
                t.btnTop = 0x807A1FD1; t.btnBottom = 0x4D3A0A70; t.btnStroke = 0xCCC36BFF; t.btnText = 0xFFFFFFFF; t.ripple = 0x40FFFFFF;
                t.startTop = 0xE6A63CFF; t.startBottom = 0xD96A1BD9; t.startText = 0xFFFFFFFF;
                t.stopTop = 0xE6FF4F7E; t.stopBottom = 0xD9C2185A; t.stopText = 0xFFFFFFFF;
                t.statusBar = 0xFF07020F; t.navBar = 0xFF1B0533; t.popup = 0xF22A0A4F; t.icon = 0xFFFFFFFF; t.divider = 0x33D58CFF;
                t.navBg = 0xF20A0316; t.navStroke = 0x66C36BFF; t.navPill = 0x669B30FF; t.navSelIcon = 0xFFFFFFFF; t.navSelText = 0xFFD58CFF; t.swatch = 0xFF9B30FF;
                t.light = false;
                break;
            case "orange":
                t.bg = new int[]{0xFFFFF4EC, 0xFFFFE7D6, 0xFFFFD2B0};
                t.blobs = new int[]{0xCCFF8A3D, 0x99FFB067, 0xB3FF6A00};
                t.cardTop = 0xE6FFFFFF; t.cardBottom = 0xBFFFF6EF; t.cardStroke = 0x80FFB27A; t.shine = 0xFFFFFFFF;
                t.text = 0xFF1F1A17; t.sub = 0xFF5A4A40; t.note = 0xFF8A7A70; t.warn = 0xFFC2410C;
                t.accent = 0xFFFF7A1A; t.titleAccent = 0xFFFF7A1A;
                t.btnTop = 0xFFFFF1E4; t.btnBottom = 0xFFFFDDC2; t.btnStroke = 0xFFFF9A4D; t.btnText = 0xFFF26A0C; t.ripple = 0x33FF7A1A;
                t.startTop = 0xF2FF8A3D; t.startBottom = 0xF2F26A0C; t.startText = 0xFFFFFFFF;
                t.stopTop = 0xF2EF4444; t.stopBottom = 0xF2C81E1E; t.stopText = 0xFFFFFFFF;
                t.statusBar = 0xFFFFEBDD; t.navBar = 0xFFFFD9BC; t.popup = 0xFAFFF4EC; t.icon = 0xFFFF7A1A; t.divider = 0x33FF7A1A;
                t.navBg = 0xF7FFFFFF; t.navStroke = 0x40FF9A4D; t.navPill = 0x33FF7A1A; t.navSelIcon = 0xFFF26A0C; t.navSelText = 0xFFF26A0C; t.swatch = 0xFFFF7A1A;
                t.light = true;
                break;
            case "mono":
                t.bg = new int[]{0xFF000000, 0xFF0D0D0D, 0xFF1C1C1C};
                t.blobs = new int[]{0x59FFFFFF, 0x33FFFFFF, 0x40FFFFFF};
                t.cardTop = 0x2EFFFFFF; t.cardBottom = 0x0DFFFFFF; t.cardStroke = 0xB3FFFFFF; t.shine = 0xFFFFFFFF;
                t.text = 0xFFFFFFFF; t.sub = 0xFFCCCCCC; t.note = 0xFFB3B3B3; t.warn = 0xFFE6E6E6;
                t.accent = 0xFFFFFFFF; t.titleAccent = 0xFFFFFFFF;
                t.btnTop = 0x33FFFFFF; t.btnBottom = 0x14FFFFFF; t.btnStroke = 0x99FFFFFF; t.btnText = 0xFFFFFFFF; t.ripple = 0x40FFFFFF;
                t.startTop = 0xF2FFFFFF; t.startBottom = 0xE6D4D4D4; t.startText = 0xFF000000;
                t.stopTop = 0xE6595959; t.stopBottom = 0xD9333333; t.stopText = 0xFFFFFFFF;
                t.statusBar = 0xFF000000; t.navBar = 0xFF000000; t.popup = 0xF2202020; t.icon = 0xFFFFFFFF; t.divider = 0x33FFFFFF;
                t.navBg = 0xF2000000; t.navStroke = 0x4DFFFFFF; t.navPill = 0x33FFFFFF; t.navSelIcon = 0xFFFFFFFF; t.navSelText = 0xFFFFFFFF; t.swatch = 0xFF8C8C8C;
                t.light = false;
                break;
            default: // blue
                t.bg = new int[]{0xFF0A1466, 0xFF1A37C8, 0xFF3B1FA8};
                t.blobs = new int[]{0x994FA3FF, 0x807B4DFF, 0x8C2FD3FF};
                t.cardTop = 0x38FFFFFF; t.cardBottom = 0x12FFFFFF; t.cardStroke = 0x5CFFFFFF; t.shine = 0xCCFFFFFF;
                t.text = 0xFFFFFFFF; t.sub = 0xFFB8D4FF; t.note = 0xFFB8CCFF; t.warn = 0xFFFFD3A8;
                t.accent = 0xFFFFFFFF; t.titleAccent = 0xFFFFFFFF;
                t.btnTop = 0x30FFFFFF; t.btnBottom = 0x14FFFFFF; t.btnStroke = 0x70FFFFFF; t.btnText = 0xFFFFFFFF; t.ripple = 0x40FFFFFF;
                t.startTop = 0xE636E8A4; t.startBottom = 0xD912A36B; t.startText = 0xFFFFFFFF;
                t.stopTop = 0xE6FF6B86; t.stopBottom = 0xD9D11E3C; t.stopText = 0xFFFFFFFF;
                t.statusBar = 0xFF0A1466; t.navBar = 0xFF2A1A8C; t.popup = 0xF21B2A8C; t.icon = 0xFFFFFFFF; t.divider = 0x26FFFFFF;
                t.navBg = 0xE60A1466; t.navStroke = 0x4DFFFFFF; t.navPill = 0x40FFFFFF; t.navSelIcon = 0xFFFFFFFF; t.navSelText = 0xFFFFFFFF; t.swatch = 0xFF1A37C8;
                t.light = false;
                break;
        }
        return t;
    }

    // ------------------------------------------------------------ apply

    @SuppressWarnings("deprecation")
    public static void apply(Activity a) {
        T t = current(a);
        a.getWindow().setBackgroundDrawable(background(a, t));
        applyBars(a);
        View content = a.findViewById(android.R.id.content);
        if (content != null) paint(content, t);
    }

    /** Status + navigation bar colors for the current theme. */
    @SuppressWarnings("deprecation")
    public static void applyBars(Activity a) {
        T t = current(a);
        a.getWindow().setStatusBarColor(t.statusBar);
        a.getWindow().setNavigationBarColor(t.navBar);
        View decor = a.getWindow().getDecorView();
        int flags = decor.getSystemUiVisibility();
        int lightFlags = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) lightFlags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        decor.setSystemUiVisibility(t.light ? (flags | lightFlags) : (flags & ~lightFlags));
    }

    /** Paints one view tree (call again after adding views in code). */
    public static void paint(View v, T t) {
        Context c = v.getContext();
        Object tagObj = v.getTag();
        String tag = tagObj instanceof String ? (String) tagObj : "";

        switch (tag) {
            case "card": v.setBackground(card(c, t)); break;
            case "btn": v.setBackground(button(c, t, 18)); break;
            case "circle": v.setBackground(circle(c, t)); break;
            case "field": v.setBackground(field(c, t)); break;
            case "nav": v.setBackground(nav(c, t)); break;
            default: break;
        }

        if (v instanceof ImageView && "circle".equals(tag)) {
            ((ImageView) v).setColorFilter(t.icon);
        } else if (v instanceof Spinner) {
            Spinner s = (Spinner) v;
            s.setBackgroundTintList(ColorStateList.valueOf(t.text));
            s.setPopupBackgroundDrawable(popup(c, t));
        } else if (v instanceof ProgressBar) {
            ((ProgressBar) v).setIndeterminateTintList(ColorStateList.valueOf(t.accent));
        } else if (v instanceof ListView) {
            ((ListView) v).setDivider(new android.graphics.drawable.ColorDrawable(t.divider));
            ((ListView) v).setDividerHeight(dp(c, 1));
        } else if (v instanceof CompoundButton) {
            CompoundButton b = (CompoundButton) v;
            b.setButtonTintList(ColorStateList.valueOf(t.accent));
            b.setTextColor(t.text);
        } else if (v instanceof EditText) {
            EditText e = (EditText) v;
            e.setTextColor(t.text);
            e.setHintTextColor((t.sub & 0x00FFFFFF) | 0x99000000);
            if (!"field".equals(tag)) e.setBackgroundTintList(ColorStateList.valueOf(t.accent));
        } else if (v instanceof TextView) {
            TextView tv = (TextView) v;
            switch (tag) {
                case "btn": tv.setTextColor(t.btnText); break;
                case "sub": tv.setTextColor(t.sub); break;
                case "note": tv.setTextColor(t.note); break;
                case "warn": tv.setTextColor(t.warn); break;
                case "title": styleTitle(tv, t); break;
                case "accent": tv.setTextColor(t.accent); break;
                case "navlabel": tv.setTextColor(t.sub); break;
                case "avatar": {
                    GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                            new int[]{t.startTop, t.startBottom});
                    g.setShape(GradientDrawable.OVAL);
                    g.setStroke(dp(c, 2), t.cardStroke | 0xFF000000);
                    tv.setBackground(g);
                    tv.setTextColor(t.startText);
                    break;
                }
                case "start": break; // painted by startStop()
                default: tv.setTextColor(t.text); break;
            }
        }

        if (v instanceof ViewGroup && !(v instanceof ListView) && !(v instanceof Spinner)) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) paint(g.getChildAt(i), t);
        }
    }

    /** "Auto Reloader" with "Reloader" in the theme's accent (orange theme). */
    private static void styleTitle(TextView tv, T t) {
        String s = tv.getText().toString();
        tv.setTextColor(t.text);
        int i = s.indexOf("Reloader");
        if (i >= 0 && t.titleAccent != t.text) {
            SpannableString sp = new SpannableString(s);
            sp.setSpan(new ForegroundColorSpan(t.titleAccent), i, i + 8, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            tv.setText(sp);
        }
    }

    public static void startStop(TextView b, boolean running) {
        T t = current(b.getContext());
        int top = running ? t.stopTop : t.startTop;
        int bottom = running ? t.stopBottom : t.startBottom;
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{top, bottom});
        g.setCornerRadius(dp(b.getContext(), 22));
        g.setStroke(dp(b.getContext(), 1), t.light ? 0x66FFFFFF : 0x99FFFFFF);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x40FFFFFF), g, null));
        b.setTextColor(running ? t.stopText : t.startText);
    }

    /** For list rows / spinner rows built by adapters. */
    public static int textColor(Context c) { return current(c).text; }
    public static int subColor(Context c) { return current(c).sub; }

    public static int dialogTheme(Context c) {
        return current(c).light ? android.R.style.Theme_Material_Light_Dialog
                : android.R.style.Theme_Material_Dialog;
    }

    // ------------------------------------------------------- drawables

    private static Drawable background(Context c, T t) {
        GradientDrawable base = new GradientDrawable(GradientDrawable.Orientation.TL_BR, t.bg);
        Drawable[] layers = {base, blob(c, t.blobs[0], 210), blob(c, t.blobs[1], 230), blob(c, t.blobs[2], 240)};
        LayerDrawable ld = new LayerDrawable(layers);
        int[][] pos = {
                {Gravity.TOP | Gravity.END, 420, 0, -120, -160, 0},
                {Gravity.CENTER_VERTICAL | Gravity.START, 460, -220, 0, 0, 0},
                {Gravity.BOTTOM | Gravity.END, 480, 0, 0, -140, -160},
        };
        for (int i = 0; i < 3; i++) {
            int[] p = pos[i];
            ld.setLayerGravity(i + 1, p[0]);
            ld.setLayerSize(i + 1, dp(c, p[1]), dp(c, p[1]));
            ld.setLayerInset(i + 1, dp(c, p[2]), dp(c, p[3]), dp(c, p[4]), dp(c, p[5]));
        }
        return ld;
    }

    private static Drawable blob(Context c, int color, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        g.setGradientRadius(dp(c, radiusDp));
        g.setColors(new int[]{color, color & 0x00FFFFFF});
        return g;
    }

    private static Drawable card(Context c, T t) {
        GradientDrawable body = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{t.cardTop, t.cardBottom});
        body.setCornerRadius(dp(c, 28));
        body.setStroke(dp(c, 1), t.cardStroke);
        GradientDrawable shine = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{t.shine & 0x00FFFFFF, t.shine, t.shine & 0x00FFFFFF});
        LayerDrawable ld = new LayerDrawable(new Drawable[]{body, shine});
        ld.setLayerGravity(1, Gravity.TOP | Gravity.FILL_HORIZONTAL);
        ld.setLayerHeight(1, dp(c, 1));
        ld.setLayerInset(1, dp(c, 22), dp(c, 1), dp(c, 22), 0);
        return ld;
    }

    private static Drawable button(Context c, T t, int radiusDp) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{t.btnTop, t.btnBottom});
        g.setCornerRadius(dp(c, radiusDp));
        g.setStroke(dp(c, 1), t.btnStroke);
        return new RippleDrawable(ColorStateList.valueOf(t.ripple), g, null);
    }

    private static Drawable circle(Context c, T t) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{t.btnTop, t.btnBottom});
        g.setShape(GradientDrawable.OVAL);
        g.setStroke(dp(c, 1), t.btnStroke);
        return new RippleDrawable(ColorStateList.valueOf(t.ripple), g, null);
    }

    private static Drawable field(Context c, T t) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{t.cardTop, t.cardBottom});
        g.setCornerRadius(dp(c, 14));
        g.setStroke(dp(c, 1), t.cardStroke);
        return g;
    }

    private static Drawable nav(Context c, T t) {
        GradientDrawable fill = new GradientDrawable();
        fill.setColor(t.navBg);
        GradientDrawable line = new GradientDrawable();
        line.setColor(t.navStroke);
        LayerDrawable ld = new LayerDrawable(new Drawable[]{fill, line});
        ld.setLayerGravity(1, Gravity.TOP | Gravity.FILL_HORIZONTAL);
        ld.setLayerHeight(1, dp(c, 1));
        return ld;
    }

    /** Selected tab: colored pill behind the icon. */
    public static Drawable navPill(Context c) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(current(c).navPill);
        g.setCornerRadius(dp(c, 16));
        return g;
    }

    public static Drawable swatch(Context c, String id) {
        T t = get(id);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{t.bg[0], t.swatch});
        g.setShape(GradientDrawable.OVAL);
        g.setStroke(dp(c, 2), t.cardStroke | 0xFF000000);
        g.setSize(dp(c, 26), dp(c, 26));
        return g;
    }

    private static Drawable popup(Context c, T t) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(t.popup);
        g.setCornerRadius(dp(c, 16));
        g.setStroke(dp(c, 1), t.cardStroke);
        return g;
    }

    public static int dp(Context c, int v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }
}
