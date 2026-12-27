package com.github.yohannestz.cbeussd.ui;

import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.github.yohannestz.cbeussd.Lang;
import com.github.yohannestz.cbeussd.R;
import com.github.yohannestz.cbeussd.bank.Schemes;

/** "Do you want to sync the bank menus?" Shown when newer ones were found, or opened from the settings. */
final class SyncScreen extends Screen {
    private final boolean found = Schemes.waiting() != null;
    private TextView title, detail;
    private Button go, close;
    private boolean finished;

    SyncScreen(MainActivity act) { super(act); }

    @Override
    View create() {
        LinearLayout l = Ui.column(act);
        LinearLayout c = page(l, Lang.s(R.string.sync_head));
        LinearLayout.LayoutParams p = Ui.lp(120, 120, 0, 0, 12, 0, 16);
        p.gravity = Gravity.CENTER_HORIZONTAL;
        View icon = Ui.icon(act, R.drawable.ic_sync, Ui.text);
        icon.setBackground(Ui.round(Ui.fill, 60));
        c.addView(icon, p);
        title = Ui.label(act, Lang.s(R.string.sync_question), 26, Ui.text, Ui.BOLD);
        title.setGravity(Gravity.CENTER);
        title.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        c.addView(title);
        detail = Ui.label(act, Lang.s(found ? R.string.sync_found : R.string.sync_detail), 20, Ui.muted, Ui.PLAIN);
        detail.setGravity(Gravity.CENTER);
        c.addView(detail, Ui.fill(Ui.WRAP, 0, 10, 0, 0));
        go = Ui.button(act, Lang.s(R.string.sync), true, v -> sync());
        l.addView(go, Ui.fill(Ui.WRAP, 20, 0, 20, 0));
        close = Ui.button(act, Lang.s(R.string.later), false, v -> act.back());
        l.addView(close, Ui.fill(Ui.WRAP, 20, 10, 20, 12));
        return l;
    }

    private void sync() {
        go.setEnabled(false);
        go.setAlpha(0.4f);
        title.setText(Lang.s(R.string.syncing));
        detail.setText("");
        Schemes.sync(act, o -> {
            finished = o != Schemes.Outcome.FAILED;
            title.setText(Lang.s(o == Schemes.Outcome.UPDATED ? R.string.synced : finished ? R.string.sync_newest : R.string.sync_failed));
            detail.setText(finished ? Lang.s(R.string.version, Schemes.get(act).version) : Lang.s(R.string.sync_failed_detail));
            go.setEnabled(true);
            go.setAlpha(1);
            go.setVisibility(finished ? View.GONE : View.VISIBLE);
            close.setText(Lang.s(finished ? R.string.done : R.string.later));
        });
    }

    @Override
    void onClosed() { if (!finished) Schemes.later(); }
}
