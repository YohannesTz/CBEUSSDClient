package com.github.yohannestz.cbeussd.data;

import android.content.Context;
import android.content.SharedPreferences;

public final class Prefs {
    private static SharedPreferences prefs;

    public static void init(Context c) { prefs = c.getSharedPreferences("settings", Context.MODE_PRIVATE); }

    public static boolean bool(String key) { return prefs.getBoolean(key, false); }
    /** For settings that start switched on. */
    public static boolean on(String key) { return prefs.getBoolean(key, true); }
    public static void put(String key, boolean v) { prefs.edit().putBoolean(key, v).apply(); }
    public static String text(String key) { return prefs.getString(key, ""); }
    public static void put(String key, String v) { prefs.edit().putString(key, v).apply(); }
    public static long time(String key) { return prefs.getLong(key, 0); }
    public static void time(String key, long v) { prefs.edit().putLong(key, v).apply(); }
    /** 0 follow the phone, 1 light, 2 dark. */
    public static int theme() { return prefs.getInt("theme", 0); }
    public static void theme(int v) { prefs.edit().putInt("theme", v).apply(); }

    private Prefs() {}
}
