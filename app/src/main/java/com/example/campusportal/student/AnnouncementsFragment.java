package com.example.campusportal.student;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.campusportal.R;
import com.example.campusportal.data.Announcement;
import com.example.campusportal.data.AnnouncementAdapter;
import com.example.campusportal.data.CampusRepository;
import com.example.campusportal.data.Session;
import com.example.campusportal.ui.Ui;

import java.util.List;

public class AnnouncementsFragment extends Fragment {

    private AnnouncementAdapter adapter;
    private View emptyView;

    public AnnouncementsFragment() {
        super(R.layout.fragment_announcements);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        RecyclerView recyclerView = view.findViewById(R.id.recyclerAnnouncements);
        emptyView = view.findViewById(R.id.emptyAnnouncements);
        Ui.bindEmpty(emptyView, R.drawable.ic_nav_megaphone, R.string.no_announcements, R.string.no_announcements_hint);

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new AnnouncementAdapter();
        recyclerView.setAdapter(adapter);

        SwipeRefreshLayout swipe = view.findViewById(R.id.swipeAnnouncements);
        Ui.styleSwipe(swipe);
        swipe.setOnRefreshListener(() -> {
            load();
            recyclerView.scheduleLayoutAnimation();
            swipe.setRefreshing(false);
        });
    }

    private void load() {
        // Même règle que la liste des cours : semestre de l'étudiant, ou cours sans semestre
        List<Announcement> list = CampusRepository.announcements(requireContext(),
                Session.getSemester(requireContext()), 0);
        adapter.submitList(list);
        Ui.showEmpty(emptyView, list.isEmpty());
    }

    @Override
    public void onResume() {
        super.onResume();
        load();
    }
}
