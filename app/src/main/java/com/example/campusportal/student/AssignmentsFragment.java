package com.example.campusportal.student;

import android.os.Bundle;
import android.view.HapticFeedbackConstants;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.campusportal.R;
import com.example.campusportal.data.Assignment;
import com.example.campusportal.data.AssignmentAdapter;
import com.example.campusportal.data.CampusRepository;
import com.example.campusportal.data.Session;
import com.example.campusportal.service.ReminderScheduler;
import com.example.campusportal.ui.Ui;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;

/** Devoirs de l'étudiant : à rendre (par échéance) ou déjà rendus. */
public class AssignmentsFragment extends Fragment implements AssignmentAdapter.Listener {

    private AssignmentAdapter adapter;
    private RecyclerView recyclerView;
    private View emptyView;
    private boolean showDone = false;

    public AssignmentsFragment() {
        super(R.layout.fragment_assignments);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        recyclerView = view.findViewById(R.id.recyclerAssignments);
        emptyView = view.findViewById(R.id.emptyAssignments);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new AssignmentAdapter(this, -1);
        recyclerView.setAdapter(adapter);

        ChipGroup filter = view.findViewById(R.id.assignmentFilter);
        filter.setOnCheckedStateChangeListener((group, ids) -> {
            showDone = ids.contains(R.id.chipDone);
            load();
            recyclerView.scheduleLayoutAnimation();
        });

        SwipeRefreshLayout swipe = view.findViewById(R.id.swipeAssignments);
        Ui.styleSwipe(swipe);
        swipe.setOnRefreshListener(() -> {
            load();
            swipe.setRefreshing(false);
        });
    }

    private void load() {
        List<Assignment> all = CampusRepository.assignmentsForStudent(requireContext(),
                Session.getUsername(requireContext()), Session.getSemester(requireContext()));
        List<Assignment> shown = new ArrayList<>();
        for (Assignment a : all) if (a.done == showDone) shown.add(a);
        if (showDone) java.util.Collections.reverse(shown); // les plus récents en haut
        adapter.submitList(shown);

        Ui.bindEmpty(emptyView, R.drawable.ic_check, R.string.no_assignments,
                showDone ? R.string.no_assignments_done_hint : R.string.no_assignments_hint);
        Ui.showEmpty(emptyView, shown.isEmpty());
    }

    @Override
    public void onToggleDone(Assignment a, boolean done) {
        String username = Session.getUsername(requireContext());
        CampusRepository.setAssignmentDone(requireContext(), a.id, username, done);
        recyclerView.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
        // Rendu → plus besoin de rappel ; remis à faire → on reprogramme
        if (done) ReminderScheduler.cancel(requireContext(), a.id);
        else ReminderScheduler.scheduleForCurrentStudent(requireContext());

        // Laisse l'animation de la case se terminer avant de retirer la ligne
        recyclerView.postDelayed(() -> {
            if (!isAdded()) return;
            load();
            Snackbar.make(requireView(), done ? R.string.assignment_marked_done : R.string.assignment_marked_todo,
                    Snackbar.LENGTH_LONG)
                    .setAnchorView(requireActivity().findViewById(R.id.bottomNavStudent))
                    .setAction(R.string.undo, v -> {
                        CampusRepository.setAssignmentDone(requireContext(), a.id, username, !done);
                        ReminderScheduler.scheduleForCurrentStudent(requireContext());
                        load();
                    })
                    .show();
        }, 250);
    }

    @Override
    public void onLongClick(Assignment a) {
        // Pas d'action en mode étudiant
    }

    /** Détails du devoir : consignes complètes, échéance, ajout à l'agenda. */
    @Override
    public void onOpen(Assignment a) {
        String due = new java.text.SimpleDateFormat("EEEE d MMMM, HH:mm", java.util.Locale.FRANCE)
                .format(new java.util.Date(a.dueAt));
        String body = a.courseTitle + "\n" + getString(R.string.due_format, due)
                + (a.description == null || a.description.isEmpty() ? "" : "\n\n" + a.description);
        new com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                .setTitle(a.title)
                .setMessage(body)
                .setNegativeButton(R.string.close, null)
                .setPositiveButton(R.string.add_to_calendar,
                        (d, w) -> com.example.campusportal.timetable.CalendarHelper.addDeadline(requireContext(), a))
                .show();
    }

    @Override
    public void onResume() {
        super.onResume();
        load();
    }
}
