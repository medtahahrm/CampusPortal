package com.example.campusportal.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;

import com.example.campusportal.R;

import java.util.ArrayList;
import java.util.List;

/**
 * Histogramme animé dessiné à la main (aucune librairie externe).
 * Chaque barre a un libellé, une valeur, une couleur et un texte de valeur.
 * Une ligne de seuil pointillée optionnelle peut être affichée (ex. 10/20).
 */
public class BarChartView extends View {

    public static class Bar {
        final String label;
        final float value;
        final int color;
        final String valueText;

        public Bar(String label, float value, int color, String valueText) {
            this.label = label;
            this.value = value;
            this.color = color;
            this.valueText = valueText;
        }
    }

    private final List<Bar> bars = new ArrayList<>();
    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thresholdPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint labelPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint valuePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Path thresholdPath = new Path();
    private final Path barPath = new Path();

    private float maxValue = 20f;
    private float threshold = -1f;
    private String thresholdLabel = null;
    private float animProgress = 1f;
    private String emptyText = "Aucune donnée";
    private final float density;

    public BarChartView(Context context) { this(context, null); }

    public BarChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        density = getResources().getDisplayMetrics().density;

        gridPaint.setColor(ContextCompat.getColor(context, R.color.campus_divider));
        gridPaint.setStrokeWidth(density);

        thresholdPaint.setStyle(Paint.Style.STROKE);
        thresholdPaint.setStrokeWidth(1.5f * density);
        thresholdPaint.setColor(ContextCompat.getColor(context, R.color.grade_bad));
        thresholdPaint.setPathEffect(new DashPathEffect(new float[]{6 * density, 5 * density}, 0));

        labelPaint.setColor(ContextCompat.getColor(context, R.color.campus_text_secondary));
        labelPaint.setTextSize(11 * density);
        labelPaint.setTextAlign(Paint.Align.CENTER);

        valuePaint.setColor(ContextCompat.getColor(context, R.color.campus_on_surface));
        valuePaint.setTextSize(12 * density);
        valuePaint.setFakeBoldText(true);
        valuePaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setMaxValue(float max) { this.maxValue = Math.max(1f, max); invalidate(); }

    public void setThreshold(float value, String label) {
        this.threshold = value;
        this.thresholdLabel = label;
        invalidate();
    }

    public void setEmptyText(String text) { this.emptyText = text; invalidate(); }

    public void setBars(List<Bar> newBars, boolean animate) {
        bars.clear();
        bars.addAll(newBars);
        if (!animate) {
            animProgress = 1f;
            invalidate();
            return;
        }
        ValueAnimator animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(900);
        animator.setInterpolator(new DecelerateInterpolator(2f));
        animator.addUpdateListener(a -> {
            animProgress = (float) a.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth(), h = getHeight();
        float padTop = 22 * density;
        float labelArea = 24 * density;
        float chartBottom = h - labelArea;
        float chartHeight = chartBottom - padTop;

        // Lignes de grille (4 niveaux)
        for (int i = 0; i <= 4; i++) {
            float y = padTop + chartHeight * i / 4f;
            canvas.drawLine(0, y, w, y, gridPaint);
        }

        if (bars.isEmpty()) {
            labelPaint.setTextSize(13 * density);
            canvas.drawText(emptyText, w / 2f, padTop + chartHeight / 2f, labelPaint);
            labelPaint.setTextSize(11 * density);
            return;
        }

        int n = bars.size();
        float slot = w / n;
        float barWidth = Math.min(slot * 0.56f, 44 * density);
        float radius = Math.min(barWidth / 2f, 10 * density);

        for (int i = 0; i < n; i++) {
            Bar bar = bars.get(i);
            float cx = slot * i + slot / 2f;
            float ratio = Math.max(0f, Math.min(1f, bar.value / maxValue)) * animProgress;
            float top = chartBottom - chartHeight * ratio;

            // Barre avec dégradé vertical (couleur → couleur atténuée)
            barPaint.setShader(new LinearGradient(0, top, 0, chartBottom,
                    bar.color, ColorUtils.setAlphaComponent(bar.color, 110), Shader.TileMode.CLAMP));
            rect.set(cx - barWidth / 2f, top, cx + barWidth / 2f, chartBottom);
            if (rect.height() > 0.5f) {
                // Coins arrondis en haut seulement (un seul tracé : pas de double transparence)
                float r = Math.min(radius, rect.height());
                barPath.reset();
                barPath.addRoundRect(rect, new float[]{r, r, r, r, 0, 0, 0, 0}, Path.Direction.CW);
                canvas.drawPath(barPath, barPaint);
            }

            // Valeur au-dessus
            valuePaint.setAlpha((int) (255 * animProgress));
            canvas.drawText(bar.valueText, cx, top - 6 * density, valuePaint);

            // Libellé (tronqué si trop long)
            CharSequence label = TextUtils.ellipsize(bar.label, labelPaint, slot - 6 * density, TextUtils.TruncateAt.END);
            canvas.drawText(label, 0, label.length(), cx, h - 6 * density, labelPaint);
        }

        // Ligne de seuil (ex. moyenne de validation 10/20)
        if (threshold >= 0) {
            float y = chartBottom - chartHeight * (threshold / maxValue);
            thresholdPath.reset();
            thresholdPath.moveTo(0, y);
            thresholdPath.lineTo(w, y);
            canvas.drawPath(thresholdPath, thresholdPaint);
            if (thresholdLabel != null) {
                labelPaint.setTextAlign(Paint.Align.RIGHT);
                labelPaint.setColor(thresholdPaint.getColor());
                canvas.drawText(thresholdLabel, w - 2 * density, y - 4 * density, labelPaint);
                labelPaint.setTextAlign(Paint.Align.CENTER);
                labelPaint.setColor(ContextCompat.getColor(getContext(), R.color.campus_text_secondary));
            }
        }
    }
}
