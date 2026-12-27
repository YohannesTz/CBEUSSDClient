package com.github.yohannestz.cbeussd.data;

import android.content.Context;

import com.github.yohannestz.cbeussd.ussd.Dialer;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** Plain downloads. Requests say nothing about the user or the phone. */
public final class Web {
    private static final String HOST = "https://yohannestz.github.io/CBEUSSDClient/";
    private static final int TEXT_LIMIT = 256 * 1024;

    public interface Progress {
        /** @return false to stop */
        boolean at(long done);
    }

    /** A small text file from our own page. */
    public static String text(Context c, String name) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        String host = Dialer.debug(c) && !Prefs.text("host").isEmpty() ? Prefs.text("host") : HOST;
        get(host + name, out, done -> done <= TEXT_LIMIT);
        return out.toString("UTF-8");
    }

    public static void get(String url, OutputStream out, Progress progress) throws IOException {
        HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
        h.setConnectTimeout(10_000);
        h.setReadTimeout(20_000);
        h.setRequestProperty("User-Agent", "ussd");
        try (InputStream in = h.getInputStream()) {
            if (h.getResponseCode() != 200) throw new IOException("HTTP " + h.getResponseCode());
            copy(in, out, progress);
        } finally {
            h.disconnect();
        }
    }

    public static void copy(InputStream in, OutputStream out, Progress progress) throws IOException {
        byte[] b = new byte[16 * 1024];
        long done = 0;
        for (int n; (n = in.read(b)) > 0; ) {
            out.write(b, 0, n);
            if (!progress.at(done += n)) throw new IOException("Stopped");
        }
    }

    private Web() {}
}
