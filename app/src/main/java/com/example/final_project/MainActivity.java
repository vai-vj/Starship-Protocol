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
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private GameState gameState;
    private EmergencyManager emergencyManager;
    private MathQuestion mathQuestion;
    private ShipState shipState;
    private int alienAttackTimer = 0;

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

    private Button buttonFire;
    private Button buttonDefenseGame;
    private Button buttonFuelGame;

    // GAME LOOP
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean gameLoopRunning = false;

    private int fuelTimer = 0;
    private int emergencyDelayRemaining = 0;
    private boolean oxygenDisplayPhase = false;
    private boolean oxygenInputPhase = false;
    private long fireHoldStartTime = 0;
    private boolean fireButtonHeld = false;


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
        buttonMathSubmit = findViewById(R.id.buttonSubmitMath);
        buttonFire = findViewById(R.id.buttonFire);
        buttonDefenseGame = findViewById(R.id.buttonDefenseGame);
        buttonFuelGame = findViewById(R.id.buttonFuelGame);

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

        textViewOxygenCode.setVisibility(View.GONE);
        oxygenCodeInput.setVisibility(View.GONE);
        buttonOxygenSubmit.setVisibility(View.GONE);

        textViewMathQuestion.setVisibility(View.GONE);
        mathAnswerInput.setVisibility(View.GONE);
        buttonMathSubmit.setVisibility(View.GONE);

        buttonFire.setVisibility(View.GONE);

        textViewEmergency.setText("Emergency: None");
    }


    // START AND STOP GAME LOOP
    @Override
    protected void onResume() {
        super.onResume();

        if (!gameLoopRunning && gameState != null
                && gameState.gameRunning) {

            gameLoopRunning = true;
            handler.postDelayed(gameLoop, 1000);
        }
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

        // If an emergency is already active, update it
        if (gameState.emergencyActive) {
            updateActiveEmergency();
            return;
        }

        // Otherwise, count down until the next emergency
        emergencyDelayRemaining--;

        if (emergencyDelayRemaining <= 0) {
            startEmergency();
        }
    }


    // START A RANDOM EMERGENCY
    private void startEmergency() {

        gameState.emergency = emergencyManager.generateEmergency();

        gameState.emergencyActive = true;
        emergencyRedOverlay.setVisibility(View.VISIBLE);

        if (EmergencyManager.OXYGEN.equals(gameState.emergency)) {
            startOxygenEmergency();
        }
        else if (EmergencyManager.FIRE.equals(gameState.emergency)) {
            startFireEmergency();
        }
    }


    // OXYGEN EMERGENCY
    private void startOxygenEmergency() {

        // Generate and save a random code
        gameState.oxygenCode = emergencyManager.generateOxygenCode();

        // Begin code display phase
        oxygenDisplayPhase = true;
        oxygenInputPhase = false;

        gameState.emergencyTimeRemaining = GameSettings.oxygenCodeDisplayTime;

        // Display the code
        textViewEmergency.setText("OXYGEN EMERGENCY!");

        textViewOxygenCode.setText(gameState.oxygenCode);
        textViewOxygenCode.setVisibility(View.VISIBLE);

        // Hide input until the player memorizes the code
        oxygenCodeInput.setText("");
        oxygenCodeInput.setVisibility(View.GONE);
        buttonOxygenSubmit.setVisibility(View.GONE);

        buttonFire.setVisibility(View.GONE);
    }


    // FIRE EMERGENCY
    private void startFireEmergency() {

        oxygenDisplayPhase = false;
        oxygenInputPhase = false;

        gameState.emergencyTimeRemaining = GameSettings.fireResponseTime;

        textViewEmergency.setText("FIRE EMERGENCY! HOLD BUTTON!");

        textViewOxygenCode.setVisibility(View.GONE);
        oxygenCodeInput.setVisibility(View.GONE);
        buttonOxygenSubmit.setVisibility(View.GONE);

        buttonFire.setVisibility(View.VISIBLE);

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
                // End code display phase
                oxygenDisplayPhase = false;
                oxygenInputPhase = true;

                // Hide code and show input
                textViewOxygenCode.setVisibility(View.GONE);

                oxygenCodeInput.setText("");
                oxygenCodeInput.setVisibility(View.VISIBLE);
                buttonOxygenSubmit.setVisibility(View.VISIBLE);

                // Start response countdown
                gameState.emergencyTimeRemaining = GameSettings.oxygenResponseTime;

                textViewEmergency.setText("ENTER OXYGEN CODE!");
            }

        } else if (oxygenInputPhase) {
            if (gameState.emergencyTimeRemaining <= 0) {
                // Player ran out of time
                gameState.failEmergency();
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
            // Incorrect code causes emergency failure
            gameState.failEmergency();
        }
    }


    // SUBMIT MATH ANSWER
    private void submitMathAnswer() {

        if (!gameState.gameRunning || gameState.gameOver) return;

        String playerInput = mathAnswerInput.getText().toString().trim();
        // Prevent empty input
        if (playerInput.isEmpty()) {
            return;
        }

        int playerAnswer;

        try {
            playerAnswer = Integer.parseInt(playerInput);
        }
        catch (NumberFormatException e) {
            mathAnswerInput.setText("");
            return;
        }

        if (mathQuestion.checkAnswer(playerAnswer)) {
            // Correct answer: repair global shield
            gameState.increaseShield(GameSettings.shieldRepairAmount);

            // Hide math components
            /*textViewMathQuestion.setVisibility(View.GONE);
            mathAnswerInput.setVisibility(View.GONE);
            buttonMathSubmit.setVisibility(View.GONE);*/

            showNewMathQuestion();

            // Update shield display
            updateGameDisplay();
        }
        else {
            // Incorrect answer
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
            gameState.failEmergency();
        }
    }


    // COMPLETE EMERGENCY
    private void completeEmergency() {
        gameState.emergencyActive = false;
        gameState.emergency = "NONE";
        gameState.oxygenCode = "";
        gameState.emergencyTimeRemaining = 0;

        oxygenDisplayPhase = false;
        oxygenInputPhase = false;

        fireButtonHeld = false;
        fireHoldStartTime = 0;

        // Hide emergency components
        emergencyRedOverlay.setVisibility(View.GONE);
        textViewOxygenCode.setVisibility(View.GONE);
        oxygenCodeInput.setVisibility(View.GONE);
        buttonOxygenSubmit.setVisibility(View.GONE);
        buttonFire.setVisibility(View.GONE);

        textViewEmergency.setText("Emergency: Resolved");

        // Schedule the next emergency
        emergencyDelayRemaining = emergencyManager.generateEmergencyDelay();
    }

    private void showNewMathQuestion() {
        mathQuestion.generateMath();

        textViewMathQuestion.setText(mathQuestion.getQuestion());
        mathAnswerInput.setText("");

        textViewMathQuestion.setVisibility(View.VISIBLE);
        mathAnswerInput.setVisibility(View.VISIBLE);
        buttonMathSubmit.setVisibility(View.VISIBLE);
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

        gameState.endGame();
        stopGameLoop();

        // Disable hub buttons
        buttonDefenseGame.setEnabled(false);
        buttonFuelGame.setEnabled(false);
        buttonFire.setEnabled(false);
        buttonOxygenSubmit.setEnabled(false);
        buttonMathSubmit.setEnabled(false);

        // Hide emergency overlay
        emergencyRedOverlay.setVisibility(View.GONE);

        // Hide emergency controls
        textViewOxygenCode.setVisibility(View.GONE);
        oxygenCodeInput.setVisibility(View.GONE);
        buttonOxygenSubmit.setVisibility(View.GONE);
        buttonFire.setVisibility(View.GONE);

        textViewEmergency.setText("GAME OVER!");
    }


    @Override
    protected void onDestroy() {
        super.onDestroy();

        stopGameLoop();
    }
}
