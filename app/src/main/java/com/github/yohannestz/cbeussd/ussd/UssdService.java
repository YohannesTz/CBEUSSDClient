package com.github.yohannestz.cbeussd.ussd;

import android.accessibilityservice.AccessibilityService;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;

/** Does nothing until the user starts something in this app, so USSD codes dialled elsewhere are left alone. */
public final class UssdService extends AccessibilityService {
    private static UssdService running;
    private static Runnable changed = () -> {};
    Session session;
    /** Until when the answer to a question nobody waits for any more is still expected. */
    private long unwanted;

    public boolean inSession() { return session != null; }
    public static UssdService get() { return running; }
    public static void onChange(Runnable r) { changed = r; }

    @Override
    protected void onServiceConnected() {
        running = this;
        changed.run();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent e) {
        if (session != null) {
            session.look();
        } else if (SystemClock.uptimeMillis() < unwanted) {
            UssdDialog d = find();
            if (d == null) return;
            unwanted = 0;
            d.close();
        }
    }

    /** Closes the next USSD dialog, which would otherwise pop up over the app after its session is over. */
    void closeNext(long ms) { unwanted = SystemClock.uptimeMillis() + ms; }

    @Override public void onInterrupt() {}

    @Override
    public void onDestroy() {
        if (session != null) session.lost();
        if (running == this) running = null;
        changed.run();
        super.onDestroy();
    }

    UssdDialog find() {
        for (AccessibilityWindowInfo w : getWindows()) {
            AccessibilityNodeInfo root = w.getRoot();
            if (root == null || !watched(root.getPackageName())) continue;
            UssdDialog d = UssdDialog.of(root);
            if (d != null) return d;
        }
        return null;
    }

    private boolean watched(CharSequence name) {
        for (String p : getServiceInfo().packageNames) if (p.contentEquals(name == null ? "" : name)) return true;
        return false;
    }
}
