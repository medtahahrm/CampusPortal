package com.example.campusportal.data;

import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.graphics.ColorUtils;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campusportal.R;
import com.example.campusportal.ui.Ui;

import java.util.ArrayList;
import java.util.List;

public class AnnouncementAdapter extends RecyclerView.Adapter<AnnouncementAdapter.ViewHolder> {

    private final List<Announcement> items = new ArrayList<>();

    public void submitList(List<Announcement> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_announcement, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        bind(holder.itemView, items.get(position));
    }

    /** Remplit une vue item_announcement (réutilisé par le tableau de bord). */
    public static void bind(View itemView, Announcement a) {
        Context ctx = itemView.getContext();
        TextView course = itemView.findViewById(R.id.tvAnnouncementCourse);
        TextView text = itemView.findViewById(R.id.tvAnnouncementText);
        TextView date = itemView.findViewById(R.id.tvAnnouncementDate);
        TextView openFile = itemView.findViewById(R.id.tvOpenAnnouncementFile);
        View stripe = itemView.findViewById(R.id.announcementStripe);

        int color = Ui.courseColor(ctx, a.courseId);
        stripe.setBackgroundColor(color);
        course.setText(a.courseTitle);
        course.setTextColor(color);
        course.setBackgroundTintList(ColorStateList.valueOf(ColorUtils.setAlphaComponent(color, 36)));
        text.setText(a.text);
        date.setText(Ui.relativeTime(a.timestamp));

        if (a.fileUri != null && !a.fileUri.isEmpty()) {
            openFile.setVisibility(View.VISIBLE);
            openFile.setOnClickListener(v -> {
                try {
                    Intent intent = new Intent(Intent.ACTION_VIEW);
                    intent.setData(Uri.parse(a.fileUri));
                    intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    v.getContext().startActivity(intent);
                } catch (Exception e) {
                    Toast.makeText(v.getContext(), R.string.cannot_open_file, Toast.LENGTH_SHORT).show();
                }
            });
        } else {
            openFile.setVisibility(View.GONE);
            openFile.setOnClickListener(null);
        }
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
