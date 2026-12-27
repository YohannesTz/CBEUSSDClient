package com.github.yohannestz.cbeussd.ui;

import android.content.Context;
import android.os.PowerManager;

import org.telegram.messenger.SharedConfig;

/** How much movement this phone gets, from Telegram's device performance class. Battery saver counts as a slow phone. */
final class Motion {
    private static int level;

    static void refresh(Context c) {
        SharedConfig.init(c, -1);
        level = c.getSystemService(PowerManager.class).isPowerSaveMode() ? SharedConfig.PERFORMANCE_CLASS_LOW : SharedConfig.getDevicePerformanceClass();
    }

    static boolean rich() { return level >= SharedConfig.PERFORMANCE_CLASS_AVERAGE; }
    static long ms(long v) { return rich() ? v : v * 2 / 3; }

    private Motion() {}
}
