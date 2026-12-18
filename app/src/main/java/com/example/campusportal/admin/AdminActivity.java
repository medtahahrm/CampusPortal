package com.example.campusportal.admin;

import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campusportal.PortalActivity;
import com.example.campusportal.R;
import com.example.campusportal.data.CampusContract;
import com.example.campusportal.data.CampusRepository;
import com.example.campusportal.data.PasswordHasher;
import com.example.campusportal.data.Session;
import com.example.campusportal.data.User;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;

public class AdminActivity extends PortalActivity {

    private UserAdapter adapter;
    private final List<User> allUsers = new ArrayList<>();
    private String query = "";
    private Spinner spinnerRole;
    private TextInputEditText editSemester;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) return; // accès refusé (voir PortalActivity)
        setContentView(R.layout.activity_admin);

        setupToolbar(findViewById(R.id.toolbarAdmin));

        RecyclerView recyclerView = findViewById(R.id.recyclerUsers);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new UserAdapter();
        adapter.setOnUserLongClick(this::showUserActions);
        recyclerView.setAdapter(adapter);

        TextInputEditText search = findViewById(R.id.editSearchUsers);
        search.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
                query = s.toString().trim().toLowerCase(java.util.Locale.FRANCE);
                applyFilter();
            }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });

        TextInputEditText editUsername = findViewById(R.id.editNewUsername);
        TextInputEditText editPassword = findViewById(R.id.editNewPassword);
        TextInputEditText editFullName = findViewById(R.id.editNewFullName);
        editSemester = findViewById(R.id.editNewSemester);
        View layoutSemester = findViewById(R.id.layoutNewSemester);
        spinnerRole = findViewById(R.id.spinnerNewRole);
        MaterialButton btnAdd = findViewById(R.id.btnAddUser);

        spinnerRole.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View v, int position, long id) {
                // Le champ "semestre" n'a de sens que pour un étudiant (position 0) :
                // on masque tout le TextInputLayout, pas seulement le champ interne.
                layoutSemester.setVisibility(position == 0 ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        btnAdd.setOnClickListener(v -> {
            String username = editUsername.getText().toString().trim().toLowerCase(java.util.Locale.ROOT);
            String password = editPassword.getText().toString();
            String fullName = editFullName.getText().toString().trim();
            // Normalisé ("s5" → "S5") pour correspondre au semestre des cours
            String semester = editSemester.getText().toString().trim().toUpperCase(java.util.Locale.ROOT);
            boolean isStudent = spinnerRole.getSelectedItemPosition() == 0;

            if (username.isEmpty() || password.isEmpty() || fullName.isEmpty()) {
                Toast.makeText(this, R.string.fill_all_fields, Toast.LENGTH_SHORT).show();
                return;
            }
            // Identifiant : 3 à 20 caractères, lettres minuscules, chiffres, point, tiret ou tiret bas
            if (!username.matches("[a-z0-9._-]{3,20}")) {
                Toast.makeText(this, R.string.username_rules, Toast.LENGTH_LONG).show();
                return;
            }
            if (password.length() < 6) {
                Toast.makeText(this, getString(R.string.password_too_short, 6), Toast.LENGTH_SHORT).show();
                return;
            }
            if (isStudent && !semester.matches("S[1-9]|S1[0-2]")) {
                Toast.makeText(this, R.string.semester_required, Toast.LENGTH_SHORT).show();
                return;
            }

            ContentValues values = new ContentValues();
            values.put(CampusContract.UserEntry.COL_USERNAME, username);
            values.put(CampusContract.UserEntry.COL_PASSWORD, PasswordHasher.hash(password));
            values.put(CampusContract.UserEntry.COL_FULL_NAME, fullName);
            values.put(CampusContract.UserEntry.COL_ROLE, isStudent ? "STUDENT" : "TEACHER");
            values.put(CampusContract.UserEntry.COL_SEMESTER, isStudent ? semester : null);

            Uri inserted = getContentResolver().insert(CampusContract.UserEntry.CONTENT_URI, values);
            if (inserted == null) {
                Toast.makeText(this, R.string.username_taken, Toast.LENGTH_SHORT).show();
                return;
            }
            Toast.makeText(this, R.string.user_created, Toast.LENGTH_SHORT).show();
            editUsername.setText("");
            editPassword.setText("");
            editFullName.setText("");
            editSemester.setText("");
            loadUsers();
        });

        loadUsers();
    }

    private void loadUsers() {
        List<User> list = new ArrayList<>();
        Cursor cursor = getContentResolver().query(CampusContract.UserEntry.CONTENT_URI, null, null, null,
                CampusContract.UserEntry.COL_ROLE + " ASC");
        if (cursor != null) {
            while (cursor.moveToNext()) {
                long id = cursor.getLong(cursor.getColumnIndexOrThrow(CampusContract.UserEntry._ID));
                String username = cursor.getString(cursor.getColumnIndexOrThrow(CampusContract.UserEntry.COL_USERNAME));
                String role = cursor.getString(cursor.getColumnIndexOrThrow(CampusContract.UserEntry.COL_ROLE));
                String fullName = cursor.getString(cursor.getColumnIndexOrThrow(CampusContract.UserEntry.COL_FULL_NAME));
                String semester = cursor.getString(cursor.getColumnIndexOrThrow(CampusContract.UserEntry.COL_SEMESTER));
                list.add(new User(id, username, role, fullName, semester));
            }
            cursor.close();
        }
        allUsers.clear();
        allUsers.addAll(list);
        applyFilter();

        // Chiffres clés
        ((android.widget.TextView) findViewById(R.id.statStudents)).setText(
                String.valueOf(CampusRepository.countUsers(this, Session.ROLE_STUDENT)));
        ((android.widget.TextView) findViewById(R.id.statTeachers)).setText(
                String.valueOf(CampusRepository.countUsers(this, Session.ROLE_TEACHER)));
        ((android.widget.TextView) findViewById(R.id.statCourses)).setText(
                String.valueOf(CampusRepository.courses(this, null).size()));
    }

    /** Recherche par nom ou identifiant. */
    private void applyFilter() {
        if (query.isEmpty()) {
            adapter.submitList(allUsers);
            return;
        }
        List<User> filtered = new ArrayList<>();
        for (User u : allUsers) {
            if ((u.fullName != null && u.fullName.toLowerCase(java.util.Locale.FRANCE).contains(query))
                    || u.username.toLowerCase(java.util.Locale.FRANCE).contains(query)) {
                filtered.add(u);
            }
        }
        adapter.submitList(filtered);
    }

    /** Actions sur un compte (les comptes administrateurs sont protégés). */
    private void showUserActions(User user) {
        if (Session.ROLE_ADMIN.equals(user.role)) {
            Snackbar.make(findViewById(R.id.recyclerUsers), R.string.admin_protected, Snackbar.LENGTH_SHORT).show();
            return;
        }
        String[] actions = {getString(R.string.reset_password), getString(R.string.delete_account)};
        new MaterialAlertDialogBuilder(this)
                .setTitle(user.fullName + "  (@" + user.username + ")")
                .setItems(actions, (d, which) -> {
                    if (which == 0) showResetPassword(user);
                    else confirmDeleteUser(user);
                })
                .show();
    }

    /** L'administrateur fixe un nouveau mot de passe (ex. compte oublié). */
    private void showResetPassword(User user) {
        android.view.View form = getLayoutInflater().inflate(R.layout.dialog_reset_password, null, false);
        com.google.android.material.textfield.TextInputLayout til = form.findViewById(R.id.tilResetPassword);
        TextInputEditText edit = form.findViewById(R.id.editResetPassword);
        androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setIcon(R.drawable.ic_lock)
                .setTitle(getString(R.string.reset_password_message, user.fullName))
                .setView(form)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, null)
                .show();
        dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String pwd = edit.getText() == null ? "" : edit.getText().toString();
            if (pwd.length() < 6) {
                til.setError(getString(R.string.password_too_short, 6));
                return;
            }
            CampusRepository.updatePassword(this, user.username, pwd);
            dialog.dismiss();
            Snackbar.make(findViewById(R.id.recyclerUsers),
                    getString(R.string.reset_password_done, user.fullName), Snackbar.LENGTH_SHORT).show();
        });
    }

    private void confirmDeleteUser(User user) {
        new MaterialAlertDialogBuilder(this)
                .setIcon(R.drawable.ic_delete)
                .setTitle(R.string.delete_user_title)
                .setMessage(getString(R.string.delete_user_message, user.fullName, user.username))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (d, w) -> {
                    getContentResolver().delete(CampusContract.UserEntry.CONTENT_URI,
                            CampusContract.UserEntry._ID + " = ?", new String[]{String.valueOf(user.id)});
                    // Nettoyage des données liées à ce compte
                    getContentResolver().delete(CampusContract.GradeEntry.CONTENT_URI,
                            CampusContract.GradeEntry.COL_STUDENT_USERNAME + " = ?", new String[]{user.username});
                    getContentResolver().delete(CampusContract.MessageEntry.CONTENT_URI,
                            CampusContract.MessageEntry.COL_RECEIVER_USERNAME + " = ?", new String[]{user.username});
                    getContentResolver().delete(CampusContract.AssignmentDoneEntry.CONTENT_URI,
                            CampusContract.AssignmentDoneEntry.COL_STUDENT_USERNAME + " = ?", new String[]{user.username});
                    loadUsers();
                    Snackbar.make(findViewById(R.id.recyclerUsers),
                            getString(R.string.user_deleted_format, user.fullName), Snackbar.LENGTH_SHORT).show();
                })
                .show();
    }

    @Override
    protected String requiredRole() {
        return Session.ROLE_ADMIN;
    }
}
