package com.example.campusportal.data;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campusportal.R;
import com.example.campusportal.ui.Ui;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Liste de devoirs.
 * - Mode étudiant : case à cocher "rendu".
 * - Mode enseignant (studentCount ≥ 0) : barre de progression des rendus, appui long pour supprimer.
 */
public class AssignmentAdapter extends RecyclerView.Adapter<AssignmentAdapter.ViewHolder> {

    public interface Listener {
        void onToggleDone(Assignment a, boolean done);
        void onLongClick(Assignment a);
        /** Toucher la carte (mode étudiant) : ouvrir les détails. */
        default void onOpen(Assignment a) {}
    }

    private final List<Assignment> items = new ArrayList<>();
    private final Listener listener;
    /** -1 = mode étudiant ; sinon nombre total d'étudiants (mode enseignant). */
    private final int studentCount;

    public AssignmentAdapter(Listener listener, int studentCount) {
        this.listener = listener;
        this.studentCount = studentCount;
    }

    public void submitList(List<Assignment> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_assignment, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        bind(holder.itemView, items.get(position), listener, studentCount);
    }

    /** Remplit une vue item_assignment (réutilisé sur l'accueil). */
    public static void bind(View v, Assignment a, Listener listener, int studentCount) {
        Context ctx = v.getContext();
        int color = Ui.courseColor(ctx, a.courseId);
        boolean teacherMode = studentCount >= 0;

        v.findViewById(R.id.assignmentStripe).setBackgroundColor(color);
        TextView course = v.findViewById(R.id.assignmentCourse);
        course.setText(a.courseTitle);
        course.setTextColor(color);
        course.setBackgroundTintList(ColorStateList.valueOf(ColorUtils.setAlphaComponent(color, 36)));

        TextView title = v.findViewById(R.id.assignmentTitle);
        title.setText(a.title);
        title.setPaintFlags(a.done
                ? title.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG
                : title.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
        title.setAlpha(a.done ? 0.6f : 1f);

        TextView description = v.findViewById(R.id.assignmentDescription);
        Ui.visible(description, a.description != null && !a.description.isEmpty());
        description.setText(a.description);

        TextView date = v.findViewById(R.id.assignmentDate);
        date.setText(ctx.getString(R.string.due_format,
                new SimpleDateFormat("EEE d MMM, HH:mm", Locale.FRANCE).format(new Date(a.dueAt))));

        // Pastille d'échéance : rouge si en retard, orange si < 3 jours, sinon neutre
        TextView due = v.findViewById(R.id.assignmentDue);
        bindDuePill(due, a);

        CheckBox check = v.findViewById(R.id.assignmentCheck);
        LinearProgressIndicator progress = v.findViewById(R.id.assignmentProgress);
        if (teacherMode) {
            check.setVisibility(View.GONE);
            progress.setVisibility(View.VISIBLE);
            progress.setMax(Math.max(1, studentCount));
            progress.setProgressCompat(Math.min(a.doneCount, Math.max(1, studentCount)), false);
            date.setText(date.getText() + "  ·  " + ctx.getString(R.string.done_count_format, a.doneCount, studentCount));
            v.setOnLongClickListener(x -> {
                if (listener != null) listener.onLongClick(a);
                return true;
            });
        } else {
            progress.setVisibility(View.GONE);
            check.setVisibility(View.VISIBLE);
            check.setOnCheckedChangeListener(null);
            check.setChecked(a.done);
            check.setButtonTintList(ColorStateList.valueOf(color));
            check.setOnCheckedChangeListener((b, checked) -> {
                if (listener != null) listener.onToggleDone(a, checked);
            });
            v.setOnLongClickListener(null);
            v.setOnClickListener(x -> {
                if (listener != null) listener.onOpen(a);
            });
        }
    }

    static void bindDuePill(TextView due, Assignment a) {
        Context ctx = due.getContext();
        if (a.done) {
            due.setText(R.string.assignments_done);
            tint(due, ContextCompat.getColor(ctx, R.color.grade_good));
            return;
        }
        long now = System.currentTimeMillis();
        if (a.dueAt < now) {
            due.setText(R.string.overdue);
            tint(due, ContextCompat.getColor(ctx, R.color.grade_bad));
            return;
        }
        int days = daysBetween(now, a.dueAt);
        if (days == 0) due.setText(R.string.due_today);
        else if (days == 1) due.setText(R.string.due_tomorrow);
        else due.setText(ctx.getResources().getQuantityString(R.plurals.due_in_days, days, days));
        tint(due, days <= 2
                ? ContextCompat.getColor(ctx, R.color.grade_mid)
                : ContextCompat.getColor(ctx, R.color.campus_primary));
    }

    private static void tint(TextView v, int color) {
        v.setTextColor(color);
        v.setBackgroundTintList(ColorStateList.valueOf(ColorUtils.setAlphaComponent(color, 36)));
    }

    /** Nombre de jours calendaires entre deux instants (0 = même jour). */
    static int daysBetween(long from, long to) {
        Calendar a = Calendar.getInstance();
        a.setTimeInMillis(from);
        Calendar b = Calendar.getInstance();
        b.setTimeInMillis(to);
        int days = 0;
        while (a.get(Calendar.YEAR) < b.get(Calendar.YEAR)
                || a.get(Calendar.DAY_OF_YEAR) < b.get(Calendar.DAY_OF_YEAR)) {
            a.add(Calendar.DAY_OF_YEAR, 1);
            days++;
            if (days > 3650) break;
        }
        return days;
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ViewHolder(View itemView) {
            super(itemView);
        }
    }
}
