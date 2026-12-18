package com.example.campusportal.security;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Locale;

/**
 * Protection contre les essais de mots de passe à répétition (force brute).
 *
 * Par identifiant : 5 essais libres, puis blocage de 30 s qui double à chaque nouvel échec
 * (30 s, 1 min, 2 min…) dans la limite de 15 min. Une connexion réussie remet le compteur à zéro.
 */
public final class LoginGuard {

    private static final String PREFS = "login_guard";
    static final int FREE_ATTEMPTS = 5;
    private static final long BASE_LOCK_MS = 30_000L;
    private static final long MAX_LOCK_MS = 15 * 60_000L;

    private LoginGuard() {}

    /** Temps de blocage restant pour cet identifiant (0 si la connexion est autorisée). */
    public static long remainingLockMs(Context ctx, String username) {
        long until = prefs(ctx).getLong(key(username, "until"), 0);
        return Math.max(0, until - System.currentTimeMillis());
    }

    /** Enregistre un échec ; renvoie la durée de blocage appliquée (0 si pas encore bloqué). */
    public static long recordFailure(Context ctx, String username) {
        SharedPreferences p = prefs(ctx);
        int failures = p.getInt(key(username, "count"), 0) + 1;
        long lock = lockDurationFor(failures);
        p.edit()
                .putInt(key(username, "count"), failures)
                .putLong(key(username, "until"), lock > 0 ? System.currentTimeMillis() + lock : 0)
                .apply();
        return lock;
    }

    public static void recordSuccess(Context ctx, String username) {
        prefs(ctx).edit()
                .remove(key(username, "count"))
                .remove(key(username, "until"))
                .apply();
    }

    /** Nombre d'essais restants avant blocage. */
    public static int attemptsLeft(Context ctx, String username) {
        return Math.max(0, FREE_ATTEMPTS - prefs(ctx).getInt(key(username, "count"), 0));
    }

    static long lockDurationFor(int failures) {
        if (failures < FREE_ATTEMPTS) return 0;
        int exponent = Math.min(failures - FREE_ATTEMPTS, 10);
        return Math.min(BASE_LOCK_MS << exponent, MAX_LOCK_MS);
    }

    /** "45 s" ou "2 min 30 s". */
    public static String format(long ms) {
        long s = (ms + 999) / 1000;
        if (s < 60) return s + " s";
        long m = s / 60, rest = s % 60;
        return rest == 0 ? m + " min" : String.format(Locale.FRANCE, "%d min %02d s", m, rest);
    }

    private static String key(String username, String field) {
        return username.toLowerCase(Locale.ROOT) + "." + field;
    }

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
