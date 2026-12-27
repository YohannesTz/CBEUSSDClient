package com.github.yohannestz.cbeussd.ui;

import android.Manifest;
import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.Configuration;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.provider.Settings;
import android.view.View;
import android.view.ViewAnimationUtils;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;

import org.telegram.ui.Components.CubicBezierInterpolator;

import com.github.yohannestz.cbeussd.Lang;
import com.github.yohannestz.cbeussd.R;
import com.github.yohannestz.cbeussd.bank.Flow;
import com.github.yohannestz.cbeussd.bank.Result;
import com.github.yohannestz.cbeussd.bank.Scheme;
import com.github.yohannestz.cbeussd.bank.Schemes;
import com.github.yohannestz.cbeussd.data.History;
import com.github.yohannestz.cbeussd.data.People;
import com.github.yohannestz.cbeussd.data.Prefs;
import com.github.yohannestz.cbeussd.update.Updates;
import com.github.yohannestz.cbeussd.ussd.Dialer;
import com.github.yohannestz.cbeussd.ussd.Session;
import com.github.yohannestz.cbeussd.ussd.UssdService;

import java.math.BigDecimal;

/** The only activity. Everything a service needs to know is asked before dialling, because its session times out quickly. */
public final class MainActivity extends Activity {
    private static final int PHONE = 1, CONTACT = 2, PHOTOS = 3, TEXTS = 4;

    private FrameLayout root;
    private NavStack nav;
    private HomeScreen home;
    /** The home screen's tab, kept when it is rebuilt in another language or theme. */
    int tab;
    private boolean revealing, front;
    private final BroadcastReceiver installer = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            if (!Updates.answered(MainActivity.this, i) && nav.current() instanceof UpdateScreen) ((UpdateScreen) nav.current()).failed();
        }
    };

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        if (Dialer.debug(this) && getIntent().hasExtra("fake")) {
            Prefs.put("fake", getIntent().getBooleanExtra("fake", false));
            if (getIntent().hasExtra("host")) Prefs.put("host", getIntent().getStringExtra("host"));
        }
        if (!Dialer.debug(this)) getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        Motion.refresh(this);
        root = new FrameLayout(this);
        if (Build.VERSION.SDK_INT >= 30) getWindow().setDecorFitsSystemWindows(false);
        root.setOnApplyWindowInsetsListener((v, i) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                Insets bars = i.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                Ui.top = bars.top;
                Ui.navBottom = bars.bottom;
            } else {
                Ui.top = i.getSystemWindowInsetTop();
                Ui.navBottom = i.getStableInsetBottom();
            }
            nav.insets();
            return i;
        });
        build();
        setContentView(root);
        IntentFilter f = new IntentFilter(Updates.INSTALL);
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(installer, f, RECEIVER_NOT_EXPORTED); else registerReceiver(installer, f);
        UssdService.onChange(this::refresh);
        Schemes.onChange(this::offerSync);
    }

    private void build() {
        Ui.applyTheme(this);
        nav = new NavStack(this);
        nav.push(home = new HomeScreen(this));
        root.addView(nav, 0, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
        root.setBackgroundColor(Ui.surface);
        getWindow().getDecorView().setSystemUiVisibility((Ui.dark ? 0 : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR)
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    }

    private void rebuild() {
        root.removeView(nav);
        build();
    }

    // ---- What can be done ----

    Scheme service() { return Schemes.get(this).get(Prefs.text("service")); }

    void run(Scheme s, Scheme.Action a) { run(s, a, null, null, null); }

    /** Asks what the action needs, starting after what is known already. */
    void run(Scheme s, Scheme.Action a, String name, String number, BigDecimal amount) {
        if (!ready()) return;
        FlowScreen f = new FlowScreen(this, s, a, name, number, amount);
        if (f.empty()) dial(s, a, null, null, null, null, 0); else push(f);
    }

    private boolean ready() {
        if (SetupScreen.needed(this)) push(new SetupScreen(this));
        else if (Dialer.needsSim(this)) push(new SettingsScreen(this));
        else return true;
        return false;
    }

    void dial(Scheme s, Scheme.Action a, String pin, String name, String number, BigDecimal amount, int steps) {
        if (!ready()) return;
        Flow f = a.start(number, amount);
        Runnable again = () -> run(s, a, name, number, amount);
        Session.start(UssdService.get(), s.code, f, pin, new SessionView(s, f, steps), r -> ended(s, a, f, r, number, again));
    }

    private void ended(Scheme s, Scheme.Action a, Flow f, Result r, String number, Runnable again) {
        if (r != null) {
            r.service = s.id;
            r.number = number == null ? "" : number;
            r.time = System.currentTimeMillis();
            if (r.kind == Result.Kind.SENT) People.used(s.id, r.name, number);
            if (f.mayHavePaid() || r.kind == Result.Kind.BALANCE) {
                // Paid through the service's own menu: only its name is known.
                if (r.name.isEmpty()) r.name = a.name.get(Lang.amharic);
                History.add(r);
            }
        }
        nav.home();
        if (r == null) return;
        // Something unexpected may mean that the service changed its menu.
        if (r.kind != Result.Kind.SENT && r.kind != Result.Kind.BALANCE) Schemes.refresh(this, true);
        push(new ResultScreen(this, s, f, r, again));
        nav.finishNow();
    }

    // ---- Setup ----

    void askForPhone() {
        requestPermissions(new String[]{Manifest.permission.CALL_PHONE, Manifest.permission.READ_PHONE_STATE}, PHONE);
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] names, int[] results) {
        if (code == TEXTS && !mayReadTexts() && results.length > 0 && !shouldShowRequestPermissionRationale(Manifest.permission.READ_SMS)) openAppInfo();
        if (code == PHONE && !Dialer.allowed(this) && results.length > 0 && !shouldShowRequestPermissionRationale(Manifest.permission.CALL_PHONE)) openAppInfo();
        refresh();
    }

    FrameLayout root() { return root; }
    boolean inFront() { return front; }

    boolean mayReadTexts() { return checkSelfPermission(Manifest.permission.READ_SMS) == android.content.pm.PackageManager.PERMISSION_GRANTED; }
    void askForTexts() { requestPermissions(new String[]{Manifest.permission.READ_SMS}, TEXTS); }

    /** Only old phones ask for this. */
    boolean maySavePhotos() {
        if (Build.VERSION.SDK_INT >= 29 || checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) == android.content.pm.PackageManager.PERMISSION_GRANTED) return true;
        requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, PHOTOS);
        return false;
    }

    void openAccessibility() { startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); }
    void openAppInfo() { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", getPackageName(), null))); }

    void pickContact() { startActivityForResult(new Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI), CONTACT); }

    @Override
    protected void onActivityResult(int code, int result, Intent data) {
        if (code != CONTACT || data == null || data.getData() == null) return;
        try (Cursor c = getContentResolver().query(data.getData(), new String[]{ContactsContract.CommonDataKinds.Phone.NUMBER}, null, null, null)) {
            if (c == null || !c.moveToFirst()) return;
            if (nav.current() instanceof FlowScreen) ((FlowScreen) nav.current()).picked(c.getString(0));
        }
    }

    // ---- Navigation ----

    private static boolean inSession() { return UssdService.get() != null && UssdService.get().inSession(); }

    /** Asks about newer bank menus, only on a quiet home screen. */
    void offerSync() {
        root.postDelayed(() -> {
            if (Schemes.waiting() != null && nav.current() == home && !nav.busy() && !inSession() && !isDestroyed()) push(new SyncScreen(this));
        }, 400);
    }

    void push(Screen s) { nav.push(s); }
    void back() { nav.pop(); }
    private void refresh() { nav.current().onShow(); }

    @Override
    protected void onPause() {
        super.onPause();
        front = false;
    }

    @Override
    protected void onResume() {
        super.onResume();
        front = true;
        Schemes.refresh(this, false);
        // Only from the home screen: an update can wait until nobody is in the middle of something.
        if (nav.current() == home) Updates.check(this, r -> { if (nav.current() == home && !isDestroyed()) push(new UpdateScreen(this, r)); });
        offerSync();
        if (nav.current() instanceof SetupScreen || nav.current() instanceof UpdateScreen) refresh();
    }

    @Override
    public void onBackPressed() {
        if (!nav.busy() && nav.current().onBack()) return;
        if (!nav.pop()) super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        unregisterReceiver(installer);
        UssdService.onChange(() -> {});
        Schemes.onChange(() -> {});
        super.onDestroy();
    }

    // ---- Look ----

    void changeLanguage() {
        Lang.set(!Lang.amharic);
        rebuild();
    }

    /** Telegram's trick: keep a picture of the old theme underneath and reveal the rebuilt UI from the tapped spot. */
    void switchDayNight(View from) {
        if (revealing) return;
        revealing = true;
        int[] at = new int[2];
        from.getLocationInWindow(at);
        int x = at[0] + from.getWidth() / 2, y = at[1] + from.getHeight() / 2, w = root.getWidth(), h = root.getHeight();
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(b));
        ImageView before = new ImageView(this);
        before.setImageBitmap(b);
        Prefs.theme(Ui.dark ? 1 : 2);
        rebuild();
        home.turnDayNight();
        View shown = nav;
        shown.setVisibility(View.INVISIBLE);
        root.addView(before, 0, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
        shown.post(() -> {
            shown.setVisibility(View.VISIBLE);
            if (!shown.isAttachedToWindow()) return;
            Animator a = ViewAnimationUtils.createCircularReveal(shown, x, y, 0, (float) Math.hypot(Math.max(x, w - x), Math.max(y, h - y)));
            a.setDuration(Motion.ms(400));
            a.setInterpolator(CubicBezierInterpolator.EASE_BOTH);
            a.addListener(new AnimatorListenerAdapter() {
                @Override public void onAnimationEnd(Animator z) {
                    root.removeView(before);
                    revealing = false;
                }
            });
            a.start();
        });
    }

    @Override
    public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        boolean was = Ui.dark;
        Ui.applyTheme(this);
        if (was != Ui.dark) rebuild();
    }
}
