package com.example.campusportal.data;

import java.util.Locale;

/** Un créneau de l'emploi du temps (cours, jour, horaire, salle). */
public class ClassSession {
    public long id;
    public long courseId;
    public String courseTitle;
    /** 1 = lundi … 6 = samedi */
    public int day;
    /** Minutes depuis minuit */
    public int start;
    public int end;
    public String room;

    public ClassSession(long id, long courseId, String courseTitle, int day, int start, int end, String room) {
        this.id = id;
        this.courseId = courseId;
        this.courseTitle = courseTitle;
        this.day = day;
        this.start = start;
        this.end = end;
        this.room = room;
    }

    /** "08:30" */
    public static String formatTime(int minutes) {
        return String.format(Locale.FRANCE, "%02d:%02d", minutes / 60, minutes % 60);
    }

    /** "Salle B12", mais "Labo 3" / "Amphi A" tels quels (pas de "Salle Labo 3"). */
    public String roomLabel() {
        if (room == null || room.isEmpty()) return "";
        if (Character.isLetter(room.charAt(0)) && room.length() > 3 && room.contains(" ")) return room;
        return "Salle " + room;
    }

    public String timeRange() {
        return formatTime(start) + " - " + formatTime(end);
    }

    private static final String[] DAY_NAMES = {"", "Lundi", "Mardi", "Mercredi", "Jeudi", "Vendredi", "Samedi"};
    private static final String[] DAY_SHORT = {"", "Lun", "Mar", "Mer", "Jeu", "Ven", "Sam"};

    public static String dayName(int day) {
        return day >= 1 && day <= 6 ? DAY_NAMES[day] : "";
    }

    public static String dayShort(int day) {
        return day >= 1 && day <= 6 ? DAY_SHORT[day] : "";
    }

    /** Jour courant au format 1 (lundi) … 7 (dimanche). */
    public static int today() {
        int d = java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_WEEK); // dimanche = 1
        return d == java.util.Calendar.SUNDAY ? 7 : d - 1;
    }

    public static int nowMinutes() {
        java.util.Calendar c = java.util.Calendar.getInstance();
        return c.get(java.util.Calendar.HOUR_OF_DAY) * 60 + c.get(java.util.Calendar.MINUTE);
    }
}
