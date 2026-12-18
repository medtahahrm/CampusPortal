package com.example.campusportal.teacher;

import com.example.campusportal.data.Session;

import android.os.Bundle;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.example.campusportal.PortalActivity;
import com.example.campusportal.R;
import com.example.campusportal.timetable.TimetableFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class TeacherActivity extends PortalActivity {

    private BottomNavigationView bottomNav;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) return; // accès refusé (voir PortalActivity)
        setContentView(R.layout.activity_teacher);

        setupToolbar(findViewById(R.id.toolbarTeacher));
        requestNotificationPermissionIfNeeded();

        bottomNav = findViewById(R.id.bottomNavTeacher);
        bottomNav.setOnItemSelectedListener(this::onNavItemSelected);
        bottomNav.setOnItemReselectedListener(item -> { /* déjà affiché */ });

        if (savedInstanceState == null) {
            swapFragment(R.id.teacherFragmentContainer, new PublishHubFragment(), false);
        }

        // Retour : revient d'abord au premier onglet avant de quitter
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (bottomNav.getSelectedItemId() != R.id.navPublish) {
                    bottomNav.setSelectedItemId(R.id.navPublish);
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });
    }

    private boolean onNavItemSelected(@NonNull android.view.MenuItem item) {
        int id = item.getItemId();
        Fragment fragment;
        if (id == R.id.navPublish) fragment = new PublishHubFragment();
        else if (id == R.id.navEnterGrade) fragment = new EnterGradeFragment();
        else if (id == R.id.navStudents) fragment = new StudentsFragment();
        else if (id == R.id.navPlanning) fragment = TimetableFragment.newInstance(true);
        else if (id == R.id.navRoster) fragment = new RosterFragment();
        else return false;
        swapFragment(R.id.teacherFragmentContainer, fragment, true);
        return true;
    }

    /** Pastille sur l'onglet "Étudiants" : messages non lus reçus des étudiants. */
    public void refreshBadges() {
        int total = 0;
        for (int n : com.example.campusportal.data.CampusRepository
                .unreadBySender(this, Session.getUsername(this)).values()) total += n;
        com.google.android.material.badge.BadgeDrawable badge = bottomNav.getOrCreateBadge(R.id.navStudents);
        badge.setBackgroundColor(getColor(R.color.grade_bad));
        badge.setNumber(total);
        badge.setVisible(total > 0);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (bottomNav != null) refreshBadges();
    }

    @Override
    protected String requiredRole() {
        return Session.ROLE_TEACHER;
    }
}
