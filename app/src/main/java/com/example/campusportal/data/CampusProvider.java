package com.example.campusportal.data;

import android.content.ContentProvider;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.UriMatcher;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;

public class CampusProvider extends ContentProvider {

    private static final int USERS = 0;
    private static final int USER_ID = 10;
    private static final int COURSES = 1;
    private static final int COURSE_ID = 2;
    private static final int ANNOUNCEMENTS = 3;
    private static final int ANNOUNCEMENT_ID = 4;
    private static final int GRADES = 5;
    private static final int GRADE_ID = 6;
    private static final int MESSAGES = 7;
    private static final int MESSAGE_ID = 8;
    private static final int SESSIONS = 11;
    private static final int SESSION_ID = 12;
    private static final int ASSIGNMENTS = 13;
    private static final int ASSIGNMENT_ID = 14;
    private static final int ASSIGNMENTS_DONE = 15;
    private static final int ASSIGNMENT_DONE_ID = 16;
    private static final int ATTENDANCE = 17;
    private static final int ATTENDANCE_ID = 18;

    private static final UriMatcher MATCHER = new UriMatcher(UriMatcher.NO_MATCH);
    static {
        MATCHER.addURI(CampusContract.AUTHORITY, CampusContract.UserEntry.TABLE_NAME, USERS);
        MATCHER.addURI(CampusContract.AUTHORITY, CampusContract.UserEntry.TABLE_NAME + "/#", USER_ID);
        MATCHER.addURI(CampusContract.AUTHORITY, CampusContract.CourseEntry.TABLE_NAME, COURSES);
        MATCHER.addURI(CampusContract.AUTHORITY, CampusContract.CourseEntry.TABLE_NAME + "/#", COURSE_ID);
        MATCHER.addURI(CampusContract.AUTHORITY, CampusContract.AnnouncementEntry.TABLE_NAME, ANNOUNCEMENTS);
        MATCHER.addURI(CampusContract.AUTHORITY, CampusContract.AnnouncementEntry.TABLE_NAME + "/#", ANNOUNCEMENT_ID);
        MATCHER.addURI(CampusContract.AUTHORITY, CampusContract.GradeEntry.TABLE_NAME, GRADES);
        MATCHER.addURI(CampusContract.AUTHORITY, CampusContract.GradeEntry.TABLE_NAME + "/#", GRADE_ID);
        MATCHER.addURI(CampusContract.AUTHORITY, CampusContract.MessageEntry.TABLE_NAME, MESSAGES);
        MATCHER.addURI(CampusContract.AUTHORITY, CampusContract.MessageEntry.TABLE_NAME + "/#", MESSAGE_ID);
        MATCHER.addURI(CampusContract.AUTHORITY, CampusContract.SessionEntry.TABLE_NAME, SESSIONS);
        MATCHER.addURI(CampusContract.AUTHORITY, CampusContract.SessionEntry.TABLE_NAME + "/#", SESSION_ID);
        MATCHER.addURI(CampusContract.AUTHORITY, CampusContract.AssignmentEntry.TABLE_NAME, ASSIGNMENTS);
        MATCHER.addURI(CampusContract.AUTHORITY, CampusContract.AssignmentEntry.TABLE_NAME + "/#", ASSIGNMENT_ID);
        MATCHER.addURI(CampusContract.AUTHORITY, CampusContract.AssignmentDoneEntry.TABLE_NAME, ASSIGNMENTS_DONE);
        MATCHER.addURI(CampusContract.AUTHORITY, CampusContract.AssignmentDoneEntry.TABLE_NAME + "/#", ASSIGNMENT_DONE_ID);
        MATCHER.addURI(CampusContract.AUTHORITY, CampusContract.AttendanceEntry.TABLE_NAME, ATTENDANCE);
        MATCHER.addURI(CampusContract.AUTHORITY, CampusContract.AttendanceEntry.TABLE_NAME + "/#", ATTENDANCE_ID);
    }

    private CampusDbHelper dbHelper;

    @Override
    public boolean onCreate() {
        dbHelper = new CampusDbHelper(getContext());
        return true;
    }

    private String tableFor(int code) {
        switch (code) {
            case USERS:
            case USER_ID:
                return CampusContract.UserEntry.TABLE_NAME;
            case COURSES:
            case COURSE_ID:
                return CampusContract.CourseEntry.TABLE_NAME;
            case ANNOUNCEMENTS:
            case ANNOUNCEMENT_ID:
                return CampusContract.AnnouncementEntry.TABLE_NAME;
            case GRADES:
            case GRADE_ID:
                return CampusContract.GradeEntry.TABLE_NAME;
            case MESSAGES:
            case MESSAGE_ID:
                return CampusContract.MessageEntry.TABLE_NAME;
            case SESSIONS:
            case SESSION_ID:
                return CampusContract.SessionEntry.TABLE_NAME;
            case ASSIGNMENTS:
            case ASSIGNMENT_ID:
                return CampusContract.AssignmentEntry.TABLE_NAME;
            case ASSIGNMENTS_DONE:
            case ASSIGNMENT_DONE_ID:
                return CampusContract.AssignmentDoneEntry.TABLE_NAME;
            case ATTENDANCE:
            case ATTENDANCE_ID:
                return CampusContract.AttendanceEntry.TABLE_NAME;
            default:
                throw new IllegalArgumentException("URI inconnue : " + code);
        }
    }

    private boolean isIdCode(int code) {
        return code == USER_ID || code == COURSE_ID || code == ANNOUNCEMENT_ID || code == GRADE_ID
                || code == MESSAGE_ID || code == SESSION_ID || code == ASSIGNMENT_ID || code == ASSIGNMENT_DONE_ID
                || code == ATTENDANCE_ID;
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder) {
        int code = MATCHER.match(uri);
        String table = tableFor(code);
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        if (isIdCode(code)) {
            selection = "_id = ?";
            selectionArgs = new String[]{ uri.getLastPathSegment() };
        }

        Cursor cursor = db.query(table, projection, selection, selectionArgs, null, null, sortOrder);
        cursor.setNotificationUri(getContext().getContentResolver(), uri);
        return cursor;
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        String table = tableFor(MATCHER.match(uri));
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long id = db.insert(table, null, values);
        if (id == -1) {
            // Échec de l'insertion (ex. contrainte UNIQUE violée) : db.insert ne lève pas d'exception.
            return null;
        }
        Uri resultUri = ContentUris.withAppendedId(uri, id);
        getContext().getContentResolver().notifyChange(resultUri, null);
        return resultUri;
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        int code = MATCHER.match(uri);
        String table = tableFor(code);
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        if (isIdCode(code)) {
            selection = "_id = ?";
            selectionArgs = new String[]{ uri.getLastPathSegment() };
        }
        int count = db.update(table, values, selection, selectionArgs);
        getContext().getContentResolver().notifyChange(uri, null);
        return count;
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        int code = MATCHER.match(uri);
        String table = tableFor(code);
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        if (isIdCode(code)) {
            selection = "_id = ?";
            selectionArgs = new String[]{ uri.getLastPathSegment() };
        }
        int count = db.delete(table, selection, selectionArgs);
        getContext().getContentResolver().notifyChange(uri, null);
        return count;
    }

    @Override
    public String getType(Uri uri) {
        int code = MATCHER.match(uri);
        String table = tableFor(code);
        String kind = isIdCode(code) ? "vnd.android.cursor.item" : "vnd.android.cursor.dir";
        return kind + "/vnd." + CampusContract.AUTHORITY + "." + table;
    }
}