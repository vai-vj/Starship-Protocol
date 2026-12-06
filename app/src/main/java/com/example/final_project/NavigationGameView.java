package com.example.final_project;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.util.AttributeSet;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Rect;

import java.util.ArrayList;
import java.util.Random;

public class NavigationGameView extends SurfaceView implements SurfaceHolder.Callback, Runnable, SensorEventListener {
    private final GameState gameState = GameState.getInstance();

    private Thread gameThread;
    private boolean running;

    private final SurfaceHolder holder;
    private final Paint paint;
    private final Random random;

    private SensorManager sensorManager;
    private Sensor accelerometer;

    private Bitmap shipBitmap;
    private Bitmap asteroidBitmap;
    private Bitmap fuelBitmap;
    private Bitmap backgroundBitmap;

    private float shipRotation = 0;

    private float shipX;
    private float shipY;
    private static final float SHIP_SPEED = 2.5f;

    private static final float NEUTRAL_TILT_X = 5f;

    private static final float SHIP_RADIUS = 80f;
    private static final float ASTEROID_RADIUS = 50f;
    private static final float FUEL_RADIUS = 45f;

    private ArrayList<Asteroid> asteroids;
    private ArrayList<FuelPickup> fuelPickups;

    public NavigationGameView(Context context, AttributeSet attrs) {
        super(context, attrs);

        holder = getHolder();
        holder.addCallback(this);

        paint = new Paint();
        random = new Random();

        initializeSensor(context);

        backgroundBitmap = BitmapFactory.decodeResource(getResources(), R.drawable.space);

        fuelBitmap = BitmapFactory.decodeResource(getResources(), R.drawable.fuel);
        fuelBitmap = Bitmap.createScaledBitmap(fuelBitmap, 70, 120, false);

        shipBitmap = BitmapFactory.decodeResource(getResources(), R.drawable.spaceship);
        shipBitmap = Bitmap.createScaledBitmap(shipBitmap, 200, 200, false);

        asteroidBitmap = BitmapFactory.decodeResource(getResources(), R.drawable.asteroid);
        int asteroidSize = (175 + (int)(Math.random() * 150));
        asteroidBitmap = Bitmap.createScaledBitmap(asteroidBitmap, asteroidSize, asteroidSize, false);

        paint.setFilterBitmap(false);
        paint.setAntiAlias(false);

        asteroids = new ArrayList<>();
        fuelPickups = new ArrayList<>();
    }
/*
    public NavigationGameView(Context context) {
        super(context);

        holder = getHolder();
        holder.addCallback(this);

        paint = new Paint();
        random = new Random();

        initializeSensor(context);

        backgroundBitmap = BitmapFactory.decodeResource(getResources(), R.drawable.space);

        fuelBitmap = BitmapFactory.decodeResource(getResources(), R.drawable.fuel);
        fuelBitmap = Bitmap.createScaledBitmap(fuelBitmap, 70, 120, false);

        shipBitmap = BitmapFactory.decodeResource(getResources(), R.drawable.spaceship);
        shipBitmap = Bitmap.createScaledBitmap(shipBitmap, 200, 200, false);

        asteroidBitmap = BitmapFactory.decodeResource(getResources(), R.drawable.asteroid);
        asteroidBitmap = Bitmap.createScaledBitmap(asteroidBitmap, 128, 128, false);

        paint.setFilterBitmap(false);
        paint.setAntiAlias(false);

        asteroids = new ArrayList<>();
        fuelPickups = new ArrayList<>();
    }*/

    private void initializeSensor(Context context) {
        sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
    }

    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        shipX = getWidth() / 2f;
        shipY = getHeight() * 0.8f;

        asteroids.clear();
        fuelPickups.clear();

        for (int i = 0; i < 7; i++) {
            spawnAsteroid();
        }

        for (int i = 0; i < 1; i++) {
            spawnFuel();
        }

        running = true;

        sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_GAME);

        gameThread = new Thread(this);
        gameThread.start();
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        running = false;
        sensorManager.unregisterListener(this);

        try {
            if (gameThread != null) {
                gameThread.join();
            }
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
    }

    @Override
    public void run() {
        while (running) {
            update();

            drawGame();

            try {
                Thread.sleep(16);

            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
    }

    private void update() {
        if (!gameState.gameRunning || gameState.gameOver) {
            running = false;
            return;
        }

        for (Asteroid asteroid : asteroids) {
            if (asteroid.x < 0 || asteroid.x > getWidth()) {
                asteroid.speedX *= -1;
            }

            asteroid.y += asteroid.speedY;
            asteroid.x += asteroid.speedX;
            asteroid.rotation += asteroid.rotationSpeed;

            if (asteroid.y > getHeight() + 100) {
                asteroid.x = random.nextInt(Math.max(getWidth(), 100));
                asteroid.y = -random.nextInt(300);

                asteroid.speedX = -3f + random.nextFloat() * 6f;
                asteroid.speedY = 8f + random.nextFloat() * 8f;
            }
        }

        checkAsteroidCollisions();
        checkFuelCollisions();

        keepShipOnScreen();
    }

    private void drawGame() {
        if (!holder.getSurface().isValid()) {
            return;
        }

        Canvas canvas = holder.lockCanvas();

        if (backgroundBitmap != null) {
            canvas.drawBitmap(backgroundBitmap, null, new Rect(0, 0, getWidth(), getHeight()), null);
        } else {
            canvas.drawColor(Color.BLACK);
        }

        paint.setColor(Color.rgb(255, 179, 0));

        for (FuelPickup fuelPickup : fuelPickups) {
            if (fuelBitmap != null) {
                canvas.drawBitmap(fuelBitmap, fuelPickup.x - fuelBitmap.getWidth() / 2f, fuelPickup.y - fuelBitmap.getHeight() / 2f, null);

            } else {
                paint.setColor(Color.rgb(255, 179, 0));
                canvas.drawCircle(fuelPickup.x, fuelPickup.y, FUEL_RADIUS, paint);
            }
        }

        if (shipBitmap != null) {
            canvas.save();

            canvas.rotate(shipRotation, shipX, shipY);

            canvas.drawBitmap(shipBitmap, shipX - shipBitmap.getWidth() / 2f, shipY - shipBitmap.getHeight() / 2f, null);

            canvas.restore();
        } else {
            paint.setColor(Color.CYAN);

            canvas.drawCircle(shipX, shipY, SHIP_RADIUS, paint);
        }

        paint.setColor(Color.GRAY);

        for (Asteroid asteroid : asteroids) {
            if (asteroidBitmap != null) {
                canvas.save();

                canvas.rotate(asteroid.rotation, asteroid.x, asteroid.y);

                canvas.drawBitmap(asteroidBitmap, asteroid.x - asteroidBitmap.getWidth() / 2f, asteroid.y - asteroidBitmap.getHeight() / 2f, null);

                canvas.restore();

            } else {
                paint.setColor(Color.GRAY);
                canvas.drawCircle(asteroid.x, asteroid.y, ASTEROID_RADIUS, paint);
            }
        }

        holder.unlockCanvasAndPost(canvas);
    }

    private void spawnAsteroid() {
        float x;
        boolean valid;

        do {
            valid = true;

            x = random.nextInt(Math.max(getWidth(), 100));

            for (Asteroid asteroid : asteroids) {
                if (Math.abs(asteroid.x - x) < 120) {
                    valid = false;
                    break;
                }
            }

        } while (!valid);

        float y = -random.nextInt(Math.max(getHeight(), 100));

        float speedX = -3f + random.nextFloat() * 6f;

        float speedY = 8f + random.nextFloat() * 8f;

        asteroids.add(new Asteroid(x, y, speedX, speedY));
    }

    private void spawnFuel() {
        float x;
        float y;

        boolean valid;

        do {
            valid = true;

            x = FUEL_RADIUS + random.nextInt(Math.max((int)(getWidth() - (2 * FUEL_RADIUS)), 1));

            y = FUEL_RADIUS + random.nextInt(Math.max((int)(getHeight() - (2 * FUEL_RADIUS)), 1));

            float dx = x - shipX;
            float dy = y - shipY;

            float distance = (float)Math.sqrt(dx * dx + dy * dy);

            if (distance < 300) {
                valid = false;
            }

            for (FuelPickup fuel : fuelPickups) {
                dx = x - fuel.x;
                dy = y - fuel.y;

                distance = (float)Math.sqrt(dx * dx + dy * dy);

                if (distance < 150) {
                    valid = false;
                    break;
                }
            }

        } while (!valid);

        fuelPickups.add(new FuelPickup(x, y));
    }

    private void checkAsteroidCollisions() {

        if (!gameState.gameRunning || gameState.gameOver) {
            return;
        }

        for (Asteroid asteroid : asteroids) {
            float dx = shipX - asteroid.x;

            float dy = shipY - asteroid.y;

            float distance = (float) Math.sqrt(dx * dx + dy * dy);

            if (distance < SHIP_RADIUS + ASTEROID_RADIUS) {
                gameState.decreaseShield(GameSettings.asteroidShieldDamage);
                GameAudio.playSfx(GameAudio.Sfx.CRASH, 0.95f);
                gameState.checkGameOver();

                asteroid.x = getValidAsteroidX();
                asteroid.y = -random.nextInt(300);

                asteroid.speedX = -3f + random.nextFloat() * 6f;
                asteroid.speedY = 8f + random.nextFloat() * 8f;

                break;
            }
        }
    }

    private void checkFuelCollisions() {

        if (!gameState.gameRunning || gameState.gameOver) {
            return;
        }

        for (int i = 0; i < fuelPickups.size(); i++) {
            FuelPickup pickup = fuelPickups.get(i);

            float dx = shipX - pickup.x;
            float dy = shipY - pickup.y;

            float distance = (float)Math.sqrt(dx * dx + dy * dy);

            if (distance < SHIP_RADIUS + FUEL_RADIUS) {
                gameState.increaseFuel(10);
                GameAudio.playSfx(GameAudio.Sfx.REFUEL, 1f);

                fuelPickups.remove(i);
                spawnFuel();

                break;
            }
        }
    }

    private void keepShipOnScreen() {
        float halfShipWidth = shipBitmap.getWidth() / 2f;
        float halfShipHeight = shipBitmap.getHeight() / 2f;

        shipX = Math.max(halfShipWidth, Math.min(shipX, getWidth() - halfShipWidth));
        shipY = Math.max(halfShipHeight, Math.min(shipY, getHeight() - halfShipHeight));
    }

    @Override
    public void onSensorChanged(SensorEvent event) {

        if (!gameState.gameRunning || gameState.gameOver) {
            return;
        }

        float tiltX = event.values[0];
        float tiltY = event.values[1];

        float horizontalInput = Math.max(-8f, Math.min(tiltY, 8f));

        float verticalInput = Math.max(-8f, Math.min(tiltX - NEUTRAL_TILT_X, 8f));

        if (Math.abs(horizontalInput) < 0.6f) {
            horizontalInput = 0f;
        }

        if (Math.abs(verticalInput) < 0.6f) {
            verticalInput = 0f;
        }

        shipX += horizontalInput * SHIP_SPEED;
        shipY += verticalInput * SHIP_SPEED;

        shipRotation = horizontalInput * 4f;

        shipRotation = Math.max(-25f, Math.min(shipRotation, 25f));

        keepShipOnScreen();
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    public int getShield() {
        return gameState.shield;
    }

    public int getFuel() {
        return gameState.fuel;
    }

    private float getValidAsteroidX() {
        float x;
        boolean valid;

        do {
            valid = true;

            x = random.nextInt(Math.max(getWidth(), 100));

            for (Asteroid asteroid : asteroids) {
                if (Math.abs(asteroid.x - x) < 120) {
                    valid = false;
                    break;
                }
            }

        } while (!valid);

        return x;
    }
}
