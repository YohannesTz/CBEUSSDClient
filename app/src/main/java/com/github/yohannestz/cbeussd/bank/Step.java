package com.github.yohannestz.cbeussd.bank;

import com.github.yohannestz.cbeussd.ussd.UssdPage;

/** What to do about a USSD screen. */
public final class Step {
    public enum Kind {
        /** Send {@link #text} without asking. */ REPLY,
        /** Needs the PIN that opens the menu. */ LOGIN,
        /** Money moves once the PIN is sent. */ PAY,
        /** Let the user pick one of the options. */ CHOOSE,
        /** Show the screen as it is and let the user answer. */ SHOW,
        /** Finished. */ DONE
    }

    public final Kind kind;
    public final String text;
    /** The PIN was already asked for once, so the last one was probably wrong. */
    public final boolean again;
    public final UssdPage page;
    public final Payment payment;
    public final Result result;

    private Step(Kind kind, String text, boolean again, UssdPage page, Payment payment, Result result) {
        this.kind = kind;
        this.text = text;
        this.again = again;
        this.page = page;
        this.payment = payment;
        this.result = result;
    }

    static Step reply(String text) { return new Step(Kind.REPLY, text, false, null, null, null); }
    static Step login(boolean again) { return new Step(Kind.LOGIN, null, again, null, null, null); }
    static Step pay(Payment p, boolean again) { return new Step(Kind.PAY, null, again, null, p, null); }
    static Step choose(UssdPage p) { return new Step(Kind.CHOOSE, null, false, p, null, null); }
    static Step show(UssdPage p) { return new Step(Kind.SHOW, null, false, p, null, null); }
    static Step done(Result r) { return new Step(Kind.DONE, null, false, null, null, r); }
}
