package com.example.campusportal.student;

import android.content.Context;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;
import androidx.fragment.app.Fragment;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.campusportal.R;
import com.example.campusportal.data.Announcement;
import com.example.campusportal.data.AnnouncementAdapter;
import com.example.campusportal.data.Assignment;
import com.example.campusportal.data.AssignmentAdapter;
import com.example.campusportal.data.CampusRepository;
import com.example.campusportal.data.ClassSession;
import com.example.campusportal.data.Grade;
import com.example.campusportal.data.GradeStats;
import com.example.campusportal.data.Session;
import com.example.campusportal.export.TranscriptExporter;
import com.example.campusportal.service.ReminderScheduler;
import com.example.campusportal.ui.Anim;
import com.example.campusportal.ui.BarChartView;
import com.example.campusportal.ui.ProgressRingView;
import com.example.campusportal.ui.Ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Accueil étudiant : prochain cours, moyenne, statistiques, devoirs à rendre et dernières annonces. */
public class HomeFragment extends Fragment {

    private static final long COUNTDOWN_REFRESH_MS = 30_000;

    private SwipeRefreshLayout swipe;
    private LinearLayout content;
    private TextView tvDate, tvName, tvSubtitle, tvSemester;
    private View nextClassStripe;
    private TextView tvNextLabel, tvNextTitle, tvNextDetail, tvNextCountdown;
    private ProgressRingView ring;
    private TextView tvAverage, tvMention, tvAverageHint, tvBestCourse;
    private View tileCourses, tileGrades, tileMessages;
    private BarChartView chart;
    private LinearLayout assignmentsContainer, announcementsContainer;
    private View assignmentsHeader;
    private TextView tvNoAnnouncements;

    private final List<ClassSession> sessions = new ArrayList<>();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable countdownTick = new Runnable() {
        @Override
        public void run() {
            bindNextClass();
            handler.postDelayed(this, COUNTDOWN_REFRESH_MS);
        }
    };

    private boolean firstLoad = true;

    public HomeFragment() {
        super(R.layout.fragment_home);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        swipe = view.findViewById(R.id.swipeHome);
        content = view.findViewById(R.id.homeContent);
        tvDate = view.findViewById(R.id.tvHomeDate);
        tvName = view.findViewById(R.id.tvHomeGreeting);
        tvSubtitle = view.findViewById(R.id.tvHomeSubtitle);
        tvSemester = view.findViewById(R.id.tvHomeSemester);
        nextClassStripe = view.findViewById(R.id.nextClassStripe);
        tvNextLabel = view.findViewById(R.id.tvNextLabel);
        tvNextTitle = view.findViewById(R.id.tvNextTitle);
        tvNextDetail = view.findViewById(R.id.tvNextDetail);
        tvNextCountdown = view.findViewById(R.id.tvNextCountdown);
        ring = view.findViewById(R.id.ringAverage);
        tvAverage = view.findViewById(R.id.tvAverageValue);
        tvMention = view.findViewById(R.id.tvMention);
        tvAverageHint = view.findViewById(R.id.tvAverageHint);
        tvBestCourse = view.findViewById(R.id.tvBestCourse);
        tileCourses = view.findViewById(R.id.tileCourses);
        tileGrades = view.findViewById(R.id.tileGrades);
        tileMessages = view.findViewById(R.id.tileMessages);
        chart = view.findViewById(R.id.chartCourses);
        assignmentsHeader = view.findViewById(R.id.homeAssignmentsHeader);
        assignmentsContainer = view.findViewById(R.id.homeAssignments);
        announcementsContainer = view.findViewById(R.id.homeAnnouncements);
        tvNoAnnouncements = view.findViewById(R.id.tvHomeNoAnnouncements);

        Ui.styleSwipe(swipe);
        swipe.setOnRefreshListener(() -> {
            load(true);
            swipe.setRefreshing(false);
        });

        setupTile(tileCourses, R.drawable.ic_nav_book, R.string.tab_courses, R.color.course_1,
                v -> studyTab(StudyHubFragment.TAB_COURSES));
        setupTile(tileGrades, R.drawable.ic_nav_star, R.string.tab_grades, R.color.course_4,
                v -> navigate(R.id.navGrades));
        setupTile(tileMessages, R.drawable.ic_nav_message, R.string.unread_messages, R.color.course_3,
                v -> navigate(R.id.navMessages));

        chart.setThreshold(10f, "10/20");
        chart.setEmptyText(getString(R.string.no_grades));

        view.findViewById(R.id.cardNextClass).setOnClickListener(v -> navigate(R.id.navPlanning));
        view.findViewById(R.id.btnSeeAllAnnouncements).setOnClickListener(v -> studyTab(StudyHubFragment.TAB_ANNOUNCEMENTS));
        view.findViewById(R.id.btnSeeAllAssignments).setOnClickListener(v -> studyTab(StudyHubFragment.TAB_ASSIGNMENTS));
        view.findViewById(R.id.btnHomeTranscript).setOnClickListener(v -> TranscriptExporter.exportAndOpen(requireActivity()));
    }

    @Override
    public void onResume() {
        super.onResume();
        load(firstLoad);
        if (firstLoad) {
            Anim.staggerChildren(content, 0);
            firstLoad = false;
        }
        handler.postDelayed(countdownTick, COUNTDOWN_REFRESH_MS);
    }

    @Override
    public void onPause() {
        handler.removeCallbacks(countdownTick);
        super.onPause();
    }

    private void setupTile(View tile, int icon, int label, int colorRes, View.OnClickListener click) {
        int color = ContextCompat.getColor(requireContext(), colorRes);
        ImageView iv = tile.findViewById(R.id.statIcon);
        iv.setImageResource(icon);
        iv.setImageTintList(ColorStateList.valueOf(color));
        tile.findViewById(R.id.statIconBg).setBackgroundTintList(
                ColorStateList.valueOf(ColorUtils.setAlphaComponent(color, 40)));
        ((TextView) tile.findViewById(R.id.statLabel)).setText(label);
        tile.setOnClickListener(click);
        Anim.pressEffect(tile);
    }

    private void navigate(int navId) {
        if (getActivity() instanceof StudentActivity) ((StudentActivity) getActivity()).navigateTo(navId);
    }

    private void studyTab(int tab) {
        if (getActivity() instanceof StudentActivity) ((StudentActivity) getActivity()).openStudyTab(tab);
    }

    private void load(boolean animate) {
        Context ctx = requireContext();
        String username = Session.getUsername(ctx);
        String semester = Session.getSemester(ctx);
        String fullName = Session.getFullName(ctx);

        // --- En-tête
        tvDate.setText(Ui.todayLabel());
        tvName.setText(fullName.isEmpty() ? username : fullName);
        int unread = CampusRepository.unreadCount(ctx, username);
        tvSubtitle.setText(unread > 0
                ? getResources().getQuantityString(R.plurals.home_unread, unread, unread)
                : getString(R.string.home_no_unread));
        Ui.visible(tvSemester, !semester.isEmpty());
        tvSemester.setText(getString(R.string.semester_label, semester));

        // --- Prochain cours
        sessions.clear();
        sessions.addAll(CampusRepository.sessions(ctx, semester));
        bindNextClass();

        // --- Moyenne générale
        List<Grade> grades = CampusRepository.gradesForStudent(ctx, username, null);
        GradeStats stats = GradeStats.of(grades);
        if (stats.isEmpty()) {
            tvAverage.setText("-");
            ring.setProgress(0f, false);
            tvMention.setText(R.string.no_grades_yet);
            tvMention.setTextColor(ContextCompat.getColor(ctx, R.color.campus_text_secondary));
            tvMention.setBackgroundTintList(ColorStateList.valueOf(
                    ContextCompat.getColor(ctx, R.color.campus_surface_variant)));
            tvAverageHint.setText(R.string.no_grades_hint);
            tvBestCourse.setVisibility(View.GONE);
        } else {
            if (animate) Anim.countUpScore(tvAverage, stats.average);
            else tvAverage.setText(Grade.formatScore(stats.average));
            ring.setProgress((float) (stats.average / 20.0), animate);
            ring.setColors(Ui.gradeColor(ctx, stats.average),
                    ContextCompat.getColor(ctx, R.color.gradient_start),
                    ContextCompat.getColor(ctx, R.color.gradient_end));
            tvMention.setText(Ui.mention(stats.average));
            tvMention.setTextColor(Ui.gradeColor(ctx, stats.average));
            tvMention.setBackgroundTintList(ColorStateList.valueOf(Ui.gradeSoftColor(ctx, stats.average)));
            tvAverageHint.setText(getResources().getQuantityString(R.plurals.based_on_grades, stats.count, stats.count));
        }

        // --- Graphique : moyenne par cours
        Map<String, Double> byCourse = CampusRepository.averageByCourse(grades);
        List<BarChartView.Bar> bars = new ArrayList<>();
        String bestCourse = null;
        double best = -1;
        for (Map.Entry<String, Double> e : byCourse.entrySet()) {
            double avg = e.getValue();
            bars.add(new BarChartView.Bar(e.getKey(), (float) avg, Ui.gradeColor(ctx, avg), Grade.formatScore(avg)));
            if (avg > best) {
                best = avg;
                bestCourse = e.getKey();
            }
        }
        chart.setBars(bars, animate);
        boolean showBest = bestCourse != null && byCourse.size() > 1;
        Ui.visible(tvBestCourse, showBest);
        if (showBest) tvBestCourse.setText(getString(R.string.best_course_format, bestCourse, Grade.formatScore(best)));

        // --- Assiduité
        bindAttendance(ctx, CampusRepository.attendanceSummary(ctx, username), animate);

        // --- Tuiles
        setTileValue(tileCourses, CampusRepository.courses(ctx, semester).size(), animate);
        setTileValue(tileGrades, stats.count, animate);
        setTileValue(tileMessages, unread, animate);

        // --- Devoirs à rendre (3 plus proches, retards en premier)
        List<Assignment> assignments = CampusRepository.assignmentsForStudent(ctx, username, semester);
        assignmentsContainer.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(ctx);
        int shown = 0;
        for (Assignment a : assignments) {
            if (a.done) continue;
            View item = inflater.inflate(R.layout.item_assignment, assignmentsContainer, false);
            AssignmentAdapter.bind(item, a, new AssignmentAdapter.Listener() {
                @Override
                public void onToggleDone(Assignment x, boolean done) {
                    CampusRepository.setAssignmentDone(ctx, x.id, username, done);
                    if (done) ReminderScheduler.cancel(ctx, x.id);
                    item.postDelayed(() -> { if (isAdded()) load(false); }, 250);
                }

                @Override
                public void onLongClick(Assignment x) {}
            }, -1);
            assignmentsContainer.addView(item);
            if (++shown == 3) break;
        }
        Ui.visible(assignmentsHeader, shown > 0);
        Ui.visible(assignmentsContainer, shown > 0);
        ReminderScheduler.scheduleForCurrentStudent(ctx);

        // --- Dernières annonces
        announcementsContainer.removeAllViews();
        List<Announcement> latest = CampusRepository.announcements(ctx, semester, 3);
        for (Announcement a : latest) {
            View item = inflater.inflate(R.layout.item_announcement, announcementsContainer, false);
            AnnouncementAdapter.bind(item, a);
            announcementsContainer.addView(item);
        }
        Ui.visible(tvNoAnnouncements, latest.isEmpty());
        if (animate && !latest.isEmpty()) Anim.staggerChildren(announcementsContainer, 300);
    }

    /** Seuil d'absences dans un même cours à partir duquel on avertit l'étudiant. */
    private static final int ABSENCE_WARNING = 3;

    private void bindAttendance(Context ctx, CampusRepository.AttendanceSummary s, boolean animate) {
        View root = requireView();
        TextView rate = root.findViewById(R.id.tvAttendanceRate);
        TextView detail = root.findViewById(R.id.tvAttendanceDetail);
        TextView warning = root.findViewById(R.id.tvAttendanceWarning);
        com.google.android.material.progressindicator.LinearProgressIndicator bar =
                root.findViewById(R.id.progressAttendance);

        if (s.sessions == 0) {
            rate.setText("-");
            rate.setTextColor(ContextCompat.getColor(ctx, R.color.campus_text_secondary));
            bar.setProgressCompat(0, false);
            detail.setText(R.string.attendance_none);
            warning.setVisibility(View.GONE);
            return;
        }
        int percent = (int) Math.round(s.rate() * 100);
        int color = ContextCompat.getColor(ctx, percent >= 90 ? R.color.grade_good
                : percent >= 75 ? R.color.grade_mid : R.color.grade_bad);
        rate.setText(percent + " %");
        rate.setTextColor(color);
        bar.setIndicatorColor(color);
        bar.setProgressCompat(percent, animate);
        detail.setText(getString(R.string.attendance_detail_format, s.absent, s.late, s.sessions));

        // Avertissement pour le cours le plus concerné
        String worst = null;
        int worstCount = 0;
        for (Map.Entry<String, Integer> e : s.absencesByCourse.entrySet()) {
            if (e.getValue() > worstCount) {
                worst = e.getKey();
                worstCount = e.getValue();
            }
        }
        boolean warn = worstCount >= ABSENCE_WARNING;
        warning.setVisibility(warn ? View.VISIBLE : View.GONE);
        if (warn) warning.setText(getString(R.string.attendance_warning_format, worstCount, worst));
    }

    /** Carte "Prochain cours" : cours en cours ou suivant, avec compte à rebours. */
    private void bindNextClass() {
        if (!isAdded()) return;
        Context ctx = requireContext();
        Object[] next = CampusRepository.nextSession(sessions);
        if (next == null) {
            tvNextLabel.setText(R.string.next_class);
            tvNextTitle.setText(R.string.next_class_none);
            tvNextDetail.setText("");
            tvNextCountdown.setVisibility(View.GONE);
            nextClassStripe.setBackgroundColor(ContextCompat.getColor(ctx, R.color.campus_divider));
            return;
        }
        ClassSession s = (ClassSession) next[0];
        int dayOffset = (Integer) next[1];
        int now = ClassSession.nowMinutes();
        boolean live = dayOffset == 0 && now >= s.start;
        int color = Ui.courseColor(ctx, s.courseId);

        nextClassStripe.setBackgroundColor(color);
        tvNextLabel.setText(live ? R.string.current_class : R.string.next_class);
        tvNextTitle.setText(s.courseTitle);

        String when = dayOffset == 0 ? getString(R.string.today)
                : dayOffset == 1 ? getString(R.string.tomorrow) : ClassSession.dayName(s.day);
        String room = s.roomLabel().isEmpty() ? "" : "  ·  " + s.roomLabel();
        tvNextDetail.setText(when + "  ·  " + s.timeRange() + room);

        // Compte à rebours (seulement si le cours est aujourd'hui)
        if (dayOffset == 0) {
            int minutes = live ? s.end - now : s.start - now;
            String duration = formatDuration(minutes);
            tvNextCountdown.setText(live ? getString(R.string.ends_in_format, duration)
                    : getString(R.string.starts_in_format, duration));
            int pillColor = live ? ContextCompat.getColor(ctx, R.color.grade_good) : color;
            tvNextCountdown.setTextColor(pillColor);
            tvNextCountdown.setBackgroundTintList(ColorStateList.valueOf(ColorUtils.setAlphaComponent(pillColor, 36)));
            tvNextCountdown.setVisibility(View.VISIBLE);
        } else {
            tvNextCountdown.setVisibility(View.GONE);
        }
    }

    private static String formatDuration(int minutes) {
        if (minutes < 60) return minutes + " min";
        int h = minutes / 60, m = minutes % 60;
        return m == 0 ? h + " h" : h + " h " + String.format(java.util.Locale.FRANCE, "%02d", m);
    }

    private void setTileValue(View tile, int value, boolean animate) {
        TextView tv = tile.findViewById(R.id.statValue);
        if (animate) Anim.countUp(tv, value);
        else tv.setText(String.valueOf(value));
    }
}
