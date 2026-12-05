package com.example.final_project;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.core.content.res.ResourcesCompat;

import java.util.Locale;

public class HudView extends View {

    // Size of the Photoshop canvas that bars.png and the planet PNGs were exported from
    private static final float SRC_W = 1049f;
    private static final float SRC_H = 1023f;
    private static final RectF FULL = new RectF(0+30, 0, SRC_W+30, SRC_H);

    // ---- (Photoshop pixels: left, top, right, bottom) ----
    // The fill can hide under the bar PNG, so it doesn't need to be exact.
    private static final RectF TIME_BAR   = new RectF(325, 140, 1010, 180);
    private static final RectF FUEL_BAR = new RectF(325, 390, 1010, 450);
    private static final RectF SHIELD_BAR   = new RectF(325, 650, 1010, 700);

    private static final float TEXT_SIZE = 66f;        // in Photoshop pixels
    private static final float TEXT_GAP = 50f;         // space between text baseline and top of bar
    private static final float ALIENS_X = 325f, ALIENS_Y = 910f;   // aliens label position (baseline)

    // ---- data ----
    private int shield = 100, fuel = 100, aliens = 0, timeRemaining = 0, totalTime = 1;

    // ---- drawing objects (created once) ----
    private Bitmap bars, planet;
    private final Paint bitmapPaint = new Paint();
    private final Paint shieldPaint = new Paint();
    private final Paint fuelPaint = new Paint();
    private final Paint timePaint = new Paint();
    private final Paint textPaint = new Paint();
    private final Paint debugPaint = new Paint();
    private final RectF tmp = new RectF();
    //private final Paint backgroundPaint = new Paint();

    public HudView(Context context) { this(context, null); }
    public HudView(Context context, AttributeSet attrs) { this(context, attrs, 0); }

    public HudView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        //backgroundPaint.setColor(Color.argb(200, 15, 20, 35));
        //backgroundPaint.setStyle(Paint.Style.FILL);

        bitmapPaint.setFilterBitmap(false);            // crisp pixel art
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inScaled = false;
        bars = BitmapFactory.decodeResource(getResources(), R.drawable.progress_bars, opts);

        timePaint.setColor(Color.rgb(244, 45, 30));
        fuelPaint.setColor(Color.rgb(81, 224, 69));
        shieldPaint.setColor(Color.rgb(10, 177, 255));

        textPaint.setColor(Color.WHITE);
        textPaint.setTextSize(TEXT_SIZE);
        textPaint.setAntiAlias(true);

        textPaint.setTypeface(ResourcesCompat.getFont(context, R.font.cute_pixel));

        debugPaint.setStyle(Paint.Style.STROKE);
        debugPaint.setColor(Color.RED);
        debugPaint.setStrokeWidth(2f);
    }

    public void setPlanetResource(int drawableRes) {
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inScaled = false;
        planet = BitmapFactory.decodeResource(getResources(), drawableRes, opts);
        invalidate();
    }

    public void setStats(int shield, int fuel, int aliens, int timeRemaining, int totalTime) {
        this.shield = shield;
        this.fuel = fuel;
        this.aliens = aliens;
        this.timeRemaining = timeRemaining;
        this.totalTime = Math.max(1, totalTime);
        invalidate();
    }

    // Keep the view the same shape as the Photoshop canvas: set only layout_width in XML
    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec);
        setMeasuredDimension(w, Math.round(w * SRC_H / SRC_W));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        float scale = Math.min(getWidth() / SRC_W, getHeight() / SRC_H);
        float offX = (getWidth() - SRC_W * scale) / 2f;
        float offY = (getHeight() - SRC_H * scale) / 2f;

        canvas.save();
        canvas.translate(offX, offY);
        canvas.scale(scale, scale);       // from here on, coordinates are Photoshop pixels
        // Background container behind all HUD components
        //canvas.drawRect(0, 0, 1149, 1500, backgroundPaint);
        // fills
        drawFill(canvas, SHIELD_BAR, shield / 100f, shieldPaint);
        drawFill(canvas, FUEL_BAR, fuel / 100f, fuelPaint);
        float timeProgress = 1f - (timeRemaining / (float) totalTime);
        drawFill(canvas, TIME_BAR, timeProgress, timePaint);

        // planet, then bars on top. Both are the same size as the canvas, so they overlay exactly.
        if (planet != null) canvas.drawBitmap(planet, null, FULL, bitmapPaint);
        if (bars != null) canvas.drawBitmap(bars, null, FULL, bitmapPaint);

        // text above each bar
        canvas.drawText("SHIELD: " + shield + "%", SHIELD_BAR.left - TEXT_GAP, SHIELD_BAR.top - TEXT_GAP, textPaint);
        canvas.drawText("FUEL: " + fuel + "%", FUEL_BAR.left - TEXT_GAP, FUEL_BAR.top - TEXT_GAP, textPaint);
        int m = timeRemaining / 60, s = timeRemaining % 60;
        canvas.drawText(String.format(Locale.US, "TIME: %02d:%02d", m, s),
                TIME_BAR.left - TEXT_GAP, TIME_BAR.top - TEXT_GAP - 5, textPaint);
        canvas.drawText("ALIENS: " + aliens, ALIENS_X - TEXT_GAP, ALIENS_Y, textPaint);

        canvas.restore();
    }

    private void drawFill(Canvas canvas, RectF bar, float fraction, Paint paint) {
        fraction = Math.max(0f, Math.min(1f, fraction));
        tmp.set(bar.left, bar.top, bar.left + bar.width() * fraction, bar.bottom);
        canvas.drawRect(tmp, paint);
    }
}
