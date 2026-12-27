package com.github.yohannestz.cbeussd.ui;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;

import org.telegram.ui.Components.CubicBezierInterpolator;

/** Pages side by side. One number, {@link #at}, drives the finger and the buttons alike; only the pages in sight are drawn. */
final class Pager extends FrameLayout {
    interface Listener {
        /** Whether the page may be left towards the next one. */
        boolean ready(int page);
        void moved(float at);
        void settled(int page);
    }

    private final Listener listener;
    private final int slop;
    private ValueAnimator settling;
    private VelocityTracker velocity;
    private float at, from, downX, downY;
    private int page;
    private boolean dragging;

    Pager(Context c, Listener listener) {
        super(c);
        this.listener = listener;
        slop = ViewConfiguration.get(c).getScaledTouchSlop();
    }

    int page() { return page; }

    void start(int first) {
        page = first;
        apply(first);
    }

    void go(int to) {
        if (settling != null) settling.end();
        layers(LAYER_TYPE_HARDWARE);
        page = to;
        ValueAnimator a = ValueAnimator.ofFloat(at, to).setDuration(Motion.ms(320));
        a.setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT);
        a.addUpdateListener(x -> apply((float) x.getAnimatedValue()));
        a.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator x) {
                settling = null;
                layers(LAYER_TYPE_NONE);
                listener.settled(page);
            }
        });
        settling = a;
        a.start();
    }

    private void layers(int type) { for (int i = 0; i < getChildCount(); i++) getChildAt(i).setLayerType(type, null); }

    private void apply(float v) {
        at = v;
        for (int i = 0; i < getChildCount(); i++) {
            View c = getChildAt(i);
            boolean seen = Math.abs(i - v) < 1;
            c.setVisibility(seen ? VISIBLE : INVISIBLE);
            if (seen) c.setTranslationX((i - v) * getWidth());
        }
        listener.moved(v);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        super.onSizeChanged(w, h, oldW, oldH);
        apply(at);
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent e) {
        if (settling != null) return true;
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
            downX = e.getX();
            downY = e.getY();
            // On the first page a swipe goes back to the screen before.
            if (page > 0) getParent().requestDisallowInterceptTouchEvent(true);
        } else if (e.getActionMasked() == MotionEvent.ACTION_MOVE) {
            float dx = e.getX() - downX;
            if (Math.abs(dx) < slop || Math.abs(dx) < 2 * Math.abs(e.getY() - downY)) return false;
            if (dx > 0 ? page == 0 : page == getChildCount() - 1 || !listener.ready(page)) return false;
            getParent().requestDisallowInterceptTouchEvent(true);
            downX = e.getX();
            from = at;
            velocity = VelocityTracker.obtain();
            dragging = true;
            layers(LAYER_TYPE_HARDWARE);
            return true;
        }
        return false;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (!dragging) return settling != null;
        velocity.addMovement(e);
        int action = e.getActionMasked();
        if (action == MotionEvent.ACTION_MOVE) {
            float max = Math.min(getChildCount() - 1, listener.ready(page) ? page + 1 : page);
            apply(Math.max(Math.max(0, page - 1), Math.min(max, from - (e.getX() - downX) / getWidth())));
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            velocity.computeCurrentVelocity(1000);
            float v = velocity.getXVelocity();
            velocity.recycle();
            velocity = null;
            dragging = false;
            int to = page;
            if (action == MotionEvent.ACTION_UP) {
                if (at < page && (v > Ui.dp(500) || at < page - 0.4f && v > -Ui.dp(300))) to = page - 1;
                if (at > page && (v < -Ui.dp(500) || at > page + 0.4f && v < Ui.dp(300))) to = page + 1;
            }
            go(to);
        }
        return true;
    }
}
