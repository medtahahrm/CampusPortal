package com.example.campusportal.timetable;

import android.content.Context;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.graphics.ColorUtils;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campusportal.R;
import com.example.campusportal.data.CampusRepository;
import com.example.campusportal.data.ClassSession;
import com.example.campusportal.data.Course;
import com.example.campusportal.data.Session;
import com.example.campusportal.ui.Anim;
import com.example.campusportal.ui.Ui;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * Emploi du temps de la semaine, jour par jour.
 * Étudiant : cours de son semestre, lecture seule. Enseignant : tous les cours, ajout / suppression.
 */
public class TimetableFragment extends Fragment {

    private static final String ARG_EDITABLE = "editable";

    private boolean editable;
    private int selectedDay;
    private final List<ClassSession> allSessions = new ArrayList<>();
    private SessionAdapter adapter;
    private RecyclerView recyclerView;
    private View emptyView;
    private TextView tvTitle, tvSubtitle;
    private ChipGroup dayChips;

    public TimetableFragment() {
        super(R.layout.fragment_timetable);
    }

    public static TimetableFragment newInstance(boolean editable) {
        TimetableFragment f = new TimetableFragment();
        Bundle args = new Bundle();
        args.putBoolean(ARG_EDITABLE, editable);
        f.setArguments(args);
        return f;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        editable = getArguments() != null && getArguments().getBoolean(ARG_EDITABLE);

        recyclerView = view.findViewById(R.id.recyclerSessions);
        emptyView = view.findViewById(R.id.emptySessions);
        tvTitle = view.findViewById(R.id.tvDayTitle);
        tvSubtitle = view.findViewById(R.id.tvDaySubtitle);
        dayChips = view.findViewById(R.id.dayChips);
        Ui.bindEmpty(emptyView, R.drawable.ic_calendar, R.string.no_class_day, R.string.no_class_day_hint);

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new SessionAdapter();
        recyclerView.setAdapter(adapter);

        int today = ClassSession.today();
        selectedDay = today <= 6 ? today : 1;
        buildDayChips();

        ExtendedFloatingActionButton fab = view.findViewById(R.id.fabAddSession);
        if (editable) {
            fab.setVisibility(View.VISIBLE);
            fab.setOnClickListener(v -> showAddDialog());
            Anim.popIn(fab, 300);
            recyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
                @Override
                public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
                    if (dy > 6 && fab.isExtended()) fab.shrink();
                    else if (dy < -6 && !fab.isExtended()) fab.extend();
                }
            });
        }
    }

    /** Date (lundi … samedi) de la semaine affichée ; le dimanche on affiche la semaine suivante. */
    private Calendar dateOf(int day) {
        Calendar c = Calendar.getInstance();
        int today = ClassSession.today();
        int offset = today == 7 ? day : day - today;
        c.add(Calendar.DAY_OF_YEAR, offset);
        return c;
    }

    private void buildDayChips() {
        dayChips.setOnCheckedStateChangeListener(null);
        dayChips.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (int day = 1; day <= 6; day++) {
            Chip chip = (Chip) inflater.inflate(R.layout.item_day_chip, dayChips, false);
            chip.setId(View.generateViewId());
            chip.setText(ClassSession.dayShort(day) + " " + dateOf(day).get(Calendar.DAY_OF_MONTH));
            chip.setTag(day);
            chip.setChecked(day == selectedDay);
            dayChips.addView(chip);
        }
        dayChips.setOnCheckedStateChangeListener((group, ids) -> {
            if (ids.isEmpty()) return;
            Object tag = group.findViewById(ids.get(0)).getTag();
            selectedDay = (Integer) tag;
            showDay(true);
        });
    }

    private void load() {
        allSessions.clear();
        // Enseignant : tous les cours ; étudiant : cours de son semestre
        String semester = editable ? null : Session.getSemester(requireContext());
        allSessions.addAll(CampusRepository.sessions(requireContext(), semester));
        showDay(false);
    }

    private void showDay(boolean animate) {
        List<ClassSession> day = new ArrayList<>();
        for (ClassSession s : allSessions) if (s.day == selectedDay) day.add(s);
        adapter.submit(day);
        if (animate) recyclerView.scheduleLayoutAnimation();

        String date = new SimpleDateFormat("EEEE d MMMM", Locale.FRANCE).format(dateOf(selectedDay).getTime());
        tvTitle.setText(Character.toUpperCase(date.charAt(0)) + date.substring(1));
        String subtitle = getResources().getQuantityString(R.plurals.sessions_count, day.size(), day.size());
        if (editable && !day.isEmpty()) subtitle += "  ·  " + getString(R.string.tap_session_hint);
        tvSubtitle.setText(subtitle);
        Ui.showEmpty(emptyView, day.isEmpty());
    }

    // ------------------------------------------------------------------ Ajout / suppression

    private void showAddDialog() {
        Context ctx = requireContext();
        List<Course> courses = CampusRepository.courses(ctx, null);
        if (courses.isEmpty()) {
            Snackbar.make(requireView(), R.string.no_course_available, Snackbar.LENGTH_SHORT).show();
            return;
        }
        View form = getLayoutInflater().inflate(R.layout.dialog_add_session, null, false);
        Spinner spCourse = form.findViewById(R.id.sessionCourse);
        Spinner spDay = form.findViewById(R.id.sessionDay);
        TextInputEditText inStart = form.findViewById(R.id.sessionStartInput);
        TextInputEditText inEnd = form.findViewById(R.id.sessionEndInput);
        TextInputEditText inRoom = form.findViewById(R.id.sessionRoomInput);

        List<String> titles = new ArrayList<>();
        for (Course c : courses) titles.add(c.title + (c.semester != null && !c.semester.isEmpty() ? " (" + c.semester + ")" : ""));
        spCourse.setAdapter(spinnerAdapter(titles));
        List<String> days = new ArrayList<>();
        for (int d = 1; d <= 6; d++) days.add(ClassSession.dayName(d));
        spDay.setAdapter(spinnerAdapter(days));
        spDay.setSelection(selectedDay - 1);

        final int[] times = {8 * 60 + 30, 10 * 60 + 30};
        inStart.setText(ClassSession.formatTime(times[0]));
        inEnd.setText(ClassSession.formatTime(times[1]));
        inStart.setOnClickListener(v -> pickTime(times[0], m -> {
            times[0] = m;
            inStart.setText(ClassSession.formatTime(m));
            if (times[1] <= m) {
                times[1] = Math.min(m + 120, 23 * 60 + 59);
                inEnd.setText(ClassSession.formatTime(times[1]));
            }
        }));
        inEnd.setOnClickListener(v -> pickTime(times[1], m -> {
            times[1] = m;
            inEnd.setText(ClassSession.formatTime(m));
        }));

        AlertDialog dialog = new MaterialAlertDialogBuilder(ctx)
                .setTitle(R.string.add_session)
                .setView(form)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, null)
                .show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            if (times[1] <= times[0]) {
                Anim.shake(form);
                Snackbar.make(form, R.string.invalid_time_range, Snackbar.LENGTH_SHORT).show();
                return;
            }
            String room = inRoom.getText() == null ? "" : inRoom.getText().toString().trim();
            int day = spDay.getSelectedItemPosition() + 1;
            CampusRepository.insertSession(ctx, courses.get(spCourse.getSelectedItemPosition()).id,
                    day, times[0], times[1], room.toUpperCase(Locale.FRANCE));
            dialog.dismiss();
            selectedDay = day;
            buildDayChips();
            load();
            recyclerView.scheduleLayoutAnimation();
            Snackbar.make(requireView(), R.string.session_added, Snackbar.LENGTH_SHORT).show();
        });
    }

    private interface OnTime { void picked(int minutes); }

    private void pickTime(int current, OnTime callback) {
        MaterialTimePicker picker = new MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_24H)
                .setHour(current / 60)
                .setMinute(current % 60)
                .build();
        picker.addOnPositiveButtonClickListener(v -> callback.picked(picker.getHour() * 60 + picker.getMinute()));
        picker.show(getParentFragmentManager(), "time");
    }

    private void confirmDelete(ClassSession s) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.delete_session_title)
                .setMessage(s.courseTitle + "\n" + ClassSession.dayName(s.day) + ", " + s.timeRange())
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (d, w) -> {
                    CampusRepository.deleteSession(requireContext(), s.id);
                    load();
                    Snackbar.make(requireView(), R.string.session_deleted, Snackbar.LENGTH_SHORT).show();
                })
                .show();
    }

    private void showSessionDetails(ClassSession s) {
        String details = ClassSession.dayName(s.day) + ", " + s.timeRange()
                + (s.roomLabel().isEmpty() ? "" : "\n" + s.roomLabel());
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(s.courseTitle)
                .setMessage(details)
                .setNegativeButton(R.string.close, null)
                .setPositiveButton(R.string.add_to_calendar_weekly,
                        (d, w) -> CalendarHelper.addWeeklySession(requireContext(), s))
                .show();
    }

    private ArrayAdapter<String> spinnerAdapter(List<String> items) {
        ArrayAdapter<String> a = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, items);
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        return a;
    }

    @Override
    public void onResume() {
        super.onResume();
        load();
    }

    // ------------------------------------------------------------------ Liste

    private class SessionAdapter extends RecyclerView.Adapter<SessionAdapter.Holder> {
        private final List<ClassSession> items = new ArrayList<>();

        void submit(List<ClassSession> list) {
            items.clear();
            items.addAll(list);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_session, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Holder h, int position) {
            ClassSession s = items.get(position);
            Context ctx = h.itemView.getContext();
            int color = Ui.courseColor(ctx, s.courseId);
            h.start.setText(ClassSession.formatTime(s.start));
            h.end.setText(ClassSession.formatTime(s.end));
            h.stripe.setBackgroundColor(color);
            h.title.setText(s.courseTitle);
            int duration = s.end - s.start;
            String length = duration % 60 == 0 ? (duration / 60) + " h" : (duration / 60) + " h " + (duration % 60);
            h.detail.setText((s.roomLabel().isEmpty() ? "" : s.roomLabel() + "  ·  ") + length);

            int now = ClassSession.nowMinutes();
            boolean live = s.day == ClassSession.today() && now >= s.start && now < s.end;
            h.now.setVisibility(live ? View.VISIBLE : View.GONE);
            h.card.setStrokeWidth(live ? (int) (2 * ctx.getResources().getDisplayMetrics().density) : 0);
            h.card.setStrokeColor(ColorStateList.valueOf(ColorUtils.setAlphaComponent(color, 160)));

            if (editable) {
                // Enseignant : toucher = faire l'appel ; appui long = supprimer le créneau
                h.card.setOnClickListener(v -> AttendanceSheet.show(requireContext(), requireView(), s, dateOf(selectedDay)));
                h.card.setOnLongClickListener(v -> {
                    confirmDelete(s);
                    return true;
                });
            } else {
                // Étudiant : toucher = détails + ajout à l'agenda du téléphone
                h.card.setOnClickListener(v -> showSessionDetails(s));
            }
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        class Holder extends RecyclerView.ViewHolder {
            final TextView start, end, title, detail, now;
            final View stripe;
            final com.google.android.material.card.MaterialCardView card;

            Holder(View v) {
                super(v);
                start = v.findViewById(R.id.sessionStart);
                end = v.findViewById(R.id.sessionEnd);
                title = v.findViewById(R.id.sessionTitle);
                detail = v.findViewById(R.id.sessionDetail);
                now = v.findViewById(R.id.sessionNow);
                stripe = v.findViewById(R.id.sessionStripe);
                card = v.findViewById(R.id.sessionCard);
            }
        }
    }
}
