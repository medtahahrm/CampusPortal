package com.example.campusportal.teacher;

import android.app.DatePickerDialog;
import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.campusportal.R;
import com.example.campusportal.data.CampusContract;
import com.example.campusportal.data.Grade;
import com.example.campusportal.data.Session;
import com.example.campusportal.receiver.CampusUpdateReceiver;
import com.example.campusportal.service.NotificationService;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class EnterGradeFragment extends Fragment {

    private final List<Long> courseIds = new ArrayList<>();
    private final List<String> studentUsernames = new ArrayList<>();
    private final List<String> studentNames = new ArrayList<>();
    private String selectedDate = "";

    public EnterGradeFragment() {
        super(R.layout.fragment_enter_grade);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Spinner spinnerStudent = view.findViewById(R.id.spinnerGradeStudent);
        Spinner spinnerCourse = view.findViewById(R.id.spinnerGradeCourse);
        TextInputEditText editExam = view.findViewById(R.id.editExamName);
        TextInputEditText editScore = view.findViewById(R.id.editScore);
        TextInputEditText editDate = view.findViewById(R.id.editExamDate);
        MaterialButton btnSave = view.findViewById(R.id.btnSaveGrade);

        loadStudents(spinnerStudent);
        loadCourses(spinnerCourse);

        editDate.setOnClickListener(v -> {
            Calendar calendar = Calendar.getInstance();
            DatePickerDialog dialog = new DatePickerDialog(requireContext(), (picker, year, month, day) -> {
                selectedDate = String.format(Locale.FRANCE, "%02d/%02d/%04d", day, month + 1, year);
                editDate.setText(selectedDate);
            }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH));
            dialog.show();
        });

        btnSave.setOnClickListener(v -> {
            if (studentUsernames.isEmpty()) {
                Toast.makeText(requireContext(), R.string.no_student_available, Toast.LENGTH_SHORT).show();
                return;
            }
            if (courseIds.isEmpty()) {
                Toast.makeText(requireContext(), R.string.no_course_available, Toast.LENGTH_SHORT).show();
                return;
            }
            String exam = editExam.getText().toString().trim();
            String scoreText = editScore.getText().toString().trim();

            if (exam.isEmpty() || scoreText.isEmpty() || selectedDate.isEmpty()) {
                Toast.makeText(requireContext(), R.string.fill_all_fields, Toast.LENGTH_SHORT).show();
                return;
            }

            double score;
            try {
                // Accepte la virgule décimale française ("15,5")
                score = Double.parseDouble(scoreText.replace(',', '.'));
            } catch (NumberFormatException e) {
                Toast.makeText(requireContext(), R.string.invalid_score, Toast.LENGTH_SHORT).show();
                return;
            }
            if (score < 0 || score > 20) {
                Toast.makeText(requireContext(), R.string.score_out_of_range, Toast.LENGTH_SHORT).show();
                return;
            }

            int studentPos = spinnerStudent.getSelectedItemPosition();
            String studentUsername = studentUsernames.get(studentPos);
            String studentName = studentNames.get(studentPos);
            long courseId = courseIds.get(spinnerCourse.getSelectedItemPosition());
            String courseTitle = (String) spinnerCourse.getSelectedItem();

            ContentValues values = new ContentValues();
            values.put(CampusContract.GradeEntry.COL_STUDENT_USERNAME, studentUsername);
            values.put(CampusContract.GradeEntry.COL_STUDENT_NAME, studentName);
            values.put(CampusContract.GradeEntry.COL_COURSE_ID, courseId);
            values.put(CampusContract.GradeEntry.COL_EXAM_NAME, exam);
            values.put(CampusContract.GradeEntry.COL_SCORE, score);
            values.put(CampusContract.GradeEntry.COL_DATE, selectedDate);
            requireContext().getContentResolver().insert(CampusContract.GradeEntry.CONTENT_URI, values);

            sendGradeMessage(studentUsername, courseTitle, exam, score);
            notifyNewContent(courseTitle, exam);

            Toast.makeText(requireContext(), R.string.grade_saved, Toast.LENGTH_SHORT).show();
            editExam.setText("");
            editScore.setText("");
            // On garde la date : souvent plusieurs notes du même examen à la suite
        });

        // Date du jour par défaut
        Calendar today = Calendar.getInstance();
        selectedDate = String.format(Locale.FRANCE, "%02d/%02d/%04d",
                today.get(Calendar.DAY_OF_MONTH), today.get(Calendar.MONTH) + 1, today.get(Calendar.YEAR));
        editDate.setText(selectedDate);
    }

    private void loadStudents(Spinner spinner) {
        studentUsernames.clear();
        studentNames.clear();
        List<String> display = new ArrayList<>();

        Cursor cursor = requireContext().getContentResolver().query(
                CampusContract.UserEntry.CONTENT_URI, null,
                CampusContract.UserEntry.COL_ROLE + " = ?",
                new String[]{Session.ROLE_STUDENT}, null);
        if (cursor != null) {
            while (cursor.moveToNext()) {
                String username = cursor.getString(cursor.getColumnIndexOrThrow(CampusContract.UserEntry.COL_USERNAME));
                String fullName = cursor.getString(cursor.getColumnIndexOrThrow(CampusContract.UserEntry.COL_FULL_NAME));
                String semester = cursor.getString(cursor.getColumnIndexOrThrow(CampusContract.UserEntry.COL_SEMESTER));
                studentUsernames.add(username);
                studentNames.add(fullName);
                display.add(semester != null && !semester.isEmpty()
                        ? fullName + " · " + semester : fullName);
            }
            cursor.close();
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_item, display);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
    }

    private void loadCourses(Spinner spinner) {
        courseIds.clear();
        List<String> titles = new ArrayList<>();
        Cursor cursor = requireContext().getContentResolver().query(
                CampusContract.CourseEntry.CONTENT_URI, null, null, null, null);
        if (cursor != null) {
            while (cursor.moveToNext()) {
                courseIds.add(cursor.getLong(cursor.getColumnIndexOrThrow(CampusContract.CourseEntry._ID)));
                titles.add(cursor.getString(cursor.getColumnIndexOrThrow(CampusContract.CourseEntry.COL_TITLE)));
            }
            cursor.close();
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_item, titles);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
    }

    private void sendGradeMessage(String studentUsername, String courseTitle, String exam, double score) {
        ContentValues values = new ContentValues();
        values.put(CampusContract.MessageEntry.COL_SENDER_USERNAME, Session.getUsername(requireContext()));
        values.put(CampusContract.MessageEntry.COL_RECEIVER_USERNAME, studentUsername);
        values.put(CampusContract.MessageEntry.COL_TEXT,
                getString(R.string.grade_message_format, courseTitle, exam, Grade.formatScore(score)));
        values.put(CampusContract.MessageEntry.COL_TYPE, "GRADE");
        values.put(CampusContract.MessageEntry.COL_TIMESTAMP, System.currentTimeMillis());
        requireContext().getContentResolver().insert(CampusContract.MessageEntry.CONTENT_URI, values);
    }

    private void notifyNewContent(String courseTitle, String exam) {
        Intent broadcast = new Intent(CampusUpdateReceiver.ACTION_NEW_CONTENT);
        broadcast.putExtra(CampusUpdateReceiver.EXTRA_TYPE, "note");
        broadcast.setPackage(requireContext().getPackageName());
        requireContext().sendBroadcast(broadcast);

        Intent serviceIntent = new Intent(requireContext(), NotificationService.class);
        serviceIntent.putExtra(NotificationService.EXTRA_TITLE, getString(R.string.notif_new_grade, courseTitle));
        serviceIntent.putExtra(NotificationService.EXTRA_MESSAGE, exam);
        requireContext().startService(serviceIntent);
    }
}