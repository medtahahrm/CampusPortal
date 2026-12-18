package com.example.campusportal.data;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campusportal.R;
import com.example.campusportal.ui.Ui;

import java.util.ArrayList;
import java.util.List;

public class CourseAdapter extends RecyclerView.Adapter<CourseAdapter.ViewHolder> {

    public interface OnCourseClick {
        void onClick(Course course);
    }

    private final List<Course> items = new ArrayList<>();
    private final OnCourseClick listener;

    public CourseAdapter(OnCourseClick listener) {
        this.listener = listener;
    }

    public void submitList(List<Course> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_course, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Course course = items.get(position);
        Context ctx = holder.itemView.getContext();
        int color = Ui.courseColor(ctx, course.id);

        Ui.bindAvatar(holder.avatar, course.title, color);
        holder.title.setText(course.title);
        holder.teacher.setText(course.teacherName == null || course.teacherName.isEmpty()
                ? ctx.getString(R.string.teacher_unknown) : course.teacherName);
        holder.teacher.setTextColor(color);

        boolean hasDescription = course.description != null && !course.description.isEmpty();
        Ui.visible(holder.description, hasDescription);
        holder.description.setText(course.description);

        boolean hasSemester = course.semester != null && !course.semester.isEmpty();
        Ui.visible(holder.semester, hasSemester);
        holder.semester.setText(course.semester);

        Ui.visible(holder.attachment, course.fileUri != null && !course.fileUri.isEmpty());

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onClick(course);
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView avatar, title, teacher, description, semester, attachment;

        ViewHolder(View itemView) {
            super(itemView);
            avatar = itemView.findViewById(R.id.tvCourseAvatar);
            title = itemView.findViewById(R.id.tvCourseTitle);
            teacher = itemView.findViewById(R.id.tvCourseTeacher);
            description = itemView.findViewById(R.id.tvCourseDescription);
            semester = itemView.findViewById(R.id.tvCourseSemester);
            attachment = itemView.findViewById(R.id.tvCourseAttachment);
        }
    }
}
