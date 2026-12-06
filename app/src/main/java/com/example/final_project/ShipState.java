package com.example.final_project;

import android.os.SystemClock;
import java.util.Random;
/**
 * Instead of running a timer that only works while an Activity is open, the alien
 * count is computed from elapsed time whenever someone asks for it. That means it
 * keeps "increasing" while the minigame is closed.
 * The hub can call ShipState.get().getAlienCount() whenever it needs to apply shield damage.
 */
public final class ShipState {
    private static final ShipState INSTANCE = new ShipState();
    public static ShipState get() { return INSTANCE; }
    private final Random random = new Random();
    private ShipState() {}

    // Settings to tweak:
    // (easy)   With 20s spawn rate, it takes 5 minutes to reach the cap.
    // (medium) With 16s spawn rate, it takes 4 minutes to reach the cap.
    // (hard)   With 12s spawn rate, it takes 3 minutes to reach the cap.
    private long alienSpawnRateMs = GameSettings.alienSpawnRateMs;
    private int alienCap = GameSettings.alienCap;
    private int alienCount = 0;
    private long lastSpawnMs = SystemClock.elapsedRealtime();

    public synchronized int getAlienCount() {
        tick();
        return alienCount;
    }

    public synchronized void alienKilled() {
        tick();
        int choice = random.nextInt(3);
        switch (choice) {
            case 0:
                GameAudio.playSfx(GameAudio.Sfx.DEFEAT1, 1f);
            case 1:
                GameAudio.playSfx(GameAudio.Sfx.DEFEAT2, 1f);
            case 2:
                GameAudio.playSfx(GameAudio.Sfx.CRASH, 1f);
            default:
                GameAudio.playSfx(GameAudio.Sfx.DEFEAT1, 1f);
        }
        if (alienCount > 0) alienCount--;
    }

    private void tick() {
        long now = SystemClock.elapsedRealtime();
        if (alienCount >= alienCap) {
            lastSpawnMs = now;
            return;
        }
        long elapsed = now - lastSpawnMs;
        if (elapsed >= alienSpawnRateMs) {
            int add = (int) (elapsed / alienSpawnRateMs);
            alienCount = Math.min(alienCap, alienCount + add);
            lastSpawnMs += add * alienSpawnRateMs;
        }
    }

    public void reset() {
        alienCount = 0;
        lastSpawnMs = SystemClock.elapsedRealtime();
    }
}
