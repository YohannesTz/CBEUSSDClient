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

/**
 * The newest services.json known: the one inside the app, or a later signed one from the web.
 * Fetching never makes the user wait, sends nothing about them, and never goes back to an older file.
 */
public final class Schemes {
    private static final String NAME = "services.json";
    private static final long EVERY = 6 * 3_600_000L;

    private static Services current;
    private static Runnable changed = () -> {};

    /** Called on the main thread when newer services arrived. */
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

    /** Looks for newer services in the background, a few times a day at most. A running session keeps what it started with. */
    public static void refresh(Context context, boolean now) {
        Context c = context.getApplicationContext();
        long last = Prefs.time("checked"), time = System.currentTimeMillis();
        if (!now && time >= last && time - last < EVERY) return;
        new Thread(() -> {
            try {
                String file = Web.text(c, NAME);
                Prefs.time("checked", time);
                Services s = check(file);
                int version = get(c).version;
                Log.i("Schemes", s == null ? "Refused: not signed by us, or not understood" : "Found " + s.version + ", had " + version);
                if (s == null || s.version <= version) return;
                File part = new File(c.getFilesDir(), NAME + ".part");
                Files.write(part.toPath(), file.getBytes(StandardCharsets.UTF_8));
                Files.move(part.toPath(), new File(c.getFilesDir(), NAME).toPath(), StandardCopyOption.REPLACE_EXISTING);
                synchronized (Schemes.class) { current = s; }
                new Handler(Looper.getMainLooper()).post(() -> changed.run());
            } catch (IOException e) {
                Log.i("Schemes", "Not reachable: " + e);
            }
        }).start();
    }

    private static String read(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Web.copy(in, out, done -> true);
        return out.toString("UTF-8");
    }

    private Schemes() {}
}
