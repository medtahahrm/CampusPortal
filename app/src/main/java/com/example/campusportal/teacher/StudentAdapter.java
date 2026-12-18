package com.example.campusportal.teacher;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campusportal.R;
import com.example.campusportal.data.Grade;
import com.example.campusportal.data.User;
import com.example.campusportal.ui.Ui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class StudentAdapter extends RecyclerView.Adapter<StudentAdapter.ViewHolder> {

    public interface OnStudentClick {
        void onClick(User student);
    }

    private final List<User> items = new ArrayList<>();
    private final Map<String, Double> averages = new HashMap<>();
    private final OnStudentClick listener;

    public StudentAdapter(OnStudentClick listener) {
        this.listener = listener;
    }

    public void submitList(List<User> newItems) {
        submitList(newItems, new HashMap<>());
    }

    /** averages : username → moyenne générale (absent si aucune note). */
    public void submitList(List<User> newItems, Map<String, Double> newAverages) {
        submitList(newItems, newAverages, new HashMap<>());
    }

    /** unread : username → nombre de messages non lus envoyés par cet étudiant. */
    public void submitList(List<User> newItems, Map<String, Double> newAverages, Map<String, Integer> newUnread) {
        items.clear();
        items.addAll(newItems);
        averages.clear();
        averages.putAll(newAverages);
        unread.clear();
        unread.putAll(newUnread);
        notifyDataSetChanged();
    }

    private final Map<String, Integer> unread = new HashMap<>();

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_student_teacher, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        User student = items.get(position);
        Context ctx = holder.itemView.getContext();
        Ui.bindAvatar(holder.avatar, student.fullName, Ui.colorFor(ctx, student.username));
        holder.name.setText(student.fullName);
        String detail = "@" + student.username;
        if (student.semester != null && !student.semester.isEmpty()) {
            detail += " · " + student.semester;
        }
        holder.detail.setText(detail);

        Double avg = averages.get(student.username);
        if (avg == null) {
            holder.average.setVisibility(View.GONE);
        } else {
            holder.average.setVisibility(View.VISIBLE);
            holder.average.setText(Grade.formatScore(avg));
            holder.average.setTextColor(Ui.gradeColor(ctx, avg));
            holder.average.setBackgroundTintList(ColorStateList.valueOf(Ui.gradeSoftColor(ctx, avg)));
        }

        Integer n = unread.get(student.username);
        holder.unread.setVisibility(n != null && n > 0 ? View.VISIBLE : View.GONE);
        holder.unread.setText(n == null ? "" : String.valueOf(n));

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onClick(student);
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView avatar, name, detail, average, unread;

        ViewHolder(View itemView) {
            super(itemView);
            unread = itemView.findViewById(R.id.tvStudentUnread);
            avatar = itemView.findViewById(R.id.tvStudentAvatar);
            name = itemView.findViewById(R.id.tvStudentName);
            detail = itemView.findViewById(R.id.tvStudentDetail);
            average = itemView.findViewById(R.id.tvStudentAverage);
        }
    }
}
