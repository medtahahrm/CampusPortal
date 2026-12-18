package com.example.campusportal.messaging;

import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campusportal.PortalActivity;
import com.example.campusportal.R;
import com.example.campusportal.data.CampusRepository;
import com.example.campusportal.data.Message;
import com.example.campusportal.data.Session;
import com.example.campusportal.receiver.CampusUpdateReceiver;
import com.example.campusportal.service.NotificationService;
import com.example.campusportal.ui.Anim;
import com.example.campusportal.ui.Ui;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Conversation entre un étudiant et un enseignant (bulles, envoi, statut lu). */
public class ConversationActivity extends PortalActivity {

    public static final String EXTRA_OTHER = "other_username";

    private String me, other, otherName;
    private boolean iAmTeacher;
    private final List<Message> messages = new ArrayList<>();
    private BubbleAdapter adapter;
    private RecyclerView recycler;
    private View emptyView;

    public static void open(Context ctx, String otherUsername) {
        ctx.startActivity(new Intent(ctx, ConversationActivity.class).putExtra(EXTRA_OTHER, otherUsername));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) return; // accès refusé (voir PortalActivity)

        me = Session.getUsername(this);
        other = getIntent().getStringExtra(EXTRA_OTHER);
        iAmTeacher = Session.ROLE_TEACHER.equals(Session.getRole(this));

        // Contrôle : le correspondant doit exister et être de l'autre rôle (étudiant ↔ enseignant)
        Map<String, String[]> users = CampusRepository.userInfo(this);
        String[] info = other == null ? null : users.get(other);
        String expectedRole = iAmTeacher ? Session.ROLE_STUDENT : Session.ROLE_TEACHER;
        if (info == null || !expectedRole.equals(info[1]) || Session.ROLE_ADMIN.equals(Session.getRole(this))) {
            finish();
            return;
        }
        otherName = info[0] != null ? info[0] : "@" + other;

        setContentView(R.layout.activity_conversation);
        MaterialToolbar toolbar = findViewById(R.id.toolbarConversation);
        setSupportActionBar(toolbar);
        // setTitle() de l'activité : toolbar.setTitle() serait écrasé par le libellé de l'écran
        setTitle(otherName);
        String subtitle = iAmTeacher
                ? "@" + other + (info[2] != null && !info[2].isEmpty() ? "  ·  " + info[2] : "")
                : getString(R.string.role_teacher);
        toolbar.setSubtitle(subtitle);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        recycler = findViewById(R.id.recyclerThread);
        emptyView = findViewById(R.id.emptyThread);
        Ui.bindEmpty(emptyView, R.drawable.ic_nav_message, R.string.thread_empty, R.string.thread_empty_hint);
        LinearLayoutManager lm = new LinearLayoutManager(this);
        lm.setStackFromEnd(true); // les derniers messages en bas, comme une messagerie
        recycler.setLayoutManager(lm);
        adapter = new BubbleAdapter();
        recycler.setAdapter(adapter);

        // L'enseignant peut marquer son message comme "avertissement"
        MaterialButton btnWarning = findViewById(R.id.btnWarning);
        btnWarning.setVisibility(iAmTeacher ? View.VISIBLE : View.GONE);
        btnWarning.addOnCheckedChangeListener((b, checked) -> b.setIconTint(ColorStateList.valueOf(
                ContextCompat.getColor(this, checked ? R.color.grade_bad : R.color.campus_text_secondary))));

        TextInputEditText input = findViewById(R.id.editMessage);
        View send = findViewById(R.id.btnSend);
        send.setOnClickListener(v -> {
            String text = input.getText() == null ? "" : input.getText().toString().trim();
            if (text.isEmpty()) {
                Anim.shake(input);
                return;
            }
            String type = iAmTeacher && btnWarning.isChecked() ? "WARNING" : "INFO";
            CampusRepository.sendMessage(this, me, other, text, type);
            notifyRecipient(text);
            input.setText("");
            btnWarning.setChecked(false);
            load(true);
        });
    }

    private void notifyRecipient(String text) {
        sendBroadcast(new Intent(CampusUpdateReceiver.ACTION_NEW_CONTENT)
                .putExtra(CampusUpdateReceiver.EXTRA_TYPE, "message")
                .setPackage(getPackageName()));
        startService(new Intent(this, NotificationService.class)
                .putExtra(NotificationService.EXTRA_TITLE, getString(R.string.notif_new_message, Session.getFullName(this)))
                .putExtra(NotificationService.EXTRA_MESSAGE, text));
    }

    private void load(boolean scrollToEnd) {
        CampusRepository.markThreadRead(this, me, other);
        messages.clear();
        messages.addAll(CampusRepository.thread(this, me, other));
        adapter.notifyDataSetChanged();
        Ui.showEmpty(emptyView, messages.isEmpty());
        if (scrollToEnd && !messages.isEmpty()) recycler.scrollToPosition(messages.size() - 1);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (other != null && !isFinishing()) load(true);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        return false;
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    @Override
    protected String requiredRole() {
        return null; // étudiant ou enseignant (vérifié plus haut selon le correspondant)
    }

    // ------------------------------------------------------------------ Bulles

    private class BubbleAdapter extends RecyclerView.Adapter<BubbleAdapter.Holder> {

        private final SimpleDateFormat time = new SimpleDateFormat("HH:mm", Locale.FRANCE);
        private final SimpleDateFormat day = new SimpleDateFormat("EEEE d MMMM", Locale.FRANCE);

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_bubble, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Holder h, int position) {
            Message m = messages.get(position);
            Context ctx = h.itemView.getContext();
            boolean mine = me.equals(m.senderUsername);

            // Séparateur de jour
            boolean newDay = position == 0 || !sameDay(messages.get(position - 1).timestamp, m.timestamp);
            h.day.setVisibility(newDay ? View.VISIBLE : View.GONE);
            if (newDay) h.day.setText(dayLabel(m.timestamp));

            ((LinearLayout.LayoutParams) h.bubble.getLayoutParams()).gravity = mine ? Gravity.END : Gravity.START;
            h.bubble.setBackgroundResource(mine ? R.drawable.bg_bubble_out : R.drawable.bg_bubble_in);
            int textColor = mine ? ContextCompat.getColor(ctx, R.color.white) : ContextCompat.getColor(ctx, R.color.campus_on_surface);
            h.text.setTextColor(textColor);
            h.time.setTextColor(mine ? ContextCompat.getColor(ctx, R.color.white_80) : ContextCompat.getColor(ctx, R.color.campus_text_secondary));
            h.text.setText(m.text);
            String t = time.format(new Date(m.timestamp));
            // Accusé de lecture pour mes messages
            if (mine) t += m.read ? "  ·  " + getString(R.string.read_receipt) : "";
            h.time.setText(t);

            if ("WARNING".equals(m.type) || "GRADE".equals(m.type)) {
                int color = ContextCompat.getColor(ctx, "WARNING".equals(m.type) ? R.color.grade_bad : R.color.grade_good);
                h.type.setVisibility(View.VISIBLE);
                h.type.setText("WARNING".equals(m.type) ? R.string.message_type_warning : R.string.message_type_grade);
                h.type.setTextColor(mine ? ContextCompat.getColor(ctx, R.color.white) : color);
                h.type.setBackgroundTintList(ColorStateList.valueOf(
                        mine ? ContextCompat.getColor(ctx, R.color.white_20) : ColorUtils.setAlphaComponent(color, 36)));
            } else {
                h.type.setVisibility(View.GONE);
            }
        }

        private boolean sameDay(long a, long b) {
            Calendar x = Calendar.getInstance(), y = Calendar.getInstance();
            x.setTimeInMillis(a);
            y.setTimeInMillis(b);
            return x.get(Calendar.YEAR) == y.get(Calendar.YEAR) && x.get(Calendar.DAY_OF_YEAR) == y.get(Calendar.DAY_OF_YEAR);
        }

        private String dayLabel(long ts) {
            if (sameDay(ts, System.currentTimeMillis())) return getString(R.string.today);
            if (sameDay(ts, System.currentTimeMillis() - 24 * 3600_000L)) return getString(R.string.yesterday);
            String s = day.format(new Date(ts));
            return Character.toUpperCase(s.charAt(0)) + s.substring(1);
        }

        @Override
        public int getItemCount() {
            return messages.size();
        }

        class Holder extends RecyclerView.ViewHolder {
            final TextView day, type, text, time;
            final LinearLayout bubble;

            Holder(View v) {
                super(v);
                day = v.findViewById(R.id.bubbleDay);
                type = v.findViewById(R.id.bubbleType);
                text = v.findViewById(R.id.bubbleText);
                time = v.findViewById(R.id.bubbleTime);
                bubble = v.findViewById(R.id.bubble);
            }
        }
    }
}
