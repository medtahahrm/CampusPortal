package com.example.campusportal.timetable;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;

import com.example.campusportal.R;
import com.example.campusportal.data.CampusContract;
import com.example.campusportal.data.CampusRepository;
import com.example.campusportal.data.ClassSession;
import com.example.campusportal.data.Session;
import com.example.campusportal.data.User;
import com.example.campusportal.ui.Ui;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.snackbar.Snackbar;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Feuille d'appel d'une séance : présent / retard / absent pour chaque étudiant du semestre du cours.
 * Une absence nouvellement saisie envoie automatiquement un message d'avertissement à l'étudiant.
 */
public final class AttendanceSheet {

    private AttendanceSheet() {}

    public static void show(Context ctx, View anchor, ClassSession session, Calendar date) {
        String day = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(date.getTime());
        String dayLabel = new SimpleDateFormat("EEEE d MMMM", Locale.FRANCE).format(date.getTime());

        List<User> students = CampusRepository.studentsForCourse(ctx, session.courseId);
        Map<String, Integer> previous = CampusRepository.attendance(ctx, session.courseId, day);
        Map<String, Integer> statuses = new LinkedHashMap<>();
        for (User u : students) {
            Integer p = previous.get(u.username);
            statuses.put(u.username, p != null ? p : CampusContract.AttendanceEntry.PRESENT);
        }

        BottomSheetDialog sheet = new BottomSheetDialog(ctx);
        View v = LayoutInflater.from(ctx).inflate(R.layout.bottom_sheet_attendance, null, false);
        sheet.setContentView(v);
        sheet.getBehavior().setState(com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_EXPANDED);

        ((TextView) v.findViewById(R.id.attTitle)).setText(session.courseTitle);
        ((TextView) v.findViewById(R.id.attSubtitle)).setText(
                ctx.getString(R.string.attendance_title_format, dayLabel) + "  ·  " + session.timeRange());
        TextView summary = v.findViewById(R.id.attSummary);
        LinearLayout list = v.findViewById(R.id.attList);
        Ui.visible(v.findViewById(R.id.attEmpty), students.isEmpty());

        Runnable updateSummary = () -> {
            int[] n = new int[3];
            for (int s : statuses.values()) n[s]++;
            summary.setText(ctx.getString(R.string.attendance_summary_format, n[0], n[1], n[2]));
        };

        LayoutInflater inflater = LayoutInflater.from(ctx);
        for (User u : students) {
            View row = inflater.inflate(R.layout.item_attendance, list, false);
            Ui.bindAvatar(row.findViewById(R.id.attAvatar), u.fullName, Ui.colorFor(ctx, u.username));
            ((TextView) row.findViewById(R.id.attName)).setText(u.fullName);
            MaterialButtonToggleGroup toggle = row.findViewById(R.id.attToggle);
            styleToggle(ctx, row);
            toggle.check(idFor(statuses.get(u.username)));
            toggle.addOnButtonCheckedListener((g, id, checked) -> {
                if (!checked) return;
                statuses.put(u.username, statusFor(id));
                updateSummary.run();
            });
            list.addView(row);
        }
        updateSummary.run();

        v.findViewById(R.id.attAllPresent).setOnClickListener(b -> {
            for (int i = 0; i < list.getChildCount(); i++) {
                ((MaterialButtonToggleGroup) list.getChildAt(i).findViewById(R.id.attToggle)).check(R.id.attPresent);
            }
        });
        v.findViewById(R.id.attSave).setOnClickListener(b -> {
            CampusRepository.saveAttendance(ctx, session.courseId, day, statuses);
            // Prévient les étudiants nouvellement marqués absents
            String shortDate = new SimpleDateFormat("dd/MM", Locale.FRANCE).format(date.getTime());
            for (Map.Entry<String, Integer> e : statuses.entrySet()) {
                Integer before = previous.get(e.getKey());
                if (e.getValue() == CampusContract.AttendanceEntry.ABSENT
                        && (before == null || before != CampusContract.AttendanceEntry.ABSENT)) {
                    CampusRepository.sendMessage(ctx, Session.getUsername(ctx), e.getKey(),
                            ctx.getString(R.string.absence_message_format, session.courseTitle, shortDate), "WARNING");
                }
            }
            sheet.dismiss();
            Snackbar.make(anchor, R.string.attendance_saved, Snackbar.LENGTH_SHORT).show();
        });
        Ui.visible(v.findViewById(R.id.attSave), !students.isEmpty());
        Ui.visible(v.findViewById(R.id.attAllPresent), !students.isEmpty());
        sheet.show();
    }

    /** Couleurs : vert (présent), orange (retard), rouge (absent) quand le bouton est sélectionné. */
    private static void styleToggle(Context ctx, View row) {
        int[][] states = {{android.R.attr.state_checked}, {}};
        int[] ids = {R.id.attPresent, R.id.attLate, R.id.attAbsent};
        int[] colors = {R.color.grade_good, R.color.grade_mid, R.color.grade_bad};
        int idle = ContextCompat.getColor(ctx, R.color.campus_text_secondary);
        for (int i = 0; i < 3; i++) {
            MaterialButton b = row.findViewById(ids[i]);
            int c = ContextCompat.getColor(ctx, colors[i]);
            b.setTextColor(new ColorStateList(states, new int[]{c, idle}));
            b.setBackgroundTintList(new ColorStateList(states,
                    new int[]{ColorUtils.setAlphaComponent(c, 40), android.graphics.Color.TRANSPARENT}));
        }
    }

    private static int idFor(Integer status) {
        if (status == null) return R.id.attPresent;
        if (status == CampusContract.AttendanceEntry.LATE) return R.id.attLate;
        if (status == CampusContract.AttendanceEntry.ABSENT) return R.id.attAbsent;
        return R.id.attPresent;
    }

    private static int statusFor(int buttonId) {
        if (buttonId == R.id.attLate) return CampusContract.AttendanceEntry.LATE;
        if (buttonId == R.id.attAbsent) return CampusContract.AttendanceEntry.ABSENT;
        return CampusContract.AttendanceEntry.PRESENT;
    }
}
