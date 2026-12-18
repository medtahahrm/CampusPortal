package com.example.campusportal.teacher;

import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.View;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.campusportal.R;
import com.example.campusportal.data.CampusContract;
import com.example.campusportal.data.Session;
import com.example.campusportal.receiver.CampusUpdateReceiver;
import com.example.campusportal.service.NotificationService;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

public class PostCourseFragment extends Fragment {

    private Uri selectedFileUri;
    private TextView tvFileName;

    private final ActivityResultLauncher<String[]> filePickerLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) {
                    try {
                        // Garde l'accès au fichier après redémarrage (certains fournisseurs le refusent)
                        requireContext().getContentResolver().takePersistableUriPermission(
                                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    } catch (SecurityException ignored) {
                    }
                    selectedFileUri = uri;
                    tvFileName.setText(getFileName(uri));
                }
            });

    public PostCourseFragment() {
        super(R.layout.fragment_post_course);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        TextInputEditText editTitle = view.findViewById(R.id.editCourseTitle);
        TextInputEditText editTeacher = view.findViewById(R.id.editCourseTeacher);
        TextInputEditText editDescription = view.findViewById(R.id.editCourseDescription);
        Spinner spinnerSemester = view.findViewById(R.id.spinnerCourseSemester);
        MaterialButton btnAttach = view.findViewById(R.id.btnAttachFile);
        tvFileName = view.findViewById(R.id.tvFileName);
        MaterialButton btnPublish = view.findViewById(R.id.btnPublishCourse);

        tvFileName.setText(R.string.no_file_selected);
        // Pré-rempli avec le nom de l'enseignant connecté (modifiable)
        editTeacher.setText(Session.getFullName(requireContext()));

        btnAttach.setOnClickListener(v -> filePickerLauncher.launch(new String[]{"*/*"}));

        btnPublish.setOnClickListener(v -> {
            String title = editTitle.getText().toString().trim();
            String teacher = editTeacher.getText().toString().trim();
            String description = editDescription.getText().toString().trim();

            if (title.isEmpty()) {
                Toast.makeText(requireContext(), R.string.title_required, Toast.LENGTH_SHORT).show();
                return;
            }

            ContentValues values = new ContentValues();
            values.put(CampusContract.CourseEntry.COL_TITLE, title);
            values.put(CampusContract.CourseEntry.COL_TEACHER, teacher);
            values.put(CampusContract.CourseEntry.COL_DESCRIPTION, description);
            values.put(CampusContract.CourseEntry.COL_SEMESTER, (String) spinnerSemester.getSelectedItem());
            values.put(CampusContract.CourseEntry.COL_FILE_URI, selectedFileUri != null ? selectedFileUri.toString() : null);
            requireContext().getContentResolver().insert(CampusContract.CourseEntry.CONTENT_URI, values);

            notifyNewContent(title, description);

            Toast.makeText(requireContext(), R.string.course_published, Toast.LENGTH_SHORT).show();
            editTitle.setText("");
            editTeacher.setText(Session.getFullName(requireContext()));
            editDescription.setText("");
            selectedFileUri = null;
            tvFileName.setText(R.string.no_file_selected);
        });
    }

    private String getFileName(Uri uri) {
        String result = "fichier";
        Cursor cursor = requireContext().getContentResolver().query(uri, null, null, null, null);
        if (cursor != null) {
            if (cursor.moveToFirst()) {
                int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (nameIndex >= 0) {
                    result = cursor.getString(nameIndex);
                }
            }
            cursor.close();
        }
        return result;
    }

    private void notifyNewContent(String courseTitle, String description) {
        Intent broadcast = new Intent(CampusUpdateReceiver.ACTION_NEW_CONTENT);
        broadcast.putExtra(CampusUpdateReceiver.EXTRA_TYPE, "cours");
        broadcast.setPackage(requireContext().getPackageName());
        requireContext().sendBroadcast(broadcast);

        Intent serviceIntent = new Intent(requireContext(), NotificationService.class);
        serviceIntent.putExtra(NotificationService.EXTRA_TITLE, getString(R.string.notif_new_course, courseTitle));
        serviceIntent.putExtra(NotificationService.EXTRA_MESSAGE, description);
        requireContext().startService(serviceIntent);
    }
}