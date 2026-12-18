package com.example.campusportal;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.inputmethod.EditorInfo;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.splashscreen.SplashScreen;

import com.example.campusportal.admin.AdminActivity;
import com.example.campusportal.data.CampusContract;
import com.example.campusportal.data.PasswordHasher;
import com.example.campusportal.data.Session;
import com.example.campusportal.data.User;
import com.example.campusportal.data.CampusRepository;
import com.example.campusportal.security.AppLock;
import com.example.campusportal.security.LoginGuard;
import com.example.campusportal.student.StudentActivity;
import com.example.campusportal.teacher.TeacherActivity;
import com.example.campusportal.ui.Anim;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class LoginActivity extends AppCompatActivity {

    /** Hachage factice (mot de passe aléatoire) utilisé pour égaliser le temps de réponse. */
    private static String dummyHash;

    /** Ouverture en mode "re-verrouillage" (retour d'arrière-plan) : on ne fait que déverrouiller. */
    public static final String EXTRA_RELOCK = "relock";
    private boolean relockOnly = false;

    private static synchronized String dummyHash() {
        if (dummyHash == null) dummyHash = PasswordHasher.hash(java.util.UUID.randomUUID().toString());
        return dummyHash;
    }

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final List<ValueAnimator> ambientAnimators = new ArrayList<>();

    private TextInputLayout tilUsername, tilPassword;
    private TextInputEditText editUsername, editPassword;
    private MaterialButton btnLogin;
    private CircularProgressIndicator progress;
    private View card;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Écran de démarrage natif (doit précéder super.onCreate)
        SplashScreen.installSplashScreen(this);
        super.onCreate(savedInstanceState);

        // Session enregistrée mais compte supprimé ou rôle modifié par l'administration : on la ferme.
        if (Session.isLoggedIn(this) && !Session.isStillValid(this)) {
            Session.logout(this);
        }

        // Retour après mise en arrière-plan : seulement l'écran de verrouillage, puis on revient.
        if (getIntent().getBooleanExtra(EXTRA_RELOCK, false)) {
            if (!Session.isLoggedIn(this)) {
                // Session fermée entre-temps : on repart d'un écran de connexion propre
                startActivity(new Intent(this, LoginActivity.class)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
                finish();
                return;
            }
            relockOnly = true;
            // "Retour" ne doit pas permettre de contourner le verrouillage
            getOnBackPressedDispatcher().addCallback(this, new androidx.activity.OnBackPressedCallback(true) {
                @Override
                public void handleOnBackPressed() {
                    moveTaskToBack(true);
                }
            });
            showLockScreen();
            return;
        }

        // Session déjà ouverte : déverrouillage éventuel, puis espace correspondant au rôle.
        if (Session.isLoggedIn(this)) {
            if (AppLock.isEnabled(this)) {
                showLockScreen();
            } else {
                routeToRoleScreen(Session.getRole(this), false);
            }
            return;
        }

        setContentView(R.layout.activity_login);
        ((TextView) findViewById(R.id.loginFooter)).setText(getString(R.string.footer_version, versionName()));

        tilUsername = findViewById(R.id.tilUsername);
        tilPassword = findViewById(R.id.tilPassword);
        editUsername = findViewById(R.id.editUsername);
        editPassword = findViewById(R.id.editPassword);
        btnLogin = findViewById(R.id.btnLogin);
        progress = findViewById(R.id.loginProgress);
        card = findViewById(R.id.loginCard);

        btnLogin.setOnClickListener(v -> attemptLogin());
        Anim.pressEffect(btnLogin);
        editPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptLogin();
                return true;
            }
            return false;
        });

        // Efface l'erreur dès que l'utilisateur corrige
        editUsername.setOnFocusChangeListener((v, f) -> clearError(tilUsername));
        editPassword.setOnFocusChangeListener((v, f) -> clearError(tilPassword));

        // Accès rapide aux comptes de démo
        findViewById(R.id.chipDemoStudent).setOnClickListener(v -> fillDemo("student1"));
        findViewById(R.id.chipDemoTeacher).setOnClickListener(v -> fillDemo("teacher1"));
        findViewById(R.id.chipDemoAdmin).setOnClickListener(v -> fillDemo("admin"));

        playEntranceAnimation();
    }

    /** Écran verrouillé : empreinte / code de l'appareil avant d'entrer. */
    private void showLockScreen() {
        setContentView(R.layout.activity_lock);
        String name = Session.getFullName(this);
        ((TextView) findViewById(R.id.lockUser)).setText(name.isEmpty() ? Session.getUsername(this) : name);
        Anim.popIn(findViewById(R.id.lockIcon), 100);

        Runnable prompt = () -> {
            if (isFinishing() || isDestroyed()) return;
            AppLock.authenticate(this, new AppLock.Callback() {
            @Override
            public void onSuccess() {
                AppLock.markUnlocked();
                if (relockOnly) {
                    finish(); // retour à l'écran où l'utilisateur se trouvait
                    overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
                } else {
                    routeToRoleScreen(Session.getRole(LoginActivity.this), true);
                }
            }

            @Override
            public void onFailure() {
                Anim.shake(findViewById(R.id.lockIcon));
            }
            });
        };
        findViewById(R.id.btnUnlock).setOnClickListener(v -> prompt.run());
        findViewById(R.id.btnOtherAccount).setOnClickListener(v -> {
            Session.logout(this);
            if (relockOnly) {
                // Ferme aussi l'espace resté ouvert derrière l'écran de verrouillage
                startActivity(new Intent(this, LoginActivity.class)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
                finish();
                return;
            }
            recreate();
        });
        // Ouvre directement la demande d'empreinte
        mainHandler.postDelayed(prompt, 350);
    }

    private String versionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "";
        }
    }

    private void playEntranceAnimation() {
        Anim.popIn(findViewById(R.id.loginLogo), 120);
        Anim.slideUp(findViewById(R.id.loginTitle), 220);
        Anim.slideUp(findViewById(R.id.loginTagline), 300);
        Anim.slideUp(card, 380);
        Anim.slideUp(findViewById(R.id.loginDemoLabel), 520);
        Anim.slideUp(findViewById(R.id.loginDemoChips), 580);

        // Bulles qui "flottent" doucement en arrière-plan
        float d = getResources().getDisplayMetrics().density;
        floatAround(findViewById(R.id.bubble1), 14 * d, 4200);
        floatAround(findViewById(R.id.bubble2), -18 * d, 5200);
        floatAround(findViewById(R.id.bubble3), 10 * d, 3600);
    }

    private void floatAround(View view, float distance, long duration) {
        ObjectAnimator animator = ObjectAnimator.ofFloat(view, View.TRANSLATION_Y, 0f, distance);
        animator.setDuration(duration);
        animator.setRepeatMode(ValueAnimator.REVERSE);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setInterpolator(new AccelerateDecelerateInterpolator());
        animator.start();
        ambientAnimators.add(animator);
    }

    private void fillDemo(String username) {
        editUsername.setText(username);
        editPassword.setText(username);
        clearError(tilUsername);
        clearError(tilPassword);
        btnLogin.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
    }

    private void attemptLogin() {
        String username = text(editUsername).toLowerCase(java.util.Locale.ROOT);
        // Mot de passe pris tel quel (les espaces font partie du mot de passe)
        String password = editPassword.getText() == null ? "" : editPassword.getText().toString();

        if (username.isEmpty()) tilUsername.setError(getString(R.string.field_required));
        else clearError(tilUsername);
        if (password.isEmpty()) tilPassword.setError(getString(R.string.field_required));
        else clearError(tilPassword);
        if (username.isEmpty() || password.isEmpty()) {
            Anim.shake(card);
            return;
        }

        // Trop d'échecs récents pour cet identifiant : connexion temporairement bloquée
        long locked = LoginGuard.remainingLockMs(this, username);
        if (locked > 0) {
            tilPassword.setError(getString(R.string.login_locked, LoginGuard.format(locked)));
            Anim.shake(card);
            return;
        }

        setLoading(true);
        // Vérification hors du thread principal (le hachage PBKDF2 prend quelques dizaines de ms)
        executor.execute(() -> {
            long start = System.currentTimeMillis();
            User user = findUser(username, password);
            // Durée minimale pour que l'animation de chargement soit perceptible
            long wait = Math.max(0, 450 - (System.currentTimeMillis() - start));
            mainHandler.postDelayed(() -> onLoginResult(username, user), wait);
        });
    }

    private void onLoginResult(String username, User user) {
        if (isFinishing() || isDestroyed()) return;
        if (user == null) {
            setLoading(false);
            long lock = LoginGuard.recordFailure(this, username);
            int left = LoginGuard.attemptsLeft(this, username);
            if (lock > 0) {
                tilPassword.setError(getString(R.string.login_locked, LoginGuard.format(lock)));
            } else if (left <= 2) {
                tilPassword.setError(getResources().getQuantityString(R.plurals.login_attempts_left, left, left));
            } else {
                tilPassword.setError(getString(R.string.invalid_credentials));
            }
            Anim.shake(card);
            return;
        }
        LoginGuard.recordSuccess(this, username);
        Session.save(this, user);
        btnLogin.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        routeToRoleScreen(user.role, true);
    }

    private void setLoading(boolean loading) {
        btnLogin.setEnabled(!loading);
        btnLogin.setText(loading ? "" : getString(R.string.login_button));
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        editUsername.setEnabled(!loading);
        editPassword.setEnabled(!loading);
    }

    /** Retire le message d'erreur ET l'espace réservé sous le champ. */
    private static void clearError(TextInputLayout til) {
        til.setError(null);
        til.setErrorEnabled(false);
    }

    private static String text(TextInputEditText edit) {
        return edit.getText() == null ? "" : edit.getText().toString().trim();
    }

    private User findUser(String username, String password) {
        Cursor cursor = getContentResolver().query(
                CampusContract.UserEntry.CONTENT_URI, null,
                CampusContract.UserEntry.COL_USERNAME + " = ?",
                new String[]{username}, null);

        User result = null;
        if (cursor != null) {
            if (!cursor.moveToFirst()) {
                // Identifiant inconnu : on calcule quand même un hachage pour que le temps de réponse
                // ne révèle pas quels identifiants existent.
                PasswordHasher.verify(password, dummyHash());
            } else {
                String storedHash = cursor.getString(cursor.getColumnIndexOrThrow(CampusContract.UserEntry.COL_PASSWORD));
                if (!PasswordHasher.verify(password, storedHash)) {
                    cursor.close();
                    return null;
                }
                // Ancien format de hachage : on le remplace par le format actuel (plus robuste)
                if (PasswordHasher.needsRehash(storedHash)) {
                    CampusRepository.updatePassword(this, username, password);
                }
                long id = cursor.getLong(cursor.getColumnIndexOrThrow(CampusContract.UserEntry._ID));
                String role = cursor.getString(cursor.getColumnIndexOrThrow(CampusContract.UserEntry.COL_ROLE));
                String fullName = cursor.getString(cursor.getColumnIndexOrThrow(CampusContract.UserEntry.COL_FULL_NAME));
                String semester = cursor.getString(cursor.getColumnIndexOrThrow(CampusContract.UserEntry.COL_SEMESTER));
                result = new User(id, username, role, fullName, semester);
            }
            cursor.close();
        }
        return result;
    }

    private void routeToRoleScreen(String role, boolean animate) {
        Intent intent;
        switch (role) {
            case Session.ROLE_TEACHER:
                intent = new Intent(this, TeacherActivity.class);
                break;
            case Session.ROLE_ADMIN:
                intent = new Intent(this, AdminActivity.class);
                break;
            default:
                intent = new Intent(this, StudentActivity.class);
                break;
        }
        startActivity(intent);
        if (animate) overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
        finish();
    }

    @Override
    protected void onDestroy() {
        mainHandler.removeCallbacksAndMessages(null);
        for (ValueAnimator a : ambientAnimators) a.cancel();
        ambientAnimators.clear();
        executor.shutdown();
        super.onDestroy();
    }
}
