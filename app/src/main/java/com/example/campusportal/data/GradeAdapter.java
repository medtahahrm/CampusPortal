package com.example.campusportal.data;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campusportal.R;
import com.example.campusportal.ui.Ui;

import java.util.ArrayList;
import java.util.List;

/**
 * Liste de notes.
 * - showDelete = true (registre enseignant) : titre = étudiant, bouton supprimer visible.
 * - showDelete = false (vue étudiant / profil) : titre = cours.
 */
public class GradeAdapter extends RecyclerView.Adapter<GradeAdapter.ViewHolder> {

    public interface OnDeleteClick {
        void onDelete(Grade grade);
    }

    private final List<Grade> items = new ArrayList<>();
    private final boolean showDelete;
    private final OnDeleteClick deleteListener;

    public GradeAdapter(boolean showDelete, OnDeleteClick deleteListener) {
        this.showDelete = showDelete;
        this.deleteListener = deleteListener;
    }

    public void submitList(List<Grade> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    public Grade getItem(int position) {
        return items.get(position);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_grade, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Grade grade = items.get(position);
        Context ctx = holder.itemView.getContext();
        int courseColor = Ui.courseColor(ctx, grade.courseId);

        if (showDelete) {
            holder.title.setText(grade.studentName);
            Ui.bindAvatar(holder.avatar, grade.studentName, Ui.colorFor(ctx, grade.studentUsername));
        } else {
            holder.title.setText(grade.examName);
            Ui.bindAvatar(holder.avatar, grade.courseTitle, courseColor);
        }
        holder.course.setText(grade.courseTitle);
        holder.course.setTextColor(courseColor);

        String exam = showDelete ? grade.examName : null;
        String detail = (exam != null && !exam.isEmpty() ? exam + " · " : "")
                + (grade.date != null ? grade.date : "");
        holder.exam.setText(detail);

        int color = Ui.gradeColor(ctx, grade.score);
        holder.score.setText(Grade.formatScore(grade.score));
        holder.score.setTextColor(color);
        holder.outOf.setTextColor(color);
        holder.scoreBox.setBackgroundTintList(ColorStateList.valueOf(Ui.gradeSoftColor(ctx, grade.score)));

        holder.btnDelete.setVisibility(showDelete ? View.VISIBLE : View.GONE);
        holder.btnDelete.setOnClickListener(v -> {
            if (deleteListener != null) deleteListener.onDelete(grade);
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView avatar, title, course, exam, score, outOf;
        final View scoreBox;
        final ImageButton btnDelete;

        ViewHolder(View itemView) {
            super(itemView);
            avatar = itemView.findViewById(R.id.tvGradeAvatar);
            title = itemView.findViewById(R.id.tvGradeStudent);
            course = itemView.findViewById(R.id.tvGradeCourse);
            exam = itemView.findViewById(R.id.tvGradeExam);
            score = itemView.findViewById(R.id.tvGradeScore);
            outOf = itemView.findViewById(R.id.tvGradeOutOf);
            scoreBox = itemView.findViewById(R.id.gradeScoreBox);
            btnDelete = itemView.findViewById(R.id.btnDeleteGrade);
        }
    }
}
