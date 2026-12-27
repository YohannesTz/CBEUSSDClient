package com.github.yohannestz.cbeussd.ui;

import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.github.yohannestz.cbeussd.Lang;
import com.github.yohannestz.cbeussd.R;
import com.github.yohannestz.cbeussd.bank.Scheme;
import com.github.yohannestz.cbeussd.bank.Schemes;
import com.github.yohannestz.cbeussd.data.People;
import com.github.yohannestz.cbeussd.data.Prefs;

import java.util.Collections;
import java.util.List;

/** The first page: what can be done, and beside it what was done. */
final class HomeScreen extends Screen implements Pager.Listener {
    private LinearLayout content;
    private Tabs tabs;
    private Pager pager;
    private ActivityPage activity;
    private TextView title;
    private DayNightDrawable dayNight;

    HomeScreen(MainActivity act) { super(act); }

    @Override
    View create() {
        LinearLayout l = Ui.column(act);
        LinearLayout bar = Ui.row(act);
        title = Ui.label(act, "", 28, Ui.text, Ui.BOLD);
        bar.addView(title, Ui.lp(0, Ui.WRAP, 1, 0, 0, 8, 0));
        bar.addView(Ui.button(act, Lang.s(R.string.other_language), false, v -> act.changeLanguage()), Ui.lp(Ui.WRAP, Ui.WRAP, 0, 0, 0, 4, 0));
        ImageView theme = Ui.icon(act, R.drawable.msg_settings, Ui.text, Lang.s(Ui.dark ? R.string.to_light : R.string.to_dark), v -> act.switchDayNight(v));
        dayNight = new DayNightDrawable(Ui.text, Ui.dark);
        dayNight.setNight(Ui.dark);
        theme.setImageDrawable(dayNight);
        bar.addView(theme, Ui.lp(56, 56, 0, 0, 0, 0, 0));
        l.addView(bar, Ui.fill(Ui.WRAP, 20, 8, 8, 8));

        content = Ui.column(act);
        content.setPadding(Ui.dp(20), Ui.dp(4), Ui.dp(20), Ui.dp(20));
        ScrollView s = new ScrollView(act);
        s.addView(content);
        tabs = new Tabs(act, new String[]{Lang.s(R.string.home), Lang.s(R.string.activity)}, i -> { if (i != pager.page()) pager.go(i); });
        l.addView(tabs, Ui.fill(56, 0, 0, 0, 8));
        pager = new Pager(act, this);
        pager.addView(s, Ui.MATCH, Ui.MATCH);
        pager.addView(activity = new ActivityPage(act), Ui.MATCH, Ui.MATCH);
        l.addView(pager, Ui.lp(Ui.MATCH, 0, 1, 0, 0, 0, 0));
        pager.start(act.tab);
        tabs.name(act.tab);
        onShow();
        return l;
    }

    private static int icon(String name) {
        switch (name) {
            case "card": return R.drawable.msg_payment_card;
            case "person": return R.drawable.msg_contacts;
            case "clock": return R.drawable.msg_recent;
            default: return R.drawable.msg_data;
        }
    }

    @Override public boolean ready(int page) { return true; }
    @Override public void moved(float at) { tabs.move(at); }

    @Override
    public void settled(int page) {
        act.tab = page;
        tabs.name(page);
    }

    @Override
    boolean onBack() {
        if (pager.page() == 0) return false;
        pager.go(0);
        return true;
    }

    void turnDayNight() {
        dayNight.setNight(!Ui.dark);
        dayNight.animateTo(Ui.dark);
    }

    @Override
    void onShow() {
        activity.refresh();
        List<Scheme> all = Schemes.get(act).all;
        Scheme now = act.service();
        title.setText(all.size() > 1 ? Lang.s(R.string.app_name) : now.name.get(Lang.amharic));
        content.removeAllViews();
        for (int i = 0; all.size() > 1 && i < all.size(); i += 2) {
            LinearLayout r = Ui.row(act);
            for (int j = i; j < i + 2; j++) r.addView(j < all.size() ? choice(all.get(j), all.get(j) == now) : new View(act), Ui.lp(0, Ui.WRAP, 1, j == i ? 0 : 6, 0, j == i ? 6 : 0, 0));
            add(r, 12);
        }
        for (Scheme.Action a : now.actions) {
            add(Ui.tile(act, Ui.icon(act, icon(a.icon), a.big ? Ui.onAccent : Ui.text), a.name.get(Lang.amharic), a.detail == null ? null : a.detail.get(Lang.amharic), a.big, v -> act.run(now, a)), 12);
        }
        List<People.Person> people = now.find(Scheme.Kind.SEND) == null ? Collections.emptyList() : People.all(now.id);
        if (!people.isEmpty()) add(Ui.label(act, Lang.s(R.string.send_again), 22, Ui.text, Ui.BOLD), 16);
        for (People.Person p : people) add(Ui.tile(act, Ui.avatar(act, p.name), p.name, p.number, false, v -> act.run(now, now.find(Scheme.Kind.SEND), p.name, p.number, null)), 12);
        content.addView(Ui.tile(act, Ui.icon(act, R.drawable.msg_settings, Ui.text), Lang.s(R.string.settings), null, false, v -> act.push(new SettingsScreen(act))), Ui.fill(Ui.WRAP, 0, 16, 0, 0));
    }

    private void add(View v, int below) { content.addView(v, Ui.fill(Ui.WRAP, 0, 0, 0, below)); }

    private View choice(Scheme s, boolean chosen) {
        View v = Ui.button(act, (chosen ? "✓ " : "") + s.name.get(Lang.amharic), false, x -> {
            Prefs.put("service", s.id);
            onShow();
        });
        v.setContentDescription(s.name.get(Lang.amharic));
        v.setSelected(chosen);
        if (chosen) {
            android.graphics.drawable.GradientDrawable d = Ui.round(Ui.fill, 12);
            d.setStroke(Ui.dp(3), Ui.text);
            v.setBackground(d);
        }
        return v;
    }
}
