package com.example.campusportal.ui;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.TextView;

/** Petites animations réutilisables (apparition, compteur, secousse…). */
public final class Anim {

    private Anim() {}

    /** Fait apparaître les enfants d'un conteneur en cascade (glissé vers le haut + fondu). */
    public static void staggerChildren(ViewGroup parent, long startDelay) {
        for (int i = 0; i < parent.getChildCount(); i++) {
            View child = parent.getChildAt(i);
            if (child.getVisibility() != View.VISIBLE) continue;
            child.setAlpha(0f);
            child.setTranslationY(dp(child, 24));
            child.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setStartDelay(startDelay + i * 70L)
                    .setDuration(420)
                    .setInterpolator(new DecelerateInterpolator(2f))
                    .start();
        }
    }

    /** Apparition avec léger rebond. */
    public static void popIn(View view, long delay) {
        view.setScaleX(0.6f);
        view.setScaleY(0.6f);
        view.setAlpha(0f);
        view.animate()
                .scaleX(1f).scaleY(1f).alpha(1f)
                .setStartDelay(delay)
                .setDuration(480)
                .setInterpolator(new OvershootInterpolator(1.6f))
                .start();
    }

    /** Glisse depuis le bas avec fondu. */
    public static void slideUp(View view, long delay) {
        view.setAlpha(0f);
        view.setTranslationY(dp(view, 60));
        view.animate()
                .alpha(1f).translationY(0f)
                .setStartDelay(delay)
                .setDuration(520)
                .setInterpolator(new DecelerateInterpolator(2.2f))
                .start();
    }

    /** Secousse horizontale (erreur de saisie) + retour haptique. */
    public static void shake(View view) {
        float d = dp(view, 10);
        ObjectAnimator.ofFloat(view, View.TRANSLATION_X, 0, d, -d, d * 0.7f, -d * 0.7f, d * 0.3f, -d * 0.3f, 0)
                .setDuration(450)
                .start();
        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
    }

    /** Compteur animé d'un nombre entier. */
    public static void countUp(TextView view, int target) {
        ValueAnimator animator = ValueAnimator.ofInt(0, target);
        animator.setDuration(900);
        animator.setInterpolator(new DecelerateInterpolator(2f));
        animator.addUpdateListener(a -> view.setText(String.valueOf(a.getAnimatedValue())));
        animator.start();
    }

    /** Compteur animé d'une note (format français, ex. "14,5"). */
    public static void countUpScore(TextView view, double target) {
        ValueAnimator animator = ValueAnimator.ofFloat(0f, (float) target);
        animator.setDuration(1100);
        animator.setInterpolator(new DecelerateInterpolator(2f));
        animator.addUpdateListener(a ->
                view.setText(com.example.campusportal.data.Grade.formatScore((float) a.getAnimatedValue())));
        animator.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                view.setText(com.example.campusportal.data.Grade.formatScore(target));
            }
        });
        animator.start();
    }

    /** Effet "appui" : réduit légèrement la vue pendant le toucher. */
    public static void pressEffect(View view) {
        view.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case android.view.MotionEvent.ACTION_DOWN:
                    v.animate().scaleX(0.96f).scaleY(0.96f).setDuration(90).start();
                    break;
                case android.view.MotionEvent.ACTION_UP:
                case android.view.MotionEvent.ACTION_CANCEL:
                    v.animate().scaleX(1f).scaleY(1f).setDuration(140).start();
                    break;
            }
            return false; // laisse passer le clic
        });
    }

    static float dp(View v, float value) {
        return value * v.getResources().getDisplayMetrics().density;
    }
}
