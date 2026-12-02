package com.example.final_project;

import android.os.Handler;
import android.os.Looper;

/**
 * Keeps a HudView up to date from the UI thread. Reusable in any activity:
 * create it with the HudView, call start() in onResume() and stop() in onPause().
 */
public class HudOverlay {

    private static final long REFRESH_MS = 200;

    private final HudView hud;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean running = false;

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (!running) return;
            refresh();
            handler.postDelayed(this, REFRESH_MS);
        }
    };

    public HudOverlay(HudView hud) {
        this.hud = hud;

        int planetRes = R.drawable.hard;
        if ("easy".equals(GameSettings.difficulty)) planetRes = R.drawable.easy;
        else if ("normal".equals(GameSettings.difficulty)) planetRes = R.drawable.medium;
        hud.setPlanetResource(planetRes);

        refresh();
    }

    public void start() {
        if (running) return;
        running = true;
        handler.post(tick);
    }

    public void stop() {
        running = false;
        handler.removeCallbacks(tick);
    }

    private void refresh() {
        GameState gs = GameState.getInstance();
        hud.setStats(gs.shield, gs.fuel, ShipState.get().getAlienCount(),
                gs.timeRemaining, GameSettings.destinationTime);
    }
}