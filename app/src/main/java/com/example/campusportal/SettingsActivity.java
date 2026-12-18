package com.example.campusportal;

import android.content.DialogInterface;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.Menu;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatDelegate;

import com.example.campusportal.data.CampusRepository;
import com.example.campusportal.data.PasswordHasher;
import com.example.campusportal.data.Session;
import com.example.campusportal.ui.Anim;
import com.example.campusportal.ui.Ui;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class SettingsActivity extends PortalActivity {

    private static final int MIN_PASSWORD_LENGTH = 6;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) return; // accès refusé (voir PortalActivity)
        setContentView(R.layout.activity_settings);

        MaterialToolbar toolbar = findViewById(R.id.toolbarSettings);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        bindProfile();
        bindThemePicker();
        bindAppLock();
        bindVersion();

        findViewById(R.id.cardChangePassword).setOnClickListener(v -> showChangePasswordDialog());
        findViewById(R.id.btnSettingsLogout).setOnClickListener(v -> confirmLogout());

        if (savedInstanceState == null) {
            Anim.staggerChildren(findViewById(R.id.settingsContent), 0);
        }
    }

    /** Pas de menu ⋮ sur cet écran (déconnexion via le bouton dédié). */
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        return false;
    }

    private void bindProfile() {
        String name = Session.getFullName(this);
        String username = Session.getUsername(this);
        String role = Session.getRole(this);

        ((TextView) findViewById(R.id.settingsAvatar)).setText(Ui.initials(name.isEmpty() ? username : name));
        ((TextView) findViewById(R.id.settingsName)).setText(name.isEmpty() ? username : name);
        String semester = Session.getSemester(this);
        ((TextView) findViewById(R.id.settingsUsername)).setText(
                "@" + username + (semester.isEmpty() ? "" : "  ·  " + getString(R.string.semester_label, semester)));

        int roleLabel;
        switch (role) {
            case Session.ROLE_TEACHER: roleLabel = R.string.role_teacher; break;
            case Session.ROLE_ADMIN: roleLabel = R.string.role_admin; break;
            default: roleLabel = R.string.role_student; break;
        }
        ((TextView) findViewById(R.id.settingsRole)).setText(roleLabel);
    }

    private void bindThemePicker() {
        MaterialButtonToggleGroup toggle = findViewById(R.id.themeToggle);
        int mode = CampusApp.getThemeMode(this);
        if (mode == AppCompatDelegate.MODE_NIGHT_NO) toggle.check(R.id.themeLight);
        else if (mode == AppCompatDelegate.MODE_NIGHT_YES) toggle.check(R.id.themeDark);
        else toggle.check(R.id.themeSystem);

        toggle.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            int newMode;
            if (checkedId == R.id.themeLight) newMode = AppCompatDelegate.MODE_NIGHT_NO;
            else if (checkedId == R.id.themeDark) newMode = AppCompatDelegate.MODE_NIGHT_YES;
            else newMode = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
            if (newMode != CampusApp.getThemeMode(this)) {
                CampusApp.setThemeMode(this, newMode); // recrée les écrans avec le nouveau thème
            }
        });
    }

    /** Verrouillage biométrique : activation confirmée par une authentification réussie. */
    private void bindAppLock() {
        com.google.android.material.materialswitch.MaterialSwitch sw = findViewById(R.id.switchAppLock);
        TextView hint = findViewById(R.id.tvAppLockHint);
        boolean available = com.example.campusportal.security.AppLock.isAvailable(this);
        sw.setEnabled(available);
        sw.setChecked(com.example.campusportal.security.AppLock.isEnabled(this));
        if (!available) hint.setText(R.string.app_lock_unavailable);

        sw.setOnCheckedChangeListener((button, checked) -> {
            if (!button.isPressed()) return; // changement programmatique
            if (!checked) {
                com.example.campusportal.security.AppLock.setEnabled(this, false);
                return;
            }
            // On vérifie que l'utilisateur sait se déverrouiller avant d'activer
            sw.setChecked(false);
            com.example.campusportal.security.AppLock.authenticate(this, new com.example.campusportal.security.AppLock.Callback() {
                @Override
                public void onSuccess() {
                    com.example.campusportal.security.AppLock.setEnabled(SettingsActivity.this, true);
                    sw.setChecked(true);
                }

                @Override
                public void onFailure() {
                    sw.setChecked(false);
                }
            });
        });
    }

    private void bindVersion() {
        String version = "1.0";
        try {
            version = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException ignored) {
        }
        ((TextView) findViewById(R.id.settingsVersion)).setText(getString(R.string.version_format, version));
    }

    private void showChangePasswordDialog() {
        View form = getLayoutInflater().inflate(R.layout.dialog_change_password, null, false);
        TextInputLayout tilCurrent = form.findViewById(R.id.tilCurrentPassword);
        TextInputLayout tilNew = form.findViewById(R.id.tilNewPassword);
        TextInputLayout tilConfirm = form.findViewById(R.id.tilConfirmPassword);
        TextInputEditText editCurrent = form.findViewById(R.id.editCurrentPassword);
        TextInputEditText editNew = form.findViewById(R.id.editNewPassword);
        TextInputEditText editConfirm = form.findViewById(R.id.editConfirmPassword);

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setIcon(R.drawable.ic_lock)
                .setTitle(R.string.change_password)
                .setView(form)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, null) // géré ci-dessous pour valider sans fermer
                .show();

        dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(v -> {
            String current = text(editCurrent);
            String fresh = text(editNew);
            String confirm = text(editConfirm);
            tilCurrent.setError(null);
            tilNew.setError(null);
            tilConfirm.setError(null);

            String username = Session.getUsername(this);
            if (!PasswordHasher.verify(current, CampusRepository.passwordHash(this, username))) {
                tilCurrent.setError(getString(R.string.wrong_current_password));
                Anim.shake(form);
                return;
            }
            if (fresh.length() < MIN_PASSWORD_LENGTH) {
                tilNew.setError(getString(R.string.password_too_short, MIN_PASSWORD_LENGTH));
                Anim.shake(form);
                return;
            }
            if (!fresh.equals(confirm)) {
                tilConfirm.setError(getString(R.string.passwords_dont_match));
                Anim.shake(form);
                return;
            }
            if (CampusRepository.updatePassword(this, username, fresh)) {
                dialog.dismiss();
                Snackbar.make(findViewById(R.id.settingsContent), R.string.password_changed, Snackbar.LENGTH_LONG).show();
            }
        });
    }

    private static String text(TextInputEditText edit) {
        return edit.getText() == null ? "" : edit.getText().toString();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    @Override
    public void finish() {
        super.finish();
        overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
    }

    @Override
    protected String requiredRole() {
        return null;
    }
}
