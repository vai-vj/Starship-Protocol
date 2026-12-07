package com.example.final_project;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageButton;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class MainTitleActivity extends AppCompatActivity {

    private ImageButton btnEasy;
    private ImageButton btnMedium;
    private ImageButton btnHard;

    private ImageButton btnSound;
    private ImageButton btnHaptic;

    private boolean soundEnabled = true;
    private boolean hapticEnabled = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);

        setContentView(R.layout.activity_main_title);
        ImmersiveMode.enable(this);

        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main),
                (v, insets) -> {
                    Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());

                    v.setPadding(
                            systemBars.left,
                            systemBars.top,
                            systemBars.right,
                            systemBars.bottom
                    );

                    return insets;
                });

        GameAudio.playMenuMusic();

        btnEasy = findViewById(R.id.btnEasy);
        btnMedium = findViewById(R.id.btnMedium);
        btnHard = findViewById(R.id.btnHard);

        btnEasy.setOnClickListener(v -> startEasyGame());
        btnMedium.setOnClickListener(v -> startMediumGame());
        btnHard.setOnClickListener(v -> startHardGame());

        btnSound = findViewById(R.id.btnSound);
        btnHaptic = findViewById(R.id.btnHaptic);

        if (GameAudio.isSoundEnabled()) {
            btnSound.setImageResource(R.drawable.ic_sound_on);
        } else {
            btnSound.setImageResource(R.drawable.ic_sound_off);
        }
        btnHaptic.setImageResource(R.drawable.ic_haptic_on);

        btnSound.setOnClickListener(v -> {
            soundEnabled = !soundEnabled;
            GameAudio.setSoundEnabled(!GameAudio.isSoundEnabled());

            if (GameAudio.isSoundEnabled()) {
                btnSound.setImageResource(R.drawable.ic_sound_on);
            } else {
                btnSound.setImageResource(R.drawable.ic_sound_off);
            }
        });

        btnHaptic.setOnClickListener(v -> {
            hapticEnabled = !hapticEnabled;

            if (hapticEnabled) {
                btnHaptic.setImageResource(R.drawable.ic_haptic_on);
            } else {
                btnHaptic.setImageResource(R.drawable.ic_haptic_off);
            }
        });
    }

    protected void onResume(Bundle savedInstanceState) {
        super.onResume();
        GameAudio.playMenuMusic();

        if (GameAudio.isSoundEnabled()) {
            btnSound.setImageResource(R.drawable.ic_sound_on);
        } else {
            btnSound.setImageResource(R.drawable.ic_sound_off);
        }
    }

    private void startEasyGame() {
        GameAudio.playSfx(GameAudio.Sfx.START, 0.25f);
        GameSettings.setEasy();

        GameState.getInstance().resetGame();
        ShipState.get().reset();

        Intent intent = new Intent(MainTitleActivity.this, MainActivity.class);

        startActivity(intent);

        finish();
    }

    private void startMediumGame() {
        GameAudio.playSfx(GameAudio.Sfx.START, 0.25f);
        GameSettings.setNormal();

        GameState.getInstance().resetGame();
        ShipState.get().reset();

        Intent intent = new Intent(MainTitleActivity.this, MainActivity.class);

        startActivity(intent);

        finish();
    }

    private void startHardGame() {
        GameAudio.playSfx(GameAudio.Sfx.START, 0.25f);
        GameSettings.setHard();

        GameState.getInstance().resetGame();
        ShipState.get().reset();

        Intent intent = new Intent(MainTitleActivity.this, MainActivity.class);

        startActivity(intent);

        finish();
    }
}