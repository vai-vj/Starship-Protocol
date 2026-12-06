package com.example.final_project;

import android.app.Application;

// Runs once when the app process starts, before any activity.
public class GameApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        GameAudio.init(this);
    }
}
