package com.github.yohannestz.cbeussd.ui;

import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.github.yohannestz.cbeussd.Lang;
import com.github.yohannestz.cbeussd.R;
import com.github.yohannestz.cbeussd.bank.Flow;
import com.github.yohannestz.cbeussd.bank.Result;
import com.github.yohannestz.cbeussd.bank.Scheme;

import java.math.BigDecimal;

final class ResultScreen extends Screen {
    private final Scheme scheme;
    /** Null when looking back at an older result. */
    private final Flow flow;
    private final Result r;
    /** May be null. */
    private final Runnable again;

    ResultScreen(MainActivity act, Scheme scheme, Flow flow, Result r, Runnable again) {
        super(act);
        this.scheme = scheme;
        this.flow = flow;
        this.r = r;
        this.again = again;
    }

    @Override
    View create() {
        LinearLayout l = Ui.column(act);
        LinearLayout c;
        switch (r.kind) {
            case BALANCE:
                c = page(l, scheme.find(Scheme.Kind.BALANCE).name.get(Lang.amharic));
                big(c, money(r.amount), Ui.text);
                if (!r.transactions.isEmpty()) c.addView(Ui.label(act, Lang.s(R.string.latest), 22, Ui.text, Ui.BOLD), Ui.fill(Ui.WRAP, 0, 28, 0, 4));
                for (String[] t : r.transactions) row(c, t[1], (t[0].startsWith("+") ? "+ " : "− ") + money(t[0].substring(1)), t[0].startsWith("+") ? Ui.positive : Ui.text);
                break;
            case SENT:
                c = page(l, Lang.s(R.string.sent));
                mark(c, "✓", 0xFF0B7A34);
                big(c, money(r.amount), Ui.text);
                center(c, Lang.s(R.string.sent_to, r.name), 24, Ui.text);
                if (!r.account.isEmpty()) row(c, Lang.s(R.string.account), "…" + r.account, Ui.text);
                if (!r.total.isEmpty()) row(c, Lang.s(R.string.with_fee), money(r.total), Ui.text);
                if (!r.reference.isEmpty()) row(c, Lang.s(R.string.reference), r.reference, Ui.text);
                when(c);
                if (flow == null && again != null) l.addView(Ui.button(act, Lang.s(R.string.send_again), false, v -> again.run()), Ui.fill(Ui.WRAP, 20, 0, 20, 0));
                break;
            case UNKNOWN:
                c = page(l, Lang.s(R.string.unknown));
                mark(c, "?", 0xFFB35A12);
                center(c, Lang.s(R.string.unknown_detail), 22, Ui.text);
                payment(c);
                Scheme.Action check = scheme.find(Scheme.Kind.BALANCE);
                if (check != null) l.addView(Ui.button(act, check.name.get(Lang.amharic), true, v -> { act.back(); act.run(scheme, check); }), Ui.fill(Ui.WRAP, 20, 0, 20, 0));
                break;
            case MISMATCH:
                c = page(l, Lang.s(R.string.not_sent));
                mark(c, "✕", 0xFFB3261E);
                center(c, Lang.s(R.string.mismatch), 22, Ui.text);
                center(c, r.message, 18, Ui.muted);
                break;
            case CLOSED:
                c = page(l, Lang.s(R.string.closed));
                c.addView(Ui.label(act, Lang.s(flow.at() == 0 ? R.string.no_answer : R.string.closed_detail), 22, Ui.text, Ui.PLAIN), Ui.fill(Ui.WRAP, 0, 0, 0, 16));
                c.addView(new Timeline(act, scheme, flow, true));
                l.addView(Ui.button(act, Lang.s(R.string.try_again), true, v -> { act.back(); again.run(); }), Ui.fill(Ui.WRAP, 20, 0, 20, 0));
                break;
            default:
                c = page(l, Lang.s(R.string.bank_says));
                center(c, scheme.words.of(r.message, Lang.amharic), 24, Ui.text);
                payment(c);
        }
        l.addView(Ui.button(act, Lang.s(R.string.done), r.kind != Result.Kind.UNKNOWN && r.kind != Result.Kind.CLOSED, v -> act.back()), Ui.fill(Ui.WRAP, 20, 10, 20, 12));
        return l;
    }

    /** What it was about, if that is known. */
    private void payment(LinearLayout c) {
        if (r.amount.isEmpty()) return;
        row(c, Lang.s(R.string.to, r.name), money(r.amount), Ui.text);
        when(c);
    }

    private void when(LinearLayout c) { if (flow == null) row(c, Lang.s(R.string.when), ActivityPage.day(r.time) + " " + ActivityPage.clock(r.time), Ui.text); }

    private static String money(String s) { return Ui.money(new BigDecimal(s.replace(",", ""))); }

    private void big(LinearLayout c, String s, int color) {
        TextView t = Ui.label(act, s, 44, color, Ui.BOLD);
        t.setGravity(Gravity.CENTER);
        t.setMaxLines(1);
        t.setAutoSizeTextTypeUniformWithConfiguration(24, 44, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        c.addView(t, Ui.fill(72, 0, 12, 0, 0));
    }

    private void center(LinearLayout c, String s, float size, int color) {
        TextView t = Ui.label(act, s, size, color, Ui.PLAIN);
        t.setGravity(Gravity.CENTER);
        c.addView(t, Ui.fill(Ui.WRAP, 0, 12, 0, 16));
    }

    private void mark(LinearLayout c, String s, int color) {
        TextView t = Ui.label(act, s, 44, Color.WHITE, Ui.BOLD);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Ui.round(color, 44));
        t.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams p = Ui.lp(88, 88, 0, 0, 12, 0, 8);
        p.gravity = Gravity.CENTER_HORIZONTAL;
        c.addView(t, p);
        if (!Motion.rich()) return;
        t.setScaleX(0.4f);
        t.setScaleY(0.4f);
        t.animate().scaleX(1).scaleY(1).setStartDelay(150).setDuration(350).setInterpolator(new android.view.animation.OvershootInterpolator(2));
    }

    private void row(LinearLayout c, String name, String value, int color) {
        LinearLayout r = Ui.row(act);
        r.setMinimumHeight(Ui.dp(56));
        r.addView(Ui.label(act, name, 19, Ui.muted, Ui.PLAIN), Ui.lp(0, Ui.WRAP, 1, 0, 0, 12, 0));
        r.addView(Ui.label(act, value, 20, color, Ui.BOLD));
        c.addView(r);
    }
}
