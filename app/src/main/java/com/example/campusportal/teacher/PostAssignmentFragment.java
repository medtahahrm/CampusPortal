package com.example.campusportal.teacher;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Spinner;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campusportal.R;
import com.example.campusportal.data.Assignment;
import com.example.campusportal.data.AssignmentAdapter;
import com.example.campusportal.data.CampusRepository;
import com.example.campusportal.data.Course;
import com.example.campusportal.data.Session;
import com.example.campusportal.receiver.CampusUpdateReceiver;
import com.example.campusportal.service.NotificationService;
import com.example.campusportal.ui.Anim;
import com.example.campusportal.ui.Ui;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/** Publication d'un devoir (cours, consignes, échéance) et suivi des devoirs publiés. */
public class PostAssignmentFragment extends Fragment implements AssignmentAdapter.Listener {

    private final List<Course> courses = new ArrayList<>();
    private Long dueAt = null;
    private AssignmentAdapter adapter;
    private View emptyView;

    public PostAssignmentFragment() {
        super(R.layout.fragment_post_assignment);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Context ctx = requireContext();

        Spinner spinner = view.findViewById(R.id.spinnerAssignmentCourse);
        TextInputLayout tilTitle = view.findViewById(R.id.tilAssignmentTitle);
        TextInputLayout tilDue = view.findViewById(R.id.tilAssignmentDue);
        TextInputEditText editTitle = view.findViewById(R.id.editAssignmentTitle);
        TextInputEditText editDescription = view.findViewById(R.id.editAssignmentDescription);
        TextInputEditText editDue = view.findViewById(R.id.editAssignmentDue);
        emptyView = view.findViewById(R.id.emptyPublishedAssignments);
        Ui.bindEmpty(emptyView, R.drawable.ic_check, R.string.no_assignments, R.string.no_assignments_hint);

        courses.clear();
        courses.addAll(CampusRepository.courses(ctx, null));
        List<String> titles = new ArrayList<>();
        for (Course c : courses) titles.add(c.title);
        ArrayAdapter<String> sa = new ArrayAdapter<>(ctx, android.R.layout.simple_spinner_item, titles);
        sa.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(sa);

        editDue.setOnClickListener(v -> pickDueDate(editDue, tilDue));

        RecyclerView recycler = view.findViewById(R.id.recyclerPublishedAssignments);
        recycler.setLayoutManager(new LinearLayoutManager(ctx));
        adapter = new AssignmentAdapter(this, CampusRepository.countUsers(ctx, Session.ROLE_STUDENT));
        recycler.setAdapter(adapter);

        view.findViewById(R.id.btnPublishAssignment).setOnClickListener(v -> {
            String title = editTitle.getText() == null ? "" : editTitle.getText().toString().trim();
            String description = editDescription.getText() == null ? "" : editDescription.getText().toString().trim();
            tilTitle.setError(title.isEmpty() ? getString(R.string.title_required) : null);
            tilDue.setError(dueAt == null ? getString(R.string.due_required) : null);
            if (courses.isEmpty()) {
                Snackbar.make(view, R.string.no_course_available, Snackbar.LENGTH_SHORT).show();
                return;
            }
            if (title.isEmpty() || dueAt == null) {
                Anim.shake(v);
                return;
            }
            Course course = courses.get(spinner.getSelectedItemPosition());
            CampusRepository.insertAssignment(ctx, course.id, title, description, dueAt);
            notifyStudents(course.title, title);

            editTitle.setText("");
            editDescription.setText("");
            editDue.setText("");
            dueAt = null;
            load();
            Snackbar.make(view, R.string.assignment_published, Snackbar.LENGTH_SHORT).show();
        });
    }

    /** Date (calendrier Material) puis heure ; 23:59 par défaut. */
    private void pickDueDate(TextInputEditText field, TextInputLayout til) {
        MaterialDatePicker<Long> datePicker = MaterialDatePicker.Builder.datePicker()
                .setTitleText(R.string.assignment_due_hint)
                .setSelection(MaterialDatePicker.todayInUtcMilliseconds())
                .build();
        datePicker.addOnPositiveButtonClickListener(utcMillis -> {
            // Le sélecteur renvoie minuit UTC : on reconstruit la date locale
            Calendar utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
            utc.setTimeInMillis(utcMillis);
            MaterialTimePicker timePicker = new MaterialTimePicker.Builder()
                    .setTimeFormat(TimeFormat.CLOCK_24H)
                    .setHour(23).setMinute(59)
                    .build();
            timePicker.addOnPositiveButtonClickListener(t -> {
                Calendar local = Calendar.getInstance();
                local.set(utc.get(Calendar.YEAR), utc.get(Calendar.MONTH), utc.get(Calendar.DAY_OF_MONTH),
                        timePicker.getHour(), timePicker.getMinute(), 0);
                local.set(Calendar.MILLISECOND, 0);
                dueAt = local.getTimeInMillis();
                field.setText(new SimpleDateFormat("EEEE d MMMM, HH:mm", Locale.FRANCE).format(new Date(dueAt)));
                til.setError(null);
            });
            timePicker.show(getParentFragmentManager(), "dueTime");
        });
        datePicker.show(getParentFragmentManager(), "dueDate");
    }

    private void notifyStudents(String courseTitle, String title) {
        Context ctx = requireContext();
        Intent broadcast = new Intent(CampusUpdateReceiver.ACTION_NEW_CONTENT)
                .putExtra(CampusUpdateReceiver.EXTRA_TYPE, "devoir")
                .setPackage(ctx.getPackageName());
        ctx.sendBroadcast(broadcast);

        ctx.startService(new Intent(ctx, NotificationService.class)
                .putExtra(NotificationService.EXTRA_TITLE, getString(R.string.notif_new_assignment, courseTitle))
                .putExtra(NotificationService.EXTRA_MESSAGE, title));
    }

    private void load() {
        List<Assignment> list = CampusRepository.assignmentsWithStats(requireContext());
        adapter.submitList(list);
        Ui.showEmpty(emptyView, list.isEmpty());
    }

    @Override
    public void onToggleDone(Assignment a, boolean done) {
        // Pas de case à cocher côté enseignant
    }

    @Override
    public void onLongClick(Assignment a) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.delete_assignment_title)
                .setMessage(a.courseTitle + "\n" + a.title)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (d, w) -> {
                    CampusRepository.deleteAssignment(requireContext(), a.id);
                    load();
                    Snackbar.make(requireView(), R.string.assignment_deleted, Snackbar.LENGTH_SHORT).show();
                })
                .show();
    }

    @Override
    public void onResume() {
        super.onResume();
        load();
    }
}
