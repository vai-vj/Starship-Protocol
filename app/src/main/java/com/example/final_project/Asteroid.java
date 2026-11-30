package com.example.final_project;

public class Asteroid {
    public float x;
    public float y;
    public float speedX;
    public float speedY;

    public float rotation;
    public float rotationSpeed;

    public Asteroid(float x, float y, float speedX, float speedY) {
        this.x = x;
        this.y = y;
        this.speedX = speedX;
        this.speedY = speedY;

        this.rotation = 0f;
        this.rotationSpeed = (float)(Math.random() * 6f - 3f);
    }
}