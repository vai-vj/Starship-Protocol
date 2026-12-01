package com.example.final_project;

public class GameState {

    private static final GameState instance = new GameState();

    public static GameState getInstance() {
        return instance;
    }

    //GLOBAL VARIABLES
    ////////////////////////////////////////////////
    //Time til destination (sec)
    public int timeRemaining = 300;

    //Resources (percentage)
    public int shield = 100;
    public int fuel = 100;

    //Resource limits
    public static final int MAX_SHIELD = 100;
    public static final int MAX_FUEL = 100;

    //Number of currently attacking aliens
    public int aliens = 0;

    //Emergencies
    public String emergency = "NONE";
    public String oxygenCode = "";
    public int emergencyTimeRemaining = 0;
    public boolean emergencyFailed = false;


    //GAME STATUS
    ////////////////////////////////////////////////
    public boolean gameRunning = true;
    public boolean destinationReached = false;
    public boolean gameOver = false;
    public boolean emergencyActive = false; //prevent multiple emergencies to occur simultaneously
    public String gameOverReason = "";


    //RESOURCE FUNCTIONS (synchronized across activities)
    ////////////////////////////////////////////////
    public synchronized void increaseFuel(int amount) {
        if (gameOver) return;
        fuel = Math.min(MAX_FUEL, fuel + amount);
    }

    public synchronized void decreaseFuel(int amount) {
        if (gameOver) return;
        fuel = Math.max(0, fuel - amount);
    }

    public synchronized void increaseShield(int amount) {
        if (gameOver) return;
        shield = Math.min(MAX_SHIELD, shield + amount);
    }

    public synchronized void decreaseShield(int amount) {
        if (gameOver) return;
        shield = Math.max(0, shield - amount);
    }

    public synchronized boolean checkGameOver() {
        if (gameOver) return true;

        if (emergencyFailed) {
            gameOver = true;
            gameRunning = false;
        }
        else if (fuel <= 0) {
            gameOverReason = "Your spaceship ran out of fuel!";
            gameOver = true;
            gameRunning = false;
        }
        else if (shield <= 0) {
            gameOverReason = "Your spaceship's shield was completely destroyed!";
            gameOver = true;
            gameRunning = false;
        }

        return gameOver;
    }

    public synchronized void failEmergency(String reason) {
        emergencyFailed = true;
        gameOverReason = reason;
        gameOver = true;
        gameRunning = false;
    }


    //END GAME STATUS
    ////////////////////////////////////////////

    public synchronized void endGame() {
        gameOver = true;
        gameRunning = false;
    }


    public void resetGame() {
        timeRemaining = GameSettings.destinationTime;

        shield = 100;
        fuel = 100;

        aliens = 0;

        emergency = "NONE";
        oxygenCode = "";

        emergencyActive = false;
        emergencyTimeRemaining = 0;
        emergencyFailed = false;

        gameRunning = true;
        destinationReached = false;
        gameOver = false;

        gameOverReason = "";
    }

}
