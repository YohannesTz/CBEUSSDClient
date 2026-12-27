package com.github.yohannestz.cbeussd.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.github.yohannestz.cbeussd.Lang;
import com.github.yohannestz.cbeussd.R;

import java.util.function.IntConsumer;

/** Tab names with a line that follows the pages. */
final class Tabs extends LinearLayout {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float at;

    Tabs(Context c, String[] names, IntConsumer open) {
        super(c);
        setWillNotDraw(false);
        for (int i = 0; i < names.length; i++) {
            int n = i;
            TextView t = Ui.label(c, names[i], 20, Ui.text, Ui.BOLD);
            t.setGravity(Gravity.CENTER);
            t.setMinHeight(Ui.dp(56));
            t.setBackground(Ui.ripple(Ui.surface, 12));
            t.setOnClickListener(v -> open.accept(n));
            addView(t, Ui.lp(0, Ui.MATCH, 1, 0, 0, 0, 0));
        }
        name(0);
        move(0);
    }

    void name(int page) {
        for (int i = 0; i < getChildCount(); i++) {
            TextView t = (TextView) getChildAt(i);
            t.setSelected(i == page);
            t.setContentDescription(Lang.s(R.string.tab, t.getText(), i + 1, getChildCount()));
        }
    }

    void move(float v) {
        at = v;
        for (int i = 0; i < getChildCount(); i++) ((TextView) getChildAt(i)).setTextColor(Math.abs(i - v) < 0.5f ? Ui.text : Ui.muted);
        invalidate();
    }

    @Override
    protected void dispatchDraw(Canvas c) {
        super.dispatchDraw(c);
        float w = getWidth() / (float) getChildCount(), h = getHeight(), r = Ui.dp(2);
        paint.setColor(Ui.alpha(Ui.text, 0.12f));
        c.drawRect(0, h - Ui.dp(1), getWidth(), h, paint);
        paint.setColor(Ui.text);
        c.drawRoundRect(w * at + Ui.dp(24), h - Ui.dp(4), w * (at + 1) - Ui.dp(24), h + r, r, r, paint);
    }
}
