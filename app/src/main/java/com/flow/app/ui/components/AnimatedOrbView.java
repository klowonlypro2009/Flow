package com.flow.app.ui.components;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.flow.app.R;

/**
 * FLOW's live holographic identity orb. All elements are drawn at runtime so the
 * orb stays crisp at every screen density and does not depend on bitmap assets.
 */
public class AnimatedOrbView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int cyan;
    private final int blue;
    private final RectF arcBounds = new RectF();
    private float phase;
    private ValueAnimator animator;

    public AnimatedOrbView(Context context) { this(context, null); }

    public AnimatedOrbView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        cyan = ContextCompat.getColor(context, R.color.flow_cyan);
        blue = ContextCompat.getColor(context, R.color.flow_blue);
        setWillNotDraw(false);
        setLayerType(View.LAYER_TYPE_HARDWARE, null);
        textPaint.setColor(Color.WHITE);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTypeface(android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD));
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        startAnimation();
    }

    @Override protected void onDetachedFromWindow() {
        stopAnimation();
        super.onDetachedFromWindow();
    }

    @Override protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        if (visibility == VISIBLE) startAnimation(); else stopAnimation();
    }

    private void startAnimation() {
        if (animator != null || !isAttachedToWindow()) return;
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(5200L);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(value -> {
            phase = (float) value.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    private void stopAnimation() {
        if (animator != null) {
            animator.cancel();
            animator.removeAllUpdateListeners();
            animator = null;
        }
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        final float cx = getWidth() * 0.5f;
        final float cy = getHeight() * 0.5f;
        final float radius = Math.min(getWidth(), getHeight()) * 0.455f;
        final float angle = phase * 360f;
        final float pulse = 1f + 0.025f * (float) Math.sin(phase * Math.PI * 2.0);

        // Broad atmospheric halo and bright central plasma.
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new RadialGradient(cx, cy, radius * 1.08f,
                new int[]{0xAA00DFFF, 0x66316BFF, 0x22205BFF, 0x00168BFF},
                new float[]{0f, 0.42f, 0.72f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, cy, radius * 1.08f, paint);
        paint.setShader(null);

        paint.setShader(new RadialGradient(cx - radius * 0.12f, cy - radius * 0.16f, radius * 0.76f,
                new int[]{0xFF39F4FF, 0xFF168BFF, 0xFF174DCE, 0x00102B77},
                new float[]{0f, 0.30f, 0.68f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, cy, radius * 0.70f * pulse, paint);
        paint.setShader(null);

        // Three crisp rotating energy tracks. Their gaps and highlights make motion obvious.
        drawOrbit(canvas, cx, cy, radius * 0.91f, angle * -0.72f, 0.23f, 0x6649DFFF, dp(1.15f));
        drawOrbit(canvas, cx, cy, radius * 0.77f, angle * 1.12f, 0.34f, 0xAA55E8FF, dp(1.65f));
        drawOrbit(canvas, cx, cy, radius * 0.59f, angle * -1.55f, 0.42f, 0xCC9BF8FF, dp(1.9f));

        // Rotating luminous arc segments.
        drawArc(canvas, cx, cy, radius * 0.98f, angle, 72f, dp(2.2f), 0xCC00E5FF);
        drawArc(canvas, cx, cy, radius * 0.84f, -angle * 1.35f, 48f, dp(2.4f), 0xFF42DFFF);
        drawArc(canvas, cx, cy, radius * 0.66f, angle * 1.8f, 34f, dp(2.8f), 0xFFE0FFFF);

        // Moving satellite lights on separate orbital paths.
        drawSatellite(canvas, cx, cy, radius * 0.91f, angle * -0.72f + 35f, dp(3.5f), 0xFFB9FFFF);
        drawSatellite(canvas, cx, cy, radius * 0.77f, angle * 1.12f + 190f, dp(3.0f), 0xFF00E5FF);
        drawSatellite(canvas, cx, cy, radius * 0.59f, angle * -1.55f + 265f, dp(2.5f), Color.WHITE);

        // A subtle horizontal scan sweep crossing the core.
        float sweepY = cy + (float) Math.sin(phase * Math.PI * 2f) * radius * 0.22f;
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(1.1f));
        paint.setShader(new android.graphics.LinearGradient(cx - radius * 0.46f, sweepY,
                cx + radius * 0.46f, sweepY,
                new int[]{0x0010DFFF, 0xAA8BFFFF, 0xFFBFFFFF, 0x0010DFFF},
                null, Shader.TileMode.CLAMP));
        canvas.drawLine(cx - radius * 0.46f, sweepY, cx + radius * 0.46f, sweepY, paint);
        paint.setShader(null);

        // Center identity mark remains sharp above the animated lighting.
        textPaint.setTextSize(radius * 0.22f);
        drawSpacedText(canvas, "FLOW", cx, cy + radius * 0.075f, radius * 0.035f);
    }

    private void drawOrbit(Canvas canvas, float cx, float cy, float r, float rotation,
                           float alpha, int color, float stroke) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(stroke);
        paint.setColor(color);
        paint.setAlpha(Math.round(alpha * 255f));
        canvas.drawCircle(cx, cy, r, paint);
    }

    private void drawArc(Canvas canvas, float cx, float cy, float r, float rotation,
                         float sweep, float stroke, int color) {
        arcBounds.set(cx - r, cy - r, cx + r, cy + r);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(stroke);
        paint.setColor(color);
        paint.setShader(new SweepGradient(cx, cy,
                new int[]{0x0010DFFF, color, 0x0010DFFF, 0x0010DFFF},
                new float[]{0f, 0.18f, 0.42f, 1f}));
        canvas.save();
        canvas.rotate(rotation, cx, cy);
        canvas.drawArc(arcBounds, 0f, sweep, false, paint);
        canvas.restore();
        paint.setShader(null);
    }

    private void drawSatellite(Canvas canvas, float cx, float cy, float orbitRadius,
                               float degrees, float dotRadius, int color) {
        double radians = Math.toRadians(degrees);
        float x = cx + (float) Math.cos(radians) * orbitRadius;
        float y = cy + (float) Math.sin(radians) * orbitRadius;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
        paint.setShader(new RadialGradient(x, y, dotRadius * 2.8f,
                new int[]{color, 0x0066DDFF}, null, Shader.TileMode.CLAMP));
        canvas.drawCircle(x, y, dotRadius * 2.8f, paint);
        paint.setShader(null);
        paint.setColor(Color.WHITE);
        canvas.drawCircle(x, y, dotRadius * 0.58f, paint);
    }


    private void drawSpacedText(Canvas canvas, String value, float centerX, float baseline, float spacing) {
        float total = 0f;
        for (int i = 0; i < value.length(); i++) total += textPaint.measureText(value, i, i + 1);
        total += spacing * (value.length() - 1);
        float x = centerX - total * 0.5f;
        for (int i = 0; i < value.length(); i++) {
            String letter = value.substring(i, i + 1);
            canvas.drawText(letter, x, baseline, textPaint);
            x += textPaint.measureText(letter) + spacing;
        }
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }
}
