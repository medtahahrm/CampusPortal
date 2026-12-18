package com.example.campusportal.teacher;

import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.View;
import android.widget.ArrayAdapter;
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
import com.example.campusportal.receiver.CampusUpdateReceiver;
import com.example.campusportal.service.NotificationService;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;

public class PostAnnouncementFragment extends Fragment {

    private final List<Long> courseIds = new ArrayList<>();
    private Uri selectedFileUri;
    private TextView tvFileName;

    private final ActivityResultLauncher<String[]> filePickerLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) {
                    try {
                        requireContext().getContentResolver().takePersistableUriPermission(
                                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    } catch (SecurityException ignored) {
                    }
                    selectedFileUri = uri;
                    tvFileName.setText(getFileName(uri));
                }
            });

    public PostAnnouncementFragment() {
        super(R.layout.fragment_post_announcement);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Spinner spinner = view.findViewById(R.id.spinnerAnnouncementCourse);
        TextInputEditText editText = view.findViewById(R.id.editAnnouncementText);
        MaterialButton btnAttach = view.findViewById(R.id.btnAttachAnnouncementFile);
        tvFileName = view.findViewById(R.id.tvAnnouncementFileName);
        MaterialButton btnPublish = view.findViewById(R.id.btnPublishAnnouncement);

        tvFileName.setText(R.string.no_file_selected);
        btnAttach.setOnClickListener(v -> filePickerLauncher.launch(new String[]{"*/*"}));

        List<String> titles = new ArrayList<>();
        courseIds.clear();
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

        btnPublish.setOnClickListener(v -> {
            if (courseIds.isEmpty()) {
                Toast.makeText(requireContext(), R.string.no_course_available, Toast.LENGTH_SHORT).show();
                return;
            }
            String text = editText.getText().toString().trim();
            if (text.isEmpty()) {
                Toast.makeText(requireContext(), R.string.text_required, Toast.LENGTH_SHORT).show();
                return;
            }
            long courseId = courseIds.get(spinner.getSelectedItemPosition());

            ContentValues values = new ContentValues();
            values.put(CampusContract.AnnouncementEntry.COL_COURSE_ID, courseId);
            values.put(CampusContract.AnnouncementEntry.COL_TEXT, text);
            values.put(CampusContract.AnnouncementEntry.COL_TIMESTAMP, System.currentTimeMillis());
            values.put(CampusContract.AnnouncementEntry.COL_FILE_URI, selectedFileUri != null ? selectedFileUri.toString() : null);
            requireContext().getContentResolver().insert(CampusContract.AnnouncementEntry.CONTENT_URI, values);

            notifyNewContent((String) spinner.getSelectedItem(), text);

            Toast.makeText(requireContext(), R.string.announcement_published, Toast.LENGTH_SHORT).show();
            editText.setText("");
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

    private void notifyNewContent(String courseTitle, String text) {
        Intent broadcast = new Intent(CampusUpdateReceiver.ACTION_NEW_CONTENT);
        broadcast.putExtra(CampusUpdateReceiver.EXTRA_TYPE, "annonce");
        broadcast.setPackage(requireContext().getPackageName());
        requireContext().sendBroadcast(broadcast);

        Intent serviceIntent = new Intent(requireContext(), NotificationService.class);
        serviceIntent.putExtra(NotificationService.EXTRA_TITLE, getString(R.string.notif_new_announcement, courseTitle));
        serviceIntent.putExtra(NotificationService.EXTRA_MESSAGE, text);
        requireContext().startService(serviceIntent);
    }
}