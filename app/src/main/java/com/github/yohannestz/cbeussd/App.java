package com.github.yohannestz.cbeussd;

import android.app.Application;

import com.github.yohannestz.cbeussd.data.History;
import com.github.yohannestz.cbeussd.data.Prefs;

public final class App extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        Prefs.init(this);
        History.init(this);
        Lang.init(this);
    }
}
