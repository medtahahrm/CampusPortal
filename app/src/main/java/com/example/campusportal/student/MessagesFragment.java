package com.example.campusportal.student;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.campusportal.R;
import com.example.campusportal.data.CampusRepository;
import com.example.campusportal.data.Session;
import com.example.campusportal.messaging.ConversationActivity;
import com.example.campusportal.ui.Ui;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Messagerie étudiant : une ligne par enseignant, avec dernier message et non lus. */
public class MessagesFragment extends Fragment {

    private final List<CampusRepository.Conversation> items = new ArrayList<>();
    private ConversationAdapter adapter;
    private View emptyView;

    public MessagesFragment() {
        super(R.layout.fragment_messages);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        RecyclerView recyclerView = view.findViewById(R.id.recyclerMessages);
        emptyView = view.findViewById(R.id.emptyMessages);
        Ui.bindEmpty(emptyView, R.drawable.ic_inbox, R.string.no_messages, R.string.no_messages_hint);

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new ConversationAdapter();
        recyclerView.setAdapter(adapter);

        SwipeRefreshLayout swipe = view.findViewById(R.id.swipeMessages);
        Ui.styleSwipe(swipe);
        swipe.setOnRefreshListener(() -> {
            load();
            recyclerView.scheduleLayoutAnimation();
            swipe.setRefreshing(false);
        });

        view.findViewById(R.id.fabNewMessage).setOnClickListener(v -> pickTeacher());
    }

    /** Nouveau message : choix de l'enseignant. */
    private void pickTeacher() {
        List<String> usernames = new ArrayList<>();
        List<String> names = new ArrayList<>();
        for (Map.Entry<String, String[]> e : CampusRepository.userInfo(requireContext()).entrySet()) {
            if (Session.ROLE_TEACHER.equals(e.getValue()[1])) {
                usernames.add(e.getKey());
                names.add(e.getValue()[0] != null ? e.getValue()[0] : "@" + e.getKey());
            }
        }
        if (usernames.isEmpty()) return;
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.new_message)
                .setItems(names.toArray(new String[0]),
                        (d, which) -> ConversationActivity.open(requireContext(), usernames.get(which)))
                .show();
    }

    private void load() {
        items.clear();
        items.addAll(CampusRepository.conversations(requireContext(), Session.getUsername(requireContext())));
        adapter.notifyDataSetChanged();
        Ui.showEmpty(emptyView, items.isEmpty());
        if (getActivity() instanceof StudentActivity) ((StudentActivity) getActivity()).refreshBadges();
    }

    @Override
    public void onResume() {
        super.onResume();
        load();
    }

    private class ConversationAdapter extends RecyclerView.Adapter<ConversationAdapter.Holder> {

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_conversation, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Holder h, int position) {
            bindConversation(h.itemView, items.get(position));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        class Holder extends RecyclerView.ViewHolder {
            Holder(View v) {
                super(v);
            }
        }
    }

    /** Remplit une ligne item_conversation (réutilisé côté enseignant). */
    public static void bindConversation(View v, CampusRepository.Conversation c) {
        Context ctx = v.getContext();
        Ui.bindAvatar(v.findViewById(R.id.convAvatar), c.otherName, Ui.colorFor(ctx, c.otherUsername));
        ((TextView) v.findViewById(R.id.convName)).setText(c.otherName);
        ((TextView) v.findViewById(R.id.convTime)).setText(Ui.relativeTime(c.lastTime));
        String prefix = c.lastFromMe ? ctx.getString(R.string.you_prefix) : "";
        TextView preview = v.findViewById(R.id.convPreview);
        preview.setText(prefix + c.lastText);
        preview.setTypeface(null, c.unread > 0 ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        TextView unread = v.findViewById(R.id.convUnread);
        unread.setVisibility(c.unread > 0 ? View.VISIBLE : View.GONE);
        unread.setText(String.valueOf(c.unread));
        v.setOnClickListener(x -> ConversationActivity.open(ctx, c.otherUsername));
    }
}
