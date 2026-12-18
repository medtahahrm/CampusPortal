package com.example.campusportal;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.view.Menu;
import android.view.MenuItem;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

import com.example.campusportal.data.Session;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * Écran de base pour les espaces Étudiant / Enseignant / Admin :
 * menu de la barre d'outils (Paramètres + Déconnexion) et demande
 * de la permission de notifications (Android 13+).
 */
public abstract class PortalActivity extends AppCompatActivity {

    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                // Rien à faire : si refusée, NotificationService ignore simplement l'envoi.
            });

    /**
     * Rôle autorisé à ouvrir cet écran (null = tout utilisateur connecté).
     * Contrôle d'accès côté application : un écran ne s'ouvre jamais pour un autre rôle.
     */
    @androidx.annotation.Nullable
    protected abstract String requiredRole();

    @Override
    protected void onCreate(@androidx.annotation.Nullable android.os.Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String role = requiredRole();
        if (!Session.isLoggedIn(this) || (role != null && !role.equals(Session.getRole(this)))) {
            // Session absente ou rôle non autorisé : retour à la connexion
            startActivity(new Intent(this, LoginActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
            finish();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Retour d'arrière-plan avec verrouillage biométrique actif : on redemande l'empreinte
        if (com.example.campusportal.security.AppLock.shouldRelock(this)) {
            startActivity(new Intent(this, LoginActivity.class).putExtra(LoginActivity.EXTRA_RELOCK, true));
            overridePendingTransition(0, 0);
        }
    }

    /** À appeler depuis onCreate() des écrans qui déclenchent des notifications. */
    protected void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    /** Barre d'outils dégradée avec le nom de l'utilisateur en sous-titre. */
    protected void setupToolbar(MaterialToolbar toolbar) {
        setSupportActionBar(toolbar);
        String name = Session.getFullName(this);
        if (!name.isEmpty()) toolbar.setSubtitle(name);
    }

    /** Remplace le fragment affiché, avec une transition animée (fondu + glissé). */
    protected void swapFragment(int containerId, Fragment fragment, boolean animate) {
        FragmentTransaction tx = getSupportFragmentManager().beginTransaction();
        if (animate) tx.setCustomAnimations(R.anim.fragment_enter, R.anim.fragment_exit);
        tx.replace(containerId, fragment).commit();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.toolbar_logout, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.actionLogout) {
            confirmLogout();
            return true;
        } else if (id == R.id.actionSettings) {
            startActivity(new Intent(this, SettingsActivity.class));
            overridePendingTransition(R.anim.fragment_enter, R.anim.fade_out);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    protected void confirmLogout() {
        new MaterialAlertDialogBuilder(this)
                .setIcon(R.drawable.ic_logout)
                .setTitle(R.string.logout)
                .setMessage(R.string.logout_confirm)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.logout, (d, w) -> {
                    Session.logout(this);
                    Intent intent = new Intent(this, LoginActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
                    finish();
                })
                .show();
    }
}
