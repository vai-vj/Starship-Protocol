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


    //RESOURCE FUNCTIONS
    ////////////////////////////////////////////////
    public void increaseFuel(int amount) {
        fuel = Math.min(MAX_FUEL, fuel + amount);
    }

    public void decreaseFuel(int amount) {
        fuel = Math.max(0, fuel - amount);
    }

    public void increaseShield(int amount) {
        shield = Math.min(MAX_SHIELD, shield + amount);
    }

    public void decreaseShield(int amount) {
        shield = Math.max(0, shield - amount);
    }

    public void addAlien() {
        aliens++;
    }

    public void defeatAlien() {
        aliens = Math.max(0, aliens-1);
    }


    //GAME END CONDITIONS
    /////////////////////////////////////////////
    public boolean checkGameOver() {
        if (shield <= 0 || fuel <= 0 || emergencyFailed) {
            gameOver = true;
            gameRunning = false;
        }
        return gameOver;
    }

    public void failEmergency() {
        emergencyFailed = true;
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
    }

}
