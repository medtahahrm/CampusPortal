package com.example.campusportal.teacher;

import android.os.Bundle;
import android.view.Menu;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campusportal.PortalActivity;
import com.example.campusportal.R;
import com.example.campusportal.data.CampusRepository;
import com.example.campusportal.data.Grade;
import com.example.campusportal.data.GradeAdapter;
import com.example.campusportal.data.GradeStats;
import com.example.campusportal.data.Session;
import com.example.campusportal.messaging.ConversationActivity;
import com.example.campusportal.ui.Anim;
import com.example.campusportal.ui.Ui;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;

import java.util.List;

/** Fiche d'un étudiant vue par l'enseignant : moyenne, assiduité, notes et accès à la conversation. */
public class StudentProfileActivity extends PortalActivity {

    public static final String EXTRA_USERNAME = "extra_username";
    public static final String EXTRA_FULL_NAME = "extra_full_name";
    public static final String EXTRA_SEMESTER = "extra_semester";

    private String studentUsername;
    private GradeAdapter gradeAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) return; // accès refusé (voir PortalActivity)
        setContentView(R.layout.activity_student_profile);

        studentUsername = getIntent().getStringExtra(EXTRA_USERNAME);
        String fullName = getIntent().getStringExtra(EXTRA_FULL_NAME);
        String semester = getIntent().getStringExtra(EXTRA_SEMESTER);
        if (studentUsername == null) {
            finish();
            return;
        }

        MaterialToolbar toolbar = findViewById(R.id.toolbarProfile);
        setSupportActionBar(toolbar);
        setTitle(fullName);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        ((TextView) findViewById(R.id.profileAvatar)).setText(Ui.initials(fullName));
        ((TextView) findViewById(R.id.profileName)).setText(fullName);
        ((TextView) findViewById(R.id.tvProfileHeader)).setText(semester != null && !semester.isEmpty()
                ? "@" + studentUsername + "  ·  " + getString(R.string.semester_label, semester)
                : "@" + studentUsername);

        RecyclerView recyclerView = findViewById(R.id.recyclerStudentGrades);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        gradeAdapter = new GradeAdapter(false, null);
        recyclerView.setAdapter(gradeAdapter);

        MaterialButton btnMessage = findViewById(R.id.btnSendMessage);
        btnMessage.setOnClickListener(v -> ConversationActivity.open(this, studentUsername));

        if (savedInstanceState == null) Anim.staggerChildren(findViewById(R.id.profileContent), 0);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (studentUsername == null || isFinishing()) return;

        // Notes et moyenne
        List<Grade> grades = CampusRepository.gradesForStudent(this, studentUsername, null);
        gradeAdapter.submitList(grades);
        Ui.visible(findViewById(R.id.profileNoGrades), grades.isEmpty());
        GradeStats stats = GradeStats.of(grades);
        TextView avg = findViewById(R.id.profileAverage);
        avg.setText(stats.isEmpty() ? "-" : Grade.formatScore(stats.average));
        if (!stats.isEmpty()) avg.setTextColor(Ui.gradeColor(this, stats.average));

        // Assiduité
        CampusRepository.AttendanceSummary att = CampusRepository.attendanceSummary(this, studentUsername);
        TextView rate = findViewById(R.id.profileAttendance);
        TextView absences = findViewById(R.id.profileAbsences);
        if (att.sessions == 0) {
            rate.setText("-");
            absences.setText("-");
        } else {
            int percent = (int) Math.round(att.rate() * 100);
            rate.setText(percent + " %");
            rate.setTextColor(ContextCompat.getColor(this, percent >= 90 ? R.color.grade_good
                    : percent >= 75 ? R.color.grade_mid : R.color.grade_bad));
            absences.setText(String.valueOf(att.absent));
            absences.setTextColor(ContextCompat.getColor(this, att.absent >= 3 ? R.color.grade_bad : R.color.campus_on_surface));
        }

        // Bouton message avec le nombre de messages non lus de cet étudiant
        Integer unread = CampusRepository.unreadBySender(this, Session.getUsername(this)).get(studentUsername);
        MaterialButton btnMessage = findViewById(R.id.btnSendMessage);
        btnMessage.setText(unread != null && unread > 0
                ? getString(R.string.open_conversation) + "  (" + unread + ")"
                : getString(R.string.open_conversation));
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        return false;
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    @Override
    protected String requiredRole() {
        return Session.ROLE_TEACHER;
    }
}
