package com.github.yohannestz.cbeussd.ui;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;

import com.github.yohannestz.cbeussd.R;

import org.telegram.ui.Components.CubicBezierInterpolator;

import java.util.ArrayList;
import java.util.List;

/**
 * Screen stack with swipe-back. One number, {@link #open}, drives push, pop and the finger alike.
 * Both pages sit in GPU layers while moving, so a frame only composites two textures.
 */
final class NavStack extends FrameLayout {
    private final List<Screen> stack = new ArrayList<>();
    private final Paint scrim = new Paint();
    private final Drawable edge;
    private final int slop;
    private ValueAnimator settling;
    private float open = 1, downX, downY;
    private boolean moving, dragging;
    private VelocityTracker velocity;

    NavStack(Context c) {
        super(c);
        edge = c.getDrawable(R.drawable.menu_shadow).mutate();
        edge.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        slop = ViewConfiguration.get(c).getScaledTouchSlop();
    }

    void push(Screen s) {
        finishNow();
        stack.add(s);
        addView(s.view(), new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        if (stack.size() == 1) return;
        begin();
        apply(0);
        settle(1, Motion.ms(300));
    }

    boolean pop() {
        if (moving) return true;
        if (stack.size() < 2) return false;
        begin();
        settle(0, Motion.ms(240));
        return true;
    }

    /** Drops everything above the first page at once. For use while something else covers the app. */
    void home() {
        finishNow();
        while (stack.size() > 1) removeView(stack.remove(stack.size() - 1).view());
        current().view().setVisibility(VISIBLE);
        current().onShow();
    }

    void insets() { for (Screen s : stack) s.onInsets(); }

    Screen current() { return stack.get(stack.size() - 1); }
    int size() { return stack.size(); }
    boolean busy() { return moving; }

    private View top() { return stack.get(stack.size() - 1).view(); }
    private View under() { return stack.get(stack.size() - 2).view(); }

    private void begin() {
        moving = true;
        under().setVisibility(VISIBLE);
        stack.get(stack.size() - 2).onShow();
        top().setLayerType(LAYER_TYPE_HARDWARE, null);
        under().setLayerType(LAYER_TYPE_HARDWARE, null);
    }

    private void apply(float v) {
        open = v;
        float w = getWidth() > 0 ? getWidth() : getResources().getDisplayMetrics().widthPixels;
        top().setTranslationX(w * (1 - v));
        if (Motion.rich()) under().setTranslationX(-w * 0.25f * v);
        invalidate();
    }

    private void settle(float target, long ms) {
        ValueAnimator a = ValueAnimator.ofFloat(open, target).setDuration(ms);
        a.setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT);
        a.addUpdateListener(x -> apply((float) x.getAnimatedValue()));
        a.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator x) {
                settling = null;
                finish(target == 0);
            }
        });
        settling = a;
        a.start();
    }

    /** Skips to the end of the running transition. */
    void finishNow() { if (settling != null) settling.end(); }

    private void finish(boolean popped) {
        View top = top(), under = under();
        top.setLayerType(LAYER_TYPE_NONE, null);
        under.setLayerType(LAYER_TYPE_NONE, null);
        under.setTranslationX(0);
        if (popped) {
            removeView(top);
            stack.remove(stack.size() - 1).onClosed();
        } else {
            under.setVisibility(GONE);
        }
        open = 1;
        moving = false;
    }

    @Override
    protected boolean drawChild(Canvas c, View child, long time) {
        if (moving && stack.size() > 1 && child == top()) {
            scrim.setColor(Ui.alpha(0xFF000000, 0.2f * open));
            c.drawRect(0, 0, child.getTranslationX(), getHeight(), scrim);
            if (Motion.rich()) {
                int x = (int) child.getTranslationX();
                edge.setAlpha((int) (255 * Math.min(1, (getWidth() - x) / (float) Ui.dp(40))));
                edge.setBounds(x - edge.getIntrinsicWidth(), 0, x, getHeight());
                edge.draw(c);
            }
        }
        return super.drawChild(c, child, time);
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent e) {
        if (moving) return true;
        if (stack.size() < 2) return false;
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
            downX = e.getX();
            downY = e.getY();
        } else if (e.getActionMasked() == MotionEvent.ACTION_MOVE) {
            float dx = e.getX() - downX;
            if (dx > slop && dx > 2 * Math.abs(e.getY() - downY)) {
                        downX = e.getX();
                velocity = VelocityTracker.obtain();
                dragging = true;
                begin();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (!dragging) return moving;
        velocity.addMovement(e);
        int action = e.getActionMasked();
        if (action == MotionEvent.ACTION_MOVE) {
            apply(1 - Ui.clamp((e.getX() - downX) / getWidth()));
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            velocity.computeCurrentVelocity(1000);
            float v = velocity.getXVelocity();
            velocity.recycle();
            velocity = null;
            dragging = false;
            boolean close = action == MotionEvent.ACTION_UP && (v > Ui.dp(500) || open < 0.6f && v > -Ui.dp(300));
            settle(close ? 0 : 1, Motion.ms(220));
        }
        return true;
    }
}
