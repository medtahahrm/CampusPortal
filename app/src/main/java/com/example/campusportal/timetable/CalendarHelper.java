package com.example.campusportal.timetable;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.provider.CalendarContract;
import android.widget.Toast;

import com.example.campusportal.R;
import com.example.campusportal.data.Assignment;
import com.example.campusportal.data.ClassSession;

import java.util.Calendar;

/**
 * Ajout d'événements à l'agenda du téléphone via l'application d'agenda (Intent ACTION_INSERT) :
 * aucune permission n'est nécessaire, l'utilisateur valide lui-même dans son agenda.
 */
public final class CalendarHelper {

    /** Nombre de semaines couvertes par un créneau récurrent (un semestre). */
    private static final int WEEKS = 15;

    private CalendarHelper() {}

    /** Créneau hebdomadaire de l'emploi du temps. */
    public static void addWeeklySession(Context ctx, ClassSession s) {
        Calendar start = nextOccurrence(s.day, s.start);
        Calendar end = (Calendar) start.clone();
        end.add(Calendar.MINUTE, s.end - s.start);
        Intent intent = new Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI)
                .putExtra(CalendarContract.Events.TITLE, s.courseTitle)
                .putExtra(CalendarContract.Events.EVENT_LOCATION, s.roomLabel())
                .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, start.getTimeInMillis())
                .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, end.getTimeInMillis())
                .putExtra(CalendarContract.Events.RRULE, "FREQ=WEEKLY;COUNT=" + WEEKS);
        launch(ctx, intent);
    }

    /** Échéance d'un devoir (événement d'une heure se terminant à l'heure limite). */
    public static void addDeadline(Context ctx, Assignment a) {
        Intent intent = new Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI)
                .putExtra(CalendarContract.Events.TITLE, a.title + " (" + a.courseTitle + ")")
                .putExtra(CalendarContract.Events.DESCRIPTION, a.description)
                .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, a.dueAt - 3600_000L)
                .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, a.dueAt);
        launch(ctx, intent);
    }

    private static void launch(Context ctx, Intent intent) {
        try {
            ctx.startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(ctx, R.string.no_calendar_app, Toast.LENGTH_SHORT).show();
        }
    }

    /** Prochaine date (aujourd'hui inclus si pas encore commencé) pour un jour 1..6 et une heure. */
    static Calendar nextOccurrence(int day, int startMinute) {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        int today = ClassSession.today();
        int offset = (day - today + 7) % 7;
        if (offset == 0 && ClassSession.nowMinutes() >= startMinute) offset = 7;
        c.add(Calendar.DAY_OF_YEAR, offset);
        c.set(Calendar.HOUR_OF_DAY, startMinute / 60);
        c.set(Calendar.MINUTE, startMinute % 60);
        return c;
    }
}
