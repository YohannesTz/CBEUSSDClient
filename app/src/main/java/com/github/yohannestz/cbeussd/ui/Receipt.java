package com.github.yohannestz.cbeussd.ui;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Log;
import android.view.View;

import com.github.yohannestz.cbeussd.Lang;
import com.github.yohannestz.cbeussd.R;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.util.function.Consumer;

/** Receipts as files: a picture among the photos, or the bank's PDF among the downloads. */
final class Receipt {
    static final String PDF = "application/pdf";

    /** Draws the whole receipt, also what is scrolled away. {@code done} gets null if it could not be saved. */
    static void save(Activity act, View receipt, String title, Consumer<Uri> done) {
        int head = Ui.dp(64);
        Bitmap b = Bitmap.createBitmap(receipt.getWidth(), receipt.getHeight() + head, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawColor(Ui.surface);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTypeface(Ui.BOLD);
        p.setTextSize(Ui.dp(22));
        p.setColor(Ui.text);
        c.drawText(Lang.s(R.string.app_name) + " · " + title, Ui.dp(20), Ui.dp(42), p);
        c.translate(0, head);
        receipt.draw(c);
        Context app = act.getApplicationContext();
        new Thread(() -> {
            Uri u = write(app, b);
            act.runOnUiThread(() -> { if (!act.isDestroyed()) done.accept(u); });
        }).start();
    }

    private static Uri write(Context c, Bitmap b) {
        ContentResolver r = c.getContentResolver();
        Uri u = null;
        try {
            ContentValues v = new ContentValues();
            v.put(MediaStore.Images.Media.DISPLAY_NAME, "CBE-" + System.currentTimeMillis() + ".png");
            v.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
            if (Build.VERSION.SDK_INT >= 29) v.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/CBE USSD");
            u = r.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
            if (u == null) return null;
            try (OutputStream out = r.openOutputStream(u)) {
                if (out == null || !b.compress(Bitmap.CompressFormat.PNG, 100, out)) throw new IOException("Not written");
            }
            return u;
        } catch (IOException | RuntimeException e) {
            Log.w("Receipt", "Not saved: " + e.getClass().getSimpleName());
            if (u != null) r.delete(u, null, null);
            return null;
        }
    }

    /** @return null if it could not be saved */
    static Uri savePdf(Context c, byte[] pdf, String name) {
        ContentResolver r = c.getContentResolver();
        Uri u = null;
        try {
            ContentValues v = new ContentValues();
            v.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
            v.put(MediaStore.MediaColumns.MIME_TYPE, PDF);
            if (Build.VERSION.SDK_INT >= 29) {
                v.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/CBE USSD");
                u = r.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
            } else {
                File f = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), name);
                r.delete(MediaStore.Files.getContentUri("external"), MediaStore.MediaColumns.DATA + "=?", new String[]{f.getPath()});
                v.put(MediaStore.MediaColumns.DATA, f.getPath());
                u = r.insert(MediaStore.Files.getContentUri("external"), v);
            }
            if (u == null) return null;
            try (OutputStream out = r.openOutputStream(u)) {
                if (out == null) throw new IOException("Not written");
                out.write(pdf);
            }
            return u;
        } catch (IOException | RuntimeException e) {
            Log.w("Receipt", "Not saved: " + e.getClass().getSimpleName());
            if (u != null) r.delete(u, null, null);
            return null;
        }
    }

    static void share(Activity act, Uri u) { share(act, u, "image/png"); }

    static void share(Activity act, Uri u, String type) {
        Intent i = new Intent(Intent.ACTION_SEND).setType(type).putExtra(Intent.EXTRA_STREAM, u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        i.setClipData(android.content.ClipData.newRawUri(null, u));
        act.startActivity(Intent.createChooser(i, null));
    }

    private Receipt() {}
}
