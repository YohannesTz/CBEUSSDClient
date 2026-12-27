package com.github.yohannestz.cbeussd.ui;

import android.text.format.DateUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import com.github.yohannestz.cbeussd.Lang;
import com.github.yohannestz.cbeussd.R;
import com.github.yohannestz.cbeussd.bank.Result;
import com.github.yohannestz.cbeussd.bank.Scheme;
import com.github.yohannestz.cbeussd.data.History;
import com.github.yohannestz.cbeussd.data.People;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** People to send to again, everything sent with this app by day, and what the bank listed at the last balance check. */
final class ActivityPage extends FrameLayout {
    private final MainActivity act;
    private final TextView empty;
    private final Rows rows = new Rows();
    /** A String is a heading, a Result a payment, a String[] a line of the bank's own list, a Person someone to send to again, MORE the rest of them. */
    private final List<Object> items = new ArrayList<>();
    private static final int FEW = 3;
    private static final Object MORE = new Object();
    private boolean everyone;

    ActivityPage(MainActivity act) {
        super(act);
        this.act = act;
        ListView list = new ListView(act);
        list.setDivider(null);
        list.setSelector(android.R.color.transparent);
        list.setClipToPadding(false);
        list.setPadding(Ui.dp(20), Ui.dp(4), Ui.dp(20), Ui.dp(20));
        list.setAdapter(rows);
        addView(list);
        empty = Ui.label(act, Lang.s(R.string.no_history), 21, Ui.muted, Ui.PLAIN);
        empty.setGravity(Gravity.CENTER);
        empty.setPadding(Ui.dp(32), 0, Ui.dp(32), Ui.dp(80));
        addView(empty, new LayoutParams(Ui.MATCH, Ui.MATCH));
    }

    void refresh() {
        items.clear();
        List<People.Person> people = act.service().find(Scheme.Kind.SEND) == null ? new ArrayList<>() : People.all(act.service().id);
        if (!people.isEmpty()) items.add(Lang.s(R.string.send_again));
        boolean few = !everyone && people.size() > FEW + 1;
        items.addAll(few ? people.subList(0, FEW) : people);
        if (few) items.add(MORE);
        Result bank = null;
        String day = null;
        for (Result r : History.of(act.service().id)) {
            if (r.kind == Result.Kind.BALANCE) {
                bank = r;
                continue;
            }
            String d = day(r.time);
            if (!d.equals(day)) items.add(day = d);
            items.add(r);
        }
        if (bank != null && !bank.transactions.isEmpty()) {
            items.add(Lang.s(R.string.bank_list, day(bank.time) + " " + clock(bank.time)));
            items.addAll(bank.transactions);
        }
        empty.setVisibility(items.isEmpty() ? VISIBLE : GONE);
        rows.notifyDataSetChanged();
    }

    static String clock(long t) { return new SimpleDateFormat("h:mm a", Locale.ENGLISH).format(new Date(t)); }

    /** For receipts, which are also read on other days. */
    static String date(long t) { return new SimpleDateFormat("dd/MM/yyyy h:mm a", Locale.ENGLISH).format(new Date(t)); }

    static String day(long t) {
        if (DateUtils.isToday(t)) return Lang.s(R.string.today);
        if (DateUtils.isToday(t + DateUtils.DAY_IN_MILLIS)) return Lang.s(R.string.yesterday);
        return new SimpleDateFormat("dd/MM/yyyy", Locale.ENGLISH).format(new Date(t));
    }

    private static String money(String s) { return Ui.money(new BigDecimal(s.replace(",", ""))); }

    private final class Rows extends BaseAdapter {
        @Override public int getCount() { return items.size(); }
        @Override public Object getItem(int i) { return items.get(i); }
        @Override public long getItemId(int i) { return i; }
        @Override public int getViewTypeCount() { return 4; }
        @Override public int getItemViewType(int i) { return items.get(i) instanceof String ? 0 : items.get(i) instanceof Result ? 1 : items.get(i) instanceof String[] ? 2 : 3; }
        @Override public boolean areAllItemsEnabled() { return false; }
        @Override public boolean isEnabled(int i) { return false; } // Rows have their own clicks.

        @Override
        public View getView(int i, View v, ViewGroup parent) {
            Object o = items.get(i);
            if (o instanceof String) {
                TextView t = v != null ? (TextView) v : Ui.label(act, "", 20, Ui.text, Ui.BOLD);
                t.setPadding(0, Ui.dp(18), 0, Ui.dp(4));
                t.setText((String) o);
                if (android.os.Build.VERSION.SDK_INT >= 28) t.setAccessibilityHeading(true);
                return t;
            }
            if (o == MORE) return below(Ui.button(act, Lang.s(R.string.everyone), false, x -> {
                everyone = true;
                refresh();
            }));
            if (o instanceof People.Person) {
                People.Person p = (People.Person) o;
                Scheme s = act.service();
                return below(Ui.tile(act, Ui.avatar(act, p.name), p.name, p.number, false, x -> act.run(s, s.find(Scheme.Kind.SEND), p.name, p.number, null)));
            }
            Row r = v != null ? (Row) v : new Row(o instanceof Result);
            if (o instanceof Result) r.payment((Result) o); else r.bank((String[]) o);
            return r;
        }
    }

    private View below(View v) {
        LinearLayout l = Ui.column(act);
        l.addView(v, Ui.fill(Ui.WRAP, 0, 8, 0, 0));
        return l;
    }

    private final class Row extends LinearLayout {
        private final TextView avatar, name, detail, amount;
        private final LinearLayout box = Ui.row(act);

        Row(boolean payment) {
            super(act);
            box.setMinimumHeight(Ui.dp(payment ? 80 : 56));
            avatar = Ui.avatar(act, "");
            if (payment) box.addView(avatar, Ui.lp(48, 48, 0, 0, 0, 14, 0));
            LinearLayout words = Ui.column(act);
            name = Ui.label(act, "", 20, Ui.text, payment ? Ui.BOLD : Ui.PLAIN);
            detail = Ui.label(act, "", 17, Ui.muted, Ui.PLAIN);
            words.addView(name);
            if (payment) words.addView(detail);
            box.addView(words, Ui.lp(0, Ui.WRAP, 1, 0, 0, 10, 0));
            amount = Ui.label(act, "", 20, Ui.text, Ui.BOLD);
            box.addView(amount);
            if (payment) {
                box.setPadding(Ui.dp(14), Ui.dp(10), Ui.dp(14), Ui.dp(10));
                box.setBackground(Ui.ripple(Ui.fill, 12));
            }
            addView(box, Ui.fill(Ui.WRAP, 0, payment ? 8 : 0, 0, 0));
        }

        void payment(Result r) {
            boolean sent = r.kind == Result.Kind.SENT;
            avatar.setText(sent && !r.name.isEmpty() ? r.name.substring(0, 1).toUpperCase(Locale.ROOT) : "?");
            avatar.setBackground(Ui.round(sent ? Ui.avatarColor(r.name) : 0xFFB35A12, 24));
            name.setText(r.name);
            detail.setText(clock(r.time) + (!sent ? " · " + Lang.s(R.string.unsure) : r.reference.isEmpty() ? "" : " · " + r.reference));
            amount.setText(r.amount.isEmpty() ? "" : "− " + money(r.amount));
            box.setContentDescription(r.name + ", " + amount.getText() + ", " + detail.getText());
            box.setOnClickListener(v -> act.push(new ResultScreen(act, act.service(), null, r, again(r))));
        }

        private Runnable again(Result r) {
            Scheme s = act.service();
            Scheme.Action send = s.find(Scheme.Kind.SEND);
            return send == null || r.number.isEmpty() || r.kind != Result.Kind.SENT ? null : () -> act.run(s, send, r.name, r.number, null);
        }

        void bank(String[] t) {
            boolean in = t[0].startsWith("+");
            name.setText(t[1]);
            amount.setText((in ? "+ " : "− ") + money(t[0].substring(1)));
            amount.setTextColor(in ? Ui.positive : Ui.text);
        }
    }
}
