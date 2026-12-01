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


    // ==============================
    // DIFFICULTY PRESETS
    // ==============================

    public static void setEasy() {
        destinationTime = 360;

        fuelDecreaseInterval = 8;
        fuelDecreaseAmount = 1;

        minEmergencyDelay = 30;
        maxEmergencyDelay = 60;

        oxygenCodeLength = 3;
        oxygenCodeDisplayTime = 12;
        oxygenResponseTime = 20;

        fireResponseTime = 25;

        asteroidShieldDamage = 5;
        alienShieldDamage = 3;
    }

    public static void setNormal() {
        destinationTime = 300;

        fuelDecreaseInterval = 5;
        fuelDecreaseAmount = 3;

        minEmergencyDelay = 15;
        maxEmergencyDelay = 45;

        oxygenCodeLength = 4;
        oxygenCodeDisplayTime = 9;
        oxygenResponseTime = 13;

        fireResponseTime = 20;

        asteroidShieldDamage = 10;
        alienShieldDamage = 5;
    }

    public static void setHard() {
        destinationTime = 240;

        fuelDecreaseInterval = 3;
        fuelDecreaseAmount = 2;

        minEmergencyDelay = 10;
        maxEmergencyDelay = 30;

        oxygenCodeLength = 6;
        oxygenCodeDisplayTime = 7;
        oxygenResponseTime = 10;

        fireResponseTime = 15;

        asteroidShieldDamage = 15;
        alienShieldDamage = 10;
    }
}
