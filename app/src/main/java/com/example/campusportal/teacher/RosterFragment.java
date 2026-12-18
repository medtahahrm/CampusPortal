package com.example.campusportal.teacher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campusportal.R;
import com.example.campusportal.data.CampusContract;
import com.example.campusportal.data.CampusRepository;
import com.example.campusportal.data.Course;
import com.example.campusportal.data.Grade;
import com.example.campusportal.data.GradeAdapter;
import com.example.campusportal.data.GradeStats;
import com.example.campusportal.ui.Anim;
import com.example.campusportal.ui.BarChartView;
import com.example.campusportal.ui.Ui;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;

/** Statistiques d'un cours (KPI + histogramme) et registre des notes avec suppression annulable. */
public class RosterFragment extends Fragment {

    /** Tranches de l'histogramme : [min, max[ (la dernière inclut 20). */
    private static final float[][] BUCKETS = {{0, 6}, {6, 8}, {8, 10}, {10, 12}, {12, 14}, {14, 16}, {16, 20.01f}};
    private static final String[] BUCKET_LABELS = {"0-6", "6-8", "8-10", "10-12", "12-14", "14-16", "16-20"};

    private GradeAdapter adapter;
    private RecyclerView recyclerView;
    private BarChartView chart;
    private View emptyView;
    private TextView kpiAverage, kpiMin, kpiMax, kpiPassRate, tvListTitle;
    private final List<Long> courseIds = new ArrayList<>();
    private long currentCourseId = -1;

    public RosterFragment() {
        super(R.layout.fragment_roster);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Spinner spinner = view.findViewById(R.id.spinnerRosterCourse);
        recyclerView = view.findViewById(R.id.recyclerRoster);
        chart = view.findViewById(R.id.chartDistribution);
        emptyView = view.findViewById(R.id.emptyRoster);
        kpiAverage = view.findViewById(R.id.kpiAverage);
        kpiMin = view.findViewById(R.id.kpiMin);
        kpiMax = view.findViewById(R.id.kpiMax);
        kpiPassRate = view.findViewById(R.id.kpiPassRate);
        tvListTitle = view.findViewById(R.id.tvRosterListTitle);

        Ui.bindEmpty(emptyView, R.drawable.ic_chart, R.string.no_grades, R.string.no_grades_course_hint);
        chart.setEmptyText(getString(R.string.no_grades));

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new GradeAdapter(true, this::deleteWithUndo);
        recyclerView.setAdapter(adapter);
        attachSwipeToDelete();

        loadCourses(spinner);
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View v, int position, long id) {
                if (courseIds.isEmpty()) return;
                currentCourseId = courseIds.get(position);
                loadGrades(true);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        Anim.staggerChildren(view.findViewById(R.id.rosterContent), 0);
    }

    private void loadCourses(Spinner spinner) {
        courseIds.clear();
        List<String> titles = new ArrayList<>();
        for (Course c : CampusRepository.courses(requireContext(), null)) {
            courseIds.add(c.id);
            titles.add(c.title);
        }
        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_item, titles);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(spinnerAdapter);
        if (courseIds.isEmpty()) {
            Ui.bindEmpty(emptyView, R.drawable.ic_nav_book, R.string.no_courses, R.string.no_course_available);
            Ui.showEmpty(emptyView, true);
        }
    }

    private void loadGrades(boolean animate) {
        List<Grade> list = CampusRepository.gradesForCourse(requireContext(), currentCourseId);
        adapter.submitList(list);
        if (animate) recyclerView.scheduleLayoutAnimation();
        Ui.showEmpty(emptyView, list.isEmpty());
        tvListTitle.setText(getString(R.string.grades_list_title, list.size()));
        bindStats(GradeStats.of(list), list, animate);
    }

    private void bindStats(GradeStats stats, List<Grade> grades, boolean animate) {
        Context ctx = requireContext();
        if (stats.isEmpty()) {
            kpiAverage.setText("-");
            kpiMin.setText("-");
            kpiMax.setText("-");
            kpiPassRate.setText("-");
            int muted = ContextCompat.getColor(ctx, R.color.campus_on_surface);
            kpiAverage.setTextColor(muted);
            kpiMin.setTextColor(muted);
            kpiMax.setTextColor(muted);
            kpiPassRate.setTextColor(muted);
            chart.setBars(new ArrayList<>(), false);
            return;
        }
        if (animate) Anim.countUpScore(kpiAverage, stats.average);
        else kpiAverage.setText(Grade.formatScore(stats.average));
        kpiAverage.setTextColor(Ui.gradeColor(ctx, stats.average));
        kpiMin.setText(Grade.formatScore(stats.min));
        kpiMin.setTextColor(Ui.gradeColor(ctx, stats.min));
        kpiMax.setText(Grade.formatScore(stats.max));
        kpiMax.setTextColor(Ui.gradeColor(ctx, stats.max));
        kpiPassRate.setText(Math.round(stats.passRate * 100) + " %");
        kpiPassRate.setTextColor(stats.passRate >= 0.5
                ? ContextCompat.getColor(ctx, R.color.grade_good)
                : ContextCompat.getColor(ctx, R.color.grade_bad));

        // Histogramme de répartition
        int[] counts = new int[BUCKETS.length];
        int maxCount = 1;
        for (Grade g : grades) {
            for (int i = 0; i < BUCKETS.length; i++) {
                if (g.score >= BUCKETS[i][0] && g.score < BUCKETS[i][1]) {
                    counts[i]++;
                    maxCount = Math.max(maxCount, counts[i]);
                    break;
                }
            }
        }
        List<BarChartView.Bar> bars = new ArrayList<>();
        for (int i = 0; i < BUCKETS.length; i++) {
            float mid = (BUCKETS[i][0] + Math.min(BUCKETS[i][1], 20)) / 2f;
            bars.add(new BarChartView.Bar(BUCKET_LABELS[i], counts[i], Ui.gradeColor(ctx, mid), String.valueOf(counts[i])));
        }
        chart.setMaxValue(maxCount);
        chart.setBars(bars, animate);
    }

    /** Supprime la note, avec possibilité d'annuler via la Snackbar. */
    private void deleteWithUndo(Grade grade) {
        requireContext().getContentResolver().delete(
                CampusContract.GradeEntry.CONTENT_URI,
                CampusContract.GradeEntry._ID + " = ?",
                new String[]{String.valueOf(grade.id)});
        loadGrades(false);
        recyclerView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);

        Snackbar snackbar = Snackbar.make(requireView(),
                getString(R.string.grade_deleted_format, grade.studentName), Snackbar.LENGTH_LONG)
                .setAction(R.string.undo, v -> {
                    Uri restored = requireContext().getContentResolver().insert(
                            CampusContract.GradeEntry.CONTENT_URI, CampusRepository.gradeValues(grade));
                    if (restored != null) loadGrades(false);
                });
        View nav = requireActivity().findViewById(R.id.bottomNavTeacher);
        if (nav != null) snackbar.setAnchorView(nav);
        snackbar.show();
    }

    /** Glisser une note vers la gauche pour la supprimer (fond rouge + icône corbeille). */
    private void attachSwipeToDelete() {
        Context ctx = requireContext();
        Paint background = new Paint(Paint.ANTI_ALIAS_FLAG);
        background.setColor(ContextCompat.getColor(ctx, R.color.grade_bad));
        Drawable icon = ContextCompat.getDrawable(ctx, R.drawable.ic_delete);
        if (icon != null) {
            icon = icon.mutate();
            icon.setTint(ContextCompat.getColor(ctx, R.color.white));
        }
        final Drawable deleteIcon = icon;
        float radius = 18 * getResources().getDisplayMetrics().density;

        new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT) {
            @Override
            public boolean onMove(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder vh,
                                  @NonNull RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder vh, int direction) {
                int pos = vh.getBindingAdapterPosition();
                if (pos != RecyclerView.NO_POSITION) deleteWithUndo(adapter.getItem(pos));
            }

            @Override
            public void onChildDraw(@NonNull Canvas c, @NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder vh,
                                    float dX, float dY, int actionState, boolean isCurrentlyActive) {
                View item = vh.itemView;
                if (dX < 0) {
                    float margin = 5 * getResources().getDisplayMetrics().density;
                    RectF rect = new RectF(item.getRight() + dX - radius, item.getTop() + margin,
                            item.getRight(), item.getBottom() - margin);
                    c.drawRoundRect(rect, radius, radius, background);
                    if (deleteIcon != null) {
                        int size = deleteIcon.getIntrinsicWidth();
                        int top = item.getTop() + (item.getHeight() - size) / 2;
                        int right = item.getRight() - (int) (24 * getResources().getDisplayMetrics().density);
                        deleteIcon.setBounds(right - size, top, right, top + size);
                        deleteIcon.draw(c);
                    }
                }
                super.onChildDraw(c, rv, vh, dX, dY, actionState, isCurrentlyActive);
            }
        }).attachToRecyclerView(recyclerView);
    }
}
