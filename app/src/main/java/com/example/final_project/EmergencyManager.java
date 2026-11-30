package com.example.final_project;

import java.util.Random;

public class EmergencyManager {

    //triggers emergency randomly, selects type of emergency, generates oxygen code

    private final Random random = new Random();

    // Emergency types
    public static final String OXYGEN = "OXYGEN";
    public static final String FIRE = "FIRE";

    // RANDOM EMERGENCY
    public String generateEmergency() {

        int choice = random.nextInt(2);

        switch (choice) {
            case 0:
                return OXYGEN;
            case 1:
                return FIRE;
            default:
                return FIRE;
        }
    }


    // RANDOM EMERGENCY DELAY
    public int generateEmergencyDelay() {
        return random.nextInt(GameSettings.maxEmergencyDelay - GameSettings.minEmergencyDelay + 1) + GameSettings.minEmergencyDelay;
    }

    // OXYGEN CODE GENERATOR
    public String generateOxygenCode() {

        StringBuilder code = new StringBuilder();

        for (int i = 0; i < GameSettings.oxygenCodeLength; i++) {
            code.append(random.nextInt(10));
        }

        return code.toString();
    }

}

