package com.example.final_project;

import android.content.pm.ActivityInfo;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;

import androidx.appcompat.app.AppCompatActivity;

public class StarshipDefense extends AppCompatActivity {

    private GameView gameView;
    private HudView hudView;
    private HudOverlay hudOverlay;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        FrameLayout root = new FrameLayout(this);

        gameView = new GameView(this);
        root.addView(gameView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        float density = getResources().getDisplayMetrics().density;
        hudView = new HudView(this);
        FrameLayout.LayoutParams hudParams = new FrameLayout.LayoutParams(
                (int) (225 * density), ViewGroup.LayoutParams.WRAP_CONTENT);   // same width as the hub
        hudParams.gravity = Gravity.TOP | Gravity.START;
        hudParams.leftMargin = (int) (8 * density);
        root.addView(hudView, hudParams);                                       // added last = drawn on top

        // Back button (same size/position as the XML version: 50dp, 21dp start, 280dp top)
        ImageButton backButton = new ImageButton(this);
        backButton.setImageResource(R.drawable.back_button);
        backButton.setScaleType(ImageView.ScaleType.CENTER_CROP);
        backButton.setBackground(null);                                         // android:background="@null"
        backButton.setContentDescription("Back");
        backButton.setOnClickListener(v -> finish());

        FrameLayout.LayoutParams backParams = new FrameLayout.LayoutParams(
                (int) (68 * density), (int) (68 * density));
        backParams.gravity = Gravity.TOP | Gravity.START;
        backParams.leftMargin = (int) (12 * density);
        backParams.topMargin = (int) (271 * density);
        root.addView(backButton, backParams);

        setContentView(root);                      // must come BEFORE anything that needs the window/views
        ImmersiveMode.enable(this);

        hudOverlay = new HudOverlay(hudView);
    }

    @Override
    protected void onResume() {
        super.onResume();
        hudOverlay.start();
    }

    @Override
    protected void onPause() {
        super.onPause();
        hudOverlay.stop();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) ImmersiveMode.enable(this);
    }
}
