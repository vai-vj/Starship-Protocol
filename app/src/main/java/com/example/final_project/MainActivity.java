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
import android.widget.ImageButton;
import android.widget.ProgressBar;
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

    private TextView textViewEmergency;
    private TextView textViewInstructions;
    private TextView textViewOxygenCode;
    private EditText oxygenCodeInput;
    private View oxygenSubmitContainer;
    private ImageButton buttonOxygenSubmit;
    private ImageButton buttonFire;
    private ProgressBar fireProgressBar;
    private View fireProgressContainer;
    private TextView textViewEmergencyCountdown;

    private TextView textViewMathQuestion;
    private EditText mathAnswerInput;
    private ImageButton buttonMathSubmit;
    private TextView textViewMathFeedback;
    private ImageButton buttonCloseMath;

    private ImageButton buttonDefenseGame;
    private ImageButton buttonFuelGame;
    private ImageButton buttonMathRepair;

    private HudView hudView;

    // Game loop
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean hubRunning = false;

    // Default setting
    private int fuelTimer = 0;
    private int emergencyDelayRemaining = 0;
    private boolean emergencyPending = false;
    private boolean oxygenDisplayPhase = false;
    private boolean oxygenMemorizationPhase = false;
    private boolean oxygenInputPhase = false;
    private long fireHoldStartTime = 0;
    private boolean fireButtonHeld = false;
    private boolean hubVisible = false;
    private boolean gameEndLaunched = false;
    private int oxygenLatePenalty = 0;
    //
    // ACTIVITY LIFECYCLE & INITIALIZATION //
    //
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ImmersiveMode.enable(this);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        //Music
        GameAudio.playGameMusic();

        // Retrieve existing game classes
        gameState = GameState.getInstance();
        emergencyManager = new EmergencyManager();
        mathQuestion = new MathQuestion();
        shipState = ShipState.get();

        // Connect XML components
        emergencyPanel = findViewById(R.id.emergencyPanel);
        mathPanel = findViewById(R.id.mathPanel);
        emergencyRedOverlay = findViewById(R.id.emergencyRedOverlay);
        textViewEmergency = findViewById(R.id.textViewEmergency);
        textViewInstructions = findViewById(R.id.textViewInstructions);
        textViewOxygenCode = findViewById(R.id.textViewOxygenCode);
        oxygenCodeInput = findViewById(R.id.oxygenCodeInput);
        oxygenSubmitContainer = findViewById(R.id.oxygenSubmitContainer);
        buttonOxygenSubmit = findViewById(R.id.buttonOxygenSubmit);
        textViewMathQuestion = findViewById(R.id.textViewMathQuestion);
        mathAnswerInput = findViewById(R.id.mathAnswerInput);
        textViewMathFeedback = findViewById(R.id.textViewMathFeedback);
        buttonCloseMath = findViewById(R.id.buttonCloseMath);
        buttonMathSubmit = findViewById(R.id.buttonMathSubmit);
        buttonFire = findViewById(R.id.buttonFire);
        buttonDefenseGame = findViewById(R.id.buttonDefenseGame);
        buttonFuelGame = findViewById(R.id.buttonFuelGame);
        buttonMathRepair = findViewById(R.id.buttonMathRepair);
        fireProgressContainer = findViewById(R.id.fireProgressContainer);
        fireProgressBar = findViewById(R.id.fireProgressBar);
        textViewEmergencyCountdown = findViewById(R.id.textViewEmergencyCountdown);

        fireProgressBar.setMax(GameSettings.fireHoldDuration * 1000);
        fireProgressBar.setProgress(0);

        hudView = findViewById(R.id.hudView);

        int planetRes = R.drawable.hard;
        if ("easy".equals(GameSettings.difficulty)) planetRes = R.drawable.easy;
        else if ("normal".equals(GameSettings.difficulty)) planetRes = R.drawable.medium;
        hudView.setPlanetResource(planetRes);

        // Button OnClick Listeners
        buttonOxygenSubmit.setOnClickListener(v -> submitOxygenCode());

        buttonFire.setOnTouchListener((v, event) -> handleFireButton(event));

        buttonMathRepair.setOnClickListener(v -> {
            if (!gameState.gameRunning || gameState.gameOver)
                return;
            mathPanel.setVisibility(View.VISIBLE);
            textViewMathFeedback.setText("");
            GameAudio.playSfx(GameAudio.Sfx.CLICK, 1f);

            // Generate a new question or retain previous if not answered yet
            if (textViewMathQuestion.getText().toString().equals("[Math Question]")) {
                showNewMathQuestion();
            }
        });

        buttonMathSubmit.setOnClickListener(v -> submitMathAnswer());

        buttonCloseMath.setOnClickListener(v -> {
            mathPanel.setVisibility(View.GONE);
            GameAudio.playSfx(GameAudio.Sfx.CLICK, 1f);
        });

        buttonDefenseGame.setOnClickListener(v -> {
            if (!gameState.gameRunning || gameState.gameOver)
                return;
            Intent intent = new Intent(MainActivity.this, StarshipDefense.class);
            GameAudio.playSfx(GameAudio.Sfx.CLICK, 1f);
            startActivity(intent);
        });

        buttonFuelGame.setOnClickListener(v -> {
            if (!gameState.gameRunning || gameState.gameOver)
                return;
            Intent intent = new Intent(MainActivity.this, NavigationGameActivity.class);
            GameAudio.playSfx(GameAudio.Sfx.CLICK, 1f);
            startActivity(intent);
        });

        initializeEmergencyUI();
        showNewMathQuestion();
        updateGameDisplay();
        // Generate the first emergency delay
        emergencyDelayRemaining = emergencyManager.generateEmergencyDelay();

        //back button
        ImageButton backButton2 = findViewById(R.id.main_menu_button);

        backButton2.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                stopGameLoop();

                Intent intent = new Intent(MainActivity.this, MainTitleActivity.class);
                startActivity(intent);
            }
        });
    }


    private void initializeEmergencyUI() {
        emergencyPanel.setVisibility(View.GONE);
        emergencyRedOverlay.setVisibility(View.GONE);
        mathPanel.setVisibility(View.GONE);

        textViewOxygenCode.setVisibility(View.GONE);
        oxygenCodeInput.setVisibility(View.GONE);
        oxygenSubmitContainer.setVisibility(View.GONE);
        buttonFire.setVisibility(View.GONE);
        textViewInstructions.setVisibility(View.GONE);
        fireProgressContainer.setVisibility(View.GONE);
        fireProgressBar.setProgress(0);
        textViewEmergencyCountdown.setVisibility(View.GONE);

        textViewEmergency.setText("Emergency: None");
    }


    // Detect return to Hub
    @Override
    protected void onResume() {
        super.onResume();

        hubVisible = true;

        if (gameState == null) return;

        // If an emergency triggered in another activity, activate UI from Hub activity
        if (emergencyPending || gameState.emergencyActive) {
            emergencyPending = false;
            activateEmergencyUI();
        }

        if (!hubRunning && gameState.gameRunning) {
            hubRunning = true;
            handler.postDelayed(gameLoop, 1000);
        }
    }


    //Detect leaving Hub (to minigames)
    @Override
    protected void onPause() {
        super.onPause();
        hubVisible = false;

        handler.removeCallbacks(fireProgressRunnable);

        if (fireButtonHeld) {
            fireButtonHeld = false;
            fireHoldStartTime = 0;

            if (fireProgressBar != null) {
                fireProgressBar.setProgress(0);
            }
        }
    }


    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopGameLoop();
    }

    //
    // MAIN GAME LOOP
    //
    private final Runnable gameLoop = new Runnable() {
        @Override
        public void run() {

            if (!gameState.gameRunning || gameState.gameOver) {
                stopGameLoop();
                showGameOver();
                return;
            }

            // Check if destination is reached for success screen before updating rest
            updateDestinationTimer();
            if (gameState.destinationReached) {
                stopGameLoop();
                showGameOver();
                return;
            }
            updateFuel();
            updateAlienAttacks();
            updateEmergencies();

            // Provides reason for why game ended
            if (gameState.checkGameOver()) {
                showGameOver();
            }
            updateGameDisplay();

            // Run again after one second
            if (gameState.gameRunning) {
                handler.postDelayed(this, 1000);
            }
        }
    };


    private void stopGameLoop() {
        handler.removeCallbacks(gameLoop);
        hubRunning = false;
    }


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


    private void updateFuel() {
        fuelTimer++;

        if (fuelTimer >= GameSettings.fuelDecreaseInterval) {
            gameState.decreaseFuel(GameSettings.fuelDecreaseAmount);
            fuelTimer = 0;
        }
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

    //
    // EMERGENCY MANAGEMENT
    //
    private void updateEmergencies() {
        // If emergency is pending, check if timer is done
        if (emergencyPending) {
            gameState.emergencyTimeRemaining--;

            if (EmergencyManager.FIRE.equals(gameState.emergency)) {
                // if fire response time ended -> failed
                if (gameState.emergencyTimeRemaining <= 0) {
                    gameState.failEmergency("Fire was not extinguished before the deadline!");
                }
            }
            else if (EmergencyManager.OXYGEN.equals(gameState.emergency)) {
                // if 5-sec leeway ended -> start the emergency in phases
                if (gameState.emergencyTimeRemaining <= 0) {
                    emergencyPending = false;
                    startOxygenEmergency();

                    if (hubVisible) {
                            activateEmergencyUI();
                    }
                }
            }
            return;
        }

        // If emergency is currently active, update if in the hub
        if (gameState.emergencyActive) {
            if (!hubVisible) {
                //track additional time away after 5-sec grace period for Oxygen emergency
                if (EmergencyManager.OXYGEN.equals(gameState.emergency)) {
                    oxygenLatePenalty++;
                }
                return;
            }
            updateActiveEmergency();
            return;
        }

        emergencyDelayRemaining--;

        // No current emergency but time to trigger one
        if (emergencyDelayRemaining <= 0) {
            startEmergency();
        }
    }

    // Starts the (first) timer for each corresponding emergency
    private void startEmergency() {
        gameState.emergency = emergencyManager.generateEmergency();
        gameState.emergencyActive = true;

        GameAudio.playSfx(GameAudio.Sfx.ALARM, 0.7f);

        emergencyPending = false;
        oxygenDisplayPhase = false;
        oxygenMemorizationPhase = false;
        oxygenInputPhase = false;
        oxygenLatePenalty = 0;

        //Disable other activities/ minigames
        buttonDefenseGame.setEnabled(false);
        buttonFuelGame.setEnabled(false);
        buttonMathRepair.setEnabled(false);

        //Set appropriate timer based on the emergency
        if (EmergencyManager.FIRE.equals(gameState.emergency)) {
            gameState.emergencyTimeRemaining = GameSettings.fireResponseTime;
            fireButtonHeld = false;
            fireHoldStartTime = 0;
        }
        else if (EmergencyManager.OXYGEN.equals(gameState.emergency)) {
            // 5 seconds grace period to return to the hub
            gameState.emergencyTimeRemaining = 5;
        }

        // If not in the hub, indicate the emergency with pop-up toast
        if (!hubVisible) {
            emergencyPending = true;

            Toast.makeText(
                    MainActivity.this,
                    "EMERGENCY! Return to the spaceship hub!",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        // Only when in the hub
        activateEmergencyUI();
    }


    // Activate the appropriate Emergency UI (Fire or Oxygen phases)
    private void activateEmergencyUI() {
        emergencyPending = false;

        emergencyRedOverlay.setVisibility(View.VISIBLE);
        emergencyPanel.setVisibility(View.VISIBLE);
        fireProgressContainer.setVisibility(View.GONE);

        if (EmergencyManager.FIRE.equals(gameState.emergency)) {
            showFireEmergencyUI();
        }
        else if (EmergencyManager.OXYGEN.equals(gameState.emergency)) {
            if (!oxygenDisplayPhase && !oxygenMemorizationPhase && !oxygenInputPhase) {
                startOxygenEmergency();
            }
            else {
                //Oxygen emergency already started
                updateOxygenEmergencyUI();
            }
        }
    }


    private void updateActiveEmergency() {
        if (EmergencyManager.OXYGEN.equals(gameState.emergency)) {
            updateOxygenEmergency();
            updateOxygenEmergencyUI();
        }
        else if (EmergencyManager.FIRE.equals(gameState.emergency)) {
            updateFireEmergency();
        }
    }


    //
    // FIRE EMERGENCY
    //
    private final Runnable fireProgressRunnable = new Runnable() {
        @Override
        public void run() {

            if (!fireButtonHeld || !gameState.emergencyActive ||
                    !EmergencyManager.FIRE.equals(gameState.emergency)) {
                return;
            }

            long holdDuration = SystemClock.elapsedRealtime() - fireHoldStartTime;
            long requiredDuration = GameSettings.fireHoldDuration * 1000L;

            int progress = (int) Math.min(holdDuration, requiredDuration);

            fireProgressBar.setProgress(progress);

            if (holdDuration >= requiredDuration) {
                completeEmergency();
                GameAudio.playSfx(GameAudio.Sfx.TASK_COMPLETE, 1f);
                return;
            }

            handler.postDelayed(this, 16);
        }
    };


    private void showFireEmergencyUI() {
            textViewEmergency.setText("FIRE EMERGENCY!");

            textViewInstructions.setVisibility(View.VISIBLE);
            textViewInstructions.setText("Press and hold the button to extinguish the fire before time runs out.");

            textViewEmergencyCountdown.setVisibility(View.VISIBLE);
            textViewEmergencyCountdown.setText(String.format(Locale.getDefault(), "Time Remaining: %02d", gameState.emergencyTimeRemaining));

            textViewOxygenCode.setVisibility(View.GONE);
            oxygenCodeInput.setVisibility(View.GONE);
            oxygenSubmitContainer.setVisibility(View.GONE);

            fireProgressContainer.setVisibility(View.VISIBLE);
            fireProgressBar.setVisibility(View.VISIBLE);
            fireProgressBar.setProgress(0);

            buttonFire.setVisibility(View.VISIBLE);

            fireButtonHeld = false;
            fireHoldStartTime = 0;
        }

    //checks for successful completion & updates counter
    private void updateFireEmergency() {
        if (fireButtonHeld) {
            long holdDuration = SystemClock.elapsedRealtime() - fireHoldStartTime;
            long requiredDuration = GameSettings.fireHoldDuration * 1000L;

            if (holdDuration >= requiredDuration) {
                completeEmergency();
                return;
            }
        }

        if (gameState.emergencyTimeRemaining > 0) {
            gameState.emergencyTimeRemaining--;
        }

        textViewEmergencyCountdown.setText(String.format(Locale.getDefault(), "Time Remaining: %02d", gameState.emergencyTimeRemaining));
        if (gameState.emergencyTimeRemaining % 2 == 0) {
            GameAudio.playSfx(GameAudio.Sfx.ALARM, 0.45f);
        }

        if (gameState.emergencyTimeRemaining <= 0) {
            gameState.failEmergency("Fire was not extinguished on time!");
        }
    }


    private boolean handleFireButton(MotionEvent event) {
        if (gameState.gameOver || !gameState.emergencyActive || !EmergencyManager.FIRE.equals(gameState.emergency)) {
            return true;
        }

        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                fireButtonHeld = true;
                fireHoldStartTime = SystemClock.elapsedRealtime();
                fireProgressBar.setProgress(0);
                textViewEmergency.setText("EXTINGUISHING FIRE...");
                handler.post(fireProgressRunnable);
                return true;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (fireButtonHeld) {
                    long holdDuration = SystemClock.elapsedRealtime() - fireHoldStartTime;
                    long requiredDuration = GameSettings.fireHoldDuration * 1000L;

                    fireButtonHeld = false;
                    fireHoldStartTime = 0;

                    handler.removeCallbacks(fireProgressRunnable);

                    //Check in case game loop hasn't run yet
                    if (holdDuration >= requiredDuration) {
                        completeEmergency();
                    }
                    else {
                        textViewEmergency.setText("FIRE EMERGENCY!");
                        fireProgressBar.setProgress(0);
                    }
                }
                return true;
        }
        return true;
    }


    //
    // OXYGEN EMERGENCY
    //
    // Start Oxygen Phase 1
    private void startOxygenEmergency() {
        gameState.oxygenCode = emergencyManager.generateOxygenCode();

        oxygenDisplayPhase = true;
        oxygenMemorizationPhase = false;
        oxygenInputPhase = false;

        gameState.emergencyTimeRemaining = GameSettings.oxygenCodeDisplayTime;

        oxygenCodeInput.setText("");
        updateOxygenEmergencyUI();
    }


    // At the end of previous phase, switch to next phase or end game
    private void updateOxygenEmergency() {
        if (gameState.emergencyTimeRemaining > 0) {
            gameState.emergencyTimeRemaining--;
        }

        if (gameState.emergencyTimeRemaining > 0) {
            return;
        }

        // Switch from phase 1 to phase 2
        if (oxygenDisplayPhase) {
            oxygenDisplayPhase = false;
            oxygenMemorizationPhase = true;
            gameState.emergencyTimeRemaining = GameSettings.oxygenMemorizationDelay;
            updateOxygenEmergencyUI();
        }
        // Switch from phase 2 to phase 3
        else if (oxygenMemorizationPhase) {
            oxygenMemorizationPhase = false;
            oxygenInputPhase = true;
            gameState.emergencyTimeRemaining = GameSettings.oxygenResponseTime - oxygenLatePenalty;
            oxygenCodeInput.setText("");
            updateOxygenEmergencyUI();
        }
        // Check if time's out -> game over
        else if (gameState.emergencyTimeRemaining <= 0) {
            gameState.failEmergency("Oxygen levels depleted! You failed to enter the oxygen code in time.");
        }
    }

    private void updateOxygenEmergencyUI() {
        textViewInstructions.setVisibility(View.VISIBLE);
        if (gameState.emergencyTimeRemaining % 2 == 0) {
            GameAudio.playSfx(GameAudio.Sfx.ALARM, 0.45f);
        }
        if (oxygenDisplayPhase) {
            textViewEmergency.setText("OXYGEN EMERGENCY!");
            textViewInstructions.setText("Memorize the code shown.");
            textViewOxygenCode.setText(gameState.oxygenCode);
            textViewOxygenCode.setVisibility(View.VISIBLE);
            oxygenCodeInput.setVisibility(View.GONE);
            oxygenSubmitContainer.setVisibility(View.GONE);
        }
        else if (oxygenMemorizationPhase) {
            textViewEmergency.setText("MEMORIZE THE CODE...");
            textViewInstructions.setText("Remember the code. Prepare to enter it.");
            textViewOxygenCode.setVisibility(View.GONE);
            oxygenCodeInput.setVisibility(View.GONE);
            oxygenSubmitContainer.setVisibility(View.GONE);
        }
        else if (oxygenInputPhase) {
            textViewEmergency.setText("ENTER OXYGEN CODE!");
            textViewInstructions.setText("Enter the code correctly before time runs out!");
            textViewOxygenCode.setVisibility(View.GONE);
            oxygenCodeInput.setVisibility(View.VISIBLE);
            textViewEmergencyCountdown.setVisibility(View.VISIBLE);
            textViewEmergencyCountdown.setText(String.format(Locale.getDefault(), "Time Remaining: %02d", gameState.emergencyTimeRemaining));
            oxygenSubmitContainer.setVisibility(View.VISIBLE);
        }
    }


    private void submitOxygenCode() {
        if (!gameState.emergencyActive || !oxygenInputPhase) {
            return;
        }

        String playerCode = oxygenCodeInput.getText().toString().trim();

        if (playerCode.equals(gameState.oxygenCode)) {
            completeEmergency();
            GameAudio.playSfx(GameAudio.Sfx.TASK_COMPLETE, 1f);
        }
        else {
            gameState.failEmergency("Oxygen emergency failed! An incorrect emergency code was entered.");
        }
    }


    //Reset Emergency values and UI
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
        handler.removeCallbacks(fireProgressRunnable);
        fireButtonHeld = false;
        fireHoldStartTime = 0;
        fireProgressBar.setProgress(0);
        fireProgressContainer.setVisibility(View.GONE);

        emergencyRedOverlay.setVisibility(View.GONE);
        emergencyPanel.setVisibility(View.GONE);

        oxygenLatePenalty = 0;
        textViewOxygenCode.setVisibility(View.GONE);
        oxygenCodeInput.setVisibility(View.GONE);
        oxygenSubmitContainer.setVisibility(View.GONE);
        buttonFire.setVisibility(View.GONE);
        textViewInstructions.setVisibility(View.GONE);
        textViewEmergencyCountdown.setVisibility(View.GONE);

        textViewEmergency.setText("Emergency: Resolved");
        //Disable other activities/ minigames
        buttonDefenseGame.setEnabled(true);
        buttonFuelGame.setEnabled(true);
        buttonMathRepair.setEnabled(true);

        // Schedule next emergency
        emergencyDelayRemaining = emergencyManager.generateEmergencyDelay();
    }


    //
    // MATH SHIELD REPAIR
    //
    private void showNewMathQuestion() {
        mathQuestion.generateMath();
        textViewMathQuestion.setText(mathQuestion.getQuestion());
        mathAnswerInput.setText("");
    }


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
            GameAudio.playSfx(GameAudio.Sfx.MATH_COMPLETE, 1f);
            showNewMathQuestion();
            updateGameDisplay();
        }
        else {
            // Incorrect feedback
            textViewMathFeedback.setText("Incorrect! Try again.");
            textViewMathFeedback.setTextColor(android.graphics.Color.RED);
            GameAudio.playSfx(GameAudio.Sfx.MATH_WRONG, 0.15f);
            mathAnswerInput.setText("");
        }
    }


    //
    // GLOBAL UI UPDATES
    //
    private void updateGameDisplay() {
        /* OLD STATS HUD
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
        */
        //Visual Progress Bar Creation
        hudView.setStats(gameState.shield, gameState.fuel, gameState.aliens,
                gameState.timeRemaining, GameSettings.destinationTime);
    }


    //
    // GAME TERMINATION
    //
    private void showGameOver() {
        if (gameEndLaunched)
            return;

        gameEndLaunched = true;
        stopGameLoop(); //repeated for safety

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
        oxygenSubmitContainer.setVisibility(View.GONE);
        buttonFire.setVisibility(View.GONE);
        handler.removeCallbacks(fireProgressRunnable);
        fireProgressContainer.setVisibility(View.GONE);
        textViewEmergencyCountdown.setVisibility(View.GONE);

        textViewEmergency.setText("GAME OVER!");

        //Determine Win or Loss with reason
        boolean won = gameState.destinationReached && !gameState.gameOver;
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
}
