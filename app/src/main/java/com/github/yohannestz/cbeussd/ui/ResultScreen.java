package com.github.yohannestz.cbeussd.ui;

import android.graphics.Color;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.github.yohannestz.cbeussd.Lang;
import com.github.yohannestz.cbeussd.R;
import com.github.yohannestz.cbeussd.bank.Flow;
import com.github.yohannestz.cbeussd.bank.Result;
import com.github.yohannestz.cbeussd.bank.Scheme;
import com.github.yohannestz.cbeussd.data.Texts;

import java.math.BigDecimal;

final class ResultScreen extends Screen {
    private final Scheme scheme;
    /** Null when looking back at an older result. */
    private final Flow flow;
    private final Result r;
    /** May be null. */
    private final Runnable again;
    private Button pdf;
    private BankPdf getting;
    private Uri file;
    private boolean asked;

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
                row(c, Lang.s(R.string.when), ActivityPage.date(r.time), Ui.text);
                // Without an ID, the bank's own words are the only proof.
                if (r.reference.isEmpty() && !r.message.isEmpty()) c.addView(Ui.label(act, r.message, 18, Ui.muted, Ui.PLAIN), Ui.fill(Ui.WRAP, 0, 12, 0, 0));
                LinearLayout more = Ui.row(act);
                more.addView(screenshot(c), Ui.lp(0, Ui.MATCH, 1, 0, 0, 0, 0));
                if (scheme.link != null) more.addView(pdf = Ui.button(act, Lang.s(R.string.pdf), false, v -> pdf()), Ui.lp(0, Ui.MATCH, 1, 10, 0, 0, 0));
                if (flow == null && again != null) l.addView(Ui.button(act, Lang.s(R.string.send_again), false, v -> again.run()), Ui.fill(Ui.WRAP, 20, 0, 20, 10));
                l.addView(more, Ui.fill(Ui.WRAP, 20, 0, 20, 0));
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

    /** The bank's own receipt: fetched behind this page, then handed to Share. */
    private void pdf() {
        if (getting != null) return;
        if (file != null) {
            Receipt.share(act, file, Receipt.PDF);
            return;
        }
        if (!act.mayReadTexts()) {
            Ui.ask(act, Lang.s(R.string.sms_why), Lang.s(R.string.no), Lang.s(R.string.allow), () -> {
                asked = true;
                act.askForTexts();
            });
            return;
        }
        if (!act.maySavePhotos()) {
            asked = true;
            return;
        }
        String link = Texts.receiptLink(act, scheme, r);
        if (link == null) {
            say(R.string.no_sms);
            return;
        }
        pdf.setText(Lang.s(R.string.pdf_loading));
        pdf.setAlpha(0.5f);
        getting = new BankPdf(act.root(), scheme, link, r, u -> {
            getting = null;
            file = u;
            pdf.setText(Lang.s(u == null ? R.string.pdf : R.string.share_pdf));
            pdf.setAlpha(1);
            if (u == null) say(R.string.pdf_failed); else if (act.inFront()) Receipt.share(act, u, Receipt.PDF);
        });
    }

    private void say(int s) { if (act.inFront()) Ui.ask(act, Lang.s(s), null, Lang.s(R.string.done), () -> {}); }

    /** Goes on by itself after the permission question. */
    @Override
    void onShow() {
        if (!asked || !act.mayReadTexts()) return;
        asked = false;
        pdf();
    }

    @Override
    void onClosed() { if (getting != null) getting.cancel(); }

    /** Android's own screenshots are blocked because of the PIN pages. This one has only the receipt, and can be shared once saved. */
    private Button screenshot(LinearLayout receipt) {
        Uri[] saved = {null};
        Button[] b = {null};
        return b[0] = Ui.button(act, Lang.s(R.string.screenshot), false, v -> {
            if (saved[0] != null) Receipt.share(act, saved[0]);
            else if (act.maySavePhotos()) Receipt.save(act, receipt, Lang.s(R.string.sent), u -> {
                Toast.makeText(act, Lang.s(u == null ? R.string.screenshot_failed : R.string.screenshot_saved), Toast.LENGTH_LONG).show();
                saved[0] = u;
                if (u != null) b[0].setText(Lang.s(R.string.share));
            });
        });
    }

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
