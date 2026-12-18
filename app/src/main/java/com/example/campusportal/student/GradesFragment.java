package com.example.campusportal.student;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.campusportal.R;
import com.example.campusportal.data.CampusRepository;
import com.example.campusportal.data.Course;
import com.example.campusportal.data.Grade;
import com.example.campusportal.data.GradeAdapter;
import com.example.campusportal.data.GradeStats;
import com.example.campusportal.data.Session;
import com.example.campusportal.export.TranscriptExporter;
import com.example.campusportal.ui.Anim;
import com.example.campusportal.ui.Ui;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class GradesFragment extends Fragment {

    private GradeAdapter adapter;
    private RecyclerView recyclerView;
    private View emptyView;
    private TextView tvAverage, tvCount, tvMention;
    private final List<Long> courseIds = new ArrayList<>();
    /** Cours actuellement filtré (null = tous les cours). */
    private Long currentFilter = null;
    private boolean loaded = false;

    public GradesFragment() {
        super(R.layout.fragment_grades);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        recyclerView = view.findViewById(R.id.recyclerGrades);
        Spinner spinner = view.findViewById(R.id.spinnerFilterCourse);
        emptyView = view.findViewById(R.id.emptyGrades);
        tvAverage = view.findViewById(R.id.tvGradesAverage);
        tvCount = view.findViewById(R.id.tvGradesCount);
        tvMention = view.findViewById(R.id.tvGradesMention);
        Ui.bindEmpty(emptyView, R.drawable.ic_nav_star, R.string.no_grades, R.string.no_grades_hint);

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new GradeAdapter(false, null);
        recyclerView.setAdapter(adapter);

        // Bouton flottant "Relevé PDF" qui se replie pendant le défilement
        ExtendedFloatingActionButton fab = view.findViewById(R.id.fabTranscript);
        fab.setOnClickListener(v -> TranscriptExporter.exportAndOpen(requireActivity()));
        // Simulateur d'objectif : basé sur toutes les notes, pas seulement le filtre courant
        view.findViewById(R.id.btnSimulator).setOnClickListener(v -> GoalSimulator.show(requireContext(),
                CampusRepository.gradesForStudent(requireContext(), Session.getUsername(requireContext()), null)));
        Anim.popIn(fab, 350);
        recyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
                if (dy > 6 && fab.isExtended()) fab.shrink();
                else if (dy < -6 && !fab.isExtended()) fab.extend();
            }
        });

        SwipeRefreshLayout swipe = view.findViewById(R.id.swipeGrades);
        Ui.styleSwipe(swipe);
        swipe.setOnRefreshListener(() -> {
            loadGrades(currentFilter);
            recyclerView.scheduleLayoutAnimation();
            swipe.setRefreshing(false);
        });

        loadCourseFilter(spinner);

        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View v, int position, long id) {
                Long filter = position == 0 ? null : courseIds.get(position - 1);
                // Évite un second chargement identique juste après onResume()
                if (loaded && Objects.equals(filter, currentFilter)) return;
                currentFilter = filter;
                loadGrades(currentFilter);
                recyclerView.scheduleLayoutAnimation();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void loadCourseFilter(Spinner spinner) {
        courseIds.clear();
        List<String> titles = new ArrayList<>();
        titles.add(getString(R.string.all_courses));
        for (Course c : CampusRepository.courses(requireContext(), Session.getSemester(requireContext()))) {
            courseIds.add(c.id);
            titles.add(c.title);
        }
        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_item, titles);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(spinnerAdapter);
    }

    private void loadGrades(Long courseIdFilter) {
        List<Grade> list = CampusRepository.gradesForStudent(requireContext(),
                Session.getUsername(requireContext()), courseIdFilter);
        adapter.submitList(list);
        Ui.showEmpty(emptyView, list.isEmpty());
        bindSummary(GradeStats.of(list));
        loaded = true;
    }

    private void bindSummary(GradeStats stats) {
        if (stats.isEmpty()) {
            tvAverage.setText("-");
            tvCount.setText(R.string.no_grades);
            tvMention.setVisibility(View.GONE);
            return;
        }
        Anim.countUpScore(tvAverage, stats.average);
        tvAverage.setTextColor(Ui.gradeColor(requireContext(), stats.average));
        tvCount.setText(getString(R.string.grades_summary_format,
                getResources().getQuantityString(R.plurals.based_on_grades, stats.count, stats.count),
                Math.round(stats.passRate * 100)));
        tvMention.setVisibility(View.VISIBLE);
        tvMention.setText(Ui.mention(stats.average));
        tvMention.setTextColor(Ui.gradeColor(requireContext(), stats.average));
        tvMention.setBackgroundTintList(ColorStateList.valueOf(Ui.gradeSoftColor(requireContext(), stats.average)));
    }

    @Override
    public void onResume() {
        super.onResume();
        // Recharge en conservant le filtre choisi dans le spinner
        loadGrades(currentFilter);
    }
}
