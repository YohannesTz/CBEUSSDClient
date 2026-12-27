package com.github.yohannestz.cbeussd.bank;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.github.yohannestz.cbeussd.data.Prefs;
import com.github.yohannestz.cbeussd.data.Web;

import org.json.JSONException;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.function.Consumer;

/**
 * The newest services.json known: the one inside the app, or a later signed one from the web.
 * Fetching never makes the user wait, sends nothing about them, and never goes back to an older file.
 */
public final class Schemes {
    private static final String NAME = "services.json";
    private static final long EVERY = 6 * 3_600_000L;

    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private static Services current, waiting;
    private static String waitingFile;
    private static Runnable changed = () -> {};

    /** Called on the main thread when newer services were found. */
    public static void onChange(Runnable r) { changed = r; }

    public static synchronized Services get(Context c) {
        if (current == null) current = load(c.getApplicationContext());
        return current;
    }

    private static Services load(Context c) {
        try (InputStream in = c.getAssets().open(NAME)) {
            Services best = new Services(read(in));
            File saved = new File(c.getFilesDir(), NAME);
            if (saved.exists()) {
                Services s = check(new String(Files.readAllBytes(saved.toPath()), StandardCharsets.UTF_8));
                if (s != null && s.version > best.version) best = s;
            }
            return best;
        } catch (IOException | JSONException e) {
            throw new IllegalStateException(e); // Only if the file inside the app is broken, which the tests check.
        }
    }

    private static Services check(String file) {
        String json = Signed.open(file);
        try {
            return json == null ? null : new Services(json);
        } catch (JSONException e) {
            Log.w("Schemes", "Ignored: " + e.getMessage());
            return null;
        }
    }

    public enum Outcome { UPDATED, NEWEST, FAILED }

    /** Newer services that wait for the user's yes, or null. */
    public static synchronized Services waiting() { return waiting; }

    /** Looks for newer services in the background, a few times a day at most. They are used only after the user agreed. */
    public static void refresh(Context context, boolean now) {
        Context c = context.getApplicationContext();
        long last = Prefs.time("checked"), time = System.currentTimeMillis();
        if (!now && time >= last && time - last < EVERY) return;
        new Thread(() -> {
            try {
                if (find(c)) MAIN.post(() -> changed.run()); else Prefs.time("checked", time);
            } catch (IOException e) {
                Log.i("Schemes", "Not reachable: " + e);
            }
        }).start();
    }

    /** The user said yes: gets the newest services and uses them. A running session keeps what it started with. */
    public static void sync(Context context, Consumer<Outcome> done) {
        Context c = context.getApplicationContext();
        new Thread(() -> {
            Outcome o = Outcome.FAILED;
            try {
                o = waiting() != null || find(c) ? use(c) : Outcome.NEWEST;
                Prefs.time("checked", System.currentTimeMillis());
            } catch (IOException e) {
                Log.i("Schemes", "Not synced: " + e);
            }
            Outcome result = o;
            MAIN.post(() -> done.accept(result));
        }).start();
    }

    /** Asks again after a few hours. */
    public static synchronized void later() {
        waiting = null;
        Prefs.time("checked", System.currentTimeMillis());
    }

    private static boolean find(Context c) throws IOException {
        String file = Web.text(c, NAME);
        Services s = check(file);
        int version = get(c).version;
        Log.i("Schemes", s == null ? "Refused: not signed by us, or not understood" : "Found " + s.version + ", had " + version);
        if (s == null) throw new IOException("Not usable");
        if (s.version <= version) return false;
        synchronized (Schemes.class) {
            waiting = s;
            waitingFile = file;
        }
        return true;
    }

    private static synchronized Outcome use(Context c) throws IOException {
        if (waiting == null) return Outcome.NEWEST;
        File part = new File(c.getFilesDir(), NAME + ".part");
        Files.write(part.toPath(), waitingFile.getBytes(StandardCharsets.UTF_8));
        Files.move(part.toPath(), new File(c.getFilesDir(), NAME).toPath(), StandardCopyOption.REPLACE_EXISTING);
        current = waiting;
        waiting = null;
        return Outcome.UPDATED;
    }

    private static String read(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Web.copy(in, out, done -> true);
        return out.toString("UTF-8");
    }

    private Schemes() {}
}
