package com.example.campusportal.teacher;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campusportal.R;
import com.example.campusportal.data.CampusContract;
import com.example.campusportal.data.Session;
import com.example.campusportal.data.User;

import java.util.ArrayList;
import java.util.List;

public class StudentsFragment extends Fragment {

    private StudentAdapter adapter;

    public StudentsFragment() {
        super(R.layout.fragment_students);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        RecyclerView recyclerView = view.findViewById(R.id.recyclerStudents);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new StudentAdapter(this::openProfile);
        recyclerView.setAdapter(adapter);

        load();
    }

    private void load() {
        List<User> list = new ArrayList<>();
        Cursor cursor = requireContext().getContentResolver().query(
                CampusContract.UserEntry.CONTENT_URI, null,
                CampusContract.UserEntry.COL_ROLE + " = ?",
                new String[]{Session.ROLE_STUDENT},
                CampusContract.UserEntry.COL_FULL_NAME + " ASC");
        if (cursor != null) {
            while (cursor.moveToNext()) {
                long id = cursor.getLong(cursor.getColumnIndexOrThrow(CampusContract.UserEntry._ID));
                String username = cursor.getString(cursor.getColumnIndexOrThrow(CampusContract.UserEntry.COL_USERNAME));
                String role = cursor.getString(cursor.getColumnIndexOrThrow(CampusContract.UserEntry.COL_ROLE));
                String fullName = cursor.getString(cursor.getColumnIndexOrThrow(CampusContract.UserEntry.COL_FULL_NAME));
                String semester = cursor.getString(cursor.getColumnIndexOrThrow(CampusContract.UserEntry.COL_SEMESTER));
                list.add(new User(id, username, role, fullName, semester));
            }
            cursor.close();
        }
        // Moyenne générale de chaque étudiant (affichée en pastille colorée)
        java.util.Map<String, Double> averages = new java.util.HashMap<>();
        for (User u : list) {
            com.example.campusportal.data.GradeStats stats = com.example.campusportal.data.GradeStats.of(
                    com.example.campusportal.data.CampusRepository.gradesForStudent(requireContext(), u.username, null));
            if (!stats.isEmpty()) averages.put(u.username, stats.average);
        }
        adapter.submitList(list, averages,
                com.example.campusportal.data.CampusRepository.unreadBySender(requireContext(), Session.getUsername(requireContext())));
        if (getActivity() instanceof TeacherActivity) ((TeacherActivity) getActivity()).refreshBadges();
    }

    private void openProfile(User student) {
        Intent intent = new Intent(requireContext(), StudentProfileActivity.class);
        intent.putExtra(StudentProfileActivity.EXTRA_USERNAME, student.username);
        intent.putExtra(StudentProfileActivity.EXTRA_FULL_NAME, student.fullName);
        intent.putExtra(StudentProfileActivity.EXTRA_SEMESTER, student.semester);
        startActivity(intent);
    }

    @Override
    public void onResume() {
        super.onResume();
        load();
    }
}