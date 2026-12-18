package com.example.campusportal.student;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.campusportal.R;
import com.example.campusportal.data.Grade;
import com.example.campusportal.data.GradeStats;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.slider.Slider;

import java.util.List;

/**
 * Simulateur d'objectif : quelle moyenne obtenir sur les k prochaines évaluations
 * pour atteindre une moyenne générale visée ?
 *
 * Avec n notes de somme S et un objectif T : il faut x = (T·(n+k) − S) / k.
 */
public final class GoalSimulator {

    private GoalSimulator() {}

    /** Moyenne nécessaire sur les k prochaines évaluations (peut être < 0 ou > 20). */
    static double required(double sum, int count, double target, int remaining) {
        return (target * (count + remaining) - sum) / remaining;
    }

    public static void show(Context ctx, List<Grade> grades) {
        GradeStats stats = GradeStats.of(grades);
        double sum = stats.average * stats.count;

        BottomSheetDialog sheet = new BottomSheetDialog(ctx);
        View v = LayoutInflater.from(ctx).inflate(R.layout.bottom_sheet_simulator, null, false);
        sheet.setContentView(v);

        TextView current = v.findViewById(R.id.simCurrent);
        current.setText(stats.isEmpty() ? ctx.getString(R.string.no_grades_yet)
                : ctx.getString(R.string.simulator_current, Grade.formatScore(stats.average), stats.count));

        Slider target = v.findViewById(R.id.simTarget);
        MaterialButtonToggleGroup remaining = v.findViewById(R.id.simRemaining);
        TextView targetValue = v.findViewById(R.id.simTargetValue);
        TextView resultValue = v.findViewById(R.id.simResultValue);
        TextView resultText = v.findViewById(R.id.simResultText);
        View resultBox = v.findViewById(R.id.simResultBox);

        // Objectif par défaut : un demi-point au-dessus de la moyenne actuelle (au moins 10)
        float start = stats.isEmpty() ? 12f : (float) Math.min(20, Math.max(10, Math.ceil(stats.average * 2) / 2 + 0.5));
        target.setValue(start);

        Runnable update = () -> {
            double t = target.getValue();
            int k = remainingCount(remaining.getCheckedButtonId());
            targetValue.setText(Grade.formatScore(t) + "/20");
            double x = required(sum, stats.count, t, k);

            int color;
            if (x <= 0) {
                resultValue.setText("0");
                resultText.setText(R.string.simulator_reached);
                color = ContextCompat.getColor(ctx, R.color.grade_good);
            } else if (x > 20) {
                resultValue.setText(Grade.formatScore(x));
                resultText.setText(ctx.getString(R.string.simulator_impossible, Grade.formatScore(x)));
                color = ContextCompat.getColor(ctx, R.color.grade_bad);
            } else {
                resultValue.setText(Grade.formatScore(x));
                resultText.setText(ctx.getString(R.string.simulator_need, Grade.formatScore(x)));
                // Vert : accessible ; orange : demande un effort ; rouge : très difficile
                int res = x <= 12 ? R.color.grade_good : x <= 16 ? R.color.grade_mid : R.color.grade_bad;
                color = ContextCompat.getColor(ctx, res);
            }
            resultValue.setTextColor(color);
            resultBox.setBackgroundTintList(ColorStateList.valueOf(
                    androidx.core.graphics.ColorUtils.setAlphaComponent(color, 30)));
        };

        target.addOnChangeListener((s, value, fromUser) -> update.run());
        remaining.addOnButtonCheckedListener((g, id, checked) -> { if (checked) update.run(); });
        update.run();
        sheet.show();
    }

    private static int remainingCount(int buttonId) {
        if (buttonId == R.id.simRemaining1) return 1;
        if (buttonId == R.id.simRemaining3) return 3;
        if (buttonId == R.id.simRemaining4) return 4;
        return 2;
    }
}
