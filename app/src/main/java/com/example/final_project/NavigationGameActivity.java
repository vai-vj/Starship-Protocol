package com.example.final_project;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class NavigationGameActivity extends AppCompatActivity {

    private NavigationGameView gameView;
    private HudView hudView;
    private GameState gameState;
    /*
    private ProgressBar shieldBar;
    private ProgressBar fuelBar;

    private TextView shieldPercentText;
    private TextView fuelPercentText;
    */
    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable updateHUD = new Runnable() {
        @Override
        public void run() {
            if (gameView != null) {
                /*
                int shield = gameView.getShield();
                int fuel = gameView.getFuel();

                shieldBar.setProgress(shield);
                fuelBar.setProgress(fuel);

                shieldPercentText.setText(shield + "%");
                fuelPercentText.setText(fuel + "%");
                */
                hudView.setStats(gameState.shield, gameState.fuel, gameState.aliens,
                        gameState.timeRemaining, GameSettings.destinationTime);
            }
            handler.postDelayed(this, 100);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_navigation_game);
        ImmersiveMode.enable(this);
        gameState = GameState.getInstance();
        hudView = findViewById(R.id.hudView);
        int planetRes = R.drawable.hard;
        if ("easy".equals(GameSettings.difficulty)) planetRes = R.drawable.easy;
        else if ("normal".equals(GameSettings.difficulty)) planetRes = R.drawable.medium;
        hudView.setPlanetResource(planetRes);

        /*
        shieldBar = findViewById(R.id.shieldBar);
        fuelBar = findViewById(R.id.fuelBar);

        shieldPercentText = findViewById(R.id.txtShieldPercent);
        fuelPercentText = findViewById(R.id.txtFuelPercent);
        */
        gameView = findViewById(R.id.gameView);

        //ImageButton backButton = findViewById(R.id.btnBack);

        //backButton.setOnClickListener(v -> finish());
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.post(updateHUD);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(updateHUD);
    }
}