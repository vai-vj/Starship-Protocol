package com.example.final_project;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class GameEndActivity extends AppCompatActivity {

    private TextView textViewWinLose;
    private TextView textViewEndReason;
    private ImageButton buttonRestart;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_game_end);
        ImmersiveMode.enable(this);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        //Music
        GameAudio.stopMusic();

        textViewWinLose = findViewById(R.id.textViewWinLose);
        textViewEndReason = findViewById(R.id.textViewEndReason);
        buttonRestart = findViewById(R.id.buttonRestartGame);

        // Retrieve final game results
        Intent intent = getIntent();

        boolean won = intent.getBooleanExtra("WON", false);
        String reason = intent.getStringExtra("END_REASON");

        int finalShield = intent.getIntExtra("FINAL_SHIELD", 0);
        int finalFuel = intent.getIntExtra("FINAL_FUEL", 0);
        int finalAliens = intent.getIntExtra("FINAL_ALIENS", 0);

        // Display win or lose message
        if (won) {
            textViewWinLose.setText("YOU WON!");
            textViewWinLose.setTextColor(Color.GREEN);
            GameAudio.playSfx(GameAudio.Sfx.GAME_WIN, 1.5f);
        }
        else {
            textViewWinLose.setText("YOU LOST!");
            textViewWinLose.setTextColor(Color.RED);
            GameAudio.playSfx(GameAudio.Sfx.GAME_OVER, 2f);
        }

        // Display ending reason
        textViewEndReason.setText(reason);

        // Restart game
        buttonRestart.setOnClickListener(v -> {
            // Reset global game state
            GameState.getInstance().resetGame();
            ShipState.get().reset();

            // Currently returns to MainActivity --> CHANGE TO MAIN MENU!!!
            //############################################################
            // vvvvvvvvvvvvvvvvvvvvvvvvvvvvvvvvvvvvvvvvvvvvvvvvvvvvvvvvvvv
            Intent restartIntent = new Intent(GameEndActivity.this, MainTitleActivity.class);

            restartIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);

            startActivity(restartIntent);
            finish();
        });
    }
}