package com.github.yohannestz.cbeussd.ui;

import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;

/** A page. Lighter than a Fragment: a view and a few callbacks. */
abstract class Screen {
    final MainActivity act;
    private View view;

    Screen(MainActivity act) { this.act = act; }

    final View view() {
        if (view == null) {
            view = create();
            view.setBackgroundColor(Ui.surface);
            view.setClickable(true);
            onInsets();
        }
        return view;
    }

    abstract View create();
    void onInsets() { view.setPadding(0, Ui.top, 0, Ui.navBottom); }
    /** Back on top after another page closed. */
    void onShow() {}

    /** Closed by the user. */
    void onClosed() {}
    /** True if the back button was used up inside this page. */
    boolean onBack() { return false; }

    /** A back arrow and a title. */
    final void bar(LinearLayout into, String title) {
        LinearLayout bar = Ui.row(act);
        bar.addView(Ui.back(act, v -> act.onBackPressed()), Ui.lp(56, 56, 0, 4, 0, 0, 0));
        android.widget.TextView t = Ui.label(act, title, 24, Ui.text, Ui.BOLD);
        if (android.os.Build.VERSION.SDK_INT >= 28) t.setAccessibilityHeading(true);
        bar.addView(t, Ui.lp(0, Ui.WRAP, 1, 4, 0, 16, 0));
        into.addView(bar, Ui.fill(Ui.WRAP, 0, 4, 0, 4));
    }

    /** The bar, with the content scrolling below. */
    final LinearLayout page(LinearLayout into, String title) {
        bar(into, title);
        LinearLayout content = Ui.column(act);
        content.setPadding(Ui.dp(20), Ui.dp(8), Ui.dp(20), Ui.dp(20));
        ScrollView s = new ScrollView(act);
        s.addView(content);
        into.addView(s, Ui.lp(Ui.MATCH, 0, 1, 0, 0, 0, 0));
        return content;
    }
}
