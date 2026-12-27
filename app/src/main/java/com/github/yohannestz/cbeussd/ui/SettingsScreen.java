package com.github.yohannestz.cbeussd.ui;

import android.app.AlertDialog;
import android.view.View;
import android.widget.LinearLayout;

import com.github.yohannestz.cbeussd.Lang;
import com.github.yohannestz.cbeussd.R;
import com.github.yohannestz.cbeussd.bank.Scheme;
import com.github.yohannestz.cbeussd.bank.Schemes;
import com.github.yohannestz.cbeussd.data.History;
import com.github.yohannestz.cbeussd.data.People;
import com.github.yohannestz.cbeussd.data.Prefs;
import com.github.yohannestz.cbeussd.ussd.Dialer;

import java.util.List;

final class SettingsScreen extends Screen {
    private LinearLayout content;

    SettingsScreen(MainActivity act) { super(act); }

    @Override
    View create() {
        LinearLayout l = Ui.column(act);
        content = page(l, Lang.s(R.string.settings));
        fill();
        return l;
    }

    private void fill() {
        content.removeAllViews();
        List<Dialer.Sim> sims = Dialer.allowed(act) ? Dialer.sims(act) : java.util.Collections.emptyList();
        if (sims.size() > 1) {
            head(R.string.sim);
            for (Dialer.Sim s : sims) add(Ui.button(act, s.name, s.id.equals(Prefs.text("sim")), v -> {
                Prefs.put("sim", s.id);
                fill();
            }));
        }
        boolean headed = false;
        for (Scheme s : Schemes.get(act).all) for (People.Person p : People.all(s.id)) {
            if (!headed) head(R.string.people);
            headed = true;
            add(Ui.tile(act, Ui.icon(act, R.drawable.msg_delete, Ui.red), Lang.s(R.string.remove_title, p.name), s.name.get(Lang.amharic) + " · " + p.number, false, v ->
                new AlertDialog.Builder(act).setMessage(Lang.s(R.string.remove, p.name)).setNegativeButton(Lang.s(R.string.no), null)
                        .setPositiveButton(Lang.s(R.string.yes), (d, w) -> { People.remove(s.id, p.number); fill(); }).show()));
        }
        if (!History.isEmpty()) {
            head(R.string.activity);
            add(Ui.button(act, Lang.s(R.string.clear_history), false, v -> new AlertDialog.Builder(act).setMessage(Lang.s(R.string.clear_history_question))
                    .setNegativeButton(Lang.s(R.string.no), null).setPositiveButton(Lang.s(R.string.yes), (d, w) -> { History.clear(); fill(); }).show()));
        }
        head(R.string.privacy);
        content.addView(Ui.label(act, Lang.s(R.string.privacy_detail) + "\n\n" + Lang.s(R.string.version, Schemes.get(act).version), 19, Ui.muted, Ui.PLAIN), Ui.fill(Ui.WRAP, 0, 8, 0, 0));
    }

    private void head(int s) { content.addView(Ui.label(act, Lang.s(s), 22, Ui.text, Ui.BOLD), Ui.fill(Ui.WRAP, 0, 16, 0, 0)); }
    private void add(View v) { content.addView(v, Ui.fill(Ui.WRAP, 0, 10, 0, 0)); }
}
