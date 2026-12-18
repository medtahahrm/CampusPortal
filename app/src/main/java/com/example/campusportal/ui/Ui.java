package com.example.campusportal.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.text.format.DateUtils;
import android.view.View;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.campusportal.R;

import java.util.Calendar;
import java.util.Locale;

/** Utilitaires d'affichage : couleurs des cours, avatars, dates relatives, mentions. */
public final class Ui {

    private Ui() {}

    private static final int[] COURSE_COLORS = {
            R.color.course_1, R.color.course_2, R.color.course_3,
            R.color.course_4, R.color.course_5, R.color.course_6
    };

    /** Couleur stable associée à un cours (même cours → même couleur partout). */
    public static int courseColor(Context context, long courseId) {
        int index = (int) (Math.abs(courseId) % COURSE_COLORS.length);
        return ContextCompat.getColor(context, COURSE_COLORS[index]);
    }

    /** Couleur stable dérivée d'un texte (nom d'utilisateur…). */
    public static int colorFor(Context context, String key) {
        int hash = key == null ? 0 : key.hashCode();
        return ContextCompat.getColor(context, COURSE_COLORS[Math.abs(hash % COURSE_COLORS.length)]);
    }

    /** Initiales : "Développement Android" → "DA", "Amine" → "AM". */
    public static String initials(String text) {
        if (text == null || text.trim().isEmpty()) return "?";
        String[] words = text.trim().replace("Pr. ", "").split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String w : words) {
            if (w.isEmpty() || !Character.isLetterOrDigit(w.charAt(0))) continue;
            sb.append(Character.toUpperCase(w.charAt(0)));
            if (sb.length() == 2) break;
        }
        if (sb.length() == 1 && words[0].length() > 1) {
            sb.append(Character.toUpperCase(words[0].charAt(1)));
        }
        return sb.length() == 0 ? "?" : sb.toString();
    }

    /** Applique initiales + couleur à une pastille ronde (TextView avec bg_avatar). */
    public static void bindAvatar(TextView avatar, String label, int color) {
        avatar.setText(initials(label));
        avatar.setBackgroundTintList(ColorStateList.valueOf(color));
    }

    /** "il y a 5 minutes", "hier"… */
    public static CharSequence relativeTime(long timestamp) {
        return DateUtils.getRelativeTimeSpanString(timestamp, System.currentTimeMillis(),
                DateUtils.MINUTE_IN_MILLIS, DateUtils.FORMAT_ABBREV_RELATIVE);
    }

    /** Couleur du texte d'une note (/20). */
    public static int gradeColor(Context context, double score) {
        if (score >= 14) return ContextCompat.getColor(context, R.color.grade_good);
        if (score >= 10) return ContextCompat.getColor(context, R.color.grade_mid);
        return ContextCompat.getColor(context, R.color.grade_bad);
    }

    /** Couleur de fond douce d'une note (/20). */
    public static int gradeSoftColor(Context context, double score) {
        if (score >= 14) return ContextCompat.getColor(context, R.color.grade_good_bg);
        if (score >= 10) return ContextCompat.getColor(context, R.color.grade_mid_bg);
        return ContextCompat.getColor(context, R.color.grade_bad_bg);
    }

    /** Mention selon le barème français. */
    public static String mention(double average) {
        if (average >= 16) return "Très bien";
        if (average >= 14) return "Bien";
        if (average >= 12) return "Assez bien";
        if (average >= 10) return "Passable";
        return "Insuffisant";
    }

    /** Date du jour, ex. "Jeudi 19 novembre". */
    public static String todayLabel() {
        String s = new java.text.SimpleDateFormat("EEEE d MMMM", Locale.FRANCE).format(new java.util.Date());
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    /** Configure une vue view_empty_state (icône + titre + sous-titre). */
    public static void bindEmpty(View root, int icon, int title, int subtitle) {
        ((android.widget.ImageView) root.findViewById(R.id.emptyIcon)).setImageResource(icon);
        ((TextView) root.findViewById(R.id.emptyTitle)).setText(title);
        ((TextView) root.findViewById(R.id.emptySubtitle)).setText(subtitle);
    }

    /** Affiche l'état vide avec une petite animation, ou le masque. */
    public static void showEmpty(View root, boolean show) {
        if (show && root.getVisibility() != View.VISIBLE) {
            root.setVisibility(View.VISIBLE);
            Anim.popIn(root, 80);
        } else if (!show) {
            root.setVisibility(View.GONE);
        }
    }

    /** Couleurs standard des indicateurs "tirer pour actualiser". */
    public static void styleSwipe(androidx.swiperefreshlayout.widget.SwipeRefreshLayout swipe) {
        swipe.setColorSchemeResources(R.color.campus_primary, R.color.campus_accent, R.color.campus_secondary);
        swipe.setProgressBackgroundColorSchemeResource(R.color.campus_surface);
    }

    public static void visible(View view, boolean visible) {
        view.setVisibility(visible ? View.VISIBLE : View.GONE);
    }
}
