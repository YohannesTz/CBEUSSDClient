package com.github.yohannestz.cbeussd.ui;

import android.content.Context;
import android.os.Build;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.github.yohannestz.cbeussd.Lang;
import com.github.yohannestz.cbeussd.R;

import java.util.function.Consumer;

/** Our own number keys: bigger than a keyboard's, and nothing but this app sees what is typed. */
final class Keypad extends LinearLayout {
    enum Kind { NUMBER, AMOUNT, PIN }

    private final Kind kind;
    private final TextView value, problem;
    private final StringBuilder typed = new StringBuilder();
    private final Button go;
    /** Only in a PIN pad. Hidden again whenever the pad is emptied. */
    private ImageView eye;
    private boolean revealed;

    Keypad(Context c, Kind kind, String action, Consumer<String> done) {
        super(c);
        this.kind = kind;
        setOrientation(VERTICAL);
        setPadding(Ui.dp(20), 0, Ui.dp(20), Ui.dp(12));
        value = Ui.label(c, "", 36, Ui.text, Ui.BOLD);
        value.setGravity(Gravity.CENTER);
        value.setMaxLines(1);
        value.setAutoSizeTextTypeUniformWithConfiguration(20, 36, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        FrameLayout box = new FrameLayout(c);
        box.setBackground(Ui.round(Ui.fill, 12));
        box.addView(value, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
        if (kind == Kind.PIN) {
            // The same room on both sides keeps the dots in the middle.
            value.setPadding(Ui.dp(64), 0, Ui.dp(64), 0);
            eye = Ui.icon(c, R.drawable.ic_eye, Ui.text, "", v -> {
                revealed = !revealed;
                show();
            });
            box.addView(eye, new FrameLayout.LayoutParams(Ui.dp(64), Ui.MATCH, Gravity.END));
            if (Build.VERSION.SDK_INT >= 34) value.setAccessibilityDataSensitive(ACCESSIBILITY_DATA_SENSITIVE_YES);
        }
        addView(box, Ui.fill(64, 0, 0, 0, 0));
        problem = Ui.label(c, "", 18, Ui.red, Ui.BOLD);
        problem.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_ASSERTIVE);
        problem.setVisibility(GONE);
        addView(problem, Ui.fill(Ui.WRAP, 4, 8, 4, 0));
        String[] rows = {"123", "456", "789", (kind == Kind.AMOUNT ? "." : " ") + "0<"};
        // Short phones need the room above the keys.
        int height = getResources().getConfiguration().screenHeightDp < 700 ? 52 : 66;
        for (String keys : rows) {
            LinearLayout r = Ui.row(c);
            for (char k : keys.toCharArray()) r.addView(key(k), Ui.lp(0, Ui.MATCH, 1, 3, 3, 3, 3));
            addView(r, Ui.fill(height, -3, keys.equals("123") ? 8 : 0, -3, 0));
        }
        go = Ui.button(c, action, true, v -> done.accept(typed.toString()));
        addView(go, Ui.fill(Ui.WRAP, 0, 10, 0, 0));
        show();
    }

    private View key(char k) {
        if (k == ' ') return new View(getContext());
        Button b = Ui.button(getContext(), k == '<' ? "⌫" : String.valueOf(k), false, v -> press(k));
        b.setTextSize(30);
        b.setPadding(0, 0, 0, 0);
        b.setMinHeight(0);
        if (k == '<') {
            b.setContentDescription(Lang.s(R.string.delete));
            b.setOnLongClickListener(v -> {
                typed.setLength(0);
                show();
                v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                return true;
            });
        }
        // The name of a pressed PIN key is not for other apps.
        if (kind == Kind.PIN && Build.VERSION.SDK_INT >= 34) b.setAccessibilityDataSensitive(ACCESSIBILITY_DATA_SENSITIVE_YES);
        return b;
    }

    private void press(char k) {
        int dot = typed.indexOf("."), n = typed.length();
        if (k == '<') { if (n > 0) typed.setLength(n - 1); }
        else if (k == '.') { if (dot < 0) typed.append(n == 0 ? "0." : "."); }
        else if (n >= (kind == Kind.PIN ? 6 : kind == Kind.AMOUNT ? 10 : 16) || dot >= 0 && n - dot > 2) return;
        else {
            if (kind == Kind.AMOUNT && typed.toString().equals("0")) typed.setLength(0);
            typed.append(k);
        }
        show();
    }

    String text() { return typed.toString(); }

    void set(String s) {
        typed.setLength(0);
        typed.append(s);
        if (s.isEmpty()) revealed = false;
        show();
    }

    void problem(String s) {
        problem.setText(s);
        problem.setVisibility(s == null ? GONE : VISIBLE);
    }

    private void show() {
        problem(null);
        String s = typed.toString();
        if (kind == Kind.PIN) {
            value.setText(revealed ? s.replaceAll("(?<=.)(?=.)", " ") : String.join("  ", java.util.Collections.nCopies(s.length(), "●")));
            // Never read out, and not in reach of other accessibility services while it can be read.
            value.setImportantForAccessibility(revealed ? IMPORTANT_FOR_ACCESSIBILITY_NO : IMPORTANT_FOR_ACCESSIBILITY_YES);
            eye.setImageResource(revealed ? R.drawable.ic_eye_off : R.drawable.ic_eye);
            eye.setContentDescription(Lang.s(revealed ? R.string.hide_pin : R.string.show_pin));
            value.setContentDescription(Lang.s(R.string.pin_digits, s.length()));
        } else if (kind == Kind.AMOUNT) {
            int dot = s.indexOf('.');
            String whole = dot < 0 ? s : s.substring(0, dot);
            value.setText(whole.isEmpty() ? "" : Lang.s(R.string.birr, whole.replaceAll("(\\d)(?=(\\d{3})+$)", "$1,") + (dot < 0 ? "" : s.substring(dot))));
        } else {
            // In groups, as people read numbers out loud.
            value.setText(s.startsWith("0") ? s.replaceFirst("^(\\d{4})(\\d{1,3})(\\d*)$", "$1 $2 $3").trim() : s.replaceAll("(\\d{4})(?=\\d)", "$1 "));
            value.setContentDescription(s.replaceAll("(\\d)", "$1 "));
        }
        boolean ok = s.length() >= (kind == Kind.PIN ? 4 : 1);
        go.setEnabled(ok);
        go.setAlpha(ok ? 1 : 0.4f);
    }
}
