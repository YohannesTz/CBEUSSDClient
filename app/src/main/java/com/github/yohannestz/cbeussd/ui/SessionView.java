package com.github.yohannestz.cbeussd.ui;

import android.content.Context;
import android.graphics.PixelFormat;
import android.os.Build;
import android.text.InputType;
import android.view.ContextThemeWrapper;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.github.yohannestz.cbeussd.Lang;
import com.github.yohannestz.cbeussd.R;
import com.github.yohannestz.cbeussd.bank.Flow;
import com.github.yohannestz.cbeussd.bank.Scheme;
import com.github.yohannestz.cbeussd.bank.Step;
import com.github.yohannestz.cbeussd.bank.Words;
import com.github.yohannestz.cbeussd.ussd.Dialer;
import com.github.yohannestz.cbeussd.ussd.Session;
import com.github.yohannestz.cbeussd.ussd.UssdPage;
import com.github.yohannestz.cbeussd.ussd.UssdService;

/** Lies over the phone's USSD dialogs during a session and asks the user what the flow can't answer. */
final class SessionView implements Session.Screen {
    private final Scheme scheme;
    private final Flow flow;
    private final Words words;
    private Timeline timeline;
    private final Runnable slow = this::slow;
    private TextView note;
    private FrameLayout root;
    private Context c;
    private Session session;
    private WindowManager windows;
    private boolean busy;

    /** How many steps to show above, with this as the last one. 0 for none. */
    private final int steps;

    SessionView(Scheme scheme, Flow flow, int steps) {
        this.scheme = scheme;
        this.flow = flow;
        this.words = scheme.words;
        this.steps = steps;
    }

    private LinearLayout page() {
        LinearLayout l = Ui.column(c);
        if (steps > 0) l.addView(new Steps(c, steps, steps - 1), Ui.fill(6, 20, 16, 20, 0));
        return l;
    }

    @Override
    public void open(UssdService service, Session s) {
        session = s;
        c = new ContextThemeWrapper(service, R.style.AppTheme);
        windows = service.getSystemService(WindowManager.class);
        root = new FrameLayout(c) {
            @Override public boolean dispatchKeyEvent(KeyEvent e) {
                if (e.getKeyCode() != KeyEvent.KEYCODE_BACK) return super.dispatchKeyEvent(e);
                if (e.getAction() == KeyEvent.ACTION_UP) session.stop();
                return true;
            }
        };
        root.setBackgroundColor(Ui.surface);
        root.setPadding(0, Ui.top, 0, Ui.navBottom);
        int flags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON;
        if (!Dialer.debug(service)) flags |= WindowManager.LayoutParams.FLAG_SECURE;
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(Ui.MATCH, Ui.MATCH, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY, flags, PixelFormat.OPAQUE);
        p.setTitle(Lang.s(R.string.app_name));
        if (Build.VERSION.SDK_INT >= 30) {
            p.setFitInsetsTypes(0);
            p.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
        }
        root.setSystemUiVisibility(Ui.dark ? 0 : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        windows.addView(root, p);
    }

    @Override
    public void close() {
        root.removeCallbacks(slow);
        windows.removeView(root);
    }

    @Override
    public void busy() {
        if (busy) return;
        busy = true;
        LinearLayout l = Ui.column(c), top = Ui.column(c);
        top.setPadding(Ui.dp(20), Ui.dp(16), Ui.dp(20), Ui.dp(12));
        top.addView(Ui.label(c, Lang.s(R.string.talking), 26, Ui.text, Ui.BOLD), Ui.fill(Ui.WRAP, 0, 0, 0, 12));
        top.addView(timeline = new Timeline(c, scheme, flow, false));
        note = Ui.label(c, "", 19, Ui.muted, Ui.PLAIN);
        note.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        top.addView(note, Ui.fill(Ui.WRAP, 0, 12, 0, 0));
        ScrollView scroll = new ScrollView(c);
        scroll.addView(top);
        l.addView(scroll, Ui.lp(Ui.MATCH, 0, 1, 0, 0, 0, 0));
        l.addView(stop(R.string.stop));
        show(l);
        wait(true);
    }

    @Override
    public void progress() {
        if (timeline == null) return;
        timeline.set(flow.at(), true);
        wait(true);
    }

    @Override
    public void again() {
        wait(true);
        note.setText(Lang.s(R.string.dialling_again));
    }

    private void wait(boolean on) {
        root.removeCallbacks(slow);
        if (note != null) note.setText("");
        if (on) root.postDelayed(slow, 10_000);
    }

    private void slow() { note.setText(Lang.s(flow.at() == 0 ? R.string.slow_network : R.string.slow_bank)); }

    @Override
    public void ask(Step s) {
        busy = false;
        timeline = null;
        wait(false);
        LinearLayout l = page(), top = Ui.column(c);
        top.setPadding(Ui.dp(20), Ui.dp(16), Ui.dp(20), Ui.dp(12));
        ScrollView scroll = new ScrollView(c);
        scroll.addView(top);
        l.addView(scroll, Ui.lp(Ui.MATCH, 0, 1, 0, 0, 0, 0));
        if (s.kind == Step.Kind.PAY) {
            String money = Ui.money(s.payment.amount);
            title(top, Lang.s(R.string.send_question, money));
            top.addView(Ui.label(c, s.payment.name, 26, Ui.positive, Ui.BOLD));
            if (!s.payment.account.isEmpty()) top.addView(Ui.label(c, Lang.s(R.string.ending, s.payment.account), 19, Ui.muted, Ui.PLAIN));
            pin(l, s.again, R.string.pin_to_send, Lang.s(R.string.send_now, money), true);
            l.addView(stop(R.string.dont_send));
        } else if (s.kind == Step.Kind.LOGIN) {
            title(top, Lang.s(R.string.enter_pin));
            pin(l, s.again, 0, Lang.s(R.string.next), false);
            l.addView(stop(R.string.stop));
        } else {
            page(l, top, s.page);
            l.addView(stop(R.string.stop));
        }
        show(l);
    }

    private void page(LinearLayout l, LinearLayout top, UssdPage p) {
        if (!p.text.isEmpty()) title(top, words.of(p.text, Lang.amharic));
        for (UssdPage.Option o : p.options) {
            top.addView(Ui.tile(c, null, words.of(o.label, Lang.amharic), null, false, v -> session.reply(o.key)), Ui.fill(Ui.WRAP, 0, 10, 0, 0));
        }
        if (!p.options.isEmpty()) return;
        if (p.asksPin()) {
            pin(l, false, 0, Lang.s(R.string.next), true);
        } else if (p.has("reason") || p.has("remark") || p.has("name")) {
            EditText e = new EditText(c);
            e.setText("Transfer");
            e.setTextSize(24);
            e.setTextColor(Ui.text);
            e.setSingleLine(true);
            e.setInputType(InputType.TYPE_CLASS_TEXT);
            e.setPadding(Ui.dp(16), 0, Ui.dp(16), 0);
            e.setBackground(Ui.round(Ui.fill, 12));
            top.addView(e, Ui.fill(68, 0, 12, 0, 0));
            top.addView(Ui.button(c, Lang.s(R.string.next), true, v -> session.reply(e.getText().toString())), Ui.fill(Ui.WRAP, 0, 12, 0, 0));
        } else {
            l.addView(new Keypad(c, p.has("amount") ? Keypad.Kind.AMOUNT : Keypad.Kind.NUMBER, Lang.s(R.string.next), session::reply));
        }
    }

    private void pin(LinearLayout l, boolean again, int hint, String action, boolean pays) {
        if (hint != 0) l.addView(Ui.label(c, Lang.s(hint), 20, Ui.text, Ui.BOLD), Ui.fill(Ui.WRAP, 20, 0, 20, 8));
        Keypad k = new Keypad(c, Keypad.Kind.PIN, action, s -> { if (pays) session.pay(s); else session.reply(s); });
        if (again) k.problem(Lang.s(R.string.wrong_pin));
        l.addView(k);
    }

    private void title(LinearLayout top, String s) {
        TextView t = Ui.label(c, s, 26, Ui.text, Ui.BOLD);
        t.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_ASSERTIVE);
        top.addView(t, Ui.fill(Ui.WRAP, 0, 0, 0, 6));
    }

    private View stop(int s) {
        View v = Ui.button(c, Lang.s(s), false, x -> session.stop());
        v.setLayoutParams(Ui.fill(Ui.WRAP, 20, 0, 20, 12));
        return v;
    }

    private void show(View v) {
        View old = root.getChildCount() == 0 ? null : root.getChildAt(root.getChildCount() - 1);
        root.addView(v, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
        if (old == null) return;
        root.removeView(old);
        v.setAlpha(0);
        v.animate().alpha(1).setDuration(Motion.ms(160));
    }
}
