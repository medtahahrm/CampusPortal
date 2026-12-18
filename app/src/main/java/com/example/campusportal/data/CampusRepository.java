package com.example.campusportal.data;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Accès aux données centralisé (lectures via le ContentProvider).
 * Évite de répéter le code de parcours de Cursor dans chaque écran.
 */
public final class CampusRepository {

    private CampusRepository() {}

    // ---------------------------------------------------------------- Cours

    /** Cours visibles pour un semestre (+ cours sans semestre). semester vide → tous les cours. */
    public static List<Course> courses(Context ctx, String semester) {
        String selection = null;
        String[] args = null;
        if (semester != null && !semester.isEmpty()) {
            selection = CampusContract.CourseEntry.COL_SEMESTER + " = ? COLLATE NOCASE OR "
                    + CampusContract.CourseEntry.COL_SEMESTER + " IS NULL OR "
                    + CampusContract.CourseEntry.COL_SEMESTER + " = ''";
            args = new String[]{semester};
        }
        List<Course> list = new ArrayList<>();
        Cursor c = resolver(ctx).query(CampusContract.CourseEntry.CONTENT_URI, null, selection, args,
                CampusContract.CourseEntry.COL_TITLE + " COLLATE NOCASE ASC");
        if (c == null) return list;
        try {
            while (c.moveToNext()) list.add(readCourse(c));
        } finally {
            c.close();
        }
        return list;
    }

    public static Course course(Context ctx, long id) {
        Cursor c = resolver(ctx).query(CampusContract.CourseEntry.CONTENT_URI, null,
                CampusContract.CourseEntry._ID + " = ?", new String[]{String.valueOf(id)}, null);
        if (c == null) return null;
        try {
            return c.moveToFirst() ? readCourse(c) : null;
        } finally {
            c.close();
        }
    }

    /** id → titre, pour tous les cours. */
    public static Map<Long, String> courseTitles(Context ctx) {
        Map<Long, String> map = new HashMap<>();
        Cursor c = resolver(ctx).query(CampusContract.CourseEntry.CONTENT_URI,
                new String[]{CampusContract.CourseEntry._ID, CampusContract.CourseEntry.COL_TITLE},
                null, null, null);
        if (c == null) return map;
        try {
            while (c.moveToNext()) map.put(c.getLong(0), c.getString(1));
        } finally {
            c.close();
        }
        return map;
    }

    private static Course readCourse(Cursor c) {
        return new Course(
                c.getLong(c.getColumnIndexOrThrow(CampusContract.CourseEntry._ID)),
                c.getString(c.getColumnIndexOrThrow(CampusContract.CourseEntry.COL_TITLE)),
                c.getString(c.getColumnIndexOrThrow(CampusContract.CourseEntry.COL_TEACHER)),
                c.getString(c.getColumnIndexOrThrow(CampusContract.CourseEntry.COL_DESCRIPTION)),
                c.getString(c.getColumnIndexOrThrow(CampusContract.CourseEntry.COL_FILE_URI)),
                c.getString(c.getColumnIndexOrThrow(CampusContract.CourseEntry.COL_SEMESTER)));
    }

    public static int announcementCount(Context ctx, long courseId) {
        Cursor c = resolver(ctx).query(CampusContract.AnnouncementEntry.CONTENT_URI,
                new String[]{CampusContract.AnnouncementEntry._ID},
                CampusContract.AnnouncementEntry.COL_COURSE_ID + " = ?",
                new String[]{String.valueOf(courseId)}, null);
        if (c == null) return 0;
        try {
            return c.getCount();
        } finally {
            c.close();
        }
    }

    // ---------------------------------------------------------------- Annonces

    /** Annonces visibles pour un semestre, les plus récentes d'abord. limit ≤ 0 → toutes. */
    public static List<Announcement> announcements(Context ctx, String semester, int limit) {
        Map<Long, Course> courses = new HashMap<>();
        for (Course course : courses(ctx, null)) courses.put(course.id, course);

        List<Announcement> list = new ArrayList<>();
        Cursor c = resolver(ctx).query(CampusContract.AnnouncementEntry.CONTENT_URI, null, null, null,
                CampusContract.AnnouncementEntry.COL_TIMESTAMP + " DESC");
        if (c == null) return list;
        try {
            while (c.moveToNext()) {
                long courseId = c.getLong(c.getColumnIndexOrThrow(CampusContract.AnnouncementEntry.COL_COURSE_ID));
                Course course = courses.get(courseId);
                if (!visibleForSemester(course, semester)) continue;
                list.add(new Announcement(
                        c.getLong(c.getColumnIndexOrThrow(CampusContract.AnnouncementEntry._ID)),
                        courseId,
                        course != null ? course.title : "Cours #" + courseId,
                        c.getString(c.getColumnIndexOrThrow(CampusContract.AnnouncementEntry.COL_TEXT)),
                        c.getLong(c.getColumnIndexOrThrow(CampusContract.AnnouncementEntry.COL_TIMESTAMP)),
                        c.getString(c.getColumnIndexOrThrow(CampusContract.AnnouncementEntry.COL_FILE_URI))));
                if (limit > 0 && list.size() >= limit) break;
            }
        } finally {
            c.close();
        }
        return list;
    }

    private static boolean visibleForSemester(Course course, String semester) {
        if (semester == null || semester.isEmpty() || course == null) return true;
        return course.semester == null || course.semester.isEmpty() || course.semester.equalsIgnoreCase(semester);
    }

    // ---------------------------------------------------------------- Notes

    /** Notes d'un étudiant, éventuellement filtrées par cours (courseId null → toutes). */
    public static List<Grade> gradesForStudent(Context ctx, String username, Long courseId) {
        String selection = CampusContract.GradeEntry.COL_STUDENT_USERNAME + " = ?";
        List<String> args = new ArrayList<>();
        args.add(username);
        if (courseId != null) {
            selection += " AND " + CampusContract.GradeEntry.COL_COURSE_ID + " = ?";
            args.add(String.valueOf(courseId));
        }
        return grades(ctx, selection, args.toArray(new String[0]));
    }

    public static List<Grade> gradesForCourse(Context ctx, long courseId) {
        return grades(ctx, CampusContract.GradeEntry.COL_COURSE_ID + " = ?",
                new String[]{String.valueOf(courseId)});
    }

    private static List<Grade> grades(Context ctx, String selection, String[] args) {
        Map<Long, String> titles = courseTitles(ctx);
        List<Grade> list = new ArrayList<>();
        Cursor c = resolver(ctx).query(CampusContract.GradeEntry.CONTENT_URI, null, selection, args,
                CampusContract.GradeEntry._ID + " DESC");
        if (c == null) return list;
        try {
            while (c.moveToNext()) {
                long courseId = c.getLong(c.getColumnIndexOrThrow(CampusContract.GradeEntry.COL_COURSE_ID));
                String title = titles.get(courseId);
                list.add(new Grade(
                        c.getLong(c.getColumnIndexOrThrow(CampusContract.GradeEntry._ID)),
                        c.getString(c.getColumnIndexOrThrow(CampusContract.GradeEntry.COL_STUDENT_USERNAME)),
                        c.getString(c.getColumnIndexOrThrow(CampusContract.GradeEntry.COL_STUDENT_NAME)),
                        courseId,
                        title != null ? title : "Cours #" + courseId,
                        c.getString(c.getColumnIndexOrThrow(CampusContract.GradeEntry.COL_EXAM_NAME)),
                        c.getDouble(c.getColumnIndexOrThrow(CampusContract.GradeEntry.COL_SCORE)),
                        c.getString(c.getColumnIndexOrThrow(CampusContract.GradeEntry.COL_DATE))));
            }
        } finally {
            c.close();
        }
        return list;
    }

    /** Valeurs permettant de ré-insérer une note (annulation d'une suppression). */
    public static ContentValues gradeValues(Grade g) {
        ContentValues v = new ContentValues();
        v.put(CampusContract.GradeEntry.COL_STUDENT_USERNAME, g.studentUsername);
        v.put(CampusContract.GradeEntry.COL_STUDENT_NAME, g.studentName);
        v.put(CampusContract.GradeEntry.COL_COURSE_ID, g.courseId);
        v.put(CampusContract.GradeEntry.COL_EXAM_NAME, g.examName);
        v.put(CampusContract.GradeEntry.COL_SCORE, g.score);
        v.put(CampusContract.GradeEntry.COL_DATE, g.date);
        return v;
    }

    /** Moyenne par cours, dans l'ordre alphabétique des cours. */
    public static Map<String, Double> averageByCourse(List<Grade> grades) {
        Map<String, double[]> acc = new java.util.TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (Grade g : grades) {
            double[] s = acc.get(g.courseTitle);
            if (s == null) {
                s = new double[2];
                acc.put(g.courseTitle, s);
            }
            s[0] += g.score;
            s[1]++;
        }
        Map<String, Double> result = new LinkedHashMap<>();
        for (Map.Entry<String, double[]> e : acc.entrySet()) {
            result.put(e.getKey(), e.getValue()[0] / e.getValue()[1]);
        }
        return result;
    }

    // ---------------------------------------------------------------- Messages

    public static List<Message> messagesFor(Context ctx, String username) {
        Map<String, String> names = userNames(ctx);
        List<Message> list = new ArrayList<>();
        Cursor c = resolver(ctx).query(CampusContract.MessageEntry.CONTENT_URI, null,
                CampusContract.MessageEntry.COL_RECEIVER_USERNAME + " = ?", new String[]{username},
                CampusContract.MessageEntry.COL_TIMESTAMP + " DESC");
        if (c == null) return list;
        try {
            while (c.moveToNext()) {
                Message m = new Message(
                        c.getLong(c.getColumnIndexOrThrow(CampusContract.MessageEntry._ID)),
                        c.getString(c.getColumnIndexOrThrow(CampusContract.MessageEntry.COL_SENDER_USERNAME)),
                        c.getString(c.getColumnIndexOrThrow(CampusContract.MessageEntry.COL_RECEIVER_USERNAME)),
                        c.getString(c.getColumnIndexOrThrow(CampusContract.MessageEntry.COL_TEXT)),
                        c.getString(c.getColumnIndexOrThrow(CampusContract.MessageEntry.COL_TYPE)),
                        c.getLong(c.getColumnIndexOrThrow(CampusContract.MessageEntry.COL_TIMESTAMP)),
                        c.getInt(c.getColumnIndexOrThrow(CampusContract.MessageEntry.COL_IS_READ)) == 1);
                m.senderName = names.get(m.senderUsername);
                list.add(m);
            }
        } finally {
            c.close();
        }
        return list;
    }

    /** Résumé d'une conversation (dernier message, non lus). */
    public static class Conversation {
        public String otherUsername;
        public String otherName;
        public String otherRole;
        public String lastText;
        public String lastType;
        public long lastTime;
        public boolean lastFromMe;
        public int unread;
    }

    /** Conversations de l'utilisateur, la plus récente en premier. */
    public static List<Conversation> conversations(Context ctx, String me) {
        Map<String, String[]> users = userInfo(ctx);
        Map<String, Conversation> byOther = new LinkedHashMap<>();
        Cursor c = resolver(ctx).query(CampusContract.MessageEntry.CONTENT_URI, null,
                CampusContract.MessageEntry.COL_SENDER_USERNAME + " = ? OR "
                        + CampusContract.MessageEntry.COL_RECEIVER_USERNAME + " = ?",
                new String[]{me, me}, CampusContract.MessageEntry.COL_TIMESTAMP + " DESC");
        if (c == null) return new ArrayList<>();
        try {
            while (c.moveToNext()) {
                String sender = c.getString(c.getColumnIndexOrThrow(CampusContract.MessageEntry.COL_SENDER_USERNAME));
                String receiver = c.getString(c.getColumnIndexOrThrow(CampusContract.MessageEntry.COL_RECEIVER_USERNAME));
                boolean fromMe = me.equals(sender);
                String other = fromMe ? receiver : sender;
                if (other == null) continue;
                Conversation conv = byOther.get(other);
                if (conv == null) {
                    conv = new Conversation();
                    conv.otherUsername = other;
                    String[] info = users.get(other);
                    conv.otherName = info != null && info[0] != null ? info[0] : "@" + other;
                    conv.otherRole = info != null ? info[1] : null;
                    conv.lastText = c.getString(c.getColumnIndexOrThrow(CampusContract.MessageEntry.COL_TEXT));
                    conv.lastType = c.getString(c.getColumnIndexOrThrow(CampusContract.MessageEntry.COL_TYPE));
                    conv.lastTime = c.getLong(c.getColumnIndexOrThrow(CampusContract.MessageEntry.COL_TIMESTAMP));
                    conv.lastFromMe = fromMe;
                    byOther.put(other, conv);
                }
                if (!fromMe && c.getInt(c.getColumnIndexOrThrow(CampusContract.MessageEntry.COL_IS_READ)) == 0) {
                    conv.unread++;
                }
            }
        } finally {
            c.close();
        }
        return new ArrayList<>(byOther.values());
    }

    /** Messages échangés entre deux utilisateurs, du plus ancien au plus récent. */
    public static List<Message> thread(Context ctx, String me, String other) {
        List<Message> list = new ArrayList<>();
        Cursor c = resolver(ctx).query(CampusContract.MessageEntry.CONTENT_URI, null,
                "(" + CampusContract.MessageEntry.COL_SENDER_USERNAME + " = ? AND "
                        + CampusContract.MessageEntry.COL_RECEIVER_USERNAME + " = ?) OR ("
                        + CampusContract.MessageEntry.COL_SENDER_USERNAME + " = ? AND "
                        + CampusContract.MessageEntry.COL_RECEIVER_USERNAME + " = ?)",
                new String[]{me, other, other, me},
                CampusContract.MessageEntry.COL_TIMESTAMP + " ASC");
        if (c == null) return list;
        try {
            while (c.moveToNext()) {
                list.add(new Message(
                        c.getLong(c.getColumnIndexOrThrow(CampusContract.MessageEntry._ID)),
                        c.getString(c.getColumnIndexOrThrow(CampusContract.MessageEntry.COL_SENDER_USERNAME)),
                        c.getString(c.getColumnIndexOrThrow(CampusContract.MessageEntry.COL_RECEIVER_USERNAME)),
                        c.getString(c.getColumnIndexOrThrow(CampusContract.MessageEntry.COL_TEXT)),
                        c.getString(c.getColumnIndexOrThrow(CampusContract.MessageEntry.COL_TYPE)),
                        c.getLong(c.getColumnIndexOrThrow(CampusContract.MessageEntry.COL_TIMESTAMP)),
                        c.getInt(c.getColumnIndexOrThrow(CampusContract.MessageEntry.COL_IS_READ)) == 1));
            }
        } finally {
            c.close();
        }
        return list;
    }

    public static void sendMessage(Context ctx, String from, String to, String text, String type) {
        ContentValues v = new ContentValues();
        v.put(CampusContract.MessageEntry.COL_SENDER_USERNAME, from);
        v.put(CampusContract.MessageEntry.COL_RECEIVER_USERNAME, to);
        v.put(CampusContract.MessageEntry.COL_TEXT, text);
        v.put(CampusContract.MessageEntry.COL_TYPE, type);
        v.put(CampusContract.MessageEntry.COL_TIMESTAMP, System.currentTimeMillis());
        v.put(CampusContract.MessageEntry.COL_IS_READ, 0);
        resolver(ctx).insert(CampusContract.MessageEntry.CONTENT_URI, v);
    }

    /** Marque comme lus les messages reçus de "other". */
    public static void markThreadRead(Context ctx, String me, String other) {
        ContentValues v = new ContentValues();
        v.put(CampusContract.MessageEntry.COL_IS_READ, 1);
        resolver(ctx).update(CampusContract.MessageEntry.CONTENT_URI, v,
                CampusContract.MessageEntry.COL_RECEIVER_USERNAME + " = ? AND "
                        + CampusContract.MessageEntry.COL_SENDER_USERNAME + " = ? AND "
                        + CampusContract.MessageEntry.COL_IS_READ + " = 0",
                new String[]{me, other});
    }

    /** Nombre de messages non lus reçus de chaque correspondant. */
    public static Map<String, Integer> unreadBySender(Context ctx, String me) {
        Map<String, Integer> map = new HashMap<>();
        Cursor c = resolver(ctx).query(CampusContract.MessageEntry.CONTENT_URI,
                new String[]{CampusContract.MessageEntry.COL_SENDER_USERNAME},
                CampusContract.MessageEntry.COL_RECEIVER_USERNAME + " = ? AND "
                        + CampusContract.MessageEntry.COL_IS_READ + " = 0",
                new String[]{me}, null);
        if (c == null) return map;
        try {
            while (c.moveToNext()) {
                String s = c.getString(0);
                Integer n = map.get(s);
                map.put(s, n == null ? 1 : n + 1);
            }
        } finally {
            c.close();
        }
        return map;
    }

    /** username → {nom complet, rôle}. */
    public static Map<String, String[]> userInfo(Context ctx) {
        Map<String, String[]> map = new HashMap<>();
        Cursor c = resolver(ctx).query(CampusContract.UserEntry.CONTENT_URI,
                new String[]{CampusContract.UserEntry.COL_USERNAME, CampusContract.UserEntry.COL_FULL_NAME,
                        CampusContract.UserEntry.COL_ROLE, CampusContract.UserEntry.COL_SEMESTER},
                null, null, CampusContract.UserEntry.COL_FULL_NAME + " COLLATE NOCASE ASC");
        if (c == null) return map;
        try {
            while (c.moveToNext()) map.put(c.getString(0), new String[]{c.getString(1), c.getString(2), c.getString(3)});
        } finally {
            c.close();
        }
        return map;
    }

    public static int unreadCount(Context ctx, String username) {
        Cursor c = resolver(ctx).query(CampusContract.MessageEntry.CONTENT_URI,
                new String[]{CampusContract.MessageEntry._ID},
                CampusContract.MessageEntry.COL_RECEIVER_USERNAME + " = ? AND "
                        + CampusContract.MessageEntry.COL_IS_READ + " = 0",
                new String[]{username}, null);
        if (c == null) return 0;
        try {
            return c.getCount();
        } finally {
            c.close();
        }
    }

    public static void markAllRead(Context ctx, String username) {
        ContentValues v = new ContentValues();
        v.put(CampusContract.MessageEntry.COL_IS_READ, 1);
        resolver(ctx).update(CampusContract.MessageEntry.CONTENT_URI, v,
                CampusContract.MessageEntry.COL_RECEIVER_USERNAME + " = ? AND "
                        + CampusContract.MessageEntry.COL_IS_READ + " = 0",
                new String[]{username});
    }

    // ---------------------------------------------------------------- Emploi du temps

    /** Créneaux des cours visibles pour un semestre (semester vide → tous), triés par jour puis heure. */
    public static List<ClassSession> sessions(Context ctx, String semester) {
        Map<Long, String> visible = new HashMap<>();
        for (Course c : courses(ctx, semester)) visible.put(c.id, c.title);

        List<ClassSession> list = new ArrayList<>();
        Cursor c = resolver(ctx).query(CampusContract.SessionEntry.CONTENT_URI, null, null, null,
                CampusContract.SessionEntry.COL_DAY + " ASC, " + CampusContract.SessionEntry.COL_START + " ASC");
        if (c == null) return list;
        try {
            while (c.moveToNext()) {
                long courseId = c.getLong(c.getColumnIndexOrThrow(CampusContract.SessionEntry.COL_COURSE_ID));
                String title = visible.get(courseId);
                if (title == null) continue; // cours d'un autre semestre ou supprimé
                list.add(new ClassSession(
                        c.getLong(c.getColumnIndexOrThrow(CampusContract.SessionEntry._ID)),
                        courseId, title,
                        c.getInt(c.getColumnIndexOrThrow(CampusContract.SessionEntry.COL_DAY)),
                        c.getInt(c.getColumnIndexOrThrow(CampusContract.SessionEntry.COL_START)),
                        c.getInt(c.getColumnIndexOrThrow(CampusContract.SessionEntry.COL_END)),
                        c.getString(c.getColumnIndexOrThrow(CampusContract.SessionEntry.COL_ROOM))));
            }
        } finally {
            c.close();
        }
        return list;
    }

    public static boolean insertSession(Context ctx, long courseId, int day, int start, int end, String room) {
        ContentValues v = new ContentValues();
        v.put(CampusContract.SessionEntry.COL_COURSE_ID, courseId);
        v.put(CampusContract.SessionEntry.COL_DAY, day);
        v.put(CampusContract.SessionEntry.COL_START, start);
        v.put(CampusContract.SessionEntry.COL_END, end);
        v.put(CampusContract.SessionEntry.COL_ROOM, room);
        return resolver(ctx).insert(CampusContract.SessionEntry.CONTENT_URI, v) != null;
    }

    public static void deleteSession(Context ctx, long id) {
        resolver(ctx).delete(CampusContract.SessionEntry.CONTENT_URI,
                CampusContract.SessionEntry._ID + " = ?", new String[]{String.valueOf(id)});
    }

    /** Créneau en cours ou prochain créneau à venir (sur 7 jours), ou null. Résultat : [créneau, décalage en jours]. */
    public static Object[] nextSession(List<ClassSession> sessions) {
        int today = ClassSession.today();
        int now = ClassSession.nowMinutes();
        for (int offset = 0; offset < 7; offset++) {
            int day = (today - 1 + offset) % 7 + 1;
            ClassSession best = null;
            for (ClassSession s : sessions) {
                if (s.day != day) continue;
                if (offset == 0 && s.end <= now) continue; // déjà terminé aujourd'hui
                if (best == null || s.start < best.start) best = s;
            }
            if (best != null) return new Object[]{best, offset};
        }
        return null;
    }

    // ---------------------------------------------------------------- Devoirs

    /** Devoirs visibles pour un étudiant, avec son statut "rendu". Triés par échéance. */
    public static List<Assignment> assignmentsForStudent(Context ctx, String username, String semester) {
        Map<Long, String> visible = new HashMap<>();
        for (Course c : courses(ctx, semester)) visible.put(c.id, c.title);
        java.util.Set<Long> done = doneAssignmentIds(ctx, username);

        List<Assignment> list = new ArrayList<>();
        for (Assignment a : allAssignments(ctx)) {
            String title = visible.get(a.courseId);
            if (title == null) continue;
            a.courseTitle = title;
            a.done = done.contains(a.id);
            list.add(a);
        }
        return list;
    }

    /** Tous les devoirs (vue enseignant) avec le nombre d'étudiants les ayant rendus. */
    public static List<Assignment> assignmentsWithStats(Context ctx) {
        Map<Long, Integer> counts = new HashMap<>();
        Cursor c = resolver(ctx).query(CampusContract.AssignmentDoneEntry.CONTENT_URI,
                new String[]{CampusContract.AssignmentDoneEntry.COL_ASSIGNMENT_ID}, null, null, null);
        if (c != null) {
            try {
                while (c.moveToNext()) {
                    long id = c.getLong(0);
                    Integer n = counts.get(id);
                    counts.put(id, n == null ? 1 : n + 1);
                }
            } finally {
                c.close();
            }
        }
        List<Assignment> list = allAssignments(ctx);
        for (Assignment a : list) {
            Integer n = counts.get(a.id);
            a.doneCount = n == null ? 0 : n;
        }
        return list;
    }

    private static List<Assignment> allAssignments(Context ctx) {
        Map<Long, String> titles = courseTitles(ctx);
        List<Assignment> list = new ArrayList<>();
        Cursor c = resolver(ctx).query(CampusContract.AssignmentEntry.CONTENT_URI, null, null, null,
                CampusContract.AssignmentEntry.COL_DUE_AT + " ASC");
        if (c == null) return list;
        try {
            while (c.moveToNext()) {
                long courseId = c.getLong(c.getColumnIndexOrThrow(CampusContract.AssignmentEntry.COL_COURSE_ID));
                String title = titles.get(courseId);
                list.add(new Assignment(
                        c.getLong(c.getColumnIndexOrThrow(CampusContract.AssignmentEntry._ID)),
                        courseId,
                        title != null ? title : "Cours #" + courseId,
                        c.getString(c.getColumnIndexOrThrow(CampusContract.AssignmentEntry.COL_TITLE)),
                        c.getString(c.getColumnIndexOrThrow(CampusContract.AssignmentEntry.COL_DESCRIPTION)),
                        c.getLong(c.getColumnIndexOrThrow(CampusContract.AssignmentEntry.COL_DUE_AT))));
            }
        } finally {
            c.close();
        }
        return list;
    }

    private static java.util.Set<Long> doneAssignmentIds(Context ctx, String username) {
        java.util.Set<Long> ids = new java.util.HashSet<>();
        Cursor c = resolver(ctx).query(CampusContract.AssignmentDoneEntry.CONTENT_URI,
                new String[]{CampusContract.AssignmentDoneEntry.COL_ASSIGNMENT_ID},
                CampusContract.AssignmentDoneEntry.COL_STUDENT_USERNAME + " = ?", new String[]{username}, null);
        if (c == null) return ids;
        try {
            while (c.moveToNext()) ids.add(c.getLong(0));
        } finally {
            c.close();
        }
        return ids;
    }

    public static void setAssignmentDone(Context ctx, long assignmentId, String username, boolean done) {
        if (done) {
            ContentValues v = new ContentValues();
            v.put(CampusContract.AssignmentDoneEntry.COL_ASSIGNMENT_ID, assignmentId);
            v.put(CampusContract.AssignmentDoneEntry.COL_STUDENT_USERNAME, username);
            v.put(CampusContract.AssignmentDoneEntry.COL_DONE_AT, System.currentTimeMillis());
            resolver(ctx).insert(CampusContract.AssignmentDoneEntry.CONTENT_URI, v);
        } else {
            resolver(ctx).delete(CampusContract.AssignmentDoneEntry.CONTENT_URI,
                    CampusContract.AssignmentDoneEntry.COL_ASSIGNMENT_ID + " = ? AND "
                            + CampusContract.AssignmentDoneEntry.COL_STUDENT_USERNAME + " = ?",
                    new String[]{String.valueOf(assignmentId), username});
        }
    }

    public static long insertAssignment(Context ctx, long courseId, String title, String description, long dueAt) {
        ContentValues v = new ContentValues();
        v.put(CampusContract.AssignmentEntry.COL_COURSE_ID, courseId);
        v.put(CampusContract.AssignmentEntry.COL_TITLE, title);
        v.put(CampusContract.AssignmentEntry.COL_DESCRIPTION, description);
        v.put(CampusContract.AssignmentEntry.COL_DUE_AT, dueAt);
        v.put(CampusContract.AssignmentEntry.COL_CREATED_AT, System.currentTimeMillis());
        android.net.Uri uri = resolver(ctx).insert(CampusContract.AssignmentEntry.CONTENT_URI, v);
        return uri == null ? -1 : android.content.ContentUris.parseId(uri);
    }

    public static void deleteAssignment(Context ctx, long id) {
        resolver(ctx).delete(CampusContract.AssignmentDoneEntry.CONTENT_URI,
                CampusContract.AssignmentDoneEntry.COL_ASSIGNMENT_ID + " = ?", new String[]{String.valueOf(id)});
        resolver(ctx).delete(CampusContract.AssignmentEntry.CONTENT_URI,
                CampusContract.AssignmentEntry._ID + " = ?", new String[]{String.valueOf(id)});
    }

    // ---------------------------------------------------------------- Assiduité

    /** Étudiants concernés par un cours (même semestre ; tous si le cours n'a pas de semestre). */
    public static List<User> studentsForCourse(Context ctx, long courseId) {
        Course course = course(ctx, courseId);
        String semester = course != null ? course.semester : null;
        List<User> list = new ArrayList<>();
        String selection = CampusContract.UserEntry.COL_ROLE + " = ?";
        String[] args = {Session.ROLE_STUDENT};
        if (semester != null && !semester.isEmpty()) {
            selection += " AND " + CampusContract.UserEntry.COL_SEMESTER + " = ? COLLATE NOCASE";
            args = new String[]{Session.ROLE_STUDENT, semester};
        }
        Cursor c = resolver(ctx).query(CampusContract.UserEntry.CONTENT_URI, null, selection, args,
                CampusContract.UserEntry.COL_FULL_NAME + " COLLATE NOCASE ASC");
        if (c == null) return list;
        try {
            while (c.moveToNext()) {
                list.add(new User(
                        c.getLong(c.getColumnIndexOrThrow(CampusContract.UserEntry._ID)),
                        c.getString(c.getColumnIndexOrThrow(CampusContract.UserEntry.COL_USERNAME)),
                        c.getString(c.getColumnIndexOrThrow(CampusContract.UserEntry.COL_ROLE)),
                        c.getString(c.getColumnIndexOrThrow(CampusContract.UserEntry.COL_FULL_NAME)),
                        c.getString(c.getColumnIndexOrThrow(CampusContract.UserEntry.COL_SEMESTER))));
            }
        } finally {
            c.close();
        }
        return list;
    }

    /** Appel déjà enregistré pour un cours et un jour (username → statut). */
    public static Map<String, Integer> attendance(Context ctx, long courseId, String day) {
        Map<String, Integer> map = new HashMap<>();
        Cursor c = resolver(ctx).query(CampusContract.AttendanceEntry.CONTENT_URI,
                new String[]{CampusContract.AttendanceEntry.COL_STUDENT_USERNAME, CampusContract.AttendanceEntry.COL_STATUS},
                CampusContract.AttendanceEntry.COL_COURSE_ID + " = ? AND " + CampusContract.AttendanceEntry.COL_DAY + " = ?",
                new String[]{String.valueOf(courseId), day}, null);
        if (c == null) return map;
        try {
            while (c.moveToNext()) map.put(c.getString(0), c.getInt(1));
        } finally {
            c.close();
        }
        return map;
    }

    /** Enregistre (ou remplace) l'appel d'un cours pour un jour. */
    public static void saveAttendance(Context ctx, long courseId, String day, Map<String, Integer> statuses) {
        resolver(ctx).delete(CampusContract.AttendanceEntry.CONTENT_URI,
                CampusContract.AttendanceEntry.COL_COURSE_ID + " = ? AND " + CampusContract.AttendanceEntry.COL_DAY + " = ?",
                new String[]{String.valueOf(courseId), day});
        for (Map.Entry<String, Integer> e : statuses.entrySet()) {
            ContentValues v = new ContentValues();
            v.put(CampusContract.AttendanceEntry.COL_COURSE_ID, courseId);
            v.put(CampusContract.AttendanceEntry.COL_DAY, day);
            v.put(CampusContract.AttendanceEntry.COL_STUDENT_USERNAME, e.getKey());
            v.put(CampusContract.AttendanceEntry.COL_STATUS, e.getValue());
            resolver(ctx).insert(CampusContract.AttendanceEntry.CONTENT_URI, v);
        }
    }

    /** Bilan d'assiduité d'un étudiant. */
    public static class AttendanceSummary {
        public int sessions, present, late, absent;
        /** Absences par titre de cours. */
        public final Map<String, Integer> absencesByCourse = new LinkedHashMap<>();

        /** Taux de présence (retards comptés présents), entre 0 et 1. */
        public double rate() {
            return sessions == 0 ? 1 : (present + late) / (double) sessions;
        }
    }

    public static AttendanceSummary attendanceSummary(Context ctx, String username) {
        Map<Long, String> titles = courseTitles(ctx);
        AttendanceSummary s = new AttendanceSummary();
        Cursor c = resolver(ctx).query(CampusContract.AttendanceEntry.CONTENT_URI,
                new String[]{CampusContract.AttendanceEntry.COL_COURSE_ID, CampusContract.AttendanceEntry.COL_STATUS},
                CampusContract.AttendanceEntry.COL_STUDENT_USERNAME + " = ?", new String[]{username}, null);
        if (c == null) return s;
        try {
            while (c.moveToNext()) {
                s.sessions++;
                int status = c.getInt(1);
                if (status == CampusContract.AttendanceEntry.PRESENT) s.present++;
                else if (status == CampusContract.AttendanceEntry.LATE) s.late++;
                else {
                    s.absent++;
                    String title = titles.get(c.getLong(0));
                    if (title == null) title = "Cours #" + c.getLong(0);
                    Integer n = s.absencesByCourse.get(title);
                    s.absencesByCourse.put(title, n == null ? 1 : n + 1);
                }
            }
        } finally {
            c.close();
        }
        return s;
    }

    public static int countUsers(Context ctx, String role) {
        Cursor c = resolver(ctx).query(CampusContract.UserEntry.CONTENT_URI,
                new String[]{CampusContract.UserEntry._ID},
                CampusContract.UserEntry.COL_ROLE + " = ?", new String[]{role}, null);
        if (c == null) return 0;
        try {
            return c.getCount();
        } finally {
            c.close();
        }
    }

    // ---------------------------------------------------------------- Utilisateurs

    /** username → nom complet. */
    public static Map<String, String> userNames(Context ctx) {
        Map<String, String> map = new HashMap<>();
        Cursor c = resolver(ctx).query(CampusContract.UserEntry.CONTENT_URI,
                new String[]{CampusContract.UserEntry.COL_USERNAME, CampusContract.UserEntry.COL_FULL_NAME},
                null, null, null);
        if (c == null) return map;
        try {
            while (c.moveToNext()) map.put(c.getString(0), c.getString(1));
        } finally {
            c.close();
        }
        return map;
    }

    /** Hash du mot de passe stocké pour un utilisateur (null si inconnu). */
    public static String passwordHash(Context ctx, String username) {
        Cursor c = resolver(ctx).query(CampusContract.UserEntry.CONTENT_URI,
                new String[]{CampusContract.UserEntry.COL_PASSWORD},
                CampusContract.UserEntry.COL_USERNAME + " = ?", new String[]{username}, null);
        if (c == null) return null;
        try {
            return c.moveToFirst() ? c.getString(0) : null;
        } finally {
            c.close();
        }
    }

    public static boolean updatePassword(Context ctx, String username, String newPassword) {
        ContentValues v = new ContentValues();
        v.put(CampusContract.UserEntry.COL_PASSWORD, PasswordHasher.hash(newPassword));
        return resolver(ctx).update(CampusContract.UserEntry.CONTENT_URI, v,
                CampusContract.UserEntry.COL_USERNAME + " = ?", new String[]{username}) > 0;
    }

    private static ContentResolver resolver(Context ctx) {
        return ctx.getContentResolver();
    }
}
