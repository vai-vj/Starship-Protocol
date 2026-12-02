package com.example.final_project;

public class GameSettings {

    public static int destinationTime = 300;

    // Fuel depletion rate
    public static int fuelDecreaseInterval = 5; //sec
    public static int fuelDecreaseAmount = 3;

    // Emergency timing (seconds)
    public static int minEmergencyDelay = 15;
    public static int maxEmergencyDelay = 45;

    // Oxygen emergency
    public static int oxygenCodeLength = 5;
    public static int oxygenCodeDisplayTime = 5;
    public static final int oxygenMemorizationDelay = 3;
    public static int oxygenResponseTime = 13;

    // Fire emergency
    public static int fireHoldDuration = 5;
    public static int fireResponseTime = 20;

    // Shield repair
    public static int shieldRepairAmount = 5;

    // Asteroids
    public static int asteroidShieldDamage = 5;

    // Alien attacks
    public static int alienShieldDamage = 1;
    public static int alienAttackInterval = 10;

    // Alien Spawning
    public static int alienSpawnRateMs = 10000;
    public static int alienCap = 15;

    // Difficulty so that other activities know what planet to draw
    public static String difficulty = "";

    // ==============================
    // DIFFICULTY PRESETS
    // ==============================

    public static void setEasy() {
        destinationTime = 360;

        fuelDecreaseInterval = 8;
        fuelDecreaseAmount = 3;

        minEmergencyDelay = 30;
        maxEmergencyDelay = 60;

        oxygenCodeLength = 3;
        oxygenCodeDisplayTime = 9;
        oxygenResponseTime = 20;

        fireResponseTime = 25;

        asteroidShieldDamage = 5;
        alienShieldDamage = 2;
        alienAttackInterval = 12;

        difficulty = "easy";
    }

    public static void setNormal() {
        destinationTime = 300;

        fuelDecreaseInterval = 6;
        fuelDecreaseAmount = 5;

        minEmergencyDelay = 15;
        maxEmergencyDelay = 45;

        oxygenCodeLength = 4;
        oxygenCodeDisplayTime = 9;
        oxygenResponseTime = 13;

        fireResponseTime = 20;

        asteroidShieldDamage = 10;
        alienShieldDamage = 4;
        alienAttackInterval = 10;

        difficulty = "normal";
    }

    public static void setHard() {
        destinationTime = 240;

        fuelDecreaseInterval = 4;
        fuelDecreaseAmount = 5;

        minEmergencyDelay = 10;
        maxEmergencyDelay = 30;

        oxygenCodeLength = 6;
        oxygenCodeDisplayTime = 7;
        oxygenResponseTime = 10;

        fireResponseTime = 15;

        asteroidShieldDamage = 15;
        alienShieldDamage = 5;
        alienAttackInterval = 9;

        difficulty = "hard";
    }
}
