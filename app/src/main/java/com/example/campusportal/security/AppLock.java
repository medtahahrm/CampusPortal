package com.example.campusportal.security;

import android.content.Context;

import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;

import com.example.campusportal.CampusApp;
import com.example.campusportal.R;

/**
 * Verrouillage de l'application par biométrie (empreinte, visage) ou code de l'appareil.
 * Le réglage est propre à l'appareil et demandé à chaque ouverture de l'application.
 */
public final class AppLock {

    private static final String KEY_ENABLED = "app_lock_enabled";
    /** Biométrie (classe 2+) ou, à défaut, code / schéma de l'appareil. Combinaison supportée dès l'API 23. */
    private static final int AUTHENTICATORS = BiometricManager.Authenticators.BIOMETRIC_WEAK
            | BiometricManager.Authenticators.DEVICE_CREDENTIAL;

    public interface Callback {
        void onSuccess();
        void onFailure();
    }

    /** Délai en arrière-plan au-delà duquel on redemande l'empreinte. */
    private static final long RELOCK_AFTER_MS = 60_000L;
    /** Moment où l'application est passée en arrière-plan (0 = au premier plan / déjà déverrouillée). */
    private static long backgroundSince = 0;

    private AppLock() {}

    /** Appelé quand plus aucun écran de l'application n'est visible. */
    public static void onAppBackground() {
        backgroundSince = System.currentTimeMillis();
    }

    public static void markUnlocked() {
        backgroundSince = 0;
    }

    /** Vrai si l'application revient d'un arrière-plan assez long et doit être déverrouillée. */
    public static boolean shouldRelock(Context context) {
        return backgroundSince > 0
                && System.currentTimeMillis() - backgroundSince > RELOCK_AFTER_MS
                && isEnabled(context);
    }

    public static boolean isAvailable(Context context) {
        return BiometricManager.from(context).canAuthenticate(AUTHENTICATORS) == BiometricManager.BIOMETRIC_SUCCESS;
    }

    public static boolean isEnabled(Context context) {
        return context.getSharedPreferences(CampusApp.PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_ENABLED, false) && isAvailable(context);
    }

    public static void setEnabled(Context context, boolean enabled) {
        context.getSharedPreferences(CampusApp.PREFS_NAME, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_ENABLED, enabled).apply();
    }

    public static void authenticate(FragmentActivity activity, Callback callback) {
        BiometricPrompt prompt = new BiometricPrompt(activity, ContextCompat.getMainExecutor(activity),
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) {
                        callback.onSuccess();
                    }

                    @Override
                    public void onAuthenticationError(int errorCode, CharSequence message) {
                        callback.onFailure();
                    }
                    // onAuthenticationFailed : tentative ratée, la boîte reste ouverte pour réessayer
                });
        prompt.authenticate(new BiometricPrompt.PromptInfo.Builder()
                .setTitle(activity.getString(R.string.unlock_title))
                .setSubtitle(activity.getString(R.string.unlock_subtitle))
                .setAllowedAuthenticators(AUTHENTICATORS)
                .build());
    }
}
