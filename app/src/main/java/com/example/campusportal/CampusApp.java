package com.example.campusportal;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDelegate;

import com.example.campusportal.security.AppLock;

public class CampusApp extends Application {

    public static final String PREFS_NAME = "campus_prefs";
    /** Ancienne préférence (booléen) conservée pour la migration. */
    public static final String KEY_DARK_MODE = "dark_mode";
    /** Mode de thème : MODE_NIGHT_NO / MODE_NIGHT_YES / MODE_NIGHT_FOLLOW_SYSTEM. */
    public static final String KEY_THEME_MODE = "theme_mode";

    @Override
    public void onCreate() {
        super.onCreate();
        AppCompatDelegate.setDefaultNightMode(getThemeMode(this));

        // Compte les écrans visibles pour savoir quand l'application passe en arrière-plan
        // (utilisé par le re-verrouillage biométrique).
        registerActivityLifecycleCallbacks(new ActivityLifecycleCallbacks() {
            private int started = 0;

            @Override public void onActivityStarted(@NonNull Activity a) { started++; }

            @Override public void onActivityStopped(@NonNull Activity a) {
                started--;
                if (started <= 0 && !a.isChangingConfigurations()) {
                    started = 0;
                    AppLock.onAppBackground();
                }
            }

            @Override public void onActivityCreated(@NonNull Activity a, @Nullable Bundle b) {}
            @Override public void onActivityResumed(@NonNull Activity a) {}
            @Override public void onActivityPaused(@NonNull Activity a) {}
            @Override public void onActivitySaveInstanceState(@NonNull Activity a, @NonNull Bundle b) {}
            @Override public void onActivityDestroyed(@NonNull Activity a) {}
        });
    }

    public static int getThemeMode(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        if (prefs.contains(KEY_THEME_MODE)) {
            return prefs.getInt(KEY_THEME_MODE, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        }
        if (prefs.contains(KEY_DARK_MODE)) {
            // Migration de l'ancien interrupteur clair / sombre
            return prefs.getBoolean(KEY_DARK_MODE, false)
                    ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO;
        }
        return AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
    }

    public static void setThemeMode(Context context, int mode) {
        context.getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit()
                .putInt(KEY_THEME_MODE, mode)
                .remove(KEY_DARK_MODE)
                .apply();
        AppCompatDelegate.setDefaultNightMode(mode);
    }
}
