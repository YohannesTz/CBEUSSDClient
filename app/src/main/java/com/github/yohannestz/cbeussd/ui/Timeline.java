package com.github.yohannestz.cbeussd.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.github.yohannestz.cbeussd.Lang;
import com.github.yohannestz.cbeussd.R;
import com.github.yohannestz.cbeussd.bank.Flow;
import com.github.yohannestz.cbeussd.bank.Scheme;

import java.util.ArrayList;
import java.util.List;

/** The conversation with the bank from top to bottom: what is done, what is happening, what is still to come. */
final class Timeline extends LinearLayout {
    private final List<Node> nodes = new ArrayList<>();
    private final List<TextView> texts = new ArrayList<>();
    private final List<String> names;
    private final boolean stopped;
    private final ValueAnimator clock = ValueAnimator.ofFloat(0, 1).setDuration(1300);
    private int at = -1;

    /** @param stopped the session ended at the current step */
    Timeline(Context c, Scheme scheme, Flow flow, boolean stopped) {
        super(c);
        this.stopped = stopped;
        setOrientation(VERTICAL);
        names = names(scheme, flow);
        for (int i = 0; i < names.size(); i++) {
            LinearLayout r = Ui.row(c);
            Node n = new Node(c, i == 0, i == names.size() - 1);
            r.addView(n, Ui.lp(40, Ui.MATCH, 0, 0, 0, 14, 0));
            TextView t = Ui.label(c, names.get(i), 20, Ui.muted, Ui.PLAIN);
            t.setPadding(0, Ui.dp(9), 0, Ui.dp(9));
            r.addView(t, Ui.lp(0, Ui.WRAP, 1, 0, 0, 0, 0));
            r.setMinimumHeight(Ui.dp(50));
            addView(r);
            nodes.add(n);
            texts.add(t);
        }
        clock.setRepeatCount(ValueAnimator.INFINITE);
        clock.setInterpolator(null);
        clock.addUpdateListener(a -> { if (at >= 0) nodes.get(at).pulse((float) a.getAnimatedValue()); });
        set(flow.at(), false);
    }

    private static List<String> names(Scheme scheme, Flow flow) {
        List<String> l = new ArrayList<>();
        l.add(Lang.s(R.string.step_dial, scheme.code));
        if (scheme.login != null) l.add(Lang.s(R.string.step_login));
        l.addAll(flow.says(Lang.amharic));
        if (flow.sends()) l.add(Lang.s(R.string.step_receipt));
        return l;
    }

    void set(int step, boolean animate) {
        step = Math.min(step, names.size() - 1);
        if (step == at) return;
        at = step;
        for (int i = 0; i < nodes.size(); i++) {
            nodes.get(i).set(i < at ? Node.DONE : i > at ? Node.LATER : stopped ? Node.FAILED : Node.NOW, animate);
            TextView t = texts.get(i);
            t.setTextColor(i == at ? stopped ? Ui.red : Ui.text : i < at ? Ui.text : Ui.muted);
            t.setTypeface(i == at ? Ui.BOLD : Ui.PLAIN);
            int state = i < at ? R.string.state_done : i > at ? R.string.state_later : stopped ? R.string.state_failed : R.string.state_now;
            t.setContentDescription(names.get(i) + ", " + Lang.s(state));
            t.setAccessibilityLiveRegion(i == at ? ACCESSIBILITY_LIVE_REGION_POLITE : ACCESSIBILITY_LIVE_REGION_NONE);
        }
    }

    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); if (!stopped) clock.start(); }
    @Override protected void onDetachedFromWindow() { clock.cancel(); super.onDetachedFromWindow(); }

    /** A dot on the line. */
    private static final class Node extends View {
        static final int LATER = 0, NOW = 1, DONE = 2, FAILED = 3;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path mark = new Path();
        private final boolean first, last;
        private int state;
        private float full, pulse;

        Node(Context c, boolean first, boolean last) {
            super(c);
            this.first = first;
            this.last = last;
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
        }

        void set(int s, boolean animate) {
            boolean fills = s == DONE && state != DONE;
            state = s;
            full = s == LATER || s == NOW ? 0 : 1;
            if (fills && animate) {
                ValueAnimator a = ValueAnimator.ofFloat(0, 1).setDuration(Motion.ms(300));
                a.addUpdateListener(x -> {
                    full = (float) x.getAnimatedValue();
                    invalidate();
                });
                a.start();
            }
            invalidate();
        }

        void pulse(float v) {
            pulse = v;
            invalidate();
        }

        private void line(Canvas c, float x, float from, float to, boolean strong) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Ui.dp(3));
            paint.setColor(strong ? Ui.positive : Ui.alpha(Ui.text, 0.15f));
            c.drawLine(x, from, x, to, paint);
        }

        @Override
        protected void onDraw(Canvas c) {
            float x = getWidth() / 2f, y = getHeight() / 2f, r = Ui.dp(13), gap = Ui.dp(5);
            if (!first) line(c, x, 0, y - r - gap, state != LATER);
            if (!last) {
                line(c, x, y + r + gap, getHeight(), false);
                if (state == DONE && full > 0) line(c, x, y + r + gap, Ui.lerp(y + r + gap, getHeight(), full), true);
            }
            paint.setStyle(Paint.Style.FILL);
            if (state == NOW) {
                paint.setColor(Ui.alpha(Ui.text, 0.25f * (1 - pulse)));
                c.drawCircle(x, y, r * (0.6f + 0.8f * pulse), paint);
                paint.setColor(Ui.text);
                c.drawCircle(x, y, r * 0.6f, paint);
                return;
            }
            if (state == LATER) {
                paint.setColor(Ui.alpha(Ui.text, 0.2f));
                c.drawCircle(x, y, r * 0.45f, paint);
                return;
            }
            paint.setColor(state == DONE ? Ui.positive : Ui.red);
            c.drawCircle(x, y, r * (0.6f + 0.4f * full), paint);
            float u = r * 0.42f * full;
            mark.reset();
            if (state == DONE) {
                mark.moveTo(x - u, y + u * 0.05f);
                mark.lineTo(x - u * 0.25f, y + u * 0.75f);
                mark.lineTo(x + u, y - u * 0.7f);
            } else {
                mark.moveTo(x - u * 0.8f, y - u * 0.8f);
                mark.lineTo(x + u * 0.8f, y + u * 0.8f);
                mark.moveTo(x + u * 0.8f, y - u * 0.8f);
                mark.lineTo(x - u * 0.8f, y + u * 0.8f);
            }
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Ui.dp(2.6f));
            paint.setColor(Ui.surface);
            c.drawPath(mark, paint);
        }
    }
}
