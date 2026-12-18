package com.example.campusportal.student;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.campusportal.R;
import com.example.campusportal.data.CampusRepository;
import com.example.campusportal.data.Course;
import com.example.campusportal.data.CourseAdapter;
import com.example.campusportal.data.Grade;
import com.example.campusportal.data.GradeStats;
import com.example.campusportal.data.Session;
import com.example.campusportal.ui.Ui;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.chip.Chip;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CoursesFragment extends Fragment {

    private final List<Course> allCourses = new ArrayList<>();
    private CourseAdapter adapter;
    private RecyclerView recyclerView;
    private View emptyView;
    private TextView tvCount;
    private String currentQuery = "";

    public CoursesFragment() {
        super(R.layout.fragment_courses);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        recyclerView = view.findViewById(R.id.recyclerCourses);
        EditText searchBox = view.findViewById(R.id.editSearchCourse);
        emptyView = view.findViewById(R.id.emptyCourses);
        tvCount = view.findViewById(R.id.tvCourseCount);

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new CourseAdapter(this::showCourseDetail);
        recyclerView.setAdapter(adapter);

        SwipeRefreshLayout swipe = view.findViewById(R.id.swipeCourses);
        Ui.styleSwipe(swipe);
        swipe.setOnRefreshListener(() -> {
            loadCourses();
            recyclerView.scheduleLayoutAnimation();
            swipe.setRefreshing(false);
        });

        searchBox.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { filter(s.toString()); }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private void loadCourses() {
        allCourses.clear();
        // Seulement les cours du semestre de l'étudiant (+ ceux sans semestre défini)
        allCourses.addAll(CampusRepository.courses(requireContext(), Session.getSemester(requireContext())));
        // Réapplique la recherche en cours (sinon elle est perdue au retour sur l'écran)
        filter(currentQuery);
    }

    /** Recherche dans le titre, l'enseignant et la description. */
    private void filter(String query) {
        currentQuery = query == null ? "" : query.trim();
        List<Course> filtered = new ArrayList<>();
        String q = currentQuery.toLowerCase(Locale.FRANCE);
        for (Course c : allCourses) {
            if (q.isEmpty() || contains(c.title, q) || contains(c.teacherName, q) || contains(c.description, q)) {
                filtered.add(c);
            }
        }
        adapter.submitList(filtered);
        tvCount.setText(getResources().getQuantityString(R.plurals.course_count, filtered.size(), filtered.size()));

        if (filtered.isEmpty()) {
            if (q.isEmpty()) {
                Ui.bindEmpty(emptyView, R.drawable.ic_nav_book, R.string.no_courses, R.string.no_courses_hint);
            } else {
                Ui.bindEmpty(emptyView, R.drawable.ic_search, R.string.no_search_results, R.string.no_search_results_hint);
            }
        }
        Ui.showEmpty(emptyView, filtered.isEmpty());
    }

    private static boolean contains(String field, String q) {
        return field != null && field.toLowerCase(Locale.FRANCE).contains(q);
    }

    private void showCourseDetail(Course course) {
        Context ctx = requireContext();
        BottomSheetDialog sheet = new BottomSheetDialog(ctx);
        View v = getLayoutInflater().inflate(R.layout.bottom_sheet_course, null, false);
        sheet.setContentView(v);

        int color = Ui.courseColor(ctx, course.id);
        Ui.bindAvatar(v.findViewById(R.id.sheetAvatar), course.title, color);
        ((TextView) v.findViewById(R.id.sheetTitle)).setText(course.title);
        TextView teacher = v.findViewById(R.id.sheetTeacher);
        teacher.setText(course.teacherName == null || course.teacherName.isEmpty()
                ? getString(R.string.teacher_unknown) : course.teacherName);
        teacher.setTextColor(color);

        Chip semester = v.findViewById(R.id.sheetSemester);
        boolean hasSemester = course.semester != null && !course.semester.isEmpty();
        Ui.visible(semester, hasSemester);
        if (hasSemester) semester.setText(getString(R.string.semester_label, course.semester));

        int count = CampusRepository.announcementCount(ctx, course.id);
        ((Chip) v.findViewById(R.id.sheetAnnouncements)).setText(
                getResources().getQuantityString(R.plurals.announcement_count, count, count));

        // Moyenne personnelle de l'étudiant dans ce cours
        List<Grade> grades = CampusRepository.gradesForStudent(ctx, Session.getUsername(ctx), course.id);
        Chip average = v.findViewById(R.id.sheetAverage);
        GradeStats stats = GradeStats.of(grades);
        Ui.visible(average, !stats.isEmpty());
        if (!stats.isEmpty()) {
            average.setText(getString(R.string.my_average_format, Grade.formatScore(stats.average)));
        }

        TextView description = v.findViewById(R.id.sheetDescription);
        description.setText(course.description == null || course.description.isEmpty()
                ? getString(R.string.no_description) : course.description);

        View openFile = v.findViewById(R.id.sheetOpenFile);
        boolean hasFile = course.fileUri != null && !course.fileUri.isEmpty();
        Ui.visible(openFile, hasFile);
        openFile.setOnClickListener(b -> openFile(course.fileUri));
        v.findViewById(R.id.sheetClose).setOnClickListener(b -> sheet.dismiss());

        sheet.show();
    }

    private void openFile(String fileUriString) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setData(Uri.parse(fileUriString));
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(requireContext(), R.string.cannot_open_file, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        loadCourses();
    }
}
