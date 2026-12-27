package com.github.yohannestz.cbeussd;

import android.app.Application;

import com.github.yohannestz.cbeussd.data.Prefs;

public final class App extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        Prefs.init(this);
        Lang.init(this);
    }
}
