package com.example.campusportal.data;

import android.content.Context;
import android.content.SharedPreferences;

public final class Session {

    public static final String ROLE_STUDENT = "STUDENT";
    public static final String ROLE_TEACHER = "TEACHER";
    public static final String ROLE_ADMIN = "ADMIN";

    private static final String PREFS = "campus_session";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_ROLE = "role";
    private static final String KEY_FULL_NAME = "full_name";
    private static final String KEY_SEMESTER = "semester";

    private Session() {}

    public static void save(Context context, User user) {
        SharedPreferences.Editor editor = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit();
        editor.putLong(KEY_USER_ID, user.id);
        editor.putString(KEY_USERNAME, user.username);
        editor.putString(KEY_ROLE, user.role);
        editor.putString(KEY_FULL_NAME, user.fullName);
        editor.putString(KEY_SEMESTER, user.semester);
        editor.apply();
    }

    public static boolean isLoggedIn(Context context) {
        return prefs(context).contains(KEY_USERNAME);
    }

    public static String getUsername(Context context) {
        return prefs(context).getString(KEY_USERNAME, "");
    }

    public static String getRole(Context context) {
        return prefs(context).getString(KEY_ROLE, "");
    }

    public static String getFullName(Context context) {
        return prefs(context).getString(KEY_FULL_NAME, "");
    }

    public static String getSemester(Context context) {
        return prefs(context).getString(KEY_SEMESTER, "");
    }

    /**
     * Vérifie que le compte de la session existe toujours avec le même rôle
     * (l'administrateur a pu le supprimer ou le modifier depuis la dernière connexion).
     */
    public static boolean isStillValid(Context context) {
        String username = getUsername(context);
        if (username.isEmpty()) return false;
        android.database.Cursor c = context.getContentResolver().query(CampusContract.UserEntry.CONTENT_URI,
                new String[]{CampusContract.UserEntry.COL_ROLE},
                CampusContract.UserEntry.COL_USERNAME + " = ?", new String[]{username}, null);
        if (c == null) return false;
        try {
            return c.moveToFirst() && getRole(context).equals(c.getString(0));
        } finally {
            c.close();
        }
    }

    /**
     * Déconnexion complète : session effacée, rappels annulés et relevés PDF supprimés du cache
     * (ils contiennent des notes et ne doivent pas rester sur l'appareil pour l'utilisateur suivant).
     */
    public static void logout(Context context) {
        String username = getUsername(context);
        if (!username.isEmpty() && ROLE_STUDENT.equals(getRole(context))) {
            for (Assignment a : CampusRepository.assignmentsForStudent(context, username, getSemester(context))) {
                com.example.campusportal.service.ReminderScheduler.cancel(context, a.id);
            }
        }
        deleteRecursively(new java.io.File(context.getCacheDir(), "transcripts"));
        prefs(context).edit().clear().apply();
    }

    private static void deleteRecursively(java.io.File f) {
        if (f == null || !f.exists()) return;
        java.io.File[] children = f.listFiles();
        if (children != null) for (java.io.File child : children) deleteRecursively(child);
        //noinspection ResultOfMethodCallIgnored
        f.delete();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}