package com.github.yohannestz.cbeussd.update;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.Log;

import com.github.yohannestz.cbeussd.data.Prefs;
import com.github.yohannestz.cbeussd.data.Web;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.DigestOutputStream;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.function.Consumer;

/**
 * Finds a newer version, downloads it and hands it to Android's installer, which asks the user.
 * Failing to check stays silent: it must never get in the way of the bank.
 */
public final class Updates {
    public static final String INSTALL = "com.github.yohannestz.cbeussd.INSTALL";
    private static final long DAY = 24 * 3_600_000L;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    public interface Listener {
        void progress(float part);
        void done(File apk);
        void failed();
    }

    /** Every time the app opens: it is one tiny file. After "Later" that version stays quiet for a day, but not a newer one. */
    public static void check(Context context, Consumer<Release> found) {
        Context c = context.getApplicationContext();
        new Thread(() -> {
            try {
                Release r = Release.open(Web.text(c, "app.json"));
                Log.i("Updates", r == null ? "Refused: not signed by us" : "Newest is " + r.version);
                if (r == null) return;
                long ago = System.currentTimeMillis() - Prefs.time("later");
                boolean quiet = r.code <= Prefs.time("laterCode") && ago >= 0 && ago < DAY;
                if (r.code > installed(c) && !quiet) MAIN.post(() -> found.accept(r));
            } catch (IOException e) {
                Log.i("Updates", "Not reachable: " + e);
            }
        }).start();
    }

    public static void later(Release r) {
        Prefs.time("later", System.currentTimeMillis());
        Prefs.time("laterCode", r.code);
    }

    @SuppressWarnings("deprecation")
    private static long code(PackageInfo p) { return Build.VERSION.SDK_INT >= 28 ? p.getLongVersionCode() : p.versionCode; }

    private static long installed(Context c) {
        try {
            return code(c.getPackageManager().getPackageInfo(c.getPackageName(), 0));
        } catch (PackageManager.NameNotFoundException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Downloads and checks the APK. {@code wanted} is asked now and then whether to go on. */
    public static void download(Context context, Release r, java.util.function.BooleanSupplier wanted, Listener l) {
        Context c = context.getApplicationContext();
        new Thread(() -> {
            File apk = new File(c.getCacheDir(), "update.apk");
            try {
                MessageDigest sum = MessageDigest.getInstance("SHA-256");
                long[] shown = {0};
                try (OutputStream out = new DigestOutputStream(new FileOutputStream(apk), sum)) {
                    Web.get(r.url, out, done -> {
                        if (System.currentTimeMillis() - shown[0] > 40) {
                            shown[0] = System.currentTimeMillis();
                            MAIN.post(() -> l.progress(Math.min(1, done / (float) r.size)));
                        }
                        return done <= r.size && wanted.getAsBoolean();
                    });
                }
                StringBuilder hex = new StringBuilder();
                for (byte b : sum.digest()) hex.append(String.format("%02x", b));
                PackageInfo p = c.getPackageManager().getPackageArchiveInfo(apk.getPath(), 0);
                if (!hex.toString().equals(r.sha256) || p == null || !p.packageName.equals(c.getPackageName()) || code(p) <= installed(c)) throw new IOException("Not the published file");
                MAIN.post(() -> l.done(apk));
            } catch (IOException | GeneralSecurityException e) {
                Log.i("Updates", "Download: " + e);
                apk.delete();
                MAIN.post(l::failed);
            }
        }).start();
    }

    public static boolean allowed(Context c) { return c.getPackageManager().canRequestPackageInstalls(); }

    public static void askToAllow(Activity a) {
        a.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.fromParts("package", a.getPackageName(), null)));
    }

    /** Android refuses an APK that is not signed like this one. Its answer comes back as an {@link #INSTALL} broadcast. */
    public static void install(Activity a, File apk) throws IOException {
        PackageInstaller installer = a.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams p = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        p.setAppPackageName(a.getPackageName());
        int id = installer.createSession(p);
        try (PackageInstaller.Session s = installer.openSession(id)) {
            try (InputStream in = new FileInputStream(apk); OutputStream out = s.openWrite("app", 0, apk.length())) {
                Web.copy(in, out, done -> true);
                s.fsync(out);
            }
            Intent back = new Intent(INSTALL).setPackage(a.getPackageName());
            int flags = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0);
            s.commit(PendingIntent.getBroadcast(a, id, back, flags).getIntentSender());
        }
    }

    /** @return false if the update can't be installed */
    @SuppressWarnings("deprecation")
    public static boolean answered(Activity a, Intent i) {
        int status = i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
        Log.i("Updates", "Installer: " + status + " " + i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE));
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            a.startActivity((Intent) i.getParcelableExtra(Intent.EXTRA_INTENT));
            return true;
        }
        return status == PackageInstaller.STATUS_SUCCESS || status == PackageInstaller.STATUS_FAILURE_ABORTED;
    }

    private Updates() {}
}
