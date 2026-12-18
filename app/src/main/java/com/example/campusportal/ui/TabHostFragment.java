package com.example.campusportal.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.campusportal.R;
import com.google.android.material.tabs.TabLayout;

/**
 * Onglet de navigation contenant des sous-onglets (ex. Cours / Annonces / Devoirs).
 * Les sous-pages sont des fragments enfants remplacés à chaque changement d'onglet.
 */
public abstract class TabHostFragment extends Fragment {

    public static final String ARG_TAB = "tab";

    protected abstract int[] tabTitles();

    protected abstract Fragment createTab(int index);

    private int current = -1;

    public TabHostFragment() {
        super(R.layout.fragment_tab_host);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        TabLayout tabs = view.findViewById(R.id.hostTabs);
        for (int title : tabTitles()) tabs.addTab(tabs.newTab().setText(title), false);

        int initial = savedInstanceState != null ? savedInstanceState.getInt(ARG_TAB, 0)
                : getArguments() != null ? getArguments().getInt(ARG_TAB, 0) : 0;

        tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(TabLayout.Tab tab) { show(tab.getPosition(), true); }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });

        current = -1;
        TabLayout.Tab tab = tabs.getTabAt(initial);
        if (tab != null) tab.select();
        // Restauration après rotation : le fragment enfant existe déjà
        if (savedInstanceState != null) current = initial;
    }

    private void show(int index, boolean animate) {
        if (index == current) return;
        current = index;
        androidx.fragment.app.FragmentTransaction tx = getChildFragmentManager().beginTransaction();
        if (animate) tx.setCustomAnimations(R.anim.fragment_enter, R.anim.fragment_exit);
        tx.replace(R.id.hostContainer, createTab(index)).commit();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(ARG_TAB, Math.max(current, 0));
    }

    /** Crée un hôte positionné sur un sous-onglet donné. */
    protected static <T extends TabHostFragment> T withTab(T fragment, int tab) {
        Bundle args = new Bundle();
        args.putInt(ARG_TAB, tab);
        fragment.setArguments(args);
        return fragment;
    }
}
