package com.example.campusportal.service;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.example.campusportal.R;
import com.example.campusportal.data.Assignment;
import com.example.campusportal.data.CampusRepository;
import com.example.campusportal.data.Session;

import java.util.List;

/**
 * Rappels de devoirs : une alarme 24 h avant chaque échéance non rendue.
 * Alarmes "inexactes" (AlarmManager.set) : aucune permission spéciale requise.
 */
public final class ReminderScheduler {

    private static final long DAY = 24 * 3600_000L;
    private static final String EXTRA_TITLE = "title";
    private static final String EXTRA_TEXT = "text";
    private static final String EXTRA_ID = "id";

    private ReminderScheduler() {}

    /** (Re)programme les rappels de l'étudiant connecté. */
    public static void scheduleForCurrentStudent(Context context) {
        String username = Session.getUsername(context);
        if (username.isEmpty()) return;
        List<Assignment> list = CampusRepository.assignmentsForStudent(context, username, Session.getSemester(context));
        long now = System.currentTimeMillis();
        for (Assignment a : list) {
            long at = a.dueAt - DAY;
            // Rendu, échu, ou déjà à moins de 24 h (l'étudiant le voit dans l'app) : pas d'alarme.
            // Sinon chaque ouverture de l'app re-déclencherait le même rappel.
            if (a.done || at <= now) {
                cancel(context, a.id);
                continue;
            }
            schedule(context, a, at);
        }
    }

    private static void schedule(Context context, Assignment a, long triggerAt) {
        AlarmManager am = context.getSystemService(AlarmManager.class);
        if (am == null) return;
        Intent intent = new Intent(context, Receiver.class)
                .putExtra(EXTRA_ID, (int) a.id)
                .putExtra(EXTRA_TITLE, context.getString(R.string.reminder_title, a.courseTitle))
                .putExtra(EXTRA_TEXT, context.getString(R.string.reminder_text, a.title));
        PendingIntent pi = PendingIntent.getBroadcast(context, (int) a.id, intent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        am.set(AlarmManager.RTC_WAKEUP, triggerAt, pi);
    }

    public static void cancel(Context context, long assignmentId) {
        AlarmManager am = context.getSystemService(AlarmManager.class);
        if (am == null) return;
        PendingIntent pi = PendingIntent.getBroadcast(context, (int) assignmentId,
                new Intent(context, Receiver.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_NO_CREATE);
        if (pi != null) {
            am.cancel(pi);
            pi.cancel();
        }
    }

    /** Reçoit l'alarme et affiche la notification de rappel. */
    public static class Receiver extends BroadcastReceiver {
        @Override
        public void onReceive(Context context, Intent intent) {
            Notifier.show(context, Notifier.CHANNEL_REMINDERS,
                    100_000 + intent.getIntExtra(EXTRA_ID, 0),
                    intent.getStringExtra(EXTRA_TITLE),
                    intent.getStringExtra(EXTRA_TEXT));
        }
    }
}
