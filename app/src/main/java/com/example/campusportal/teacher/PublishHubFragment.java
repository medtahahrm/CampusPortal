package com.example.campusportal.teacher;

import androidx.fragment.app.Fragment;

import com.example.campusportal.R;
import com.example.campusportal.ui.TabHostFragment;

/** Onglet enseignant "Publier" : cours, annonce ou devoir. */
public class PublishHubFragment extends TabHostFragment {

    @Override
    protected int[] tabTitles() {
        return new int[]{R.string.tab_courses, R.string.tab_announcements, R.string.tab_assignments};
    }

    @Override
    protected Fragment createTab(int index) {
        switch (index) {
            case 1: return new PostAnnouncementFragment();
            case 2: return new PostAssignmentFragment();
            default: return new PostCourseFragment();
        }
    }
}
