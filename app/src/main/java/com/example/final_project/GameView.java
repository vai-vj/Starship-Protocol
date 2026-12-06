package com.example.final_project;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.os.SystemClock;
import android.util.Log;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class GameView extends SurfaceView implements SurfaceHolder.Callback, Runnable {

    private final GameState gameState = GameState.getInstance();
    private static final String TAG = "GameView";

    // ---------- tunables ----------
    public int targetingDurationMs = 2000;      // hold time (in ms) needed to lock on
    private static final int ASTEROID_COUNT = 10;
    private static final long LASER_LIFETIME_MS = 300;
    private static final float ASTEROID_HIT_FRACTION = 1.2f; // asteroid blocking radius vs. drawn radius
    private static final float ALIEN_HIT_FRACTION = 0.6f;    // <1 shrinks the alien's targetable box
    private static final int VISIBILITY_SAMPLES = 6;         // NxN sample grid to determine if asteroid covers alien

    public interface GameEventListener {
        void onLockStarted();
        void onLockLost();
        void onAlienDestroyed();
    }
    private GameEventListener listener;
    public void setGameEventListener(GameEventListener l) { listener = l; }

    // ---------- state ----------
    private final SurfaceHolder holder;
    private Thread thread;
    private volatile boolean running = false;

    private volatile int w = 0, h = 0;
    private float time = 0f;                    // seconds of game time, used for hovering

    private Bitmap alienImg, asteroidImg, spaceImg, shipBitmap;
    private final Paint bitmapPaint = new Paint();
    private final Paint fallbackPaint = new Paint();
    private final Paint reticlePaint = new Paint();
    private final Paint lockedReticlePaint = new Paint();
    private final Paint laserPaint = new Paint();
    private final Paint innerLaserPaint = new Paint();
    private final Paint laserGlowPaint = new Paint();
    private final Paint hudPaint = new Paint();
    private final Paint barPaint = new Paint();

    private final List<Alien> aliens = new ArrayList<>();
    private final List<Asteroid> asteroids = new ArrayList<>();
    private final List<Laser> lasers = new ArrayList<>();
    private final RectF tmpRect = new RectF();
    Rect fullscreenRect;

    private volatile float reticleX = -1, reticleY = -1;   // center
    private volatile float reticleSize = 100;
    private float lastTouchX, lastTouchY;
    private float hudLockProgress = 0f;

    private HudView hudView;

    private static class Alien {
        float centerX, centerY, ampX, ampY, phX, phY, speedX, speedY;
        float x, y;
        long lockStartMs = 0;                 // 0 = not locked

        Alien(int w, int h, float size) {
            ampX = 45 + (float) Math.random() * 120; //how far the alien hovers horizontally
            ampY = 18 + (float) Math.random() * 20; //how far the alien hovers vertically
            float marginX = ampX + size, marginY = ampY + size;
            centerX = marginX + (float) Math.random() * Math.max(1, w - 2 * marginX); //xPos the alien hovers around
            centerY = marginY + (float) Math.random() * Math.max(1, h * 0.8f - 2 * marginY); //yPos the alien hovers around
            phX = (float) (Math.random() * Math.PI * 2); //phase offsets
            phY = (float) (Math.random() * Math.PI * 2); //phase offsets
            speedX = 0.4f + (float) Math.random() * 0.6f; //how fast the alien hovers horizontally
            speedY = 1f + (float) Math.random() * 0.9f; //how fast the alien hovers vertically
            x = centerX; y = centerY;
        }

        void update(float t) {
            x = centerX + (float) Math.sin(t * speedX + phX) * ampX;
            y = centerY + (float) Math.sin(t * speedY + phY) * ampY;
        }
    }

    private static class Asteroid {
        float x, y, vx, vy, angle, spin, size;

        Asteroid(int w, int h, float baseSize) {
            size = baseSize * (0.7f + (float) Math.random() * 0.6f);
            x = (float) Math.random() * w;
            y = (float) Math.random() * h;
            double dir = Math.random() * Math.PI * 2;
            float speed = 15 + (float) Math.random() * 35;
            vx = (float) Math.cos(dir) * speed;
            vy = (float) Math.sin(dir) * speed;
            angle = (float) Math.random() * 360f;
            spin = (Math.random() < 0.5 ? -1 : 1) * (5 + (float) Math.random() * 15);
        }

        void update(float dt, int w, int h) {
            x += vx * dt;
            y += vy * dt;
            angle += spin * dt;
            if (x < -size) x = w + size; else if (x > w + size) x = -size;
            if (y < -size) y = h + size; else if (y > h + size) y = -size;
        }
    }

    private static class Laser {
        float targetX, targetY; long startMs;
        Laser(float targetX, float targetY, long startMs) { this.targetX = targetX; this.targetY = targetY; this.startMs = startMs; }
    }

    // ---------- setup ----------
    public GameView(Context context) {
        super(context);
        holder = getHolder();
        holder.addCallback(this);

        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inScaled = false;                       // crisp pixel art
        alienImg = BitmapFactory.decodeResource(getResources(), R.drawable.ufo, opts);
        asteroidImg = BitmapFactory.decodeResource(getResources(), R.drawable.asteroid, opts);
        spaceImg = BitmapFactory.decodeResource(getResources(), R.drawable.space, opts);
        shipBitmap = BitmapFactory.decodeResource(getResources(), R.drawable.spaceship);
        shipBitmap = Bitmap.createScaledBitmap(shipBitmap, 400, 400, false);
        // decodeResource returns null for XML/vector drawables - log it instead of crashing later
        if (alienImg == null) Log.e(TAG, "R.drawable.ufo did not decode to a Bitmap (is it a PNG?)");
        if (asteroidImg == null) Log.e(TAG, "R.drawable.asteroid did not decode to a Bitmap (is it a PNG?)");
        if (spaceImg == null) Log.e(TAG, "R.drawable.space did not decode to a Bitmap (is it a PNG?)");

        bitmapPaint.setFilterBitmap(false);
        bitmapPaint.setAntiAlias(false);
        fallbackPaint.setColor(Color.MAGENTA);

        reticlePaint.setStyle(Paint.Style.STROKE);
        reticlePaint.setStrokeWidth(5f);
        reticlePaint.setColor(Color.GREEN);
        lockedReticlePaint.set(reticlePaint);
        lockedReticlePaint.setColor(Color.RED);

        innerLaserPaint.setColor(Color.rgb(255, 210, 190));
        innerLaserPaint.setStrokeWidth(5f);
        laserPaint.setColor(Color.rgb(255, 80, 75));
        laserPaint.setStrokeWidth(13f);
        laserGlowPaint.setColor(Color.argb(90, 255, 115, 110));
        laserGlowPaint.setStrokeWidth(22f);

        hudPaint.setColor(Color.WHITE);
        hudPaint.setTextSize(40f);
        barPaint.setStyle(Paint.Style.FILL);
    }

    // ---------- surface lifecenterYcle ----------
    @Override public void surfaceCreated(SurfaceHolder holder) {
        running = true;
        thread = new Thread(this, "GameLoop");
        thread.start();
    }

    @Override public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
        w = width;
        h = height;
        fullscreenRect = new Rect(0, 0, w, h);
        reticleSize = h / 6f;
        if (reticleX < 0) { reticleX = w / 2f; reticleY = h / 2f; }
        if (asteroids.isEmpty()) {
            for (int i = 0; i < ASTEROID_COUNT; i++) asteroids.add(new Asteroid(w, h, h / 4.5f));
        }
    }

    @Override public void surfaceDestroyed(SurfaceHolder holder) {
        running = false;
        try { if (thread != null) thread.join(); } catch (InterruptedException ignored) {}
    }

    // ---------- input ----------
    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (!gameState.gameRunning || gameState.gameOver) {
            return true;
        }

        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                lastTouchX = e.getX();
                lastTouchY = e.getY();
                break;
            case MotionEvent.ACTION_MOVE:
                float newX = reticleX + (e.getX() - lastTouchX);
                float newY = reticleY + (e.getY() - lastTouchY);
                reticleX = Math.max(0, Math.min(w, newX));
                reticleY = Math.max(0, Math.min(h, newY));
                lastTouchX = e.getX();
                lastTouchY = e.getY();
                break;
        }
        return true;
    }

    // ---------- game loop ----------
    @Override
    public void run() {
        long last = SystemClock.elapsedRealtime();
        while (running && gameState.gameRunning && !gameState.gameOver) {
            long now = SystemClock.elapsedRealtime();
            float dt = Math.min((now - last) / 1000f, 0.1f); //delta time
            last = now;

            if (w > 0 && h > 0) update(now, dt);

            Canvas c = null;
            try {
                c = holder.lockCanvas();
                if (c != null) drawFrame(c);
            } finally {
                if (c != null) holder.unlockCanvasAndPost(c);
            }

            long spent = SystemClock.elapsedRealtime() - now;
            if (spent < 16) {
                try { Thread.sleep(16 - spent); } catch (InterruptedException ignored) {}
            }
        }
    }

    private float alienSize() {
        return h / 8f;
    }

    // True if at least one sampled point of (alien box ∩ reticle) is not covered by an asteroid.
    private boolean isAlienTargetable(Alien a, float rl, float rt, float rr, float rb) {
        float half = alienSize() * ALIEN_HIT_FRACTION / 2f;
        float l = Math.max(rl, a.x - half); //left edge of overlap rectangle (reticle and alien hitbox overlap)
        float r = Math.min(rr, a.x + half); //right edge of overlap rectangle (reticle and alien hitbox overlap)
        float t = Math.max(rt, a.y - half); //top edge of overlap rectangle (reticle and alien hitbox overlap)
        float b = Math.min(rb, a.y + half); //bottom edge of overlap rectangle (reticle and alien hitbox overlap)
        if (l >= r || t >= b) return false; // reticle isn't touching the alien at all

        final int n = VISIBILITY_SAMPLES;
        for (int i = 0; i < n; i++) {
            float px = l + (r - l) * (i + 0.5f) / n;
            for (int j = 0; j < n; j++) {
                float py = t + (b - t) * (j + 0.5f) / n;
                if (!coveredByAsteroid(px, py)) return true; //px and py are sample points
            }
        }
        return false; // everything under the reticle is hidden
    }

    private boolean coveredByAsteroid(float px, float py) {
        for (Asteroid s : asteroids) {
            float rad = s.size * 0.5f * ASTEROID_HIT_FRACTION; //asteroids blocking radius
            float dx = px - s.x;
            float dy = py - s.y;
            if (dx * dx + dy * dy <= rad * rad) return true; //checks if point is inside asteroid circle
        }
        return false;
    }

    private void update(long now, float dt) {
        time += dt;

        // sync with the global alien count
        int targetCount = ShipState.get().getAlienCount();
        while (aliens.size() < targetCount) aliens.add(new Alien(w, h, alienSize()));

        for (Alien a : aliens) a.update(time);
        for (Asteroid s : asteroids) s.update(dt, w, h);

        float half = reticleSize / 2f;
        float rl = reticleX - half, rt = reticleY - half, rr = reticleX + half, rb = reticleY + half;
        float best = 0f;

        Iterator<Alien> it = aliens.iterator();
        while (it.hasNext()) {
            Alien a = it.next();

            if (isAlienTargetable(a, rl, rt, rr, rb)) {
                if (a.lockStartMs == 0) {
                    a.lockStartMs = now;
                    if (listener != null) listener.onLockStarted();
                }
                float progress = (now - a.lockStartMs) / (float) targetingDurationMs;
                if (progress >= 1f) {
                    GameAudio.playSfx(GameAudio.Sfx.LASER, 1f);
                    lasers.add(new Laser(a.x, a.y, now));
                    ShipState.get().alienKilled();
                    if (listener != null) listener.onAlienDestroyed();
                    it.remove();
                    continue;
                }
                best = Math.max(best, progress);
            } else if (a.lockStartMs != 0) {
                a.lockStartMs = 0;                         // timer resets when reticle lock is broken
                if (listener != null) listener.onLockLost();
            }
        }
        hudLockProgress = best;

        Iterator<Laser> li = lasers.iterator();
        while (li.hasNext()) if (now - li.next().startMs > LASER_LIFETIME_MS) li.remove();
    }

    private void drawFrame(Canvas c) {
        c.drawColor(Color.rgb(4, 8, 24));
        c.drawBitmap(spaceImg, null, fullscreenRect, bitmapPaint);

        float as = alienSize();
        for (Alien a : aliens) {
            tmpRect.set(a.x - as / 2, a.y - as / 2, a.x + as / 2, a.y + as / 2);
            if (alienImg != null) c.drawBitmap(alienImg, null, tmpRect, bitmapPaint);
            else c.drawRect(tmpRect, fallbackPaint);
        }

        for (Asteroid s : asteroids) {   // drawn after aliens so they are on top
            c.save();
            c.rotate(s.angle, s.x, s.y);
            tmpRect.set(s.x - s.size / 2, s.y - s.size / 2, s.x + s.size / 2, s.y + s.size / 2);
            if (asteroidImg != null) c.drawBitmap(asteroidImg, null, tmpRect, bitmapPaint);
            else c.drawOval(tmpRect, fallbackPaint);
            c.restore();
        }

        long now = SystemClock.elapsedRealtime();
        for (Laser l : lasers) {
            c.drawLine(w / 2f, h, l.targetX, l.targetY, laserGlowPaint);
            c.drawLine(w / 2f, h, l.targetX, l.targetY, laserPaint);
            c.drawLine(w / 2f, h, l.targetX, l.targetY, innerLaserPaint);
        }

        //drawing the reticle box and crosshair
        float half = reticleSize / 2f;
        float fifth = reticleSize / 5f;
        c.drawRect(reticleX - half, reticleY - half, reticleX + half, reticleY + half,
                hudLockProgress > 0 ? lockedReticlePaint : reticlePaint);
        c.drawLine(reticleX - fifth, reticleY, reticleX + fifth, reticleY,
            hudLockProgress > 0 ? lockedReticlePaint : reticlePaint);
        c.drawLine(reticleX,reticleY - fifth, reticleX, reticleY + fifth,
                hudLockProgress > 0 ? lockedReticlePaint : reticlePaint);

        //debug text to see number of aliens on screen. Possibly useful for the users to see
        //c.drawText("Aliens: " + ShipState.get().getAlienCount(), 30, 60, hudPaint);

        //progress bar for locking onto the aliens. Move this or similar to the actual cockpit UI later
        float barW = w * 0.25f, barH = 30f, bx = w - barW - 30, by = 30;
        barPaint.setColor(Color.argb(120, 255, 255, 255));
        c.drawRect(bx, by, bx + barW, by + barH, barPaint);
        barPaint.setColor(Color.RED);
        c.drawRect(bx, by, bx + barW * hudLockProgress, by + barH, barPaint);

        //draw spaceship
        c.drawBitmap(shipBitmap, (w / 2f) - 200, h - 500 / 2f, bitmapPaint);
    }
}