package com.github.yohannestz.cbeussd.data;

import android.content.Context;
import android.database.Cursor;
import android.provider.Telephony;

import com.github.yohannestz.cbeussd.bank.Result;
import com.github.yohannestz.cbeussd.bank.Scheme;

/** Finds the bank's text about one payment. No other sender's texts are read, and nothing is kept. */
public final class Texts {
    private static final long BEFORE = 5 * 60_000L, AFTER = 24 * 3_600_000L;

    /** @return the link to the receipt from the text that came closest to the payment, or null */
    public static String receiptLink(Context c, Scheme s, Result r) {
        String best = null;
        long nearest = Long.MAX_VALUE;
        try (Cursor q = c.getContentResolver().query(Telephony.Sms.Inbox.CONTENT_URI, new String[]{Telephony.Sms.DATE, Telephony.Sms.BODY},
                Telephony.Sms.ADDRESS + "=? AND " + Telephony.Sms.DATE + " BETWEEN ? AND ?",
                new String[]{s.sms, String.valueOf(r.time - BEFORE), String.valueOf(r.time + AFTER)}, null)) {
            while (q != null && q.moveToNext()) {
                String link = q.isNull(1) ? null : s.receiptLink(q.getString(1), r);
                long away = Math.abs(q.getLong(0) - r.time);
                if (link == null || away >= nearest) continue;
                nearest = away;
                best = link;
            }
        }
        return best;
    }

    private Texts() {}
}
