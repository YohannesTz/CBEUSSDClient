package com.github.yohannestz.cbeussd.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.ui.ActionBar.Theme;

import com.github.yohannestz.cbeussd.Lang;
import com.github.yohannestz.cbeussd.R;
import com.github.yohannestz.cbeussd.data.Prefs;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/** Colours, sizes and small view factories. Everything is drawn large. */
final class Ui {
    static final Typeface BOLD = Typeface.create("sans-serif", Typeface.BOLD), PLAIN = Typeface.DEFAULT;
    static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT, MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    private static final int[] AVATARS = {0xFFC03D33, 0xFFB35A12, 0xFF6B5FD6, 0xFF3F7F1C, 0xFF217A90, 0xFF2C6FAF, 0xFFB83E68};

    static boolean dark;
    static int bg, surface, fill, text, muted, accent, onAccent, red, positive;
    static int top, navBottom;

    static void applyTheme(Context c) {
        int pref = Prefs.theme();
        dark = pref == 2 || pref == 0 && (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        Theme.apply(dark, false);
        bg = Theme.getColor(Theme.key_windowBackgroundGray);
        surface = Theme.getColor(Theme.key_windowBackgroundWhite);
        fill = Theme.getColor(Theme.key_windowBackgroundWhiteInputField);
        text = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
        // Darker than usual greys, so small text stays readable for weak eyes.
        muted = dark ? 0xFFBDBDBD : 0xFF555555;
        accent = Theme.getColor(Theme.key_featuredStickers_addButton);
        onAccent = Theme.getColor(Theme.key_featuredStickers_buttonText);
        red = dark ? 0xFFFF8A80 : 0xFFB3261E;
        positive = dark ? 0xFF2BD86A : 0xFF0B7A34;
    }

    static int dp(float v) { return Math.round(v * Resources.getSystem().getDisplayMetrics().density); }
    static float lerp(float a, float b, float t) { return a + (b - a) * t; }
    static float clamp(float v) { return Math.max(0, Math.min(1, v)); }
    static int alpha(int color, float a) { return Color.argb(Math.round(Color.alpha(color) * a), Color.red(color), Color.green(color), Color.blue(color)); }

    static String money(BigDecimal v) {
        return Lang.s(R.string.birr, new DecimalFormat(v.scale() > 0 ? "#,##0.00" : "#,##0", DecimalFormatSymbols.getInstance(Locale.ENGLISH)).format(v));
    }

    static GradientDrawable round(int color, float radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    static Drawable ripple(int color, float radius) {
        return new RippleDrawable(ColorStateList.valueOf(alpha(color == accent ? onAccent : text, 0.18f)), round(color, radius), round(Color.WHITE, radius));
    }

    static TextView label(Context c, String s, float size, int color, Typeface face) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setTypeface(face);
        return t;
    }

    static Button button(Context c, String s, boolean filled, View.OnClickListener l) {
        Button b = new Button(c, null, 0);
        b.setText(s);
        b.setAllCaps(false);
        b.setTextSize(20);
        b.setTypeface(BOLD);
        b.setTextColor(filled ? onAccent : text);
        b.setGravity(Gravity.CENTER);
        b.setMinHeight(dp(68));
        b.setPadding(dp(16), dp(10), dp(16), dp(10));
        b.setBackground(ripple(filled ? accent : fill, 12));
        b.setClickable(true);
        b.setFocusable(true);
        b.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            l.onClick(v);
        });
        return b;
    }

    /** A tall row: icon, name and a line below it. */
    static LinearLayout tile(Context c, View icon, String title, String detail, boolean filled, View.OnClickListener l) {
        LinearLayout r = row(c);
        r.setMinimumHeight(dp(84));
        r.setPadding(dp(16), dp(12), dp(16), dp(12));
        r.setBackground(ripple(filled ? accent : fill, 12));
        if (icon != null) r.addView(icon, lp(48, 48, 0, 0, 0, 16, 0));
        LinearLayout words = column(c);
        words.addView(label(c, title, 21, filled ? onAccent : text, BOLD));
        if (detail != null) words.addView(label(c, detail, 17, filled ? alpha(onAccent, 0.85f) : muted, PLAIN));
        r.addView(words, lp(0, WRAP, 1, 0, 0, 0, 0));
        r.setContentDescription(detail == null ? title : title + ", " + detail);
        r.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override public void onInitializeAccessibilityNodeInfo(View v, android.view.accessibility.AccessibilityNodeInfo i) {
                super.onInitializeAccessibilityNodeInfo(v, i);
                i.setClassName(Button.class.getName());
            }
        });
        r.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            l.onClick(v);
        });
        return r;
    }

    static ImageView icon(Context c, int res, int color) {
        ImageView v = new ImageView(c);
        v.setImageResource(res);
        v.setImageTintList(ColorStateList.valueOf(color));
        v.setScaleType(ImageView.ScaleType.CENTER);
        return v;
    }

    static ImageView icon(Context c, int res, int color, String description, View.OnClickListener l) {
        ImageView v = icon(c, res, color);
        v.setBackground(Theme.createSelectorDrawable(alpha(color, 0.2f)));
        v.setContentDescription(description);
        v.setOnClickListener(l);
        return v;
    }

    /** A question or a message in letters as big as everywhere else. {@code no} may be null. */
    static void ask(Context c, String message, String no, String yes, Runnable go) {
        TextView t = label(c, message, 21, text, PLAIN);
        t.setPadding(dp(24), dp(24), dp(24), dp(8));
        android.widget.ScrollView s = new android.widget.ScrollView(c);
        s.addView(t);
        android.app.AlertDialog d = new android.app.AlertDialog.Builder(c).setView(s).setNegativeButton(no, null).setPositiveButton(yes, (x, w) -> go.run()).show();
        d.getWindow().setBackgroundDrawable(new android.graphics.drawable.InsetDrawable(round(dark ? fill : surface, 12), dp(20)));
        for (int i : new int[]{android.app.AlertDialog.BUTTON_NEGATIVE, android.app.AlertDialog.BUTTON_POSITIVE}) {
            Button b = d.getButton(i);
            b.setTextSize(21);
            b.setTextColor(text);
            b.setTypeface(BOLD);
            b.setMinHeight(dp(60));
        }
    }

    static ImageView back(Context c, View.OnClickListener l) { return icon(c, R.drawable.ic_back, text, Lang.s(R.string.back), l); }

    static TextView avatar(Context c, String name) {
        TextView t = label(c, name.isEmpty() ? "" : name.substring(0, 1).toUpperCase(Locale.ROOT), 22, Color.WHITE, BOLD);
        t.setGravity(Gravity.CENTER);
        t.setBackground(round(avatarColor(name), 24));
        return t;
    }

    static int avatarColor(String name) { return AVATARS[Math.floorMod(name.hashCode(), AVATARS.length)]; }

    static LinearLayout column(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setGravity(Gravity.CENTER_VERTICAL);
        l.setBaselineAligned(false);
        return l;
    }

    static LinearLayout.LayoutParams lp(int w, int h, float weight, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w > 0 ? dp(w) : w, h > 0 ? dp(h) : h, weight);
        p.setMargins(dp(l), dp(t), dp(r), dp(b));
        return p;
    }

    static LinearLayout.LayoutParams fill(int h, int l, int t, int r, int b) { return lp(MATCH, h, 0, l, t, r, b); }

    private Ui() {}
}
