package com.github.yohannestz.cbeussd;

import android.content.Context;
import android.content.res.Configuration;
import android.content.res.Resources;

import com.github.yohannestz.cbeussd.data.Prefs;

import java.util.Locale;

/** The app's own language, whatever the phone is set to. Starts in Amharic. */
public final class Lang {
    private static Context app;
    private static Resources res;
    public static boolean amharic;

    static void init(Context c) {
        app = c;
        set(Prefs.on("amharic"));
    }

    public static void set(boolean am) {
        amharic = am;
        Prefs.put("amharic", am);
        Configuration c = new Configuration(app.getResources().getConfiguration());
        c.setLocale(am ? new Locale("am") : Locale.ENGLISH);
        res = app.createConfigurationContext(c).getResources();
    }

    public static String s(int id, Object... args) { return args.length == 0 ? res.getString(id) : res.getString(id, args); }

    private Lang() {}
}
