package com.github.yohannestz.cbeussd.bank;

import java.util.ArrayList;
import java.util.List;

/** How a session ended. */
public final class Result {
    public enum Kind {
        BALANCE, SENT,
        /** The bank's own words, neither known to be good nor bad. */ MESSAGE,
        /** Ended before any money could move. */ CLOSED,
        /** Ended after the PIN for a payment was sent, without an answer. */ UNKNOWN,
        /** The bank's screen did not match what was asked for, so nothing was confirmed. */ MISMATCH
    }

    public final Kind kind;
    public String message = "", name = "", account = "", amount = "", total = "", reference = "";
    /** Filled in by the app: which service, what the user typed as the recipient, and when. */
    public String service = "", number = "";
    public long time;
    /** Newest first: signed amount and day/month, as the bank writes them. */
    public final List<String[]> transactions = new ArrayList<>();

    public Result(Kind kind) { this.kind = kind; }

    static Result message(String text) {
        Result r = new Result(Kind.MESSAGE);
        r.message = text;
        return r;
    }
}
