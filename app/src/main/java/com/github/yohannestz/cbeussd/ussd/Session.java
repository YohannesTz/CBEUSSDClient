package com.github.yohannestz.cbeussd.ussd;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.telephony.PhoneStateListener;
import android.telephony.TelephonyManager;
import android.util.Log;

import com.github.yohannestz.cbeussd.bank.Flow;
import com.github.yohannestz.cbeussd.bank.Result;
import com.github.yohannestz.cbeussd.bank.Step;

import java.util.function.Consumer;

/** One USSD conversation: dials, lets the {@link Flow} answer, and asks the user through a {@link Screen} drawn over the phone's dialogs. */
@SuppressWarnings("deprecation") // PhoneStateListener is the only one that works on every version from 8.0
public final class Session {
    /** Covers the phone's dialogs for as long as the session lasts. */
    public interface Screen {
        void open(UssdService service, Session session);
        void busy();
        void ask(Step step);
        /** {@link Flow#at} may have changed. */
        void progress();
        /** The network gave no answer, and the code is dialled once more. */
        void again();
        void close();
    }

    /** PAUSE lets the user follow along, and leaves the network a breath between answers. DIAL is longer than phones take to report a failed call. */
    private static final long ANSWER = 40_000, DIAL = 75_000, SAME = 4_000, PAUSE = 700, REDIAL = 2_000;

    private final UssdService service;
    private final Flow flow;
    private final Screen screen;
    private final Consumer<Result> end;
    private final Handler main = new Handler(Looper.getMainLooper());
    private String pin;
    private UssdDialog seen;
    private boolean waiting = true, over, redialled;
    private String code;
    private long since;
    private int missing;
    private TelephonyManager phone;

    private final BroadcastReceiver home = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { stop(); }
    };
    private final PhoneStateListener calls = new PhoneStateListener() {
        @Override public void onCallStateChanged(int state, String number) { if (state == TelephonyManager.CALL_STATE_RINGING) stop(); }
    };
    private final Runnable tick = this::tick;

    /**
     * @param pin opens the bank's menu; used once and forgotten
     * @param end gets null if the user stopped before any money could move
     */
    public static void start(UssdService service, String code, Flow flow, String pin, Screen screen, Consumer<Result> end) {
        if (service.session != null) return;
        Session s = service.session = new Session(service, flow, pin, screen, end);
        service.closeNext(0);
        s.begin(code);
    }

    private Session(UssdService service, Flow flow, String pin, Screen screen, Consumer<Result> end) {
        this.service = service;
        this.flow = flow;
        this.pin = pin;
        this.screen = screen;
        this.end = end;
    }

    private void begin(String code) {
        this.code = code;
        screen.open(service, this);
        screen.busy();
        IntentFilter f = new IntentFilter(Intent.ACTION_CLOSE_SYSTEM_DIALOGS);
        if (Build.VERSION.SDK_INT >= 33) service.registerReceiver(home, f, Context.RECEIVER_NOT_EXPORTED); else service.registerReceiver(home, f);
        phone = service.getSystemService(TelephonyManager.class);
        phone.listen(calls, PhoneStateListener.LISTEN_CALL_STATE);
        since = SystemClock.uptimeMillis();
        main.postDelayed(tick, 1000);
        Dialer.dial(service, code);
    }

    /** Called whenever the phone app's windows change. */
    void look() {
        if (over) return;
        UssdDialog d = service.find();
        if (d == null) return;
        boolean same = seen != null && d.window == seen.window && d.text.equals(seen.text);
        // Some phones reuse one dialog. The same words with an emptied field are a new question.
        if (same && !(waiting && d.input != null && d.empty() && SystemClock.uptimeMillis() - since > SAME)) return;
        seen = d;
        waiting = false;
        missing = 0;
        Step s = flow.next(new UssdPage(d.text, d.input != null));
        // Which step, but never what was on the screen.
        Log.i("Session", "Step " + flow.at() + ": " + s.kind);
        if (flow.at() == 0 && !redialled && s.kind == Step.Kind.DONE && s.result.kind == Result.Kind.CLOSED) {
            redial(d);
            return;
        }
        screen.progress();
        answer(s);
    }

    /** Networks sometimes refuse a call soon after another one. Nothing was answered yet, not even the PIN, so one more try is safe. */
    private void redial(UssdDialog failed) {
        Log.i("Session", "Dialling again");
        redialled = waiting = true;
        since = SystemClock.uptimeMillis();
        screen.again();
        failed.close();
        main.postDelayed(() -> {
            if (over) return;
            since = SystemClock.uptimeMillis();
            Dialer.dial(service, code);
        }, REDIAL);
    }

    private void answer(Step s) {
        switch (s.kind) {
            case REPLY: later(s.text); break;
            case LOGIN:
                String p = pin;
                pin = null;
                // A PIN is never sent twice: three wrong ones lock the account.
                if (p != null && !s.again) later(p); else screen.ask(s);
                break;
            case DONE: finish(s.result); break;
            default: screen.ask(s);
        }
    }

    private void later(String text) {
        UssdDialog asked = seen;
        main.postDelayed(() -> { if (seen == asked) reply(text); }, PAUSE);
    }

    public void reply(String text) {
        if (over || waiting) return;
        waiting = true;
        since = SystemClock.uptimeMillis();
        screen.busy();
        UssdDialog now = service.find();
        if (now == null || !now.text.equals(seen.text) || !now.reply(text)) lost();
    }

    /** Sends a PIN after which money can move. */
    public void pay(String pin) {
        if (over || waiting) return;
        flow.paying();
        reply(pin);
    }

    private void tick() {
        if (over) return;
        look();
        if (over) return;
        if (waiting) {
            if (SystemClock.uptimeMillis() - since > (flow.at() == 0 ? DIAL : ANSWER)) lost();
        } else if (service.find() != null) {
            missing = 0;
        } else if (++missing >= 3) {
            lost();
        }
        main.postDelayed(tick, 1000);
    }

    void lost() { finish(flow.closed()); }

    /** The user, the home button or an incoming call ended it. */
    public void stop() { finish(flow.mayHavePaid() ? flow.closed() : null); }

    private void finish(Result r) {
        if (over) return;
        over = true;
        Log.i("Session", "Ended at step " + flow.at() + ": " + (r == null ? "stopped" : r.kind));
        pin = null;
        main.removeCallbacks(tick);
        service.unregisterReceiver(home);
        phone.listen(calls, PhoneStateListener.LISTEN_NONE);
        end.accept(r);
        closeDialogs(waiting ? 14 : 8, waiting);
    }

    /**
     * Uncovers the screen only after the phone's dialog is gone.
     * @param coming an answer is still on its way: give it a moment, and leave a late one to the service
     */
    private void closeDialogs(int tries, boolean coming) {
        UssdDialog d = service.find();
        if (tries > 0 && (d != null || coming)) {
            if (d != null) d.close();
            main.postDelayed(() -> closeDialogs(tries - 1, coming && d == null), 150);
            return;
        }
        if (coming) service.closeNext(ANSWER);
        service.session = null;
        screen.close();
    }
}
