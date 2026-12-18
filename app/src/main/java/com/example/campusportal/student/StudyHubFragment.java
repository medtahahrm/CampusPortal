package com.example.campusportal.student;

import androidx.fragment.app.Fragment;

import com.example.campusportal.R;
import com.example.campusportal.ui.TabHostFragment;

/** Onglet étudiant "Cours" : cours, annonces et devoirs. */
public class StudyHubFragment extends TabHostFragment {

    public static final int TAB_COURSES = 0;
    public static final int TAB_ANNOUNCEMENTS = 1;
    public static final int TAB_ASSIGNMENTS = 2;

    public static StudyHubFragment newInstance(int tab) {
        return withTab(new StudyHubFragment(), tab);
    }

    @Override
    protected int[] tabTitles() {
        return new int[]{R.string.tab_courses, R.string.tab_announcements, R.string.tab_assignments};
    }

    @Override
    protected Fragment createTab(int index) {
        switch (index) {
            case TAB_ANNOUNCEMENTS: return new AnnouncementsFragment();
            case TAB_ASSIGNMENTS: return new AssignmentsFragment();
            default: return new CoursesFragment();
        }
    }
}
