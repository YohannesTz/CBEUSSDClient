package com.github.yohannestz.cbeussd.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

import com.github.yohannestz.cbeussd.Lang;
import com.github.yohannestz.cbeussd.R;

/** How far along the user is: one bar per step, filling as the pages slide. */
final class Steps extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int count;
    private float at;

    Steps(Context c, int count, int at) {
        super(c);
        this.count = count;
        set(at);
        name(at);
    }

    void set(float at) {
        this.at = at;
        invalidate();
    }

    void name(int step) { setContentDescription(Lang.s(R.string.step, step + 1, count)); }

    @Override
    protected void onDraw(Canvas c) {
        float gap = Ui.dp(6), w = (getWidth() - gap * (count - 1)) / count, h = getHeight(), r = h / 2;
        for (int i = 0; i < count; i++) {
            float x = i * (w + gap), full = Ui.clamp(at + 1 - i);
            paint.setColor(Ui.alpha(Ui.text, 0.15f));
            c.drawRoundRect(x, 0, x + w, h, r, r, paint);
            if (full == 0) continue;
            paint.setColor(Ui.text);
            c.drawRoundRect(x, 0, x + Math.max(h, w * full), h, r, r, paint);
        }
    }
}
