package com.example.campusportal.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.SweepGradient;
import android.graphics.Matrix;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.campusportal.R;

/**
 * Anneau de progression animé avec dégradé (ex. moyenne générale /20).
 * Utilisation : ring.setProgress(0.72f, true);
 */
public class ProgressRingView extends View {

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint knobPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bounds = new RectF();
    private final Matrix shaderMatrix = new Matrix();

    private float progress = 0f;      // 0..1 (affiché)
    private float strokeWidth;
    private int[] colors;

    public ProgressRingView(Context context) { this(context, null); }

    public ProgressRingView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        strokeWidth = 12 * getResources().getDisplayMetrics().density;

        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeWidth(strokeWidth);
        trackPaint.setStrokeCap(Paint.Cap.ROUND);
        trackPaint.setColor(ContextCompat.getColor(context, R.color.campus_surface_variant));

        arcPaint.setStyle(Paint.Style.STROKE);
        arcPaint.setStrokeWidth(strokeWidth);
        arcPaint.setStrokeCap(Paint.Cap.ROUND);

        knobPaint.setColor(Color.WHITE);

        colors = new int[]{
                ContextCompat.getColor(context, R.color.gradient_start),
                ContextCompat.getColor(context, R.color.campus_secondary),
                ContextCompat.getColor(context, R.color.gradient_end),
                ContextCompat.getColor(context, R.color.gradient_start)
        };
    }

    /** Couleurs du dégradé de l'arc (le premier est répété en fin pour une boucle propre). */
    public void setColors(int... newColors) {
        int[] c = new int[newColors.length + 1];
        System.arraycopy(newColors, 0, c, 0, newColors.length);
        c[newColors.length] = newColors[0];
        colors = c;
        updateShader();
        invalidate();
    }

    public void setTrackColor(int color) {
        trackPaint.setColor(color);
        invalidate();
    }

    public void setProgress(float target, boolean animate) {
        float clamped = Math.max(0f, Math.min(1f, target));
        if (!animate) {
            progress = clamped;
            invalidate();
            return;
        }
        ValueAnimator animator = ValueAnimator.ofFloat(0f, clamped);
        animator.setDuration(1200);
        animator.setInterpolator(new DecelerateInterpolator(2f));
        animator.addUpdateListener(a -> {
            progress = (float) a.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        float half = strokeWidth / 2f + 2;
        float size = Math.min(w, h);
        float left = (w - size) / 2f, top = (h - size) / 2f;
        bounds.set(left + half, top + half, left + size - half, top + size - half);
        updateShader();
    }

    private void updateShader() {
        if (bounds.isEmpty()) return;
        SweepGradient shader = new SweepGradient(bounds.centerX(), bounds.centerY(), colors, null);
        shaderMatrix.setRotate(-90, bounds.centerX(), bounds.centerY());
        shader.setLocalMatrix(shaderMatrix);
        arcPaint.setShader(shader);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawArc(bounds, 0, 360, false, trackPaint);
        if (progress <= 0f) return;
        float sweep = 360f * progress;
        canvas.drawArc(bounds, -90, sweep, false, arcPaint);

        // Petit point blanc au bout de l'arc
        double angle = Math.toRadians(-90 + sweep);
        float r = bounds.width() / 2f;
        float x = (float) (bounds.centerX() + r * Math.cos(angle));
        float y = (float) (bounds.centerY() + r * Math.sin(angle));
        canvas.drawCircle(x, y, strokeWidth * 0.22f, knobPaint);
    }
}
