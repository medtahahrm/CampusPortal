package com.example.campusportal.student;

import android.content.IntentFilter;
import android.os.Build;
import android.os.Bundle;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;

import com.example.campusportal.PortalActivity;
import com.example.campusportal.R;
import com.example.campusportal.data.CampusRepository;
import com.example.campusportal.data.Session;
import com.example.campusportal.receiver.CampusUpdateReceiver;
import com.example.campusportal.timetable.TimetableFragment;
import com.google.android.material.badge.BadgeDrawable;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class StudentActivity extends PortalActivity {

    private CampusUpdateReceiver receiver;
    private BottomNavigationView bottomNav;
    private int pendingHubTab = StudyHubFragment.TAB_COURSES;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) return; // accès refusé (voir PortalActivity)
        setContentView(R.layout.activity_student);

        setupToolbar(findViewById(R.id.toolbarStudent));
        requestNotificationPermissionIfNeeded();

        bottomNav = findViewById(R.id.bottomNavStudent);
        bottomNav.setOnItemSelectedListener(this::onNavItemSelected);
        bottomNav.setOnItemReselectedListener(item -> { /* déjà affiché : rien à faire */ });

        if (savedInstanceState == null) {
            swapFragment(R.id.studentFragmentContainer, new HomeFragment(), false);
        }

        // Retour : revient d'abord à l'accueil avant de quitter l'application
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (bottomNav.getSelectedItemId() != R.id.navHome) {
                    bottomNav.setSelectedItemId(R.id.navHome);
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });

        receiver = new CampusUpdateReceiver(type -> refreshBadges());
    }

    private boolean onNavItemSelected(@NonNull android.view.MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.navHome) {
            swapFragment(R.id.studentFragmentContainer, new HomeFragment(), true);
        } else if (id == R.id.navCourses) {
            swapFragment(R.id.studentFragmentContainer, StudyHubFragment.newInstance(pendingHubTab), true);
            pendingHubTab = StudyHubFragment.TAB_COURSES;
        } else if (id == R.id.navPlanning) {
            swapFragment(R.id.studentFragmentContainer, TimetableFragment.newInstance(false), true);
        } else if (id == R.id.navGrades) {
            swapFragment(R.id.studentFragmentContainer, new GradesFragment(), true);
        } else if (id == R.id.navMessages) {
            swapFragment(R.id.studentFragmentContainer, new MessagesFragment(), true);
        } else {
            return false;
        }
        return true;
    }

    /** Navigation depuis un fragment (ex. tuiles du tableau de bord). */
    public void navigateTo(int navItemId) {
        bottomNav.setSelectedItemId(navItemId);
    }

    /** Ouvre l'onglet "Cours" sur un sous-onglet (annonces, devoirs…). */
    public void openStudyTab(int tab) {
        if (bottomNav.getSelectedItemId() == R.id.navCourses) {
            swapFragment(R.id.studentFragmentContainer, StudyHubFragment.newInstance(tab), true);
        } else {
            pendingHubTab = tab;
            bottomNav.setSelectedItemId(R.id.navCourses);
        }
    }

    /** Met à jour la pastille "messages non lus" de la barre de navigation. */
    public void refreshBadges() {
        int unread = CampusRepository.unreadCount(this, Session.getUsername(this));
        BadgeDrawable badge = bottomNav.getOrCreateBadge(R.id.navMessages);
        badge.setBackgroundColor(getColor(R.color.grade_bad));
        badge.setNumber(unread);
        badge.setVisible(unread > 0);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshBadges();
    }

    @Override
    protected void onStart() {
        super.onStart();
        IntentFilter filter = new IntentFilter(CampusUpdateReceiver.ACTION_NEW_CONTENT);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(receiver, filter, RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(receiver, filter);
        }
    }

    @Override
    protected void onStop() {
        unregisterReceiver(receiver);
        super.onStop();
    }

    @Override
    protected String requiredRole() {
        return Session.ROLE_STUDENT;
    }
}
