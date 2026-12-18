package com.example.campusportal.data;

import android.net.Uri;
import android.provider.BaseColumns;

public final class CampusContract {
    private CampusContract() {}

    public static final String AUTHORITY = "com.example.campusportal.provider";
    public static final Uri BASE_URI = Uri.parse("content://" + AUTHORITY);

    public static final class UserEntry implements BaseColumns {
        public static final String TABLE_NAME = "users";
        public static final Uri CONTENT_URI = Uri.withAppendedPath(BASE_URI, TABLE_NAME);
        public static final String COL_USERNAME = "username";
        public static final String COL_PASSWORD = "password";
        public static final String COL_ROLE = "role";
        public static final String COL_FULL_NAME = "full_name";
        public static final String COL_SEMESTER = "semester";
    }

    public static final class CourseEntry implements BaseColumns {
        public static final String TABLE_NAME = "courses";
        public static final Uri CONTENT_URI = Uri.withAppendedPath(BASE_URI, TABLE_NAME);
        public static final String COL_TITLE = "title";
        public static final String COL_TEACHER = "teacher_name";
        public static final String COL_DESCRIPTION = "description";
        public static final String COL_SEMESTER = "semester";
        public static final String COL_FILE_URI = "file_uri";
    }

    public static final class AnnouncementEntry implements BaseColumns {
        public static final String TABLE_NAME = "announcements";
        public static final Uri CONTENT_URI = Uri.withAppendedPath(BASE_URI, TABLE_NAME);
        public static final String COL_COURSE_ID = "course_id";
        public static final String COL_TEXT = "text";
        public static final String COL_TIMESTAMP = "timestamp";
        public static final String COL_FILE_URI = "file_uri";
    }

    public static final class GradeEntry implements BaseColumns {
        public static final String TABLE_NAME = "grades";
        public static final Uri CONTENT_URI = Uri.withAppendedPath(BASE_URI, TABLE_NAME);
        public static final String COL_STUDENT_USERNAME = "student_username";
        public static final String COL_STUDENT_NAME = "student_name";
        public static final String COL_COURSE_ID = "course_id";
        public static final String COL_EXAM_NAME = "exam_name";
        public static final String COL_SCORE = "score";
        public static final String COL_DATE = "exam_date";
    }

    public static final class MessageEntry implements BaseColumns {
        public static final String TABLE_NAME = "messages";
        public static final Uri CONTENT_URI = Uri.withAppendedPath(BASE_URI, TABLE_NAME);
        public static final String COL_SENDER_USERNAME = "sender_username";
        public static final String COL_RECEIVER_USERNAME = "receiver_username";
        public static final String COL_TEXT = "text";
        public static final String COL_TYPE = "type";
        public static final String COL_TIMESTAMP = "timestamp";
        /** 0 = non lu, 1 = lu (ajouté en v6). */
        public static final String COL_IS_READ = "is_read";
    }

    /** Créneaux de l'emploi du temps (v7). */
    public static final class SessionEntry implements BaseColumns {
        public static final String TABLE_NAME = "sessions";
        public static final Uri CONTENT_URI = Uri.withAppendedPath(BASE_URI, TABLE_NAME);
        public static final String COL_COURSE_ID = "course_id";
        /** 1 = lundi … 6 = samedi */
        public static final String COL_DAY = "day_of_week";
        /** Minutes depuis minuit (ex. 8 h 30 = 510) */
        public static final String COL_START = "start_minute";
        public static final String COL_END = "end_minute";
        public static final String COL_ROOM = "room";
    }

    /** Devoirs à rendre (v7). */
    public static final class AssignmentEntry implements BaseColumns {
        public static final String TABLE_NAME = "assignments";
        public static final Uri CONTENT_URI = Uri.withAppendedPath(BASE_URI, TABLE_NAME);
        public static final String COL_COURSE_ID = "course_id";
        public static final String COL_TITLE = "title";
        public static final String COL_DESCRIPTION = "description";
        public static final String COL_DUE_AT = "due_at";
        public static final String COL_CREATED_AT = "created_at";
    }

    /** Appel : présence d'un étudiant à un cours, un jour donné (v8). */
    public static final class AttendanceEntry implements BaseColumns {
        public static final String TABLE_NAME = "attendance";
        public static final Uri CONTENT_URI = Uri.withAppendedPath(BASE_URI, TABLE_NAME);
        public static final String COL_COURSE_ID = "course_id";
        /** Date au format yyyy-MM-dd */
        public static final String COL_DAY = "day";
        public static final String COL_STUDENT_USERNAME = "student_username";
        /** 0 = présent, 1 = retard, 2 = absent */
        public static final String COL_STATUS = "status";

        public static final int PRESENT = 0;
        public static final int LATE = 1;
        public static final int ABSENT = 2;
    }

    /** Devoirs marqués comme rendus par un étudiant (v7). */
    public static final class AssignmentDoneEntry implements BaseColumns {
        public static final String TABLE_NAME = "assignment_done";
        public static final Uri CONTENT_URI = Uri.withAppendedPath(BASE_URI, TABLE_NAME);
        public static final String COL_ASSIGNMENT_ID = "assignment_id";
        public static final String COL_STUDENT_USERNAME = "student_username";
        public static final String COL_DONE_AT = "done_at";
    }
}