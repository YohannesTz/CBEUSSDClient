package com.github.yohannestz.cbeussd.ui;

import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.github.yohannestz.cbeussd.Lang;
import com.github.yohannestz.cbeussd.R;
import com.github.yohannestz.cbeussd.bank.Scheme;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Everything one action needs to know, asked on pages that slide sideways: to whom, how much, PIN.
 * The bank's own confirmation is the last step and is drawn by {@link SessionView}.
 */
final class FlowScreen extends Screen implements Pager.Listener {
    private enum Ask { WHO, AMOUNT, PIN }

    private final Scheme scheme;
    private final Scheme.Action action;
    private final List<Ask> asks = new ArrayList<>();
    private final List<Keypad> pads = new ArrayList<>();
    private final List<TextView> titles = new ArrayList<>(), details = new ArrayList<>();
    private Pager pager;
    private Steps steps;
    private String name, number;
    private BigDecimal amount;

    /** @param number who to send to if that is known already, else null; the same goes for the amount */
    FlowScreen(MainActivity act, Scheme scheme, Scheme.Action action, String name, String number, BigDecimal amount) {
        super(act);
        this.scheme = scheme;
        this.action = action;
        this.name = name;
        this.number = number;
        this.amount = amount;
        if (action.kind == Scheme.Kind.SEND) {
            asks.add(Ask.WHO);
            asks.add(Ask.AMOUNT);
        }
        if (scheme.login != null) asks.add(Ask.PIN);
    }

    /** True if there is nothing to ask. */
    boolean empty() { return asks.isEmpty(); }

    @Override
    View create() {
        LinearLayout l = Ui.column(act);
        bar(l, action.name.get(Lang.amharic));
        // One more for the bank's confirmation.
        if (asks.size() > 1) l.addView(steps = new Steps(act, asks.size() + 1, 0), Ui.fill(6, 20, 4, 20, 8));
        pager = new Pager(act, this);
        for (Ask a : asks) pager.addView(page(a), Ui.MATCH, Ui.MATCH);
        l.addView(pager, Ui.lp(Ui.MATCH, 0, 1, 0, 0, 0, 0));
        int first = 0;
        if (number != null) {
            pads.get(0).set(number);
            first = 1;
            if (amount != null) {
                pads.get(1).set(amount.toPlainString());
                first = Math.min(2, asks.size() - 1);
            }
        }
        describe();
        pager.start(first);
        if (steps != null) steps.name(first);
        return l;
    }

    private View page(Ask a) {
        LinearLayout l = Ui.column(act), c = Ui.column(act);
        c.setPadding(Ui.dp(20), Ui.dp(8), Ui.dp(20), Ui.dp(12));
        TextView title = Ui.label(act, Lang.s(a == Ask.WHO ? R.string.to_whom : a == Ask.AMOUNT ? R.string.how_much : R.string.enter_pin), 26, Ui.text, Ui.BOLD);
        TextView detail = Ui.label(act, "", 20, Ui.muted, Ui.PLAIN);
        c.addView(title);
        c.addView(detail, Ui.fill(Ui.WRAP, 0, 2, 0, 0));
        titles.add(title);
        details.add(detail);
        if (a == Ask.WHO) c.addView(Ui.button(act, Lang.s(R.string.contacts), false, v -> act.pickContact()), Ui.fill(Ui.WRAP, 0, 8, 0, 0));
        ScrollView s = new ScrollView(act);
        s.addView(c);
        l.addView(s, Ui.lp(Ui.MATCH, 0, 1, 0, 0, 0, 0));
        Keypad k = new Keypad(act, a == Ask.WHO ? Keypad.Kind.NUMBER : a == Ask.AMOUNT ? Keypad.Kind.AMOUNT : Keypad.Kind.PIN, Lang.s(R.string.next), x -> next());
        pads.add(k);
        l.addView(k);
        return l;
    }

    private void next() {
        int p = pager.page();
        String wrong = check(p);
        if (wrong != null) {
            pads.get(p).problem(wrong);
        } else if (p + 1 < asks.size()) {
            describe();
            pager.go(p + 1);
        } else {
            act.dial(scheme, action, asks.contains(Ask.PIN) ? pads.get(p).text() : null, name, number, amount, steps == null ? 0 : asks.size() + 1);
        }
    }

    /** Takes the answer on a page, or says what is wrong with it. */
    private String check(int p) {
        String s = pads.get(p).text();
        switch (asks.get(p)) {
            case WHO:
                String n = scheme.recipient(s);
                if (n == null) return scheme.hint.get(Lang.amharic);
                // A name only belongs to the number it came with.
                if (!n.equals(number)) name = n;
                number = n;
                return null;
            case AMOUNT:
                BigDecimal v = s.isEmpty() ? BigDecimal.ZERO : new BigDecimal(s.endsWith(".") ? s + "0" : s).stripTrailingZeros();
                if (v.signum() <= 0) return Lang.s(R.string.bad_amount);
                amount = v.scale() < 0 ? v.setScale(0) : v;
                return null;
            default:
                return null;
        }
    }

    private void describe() {
        for (int i = 0; i < asks.size(); i++) {
            String s = asks.get(i) == Ask.AMOUNT && number != null ? Lang.s(R.string.to, name)
                    : asks.get(i) == Ask.PIN && amount != null ? Lang.s(R.string.send_to, Ui.money(amount), name) : "";
            details.get(i).setText(s);
            details.get(i).setVisibility(s.isEmpty() ? View.GONE : View.VISIBLE);
        }
    }

    void picked(String typed) {
        String n = scheme.recipient(typed);
        pads.get(0).set(n != null ? n : typed.replaceAll("\\D", ""));
    }

    // ---- Sliding ----

    @Override
    public boolean ready(int page) {
        if (page + 1 >= asks.size() || check(page) != null) return false;
        describe();
        return true;
    }

    @Override public void moved(float at) { if (steps != null) steps.set(at); }

    @Override
    public void settled(int page) {
        // A PIN is not left behind on a page nobody is looking at.
        for (int i = 0; i < asks.size(); i++) if (asks.get(i) == Ask.PIN && i != page) pads.get(i).set("");
        if (steps != null) steps.name(page);
        titles.get(page).sendAccessibilityEvent(android.view.accessibility.AccessibilityEvent.TYPE_VIEW_FOCUSED);
        titles.get(page).performAccessibilityAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS, null);
    }

    @Override
    boolean onBack() {
        if (pager.page() == 0) return false;
        pager.go(pager.page() - 1);
        return true;
    }
}
