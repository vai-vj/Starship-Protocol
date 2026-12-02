package com.example.final_project;

import android.app.Activity;
import android.view.Window;

import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

/**
 * Hides the status bar and gesture/navigation bar so the app uses the whole screen.
 * The user can swipe from an edge to peek at the bars; they hide again by themselves.
 *
 * Usage in EVERY activity (menu, minigames, etc.):
 *
 *   @Override protected void onCreate(Bundle b) {
 *       super.onCreate(b);
 *       setContentView(...);
 *       ImmersiveMode.enable(this);
 *   }
 *
 *   @Override public void onWindowFocusChanged(boolean hasFocus) {
 *       super.onWindowFocusChanged(hasFocus);
 *       if (hasFocus) ImmersiveMode.enable(this);   // re-hide after dialogs / app switching
 *   }
 */
public final class ImmersiveMode {
    private ImmersiveMode() {}

    public static void enable(Activity activity) {
        Window window = activity.getWindow();
        WindowCompat.setDecorFitsSystemWindows(window, false);   // draw behind the bars
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(window, window.getDecorView());
        controller.setSystemBarsBehavior(
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
        controller.hide(WindowInsetsCompat.Type.systemBars());
    }
}