package com.github.yohannestz.cbeussd.ussd;

import android.os.Bundle;
import android.view.accessibility.AccessibilityNodeInfo;

import java.util.ArrayList;
import java.util.List;

/** The phone's own USSD dialog, read and answered through accessibility. */
final class UssdDialog {
    final int window;
    final String text;
    final AccessibilityNodeInfo input;
    private final List<AccessibilityNodeInfo> buttons = new ArrayList<>();

    private AccessibilityNodeInfo field;
    private String message;
    private final StringBuilder all = new StringBuilder();

    private UssdDialog(AccessibilityNodeInfo root) {
        window = root.getWindowId();
        read(root);
        input = field;
        text = (message != null ? message : all.toString()).trim();
    }

    /** @return null if this is not a USSD message, for example while the phone still shows "USSD code running" */
    static UssdDialog of(AccessibilityNodeInfo root) {
        UssdDialog d = new UssdDialog(root);
        return d.buttons.isEmpty() || d.text.isEmpty() ? null : d;
    }

    private void read(AccessibilityNodeInfo n) {
        if (n == null || !n.isVisibleToUser()) return;
        String type = String.valueOf(n.getClassName()), id = String.valueOf(n.getViewIdResourceName());
        if (n.isEditable()) {
            field = n;
            return;
        }
        CharSequence s = n.getText();
        if (type.endsWith("Button")) {
            buttons.add(n);
        } else if (s != null && s.length() > 0) {
            if (id.endsWith(":id/message")) message = s.toString();
            all.append(s).append('\n');
        }
        for (int i = 0; i < n.getChildCount(); i++) read(n.getChild(i));
    }

    private AccessibilityNodeInfo button(String id) {
        for (AccessibilityNodeInfo b : buttons) if (id.equals(b.getViewIdResourceName())) return b;
        return null;
    }

    boolean empty() {
        CharSequence s = input == null ? null : input.getText();
        return s == null || s.length() == 0 || input.isShowingHintText();
    }

    boolean reply(String answer) {
        if (input == null) return false;
        Bundle b = new Bundle();
        b.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, answer);
        if (!input.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, b)) return false;
        AccessibilityNodeInfo send = button("android:id/button1");
        return (send != null ? send : buttons.get(buttons.size() - 1)).performAction(AccessibilityNodeInfo.ACTION_CLICK);
    }

    /** Presses Cancel, or OK on the last message. */
    void close() {
        AccessibilityNodeInfo cancel = button("android:id/button2");
        (cancel != null ? cancel : buttons.get(0)).performAction(AccessibilityNodeInfo.ACTION_CLICK);
    }
}
