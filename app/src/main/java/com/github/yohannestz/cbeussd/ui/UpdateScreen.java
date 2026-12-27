package com.github.yohannestz.cbeussd.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.github.yohannestz.cbeussd.Lang;
import com.github.yohannestz.cbeussd.R;
import com.github.yohannestz.cbeussd.update.Release;
import com.github.yohannestz.cbeussd.update.Updates;

import java.io.File;
import java.io.IOException;

/** Offers a newer version: what is new, one big button, and a ring that fills while it downloads. */
final class UpdateScreen extends Screen implements Updates.Listener {
    private final Release release;
    private Ring ring;
    private TextView status;
    private Button go;
    private File apk;
    private boolean loading, asked, gone;

    UpdateScreen(MainActivity act, Release release) {
        super(act);
        this.release = release;
    }

    @Override
    View create() {
        LinearLayout l = Ui.column(act);
        LinearLayout c = page(l, Lang.s(R.string.update_title));
        LinearLayout.LayoutParams p = Ui.lp(120, 120, 0, 0, 12, 0, 16);
        p.gravity = Gravity.CENTER_HORIZONTAL;
        c.addView(ring = new Ring(act), p);
        TextView v = Ui.label(act, Lang.s(R.string.update_version, release.version), 26, Ui.text, Ui.BOLD);
        v.setGravity(Gravity.CENTER);
        c.addView(v);
        status = Ui.label(act, "", 19, Ui.muted, Ui.PLAIN);
        status.setGravity(Gravity.CENTER);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        c.addView(status, Ui.fill(Ui.WRAP, 0, 6, 0, 0));
        c.addView(Ui.label(act, Lang.amharic ? release.notesAm : release.notes, 20, Ui.text, Ui.PLAIN), Ui.fill(Ui.WRAP, 0, 20, 0, 0));
        go = Ui.button(act, Lang.s(R.string.update_now), true, x -> { if (apk != null) install(); else load(); });
        l.addView(go, Ui.fill(Ui.WRAP, 20, 0, 20, 0));
        l.addView(Ui.button(act, Lang.s(R.string.later), false, x -> act.back()), Ui.fill(Ui.WRAP, 20, 10, 20, 12));
        return l;
    }

    private void load() {
        if (loading) return;
        loading = true;
        go.setEnabled(false);
        go.setAlpha(0.4f);
        status.setText(Lang.s(R.string.downloading));
        Updates.download(act, release, () -> !gone, this);
    }

    @Override public void progress(float part) { ring.set(part); }

    @Override
    public void done(File file) {
        apk = file;
        ring.set(1);
        ready(Lang.s(R.string.downloaded));
        if (!gone) install();
    }

    @Override
    public void failed() {
        apk = null;
        ring.set(0);
        ready(Lang.s(R.string.update_failed));
    }

    private void ready(String s) {
        loading = false;
        go.setEnabled(true);
        go.setAlpha(1);
        status.setText(s);
    }

    private void install() {
        if (!Updates.allowed(act)) {
            asked = true;
            status.setText(Lang.s(R.string.update_allow));
            Updates.askToAllow(act);
            return;
        }
        try {
            Updates.install(act, apk);
        } catch (IOException | RuntimeException e) {
            failed();
        }
    }

    /** Back from the settings: go on if it is allowed now. */
    @Override
    void onShow() {
        if (!asked || apk == null || !Updates.allowed(act)) return;
        asked = false;
        install();
    }

    @Override
    void onClosed() {
        gone = true;
        Updates.later(release);
    }

    /** An arrow coming down, with the download around it. */
    private static final class Ring extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float part;

        Ring(Context c) {
            super(c);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        void set(float v) {
            part = v;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas c) {
            float x = getWidth() / 2f, y = getHeight() / 2f, r = x - Ui.dp(6), u = Ui.dp(18);
            paint.setStrokeWidth(Ui.dp(7));
            paint.setColor(Ui.alpha(Ui.text, 0.12f));
            c.drawCircle(x, y, r, paint);
            paint.setColor(Ui.positive);
            if (part > 0) c.drawArc(x - r, y - r, x + r, y + r, -90, 360 * part, false, paint);
            paint.setColor(Ui.text);
            c.drawLine(x, y - u, x, y + u, paint);
            c.drawLine(x, y + u, x - u * 0.8f, y + u * 0.2f, paint);
            c.drawLine(x, y + u, x + u * 0.8f, y + u * 0.2f, paint);
        }
    }
}
