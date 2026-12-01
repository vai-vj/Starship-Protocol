package com.example.final_project;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private GameState gameState;
    private EmergencyManager emergencyManager;
    private MathQuestion mathQuestion;
    private ShipState shipState;
    private int alienAttackTimer = 0;


    private View emergencyPanel;
    private View mathPanel;
    private View emergencyRedOverlay;

    private TextView textViewTimer;
    private TextView textViewShield;
    private TextView textViewFuel;
    private TextView textViewAliens;
    private TextView textViewEmergency;

    private TextView textViewOxygenCode;
    private EditText oxygenCodeInput;
    private Button buttonOxygenSubmit;

    private TextView textViewMathQuestion;
    private EditText mathAnswerInput;
    private Button buttonMathSubmit;
    private TextView textViewMathFeedback;
    private Button buttonCloseMath;

    private Button buttonFire;
    private Button buttonDefenseGame;
    private Button buttonFuelGame;
    private Button buttonMathRepair;

    // GAME LOOP
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean gameLoopRunning = false;

    private int fuelTimer = 0;
    private int emergencyDelayRemaining = 0;
    private boolean oxygenDisplayPhase = false;
    private boolean oxygenMemorizationPhase = false;
    private boolean oxygenInputPhase = false;
    private long fireHoldStartTime = 0;
    private boolean fireButtonHeld = false;
    private boolean gameEndLaunched = false;

    private boolean hubVisible = false;
    private boolean emergencyPending = false;



    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Retrieve existing game classes
        gameState = GameState.getInstance();
        emergencyManager = new EmergencyManager();
        mathQuestion = new MathQuestion();

        // Connect XML components
        emergencyPanel = findViewById(R.id.emergencyPanel);
        mathPanel = findViewById(R.id.mathPanel);
        emergencyRedOverlay = findViewById(R.id.emergencyRedOverlay);
        textViewTimer = findViewById(R.id.textViewTimer);
        textViewShield = findViewById(R.id.textViewShield);
        textViewFuel = findViewById(R.id.textViewFuel);
        textViewAliens = findViewById(R.id.textViewAliens);
        textViewEmergency = findViewById(R.id.textViewEmergency);
        textViewOxygenCode = findViewById(R.id.textViewOxygenCode);
        oxygenCodeInput = findViewById(R.id.oxygenCodeInput);
        buttonOxygenSubmit = findViewById(R.id.buttonOxygenSubmit);
        textViewMathQuestion = findViewById(R.id.textViewMathQuestion);
        mathAnswerInput = findViewById(R.id.mathAnswerInput);
        textViewMathFeedback = findViewById(R.id.textViewMathFeedback);
        buttonCloseMath = findViewById(R.id.buttonCloseMath);
        buttonMathSubmit = findViewById(R.id.buttonSubmitMath);
        buttonFire = findViewById(R.id.buttonFire);
        buttonDefenseGame = findViewById(R.id.buttonDefenseGame);
        buttonFuelGame = findViewById(R.id.buttonFuelGame);
        buttonMathRepair = findViewById(R.id.buttonMathRepair);

        shipState = ShipState.get();

        // Oxygen code submission
        buttonOxygenSubmit.setOnClickListener(v -> submitOxygenCode());
        // Math answer submission
        buttonMathSubmit.setOnClickListener(v -> submitMathAnswer());

        // Fire button hold interaction
        buttonFire.setOnTouchListener((v, event) -> handleFireButton(event));

        buttonDefenseGame.setOnClickListener(v -> {
            if (!gameState.gameRunning || gameState.gameOver) return;

            Intent intent = new Intent(MainActivity.this, StarshipDefense.class);
            startActivity(intent);
        });

        buttonFuelGame.setOnClickListener(v -> {
            if (!gameState.gameRunning || gameState.gameOver) return;

            Intent intent = new Intent(MainActivity.this, NavigationGameActivity.class);
            startActivity(intent);
        });

        // Open math shield repair panel
        buttonMathRepair.setOnClickListener(v -> {
            if (!gameState.gameRunning || gameState.gameOver) return;

            mathPanel.setVisibility(View.VISIBLE);
            textViewMathFeedback.setText("");

            // Generate a new question or retain previous if not answered yet
            if (textViewMathQuestion.getText().toString().equals("[Math Question]")) {
                showNewMathQuestion();
            }
        });

        // Close math panel without generating a new question
        buttonCloseMath.setOnClickListener(v -> {
            mathPanel.setVisibility(View.GONE);
        });

        // Initialize emergency UI
        initializeEmergencyUI();

        showNewMathQuestion();

        // Display initial values
        updateGameDisplay();

        // Generate the first emergency delay
        emergencyDelayRemaining = emergencyManager.generateEmergencyDelay();
    }

    // MAIN GAME LOOP
    private final Runnable gameLoop = new Runnable() {
        @Override
        public void run() {

            if (!gameState.gameRunning || gameState.gameOver) {
                stopGameLoop();
                showGameOver();
                return;
            }

            updateDestinationTimer();
            if (gameState.destinationReached) {
                stopGameLoop();
                showGameOver();
                return;
            }
            updateFuel(); //decrease fuel
            updateAlienAttacks();
            updateEmergencies();

            checkGameStatus(); //check if game over
            updateGameDisplay();

            // Run again after one second
            if (gameState.gameRunning) {
                handler.postDelayed(this, 1000);
            }
        }
    };


    // INITIALIZE EMERGENCY UI
    private void initializeEmergencyUI() {

        emergencyPanel.setVisibility(View.GONE);
        emergencyRedOverlay.setVisibility(View.GONE);

        textViewOxygenCode.setVisibility(View.GONE);
        oxygenCodeInput.setVisibility(View.GONE);
        buttonOxygenSubmit.setVisibility(View.GONE);
        buttonFire.setVisibility(View.GONE);

        mathPanel.setVisibility(View.GONE);

        textViewEmergency.setText("Emergency: None");
    }


    // START AND STOP GAME LOOP
    @Override
    protected void onResume() {
        super.onResume();

        hubVisible = true;

        if (gameState == null) return;

        // If an emergency triggered in another activity, activate UI from Hub activity
        if (emergencyPending) {
            emergencyPending = false;
            activateEmergencyUI();
        }

        if (!gameLoopRunning && gameState.gameRunning) {
            gameLoopRunning = true;
            handler.postDelayed(gameLoop, 1000);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        hubVisible = false;
    }

    private void stopGameLoop() {
        handler.removeCallbacks(gameLoop);
        gameLoopRunning = false;
    }


    // DESTINATION TIMER
    private void updateDestinationTimer() {

        if (gameState.timeRemaining > 0) {
            gameState.timeRemaining--;
        }

        if (gameState.timeRemaining <= 0) {
            gameState.timeRemaining = 0;
            gameState.destinationReached = true;
            gameState.gameRunning = false;
        }
    }


    // FUEL DEPLETION
    private void updateFuel() {

        fuelTimer++;

        if (fuelTimer >= GameSettings.fuelDecreaseInterval) {
            gameState.decreaseFuel(GameSettings.fuelDecreaseAmount);
            fuelTimer = 0;
        }
    }


    // EMERGENCY SCHEDULING
    private void updateEmergencies() {

        if (emergencyPending) {

            gameState.emergencyTimeRemaining--;

            if (EmergencyManager.FIRE.equals(gameState.emergency)) {

                // Fire countdown runs immediately.
                if (gameState.emergencyTimeRemaining <= 0) {
                    gameState.failEmergency(
                            "Fire was not extinguished before the deadline!");
                }

            } else if (EmergencyManager.OXYGEN.equals(gameState.emergency)) {

                // Give the player 5 seconds to return to the hub.
                if (gameState.emergencyTimeRemaining <= 0) {

                    emergencyPending = false;

                    // Start oxygen emergency even if the user is still
                    // in the minigame.
                    startOxygenEmergency();
                }
            }

            return;
        }

        if (gameState.emergencyActive) {
            // Only update the emergency UI when the hub is visible.
            if (!hubVisible) {
                return;
            }

            updateActiveEmergency();
            return;
        }

        emergencyDelayRemaining--;

        if (emergencyDelayRemaining <= 0) {
            startEmergency();
        }
    }


    // START A RANDOM EMERGENCY
    private void startEmergency() {
        gameState.emergency = emergencyManager.generateEmergency();
        gameState.emergencyActive = true;

        if (EmergencyManager.FIRE.equals(gameState.emergency)) {
            // Always initialize the fire countdown immediately.
            gameState.emergencyTimeRemaining = GameSettings.fireResponseTime;

            fireButtonHeld = false;
            fireHoldStartTime = 0;
        }
        else if (EmergencyManager.OXYGEN.equals(gameState.emergency)) {
            // Give the player 5 seconds to return to the hub.
            gameState.emergencyTimeRemaining = 5;
        }

        if (!hubVisible) {
            emergencyPending = true;

            Toast.makeText(MainActivity.this,
                    "EMERGENCY! Return to the spaceship hub!",
                    Toast.LENGTH_LONG).show();

            return;
        }

        activateEmergencyUI();
    }


    private void activateEmergencyUI() {
        emergencyPending = false;

        emergencyRedOverlay.setVisibility(View.VISIBLE);
        emergencyPanel.setVisibility(View.VISIBLE);

        if (EmergencyManager.FIRE.equals(gameState.emergency)) {
            textViewEmergency.setText("FIRE EMERGENCY!");
            buttonFire.setVisibility(View.VISIBLE);
        }
        else if (EmergencyManager.OXYGEN.equals(gameState.emergency)) {
            // If oxygen has not started yet, start it now.
            if (!oxygenDisplayPhase && !oxygenMemorizationPhase && !oxygenInputPhase) {
                startOxygenEmergency();
            }
            else {
                // Show the current phase when user returns.
                updateOxygenEmergencyUI();
            }
        }
    }


    private void updateOxygenEmergencyUI() {
        if (oxygenDisplayPhase) {
            textViewEmergency.setText("OXYGEN EMERGENCY!");
            textViewOxygenCode.setVisibility(View.VISIBLE);
            oxygenCodeInput.setVisibility(View.GONE);
            buttonOxygenSubmit.setVisibility(View.GONE);
        }
        else if (oxygenMemorizationPhase) {
            textViewEmergency.setText("MEMORIZE THE CODE...");
            textViewOxygenCode.setVisibility(View.GONE);
            oxygenCodeInput.setVisibility(View.GONE);
            buttonOxygenSubmit.setVisibility(View.GONE);
        }
        else if (oxygenInputPhase) {
            textViewEmergency.setText("ENTER OXYGEN CODE!");
            textViewOxygenCode.setVisibility(View.GONE);
            oxygenCodeInput.setVisibility(View.VISIBLE);
            buttonOxygenSubmit.setVisibility(View.VISIBLE);
        }
    }


    // OXYGEN EMERGENCY
    private void startOxygenEmergency() {
        gameState.oxygenCode = emergencyManager.generateOxygenCode();

        oxygenDisplayPhase = true;
        oxygenMemorizationPhase = false;
        oxygenInputPhase = false;

        gameState.emergencyTimeRemaining = GameSettings.oxygenCodeDisplayTime;

        if (hubVisible) {
            emergencyRedOverlay.setVisibility(View.VISIBLE);
            emergencyPanel.setVisibility(View.VISIBLE);

            textViewEmergency.setText("OXYGEN EMERGENCY!");
            textViewOxygenCode.setText(gameState.oxygenCode);
            textViewOxygenCode.setVisibility(View.VISIBLE);

            oxygenCodeInput.setText("");
            oxygenCodeInput.setVisibility(View.GONE);
            buttonOxygenSubmit.setVisibility(View.GONE);
        }
    }

    // FIRE EMERGENCY
    private void startFireEmergency() {
        oxygenDisplayPhase = false;
        oxygenInputPhase = false;

        gameState.emergencyTimeRemaining = GameSettings.fireResponseTime;

        textViewEmergency.setText("FIRE EMERGENCY!");

        textViewOxygenCode.setVisibility(View.GONE);
        oxygenCodeInput.setVisibility(View.GONE);
        buttonOxygenSubmit.setVisibility(View.GONE);

        buttonFire.setVisibility(View.VISIBLE);

        emergencyPanel.setVisibility(View.VISIBLE);

        fireButtonHeld = false;
        fireHoldStartTime = 0;
    }

    // UPDATE ACTIVE EMERGENCY
    private void updateActiveEmergency() {
        if (EmergencyManager.OXYGEN.equals(gameState.emergency)) {
            updateOxygenEmergency();
        }
        else if (EmergencyManager.FIRE.equals(gameState.emergency)) {
            updateFireEmergency();
        }
    }


    // OXYGEN EMERGENCY TIMER
    private void updateOxygenEmergency() {
        if (gameState.emergencyTimeRemaining > 0) {
            gameState.emergencyTimeRemaining--;
        }

        if (oxygenDisplayPhase) {
            if (gameState.emergencyTimeRemaining <= 0) {
                oxygenDisplayPhase = false;
                oxygenMemorizationPhase = true;

                textViewOxygenCode.setVisibility(View.GONE);
                textViewEmergency.setText("MEMORIZE THE CODE...");

                gameState.emergencyTimeRemaining = GameSettings.oxygenMemorizationDelay;
            }
        }
        else if (oxygenMemorizationPhase) {
            if (gameState.emergencyTimeRemaining <= 0) {
                oxygenMemorizationPhase = false;
                oxygenInputPhase = true;

                oxygenCodeInput.setText("");
                oxygenCodeInput.setVisibility(View.VISIBLE);
                buttonOxygenSubmit.setVisibility(View.VISIBLE);

                // Start response countdown
                gameState.emergencyTimeRemaining = GameSettings.oxygenResponseTime;

                textViewEmergency.setText("ENTER OXYGEN CODE!");
            }
        }
        else if (oxygenInputPhase) {
            if (gameState.emergencyTimeRemaining <= 0) {
                gameState.failEmergency("Oxygen levels depleted! You failed to enter the oxygen code in time.");
            }
        }
    }


    // SUBMIT OXYGEN CODE
    private void submitOxygenCode() {
        if (!gameState.emergencyActive || !oxygenInputPhase) {
            return;
        }

        String playerCode = oxygenCodeInput.getText().toString().trim();

        if (playerCode.equals(gameState.oxygenCode)) {
            completeEmergency();
        }
        else {
            gameState.failEmergency("Oxygen emergency failed! An incorrect emergency code was entered.");
        }
    }


    // SUBMIT MATH ANSWER
    private void submitMathAnswer() {
        if (!gameState.gameRunning || gameState.gameOver) return;

        String playerInput = mathAnswerInput.getText().toString().trim();

        if (playerInput.isEmpty()) {
            textViewMathFeedback.setText("Enter an answer!");
            textViewMathFeedback.setTextColor(android.graphics.Color.YELLOW);
            return;
        }

        int playerAnswer;

        try {
            playerAnswer = Integer.parseInt(playerInput);
        }
        catch (NumberFormatException e) {
            textViewMathFeedback.setText("Invalid answer!");
            textViewMathFeedback.setTextColor(android.graphics.Color.RED);
            mathAnswerInput.setText("");
            return;
        }

        if (mathQuestion.checkAnswer(playerAnswer)) {
            // Correct answer
            gameState.increaseShield(GameSettings.shieldRepairAmount);

            textViewMathFeedback.setText("Correct! Shield +" + GameSettings.shieldRepairAmount + "%");
            textViewMathFeedback.setTextColor(android.graphics.Color.GREEN);

            showNewMathQuestion();
            updateGameDisplay();
        }
        else {
            // Incorrect feedback
            textViewMathFeedback.setText("Incorrect! Try again.");
            textViewMathFeedback.setTextColor(android.graphics.Color.RED);
            mathAnswerInput.setText("");
        }
    }

    // FIRE BUTTON INTERACTION
    private boolean handleFireButton(MotionEvent event) {
        if (gameState.gameOver || !gameState.emergencyActive || !EmergencyManager.FIRE.equals(gameState.emergency)) {
            return true;
        }

        switch (event.getActionMasked()) {

            case MotionEvent.ACTION_DOWN:
                fireButtonHeld = true;
                fireHoldStartTime = SystemClock.elapsedRealtime();
                textViewEmergency.setText("EXTINGUISHING FIRE...");
                return true;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (fireButtonHeld) {
                    long holdDuration = SystemClock.elapsedRealtime() - fireHoldStartTime;
                    long requiredDuration = GameSettings.fireHoldDuration * 1000L;

                    fireButtonHeld = false;
                    fireHoldStartTime = 0;

                    //Check in case game loop hasn't run yet
                    if (holdDuration >= requiredDuration) {
                        completeEmergency();
                    }
                    else {
                        textViewEmergency.setText("KEEP HOLDING THE BUTTON!");
                    }
                }
                return true;
        }
        return true;
    }

    // FIRE EMERGENCY TIMER
    private void updateFireEmergency() {
        if (fireButtonHeld) {
            long holdDuration = SystemClock.elapsedRealtime() - fireHoldStartTime;
            long requiredDuration = GameSettings.fireHoldDuration * 1000L;

            // Resolve immediately after the required hold duration
            if (holdDuration >= requiredDuration) {
                completeEmergency();
                return;
            }
        }

        // Decrease deadline if emergency is still active
        if (gameState.emergencyTimeRemaining > 0) {
            gameState.emergencyTimeRemaining--;
        }

        if (gameState.emergencyTimeRemaining <= 0) {
            gameState.failEmergency("Fire was not extinguished on time!");
        }
    }


    // COMPLETE EMERGENCY
    private void completeEmergency() {
        gameState.emergencyActive = false;
        gameState.emergency = "NONE";
        gameState.oxygenCode = "";
        gameState.emergencyTimeRemaining = 0;

        oxygenDisplayPhase = false;
        oxygenMemorizationPhase = false;
        oxygenInputPhase = false;

        emergencyPending = false;

        fireButtonHeld = false;
        fireHoldStartTime = 0;

        emergencyRedOverlay.setVisibility(View.GONE);
        emergencyPanel.setVisibility(View.GONE);

        textViewOxygenCode.setVisibility(View.GONE);
        oxygenCodeInput.setVisibility(View.GONE);
        buttonOxygenSubmit.setVisibility(View.GONE);
        buttonFire.setVisibility(View.GONE);

        textViewEmergency.setText("Emergency: Resolved");

        // Schedule next emergency
        emergencyDelayRemaining = emergencyManager.generateEmergencyDelay();
    }

    private void showNewMathQuestion() {
        mathQuestion.generateMath();
        textViewMathQuestion.setText(mathQuestion.getQuestion());
        mathAnswerInput.setText("");
    }


    private void updateAlienAttacks() {
        if (gameState.gameOver || !gameState.gameRunning) return;

        gameState.aliens = shipState.getAlienCount();
        if (gameState.aliens <= 0) {
            alienAttackTimer = 0;
            return;
        }

        alienAttackTimer++;

        if (alienAttackTimer >= GameSettings.alienAttackInterval) {
            // Each active alien contributes damage
            int damage = gameState.aliens * GameSettings.alienShieldDamage;
            gameState.decreaseShield(damage);
            alienAttackTimer = 0;

            gameState.checkGameOver();
        }
    }


    // UPDATE GLOBAL DISPLAY
    private void updateGameDisplay() {

        // Destination timer
        int minutes = gameState.timeRemaining / 60;
        int seconds = gameState.timeRemaining % 60;

        textViewTimer.setText(String.format(Locale.getDefault(), "Time Remaining: %02d:%02d", minutes, seconds));

        // Shield
        textViewShield.setText("Shield: " + gameState.shield + "%");

        // Fuel
        textViewFuel.setText("Fuel: " + gameState.fuel + "%");

        // Aliens
        textViewAliens.setText("Aliens: " + gameState.aliens);
    }


    private void checkGameStatus() {
        if (gameState.checkGameOver()) {
            showGameOver();
        }
        else if (gameState.destinationReached) {
            textViewEmergency.setText("DESTINATION REACHED!");
            stopGameLoop();

            buttonDefenseGame.setEnabled(false);
            buttonFuelGame.setEnabled(false);
            buttonFire.setEnabled(false);
            buttonOxygenSubmit.setEnabled(false);
            buttonMathSubmit.setEnabled(false);
        }
    }

    private void showGameOver() {
        if (gameEndLaunched) return;

        gameEndLaunched = true;
        stopGameLoop();

        // Disable hub buttons
        buttonDefenseGame.setEnabled(false);
        buttonFuelGame.setEnabled(false);
        buttonFire.setEnabled(false);
        buttonOxygenSubmit.setEnabled(false);
        buttonMathSubmit.setEnabled(false);
        buttonMathRepair.setEnabled(false);
        buttonCloseMath.setEnabled(false);

        // Hide emergency UI
        emergencyRedOverlay.setVisibility(View.GONE);

        mathPanel.setVisibility(View.GONE);
        emergencyPanel.setVisibility(View.GONE);

        textViewOxygenCode.setVisibility(View.GONE);
        oxygenCodeInput.setVisibility(View.GONE);
        buttonOxygenSubmit.setVisibility(View.GONE);
        buttonFire.setVisibility(View.GONE);

        textViewEmergency.setText("GAME OVER!");

        //Determine Win or Loss with reason
        boolean won = gameState.destinationReached && !gameState.gameOver;
        if (!won) {
            gameState.endGame();
        }

        String reason;
        if(won) {
            reason = "Destination successfully reached!";
        }
        else {
            reason = gameState.gameOverReason;
        }

        Intent intent = new Intent(MainActivity.this, GameEndActivity.class);
        intent.putExtra("WON", won);
        intent.putExtra("END_REASON", reason);
        //restart settings
        intent.putExtra("FINAL_SHIELD", gameState.shield);
        intent.putExtra("FINAL_FUEL", gameState.fuel);
        intent.putExtra("FINAL_ALIENS", gameState.aliens);

        startActivity(intent);
        finish();
    }


    @Override
    protected void onDestroy() {
        super.onDestroy();

        stopGameLoop();
    }
}
