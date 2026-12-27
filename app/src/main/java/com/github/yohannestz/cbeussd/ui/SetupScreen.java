package com.github.yohannestz.cbeussd.ui;

import android.os.Build;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.github.yohannestz.cbeussd.Lang;
import com.github.yohannestz.cbeussd.R;
import com.github.yohannestz.cbeussd.ussd.Dialer;
import com.github.yohannestz.cbeussd.ussd.UssdService;

/** The two permissions, one after the other. */
final class SetupScreen extends Screen {
    private LinearLayout content;

    SetupScreen(MainActivity act) { super(act); }

    static boolean needed(MainActivity act) { return !Dialer.allowed(act) || UssdService.get() == null; }

    @Override
    View create() {
        LinearLayout l = Ui.column(act);
        content = page(l, Lang.s(R.string.setup));
        onShow();
        return l;
    }

    @Override
    void onShow() {
        content.removeAllViews();
        boolean phone = Dialer.allowed(act), service = UssdService.get() != null;
        step("1", R.string.setup_phone, R.string.setup_phone_detail, phone);
        if (!phone) add(Ui.button(act, Lang.s(R.string.allow), true, v -> act.askForPhone()));
        step("2", R.string.setup_service, R.string.setup_service_detail, service);
        if (phone && !service) {
            add(Ui.button(act, Lang.s(R.string.open_settings), true, v -> act.openAccessibility()));
            if (Build.VERSION.SDK_INT >= 33) {
                content.addView(Ui.label(act, Lang.s(R.string.restricted), 18, Ui.muted, Ui.PLAIN), Ui.fill(Ui.WRAP, 0, 20, 0, 0));
                add(Ui.button(act, Lang.s(R.string.open_app_info), false, v -> act.openAppInfo()));
            }
        }
        if (phone && service) add(Ui.button(act, Lang.s(R.string.start), true, v -> act.back()));
    }

    private void step(String n, int title, int detail, boolean done) {
        LinearLayout r = Ui.row(act);
        TextView t = Ui.label(act, done ? "✓" : n, 22, done ? 0xFFFFFFFF : Ui.text, Ui.BOLD);
        t.setGravity(android.view.Gravity.CENTER);
        t.setBackground(Ui.round(done ? 0xFF0B7A34 : Ui.fill, 22));
        r.addView(t, Ui.lp(44, 44, 0, 0, 0, 14, 0));
        r.addView(Ui.label(act, Lang.s(title), 22, Ui.text, Ui.BOLD), Ui.lp(0, Ui.WRAP, 1, 0, 0, 0, 0));
        content.addView(r, Ui.fill(Ui.WRAP, 0, n.equals("1") ? 4 : 32, 0, 0));
        content.addView(Ui.label(act, Lang.s(detail), 19, Ui.muted, Ui.PLAIN), Ui.fill(Ui.WRAP, 0, 8, 0, 0));
    }

    private void add(View v) { content.addView(v, Ui.fill(Ui.WRAP, 0, 14, 0, 0)); }
}
