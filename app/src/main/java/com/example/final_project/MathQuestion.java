package com.example.final_project;

import java.util.Random;

public class MathQuestion {

    private final Random random = new Random();

    private String mathQuestion;
    private int answer;

    //MATH PROBLEM GENERATOR
    public void generateMath() {
        int operation = random.nextInt(4);
        int a,b;

        switch(operation) {
            //addition
            case 0:
                a = random.nextInt(20) + 1;
                b = random.nextInt(20) + 1;

                mathQuestion = a + " + " + b;
                answer = a + b;
                break;

            case 1:
                a = random.nextInt(20) + 1;
                b = random.nextInt(20) + 1;

                // Prevent negative answers
                if (a < b) {
                    int temp = a;
                    a = b;
                    b = temp;
                }

                mathQuestion = a + " - " + b;
                answer = a - b;
                break;

            case 2:
                a = random.nextInt(12) + 1;
                b = random.nextInt(12) + 1;

                mathQuestion = a + " x " + b;
                answer = a * b;
                break;

            case 3:
                b = random.nextInt(12) + 1;
                answer = random.nextInt(12) + 1;

                //division problem with integer answer
                a = b * answer;

                mathQuestion = a + " / " + b;
                break;
        }
    }

    public String getQuestion() {
        return mathQuestion;
    }

    public int getAnswer() {
        return answer;
    }

    public boolean checkAnswer(int playerAnswer) {
        return playerAnswer == answer;
    }
}
