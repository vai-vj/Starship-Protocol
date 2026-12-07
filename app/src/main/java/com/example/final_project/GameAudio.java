package com.example.final_project;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.SoundPool;
import android.os.Bundle;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;


public final class GameAudio {

    private static final String TAG = "GameAudio";

    public enum Music {
        MENU("main_menu"),     // res/raw/main_menu.mp3
        NORMAL("normal"),      // res/raw/normal.mp3
        HARD("hard");          // res/raw/hard.mp3

        final String rawName;
        Music(String rawName) { this.rawName = rawName; }
    }

    public enum Sfx {
        GAME_OVER("game_over"),
        GAME_WIN("game_win"),
        TASK_COMPLETE("task_complete"),
        MATH_COMPLETE("vote_timer"),
        MATH_WRONG("card_deny"),
        ALARM("alarm_sabotage"),
        CLICK("click"),
        START("start"),
        LASER("fire"),
        CRASH("hit3"),
        DEFEAT1("hit1"),
        DEFEAT2("hit2"),
        REFUEL("refuel")
        ;

        final String rawName;
        Sfx(String rawName) { this.rawName = rawName; }
    }

    private static Context appContext;
    private static boolean initialized = false;

    private static MediaPlayer musicPlayer;
    private static Music currentMusic = null;

    private static boolean soundEnabled = true;
    private static boolean appInForeground = true;
    private static int startedActivities = 0;

    private static SoundPool soundPool;
    private static final Map<Sfx, Integer> sfxIds = new EnumMap<>(Sfx.class);
    private static final Set<Integer> loadedSfx = ConcurrentHashMap.newKeySet();

    private GameAudio() {}

    public static synchronized void init(Application app) {
        if (initialized) return;
        initialized = true;
        appContext = app.getApplicationContext();

        // ---- sound effects ----
        AudioAttributes attrs = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        soundPool = new SoundPool.Builder().setMaxStreams(8).setAudioAttributes(attrs).build();
        soundPool.setOnLoadCompleteListener((sp, sampleId, status) -> {
            if (status == 0) loadedSfx.add(sampleId);
        });
        for (Sfx s : Sfx.values()) {
            int res = rawId(s.rawName);
            if (res == 0) {
                continue;
            }
            sfxIds.put(s, soundPool.load(appContext, res, 1));
        }

        // pause music when the whole app is in the background
        app.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
            @Override public void onActivityStarted(Activity a) {
                startedActivities++;
                appInForeground = true;
                updateMusicState();
            }
            @Override public void onActivityStopped(Activity a) {
                startedActivities--;
                if (startedActivities <= 0) {
                    startedActivities = 0;
                    appInForeground = false;
                    updateMusicState();
                }
            }
            @Override public void onActivityCreated(Activity a, Bundle b) {}
            @Override public void onActivityResumed(Activity a) {}
            @Override public void onActivityPaused(Activity a) {}
            @Override public void onActivitySaveInstanceState(Activity a, Bundle b) {}
            @Override public void onActivityDestroyed(Activity a) {}
        });
    }
    public static synchronized void playMusic(Music track) {
        if (!initialized) return;
        if (track == currentMusic && musicPlayer != null) {
            updateMusicState();
            return;
        }
        releaseMusicPlayer();
        currentMusic = track;
        if (track == null) return;

        int res = rawId(track.rawName);
        if (res == 0) {
            return;
        }
        musicPlayer = MediaPlayer.create(appContext, res);
        if (musicPlayer == null) {
            return;
        }
        musicPlayer.setLooping(true);
        updateMusicState();
    }

    //main menu
    public static void playMenuMusic() {
        playMusic(Music.MENU);
        musicPlayer.setVolume(0.5f, 0.5f);
    }

    // In-game music for the current difficulty:
    public static void playGameMusic() {
        if ("hard".equals(GameSettings.difficulty)) playMusic(Music.HARD);
        else playMusic(Music.NORMAL);
        musicPlayer.setVolume(0.05f, 0.05f);
    }

    public static synchronized void stopMusic() {
        currentMusic = null;
        releaseMusicPlayer();
    }

    // SFX
    public static void playSfx(Sfx sfx) { playSfx(sfx, 1f); }

    // volume 0.0 - 1.0
    public static void playSfx(Sfx sfx, float volume) {
        if (!initialized || !soundEnabled || soundPool == null) return;
        Integer id = sfxIds.get(sfx);
        if (id == null || !loadedSfx.contains(id)) return;     // missing or not finished loading
        soundPool.play(id, volume, volume, 1, 0, 1f);
    }

    public static synchronized void setSoundEnabled(boolean enabled) {
        soundEnabled = enabled;
        updateMusicState();
    }

    public static boolean isSoundEnabled() { return soundEnabled; }

    private static synchronized void updateMusicState() {
        if (musicPlayer == null) return;
        boolean shouldPlay = soundEnabled && appInForeground;
        try {
            if (shouldPlay && !musicPlayer.isPlaying()) musicPlayer.start();
            else if (!shouldPlay && musicPlayer.isPlaying()) musicPlayer.pause();
        } catch (IllegalStateException e) {
        }
    }

    private static void releaseMusicPlayer() {
        if (musicPlayer != null) {
            try { musicPlayer.stop(); } catch (IllegalStateException ignored) {}
            musicPlayer.release();
            musicPlayer = null;
        }
    }

    private static int rawId(String name) {
        return appContext.getResources().getIdentifier(name, "raw", appContext.getPackageName());
    }
}
