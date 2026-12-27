package com.github.yohannestz.cbeussd.bank;

import com.github.yohannestz.cbeussd.ussd.UssdPage;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Answers one session's screens. Screens are recognised by their words, never by their order.
 * Whatever is not recognised is shown to the user instead of being answered.
 */
public abstract class Flow {
    private final Set<String> done = new HashSet<>();
    private boolean paying;

    public abstract Step next(UssdPage p);

    /** How far the conversation got: 0 until the service answers, then counting the PIN that opens it, each of {@link #says} and the receipt. */
    public abstract int at();
    /** The steps between opening the service and the receipt. */
    public abstract List<String> says(boolean amharic);
    public abstract boolean sends();

    /** True the first time only. A screen that comes back means that something was refused, so it must not be answered the same way again. */
    final boolean once(String step) { return done.add(step); }

    /** Call right before sending a PIN that can move money. */
    public final void paying() { paying = true; }
    public final boolean mayHavePaid() { return paying; }

    /** The session ended without a last screen. */
    public Result closed() { return new Result(paying ? Result.Kind.UNKNOWN : Result.Kind.CLOSED); }
}
