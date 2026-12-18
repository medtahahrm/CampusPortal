package com.example.campusportal.admin;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campusportal.R;
import com.example.campusportal.data.Session;
import com.example.campusportal.data.User;
import com.example.campusportal.ui.Ui;

import java.util.ArrayList;
import java.util.List;

public class UserAdapter extends RecyclerView.Adapter<UserAdapter.ViewHolder> {

    public interface OnUserLongClick {
        void onLongClick(User user);
    }

    private final List<User> items = new ArrayList<>();
    private OnUserLongClick longClickListener;

    public void setOnUserLongClick(OnUserLongClick listener) {
        this.longClickListener = listener;
    }

    public void submitList(List<User> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_user, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        User user = items.get(position);
        Context ctx = holder.itemView.getContext();

        int color;
        int roleLabel;
        if (Session.ROLE_STUDENT.equals(user.role)) {
            color = ContextCompat.getColor(ctx, R.color.course_2);
            roleLabel = R.string.role_student;
        } else if (Session.ROLE_TEACHER.equals(user.role)) {
            color = ContextCompat.getColor(ctx, R.color.course_6);
            roleLabel = R.string.role_teacher;
        } else {
            color = ContextCompat.getColor(ctx, R.color.course_3);
            roleLabel = R.string.role_admin;
        }

        Ui.bindAvatar(holder.avatar, user.fullName, color);
        holder.name.setText(user.fullName);
        String detail = "@" + user.username;
        if (user.semester != null && !user.semester.isEmpty()) {
            detail += " · " + user.semester;
        }
        holder.detail.setText(detail);
        holder.role.setText(roleLabel);
        holder.role.setTextColor(color);
        holder.role.setBackgroundTintList(ColorStateList.valueOf(ColorUtils.setAlphaComponent(color, 36)));

        holder.itemView.setOnClickListener(v -> {
            if (longClickListener != null) longClickListener.onLongClick(user);
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView avatar, name, detail, role;

        ViewHolder(View itemView) {
            super(itemView);
            avatar = itemView.findViewById(R.id.tvUserAvatar);
            name = itemView.findViewById(R.id.tvUserName);
            detail = itemView.findViewById(R.id.tvUserDetail);
            role = itemView.findViewById(R.id.tvUserRole);
        }
    }
}
