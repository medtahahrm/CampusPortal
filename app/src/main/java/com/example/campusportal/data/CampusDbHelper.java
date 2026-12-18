package com.example.campusportal.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class CampusDbHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "campus_portal.db";
    // v5 : mots de passe hachés ; v6 : messages lus / non lus ; v7 : emploi du temps + devoirs ; v8 : assiduité
    private static final int DB_VERSION = 8;

    public CampusDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + CampusContract.UserEntry.TABLE_NAME + " (" +
                CampusContract.UserEntry._ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                CampusContract.UserEntry.COL_USERNAME + " TEXT UNIQUE NOT NULL, " +
                CampusContract.UserEntry.COL_PASSWORD + " TEXT NOT NULL, " +
                CampusContract.UserEntry.COL_ROLE + " TEXT NOT NULL, " +
                CampusContract.UserEntry.COL_FULL_NAME + " TEXT, " +
                CampusContract.UserEntry.COL_SEMESTER + " TEXT)");

        db.execSQL("CREATE TABLE " + CampusContract.CourseEntry.TABLE_NAME + " (" +
                CampusContract.CourseEntry._ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                CampusContract.CourseEntry.COL_TITLE + " TEXT NOT NULL, " +
                CampusContract.CourseEntry.COL_TEACHER + " TEXT, " +
                CampusContract.CourseEntry.COL_DESCRIPTION + " TEXT, " +
                CampusContract.CourseEntry.COL_SEMESTER + " TEXT, " +
                CampusContract.CourseEntry.COL_FILE_URI + " TEXT)");

        db.execSQL("CREATE TABLE " + CampusContract.AnnouncementEntry.TABLE_NAME + " (" +
                CampusContract.AnnouncementEntry._ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                CampusContract.AnnouncementEntry.COL_COURSE_ID + " INTEGER, " +
                CampusContract.AnnouncementEntry.COL_TEXT + " TEXT NOT NULL, " +
                CampusContract.AnnouncementEntry.COL_TIMESTAMP + " INTEGER, " +
                CampusContract.AnnouncementEntry.COL_FILE_URI + " TEXT)");

        db.execSQL("CREATE TABLE " + CampusContract.GradeEntry.TABLE_NAME + " (" +
                CampusContract.GradeEntry._ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                CampusContract.GradeEntry.COL_STUDENT_USERNAME + " TEXT, " +
                CampusContract.GradeEntry.COL_STUDENT_NAME + " TEXT NOT NULL, " +
                CampusContract.GradeEntry.COL_COURSE_ID + " INTEGER, " +
                CampusContract.GradeEntry.COL_EXAM_NAME + " TEXT, " +
                CampusContract.GradeEntry.COL_SCORE + " REAL, " +
                CampusContract.GradeEntry.COL_DATE + " TEXT)");

        db.execSQL("CREATE TABLE " + CampusContract.MessageEntry.TABLE_NAME + " (" +
                CampusContract.MessageEntry._ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                CampusContract.MessageEntry.COL_SENDER_USERNAME + " TEXT, " +
                CampusContract.MessageEntry.COL_RECEIVER_USERNAME + " TEXT, " +
                CampusContract.MessageEntry.COL_TEXT + " TEXT NOT NULL, " +
                CampusContract.MessageEntry.COL_TYPE + " TEXT, " +
                CampusContract.MessageEntry.COL_TIMESTAMP + " INTEGER, " +
                CampusContract.MessageEntry.COL_IS_READ + " INTEGER NOT NULL DEFAULT 0)");

        createV7Tables(db);
        createV8Tables(db);

        // Comptes de démonstration (mot de passe = identifiant), stockés hachés
        insertUser(db, "admin", "ADMIN", "Administrateur", null);
        insertUser(db, "teacher1", "TEACHER", "Pr. Benali", null);
        insertUser(db, "student1", "STUDENT", "Amine El Fassi", "S5");
        insertUser(db, "student2", "STUDENT", "Sara Benjelloun", "S3");

        db.execSQL("INSERT INTO " + CampusContract.CourseEntry.TABLE_NAME +
                " (title, teacher_name, description, semester) VALUES " +
                "('Développement Android', 'Pr. Benali', 'Java, Activity, Fragment, Service, UI XML', 'S5'), " +
                "('Bases de données', 'Pr. Idrissi', 'Modèle relationnel et SQL', 'S5'), " +
                "('Réseaux', 'Pr. Amrani', 'Protocoles TCP/IP et architecture client-serveur', 'S3')");

        seedDemoContent(db);
        seedAttendance(db);
    }

    /**
     * Données de démonstration (nouvelle installation uniquement) : notes, annonces et messages,
     * pour que le tableau de bord, les graphiques et le relevé PDF aient du contenu dès le départ.
     * Cours : 1 = Développement Android (S5), 2 = Bases de données (S5), 3 = Réseaux (S3).
     */
    private static void seedDemoContent(SQLiteDatabase db) {
        long now = System.currentTimeMillis();
        long hour = 3600_000L, day = 24 * hour;

        Object[][] grades = {
                {"student1", "Amine El Fassi", 1, "Contrôle 1", 15.5, "06/10/2026"},
                {"student1", "Amine El Fassi", 1, "TP noté : Fragments", 17.0, "20/10/2026"},
                {"student1", "Amine El Fassi", 1, "Projet intermédiaire", 16.0, "05/11/2026"},
                {"student1", "Amine El Fassi", 2, "Contrôle SQL", 11.5, "13/10/2026"},
                {"student1", "Amine El Fassi", 2, "Modélisation E/A", 13.0, "03/11/2026"},
                {"student2", "Sara Benjelloun", 3, "Contrôle TCP/IP", 14.0, "09/10/2026"},
                {"student2", "Sara Benjelloun", 3, "TP Sockets", 8.5, "27/10/2026"},
        };
        for (Object[] g : grades) {
            ContentValues v = new ContentValues();
            v.put(CampusContract.GradeEntry.COL_STUDENT_USERNAME, (String) g[0]);
            v.put(CampusContract.GradeEntry.COL_STUDENT_NAME, (String) g[1]);
            v.put(CampusContract.GradeEntry.COL_COURSE_ID, (Integer) g[2]);
            v.put(CampusContract.GradeEntry.COL_EXAM_NAME, (String) g[3]);
            v.put(CampusContract.GradeEntry.COL_SCORE, (Double) g[4]);
            v.put(CampusContract.GradeEntry.COL_DATE, (String) g[5]);
            db.insert(CampusContract.GradeEntry.TABLE_NAME, null, v);
        }

        Object[][] announcements = {
                {1, "Le projet final est à rendre le 15 décembre. Pensez à soigner l'interface !", now - 3 * hour},
                {2, "Séance de révision jeudi à 14h en salle B12.", now - 2 * day},
                {1, "Les supports du cours sur les Services et BroadcastReceivers sont en ligne.", now - 5 * day},
                {3, "TP de rattrapage sur les sockets lundi prochain.", now - day},
        };
        for (Object[] a : announcements) {
            ContentValues v = new ContentValues();
            v.put(CampusContract.AnnouncementEntry.COL_COURSE_ID, (Integer) a[0]);
            v.put(CampusContract.AnnouncementEntry.COL_TEXT, (String) a[1]);
            v.put(CampusContract.AnnouncementEntry.COL_TIMESTAMP, (Long) a[2]);
            db.insert(CampusContract.AnnouncementEntry.TABLE_NAME, null, v);
        }

        Object[][] messages = {
                {"student1", "Nouvelle note en Développement Android (Projet intermédiaire) : 16/20", "GRADE", now - 4 * hour, 0},
                {"student1", "Bon travail sur le TP Fragments. Pour le projet final, pensez à gérer la rotation d'écran.", "INFO", now - 2 * day, 1},
                {"student2", "Le TP Sockets est sous la moyenne. Inscrivez-vous au rattrapage de lundi.", "WARNING", now - day, 0},
        };
        for (Object[] m : messages) {
            ContentValues v = new ContentValues();
            v.put(CampusContract.MessageEntry.COL_SENDER_USERNAME, "teacher1");
            v.put(CampusContract.MessageEntry.COL_RECEIVER_USERNAME, (String) m[0]);
            v.put(CampusContract.MessageEntry.COL_TEXT, (String) m[1]);
            v.put(CampusContract.MessageEntry.COL_TYPE, (String) m[2]);
            v.put(CampusContract.MessageEntry.COL_TIMESTAMP, (Long) m[3]);
            v.put(CampusContract.MessageEntry.COL_IS_READ, (Integer) m[4]);
            db.insert(CampusContract.MessageEntry.TABLE_NAME, null, v);
        }

        // Réponse d'un étudiant (non lue par l'enseignant)
        ContentValues reply = new ContentValues();
        reply.put(CampusContract.MessageEntry.COL_SENDER_USERNAME, "student1");
        reply.put(CampusContract.MessageEntry.COL_RECEIVER_USERNAME, "teacher1");
        reply.put(CampusContract.MessageEntry.COL_TEXT, "Merci ! Pour le projet final, est-ce qu'on peut utiliser Room au lieu de SQLiteOpenHelper ?");
        reply.put(CampusContract.MessageEntry.COL_TYPE, "INFO");
        reply.put(CampusContract.MessageEntry.COL_TIMESTAMP, now - 2 * hour);
        reply.put(CampusContract.MessageEntry.COL_IS_READ, 0);
        db.insert(CampusContract.MessageEntry.TABLE_NAME, null, reply);

        // Emploi du temps : {cours, jour (1 = lundi), début, fin, salle}
        Object[][] sessions = {
                {1, 1, 8 * 60 + 30, 10 * 60 + 30, "B12"},
                {3, 1, 14 * 60, 16 * 60, "C21"},
                {2, 2, 10 * 60 + 45, 12 * 60 + 45, "A04"},
                {1, 3, 14 * 60, 16 * 60, "Labo 3"},
                {2, 4, 8 * 60 + 30, 10 * 60 + 30, "A04"},
                {3, 5, 10 * 60 + 45, 12 * 60 + 45, "Labo 1"},
                {1, 5, 14 * 60, 17 * 60, "Labo 3"},
        };
        for (Object[] s : sessions) {
            ContentValues v = new ContentValues();
            v.put(CampusContract.SessionEntry.COL_COURSE_ID, (Integer) s[0]);
            v.put(CampusContract.SessionEntry.COL_DAY, (Integer) s[1]);
            v.put(CampusContract.SessionEntry.COL_START, (Integer) s[2]);
            v.put(CampusContract.SessionEntry.COL_END, (Integer) s[3]);
            v.put(CampusContract.SessionEntry.COL_ROOM, (String) s[4]);
            db.insert(CampusContract.SessionEntry.TABLE_NAME, null, v);
        }

        // Devoirs : {cours, titre, description, échéance (jours à partir d'aujourd'hui)}
        Object[][] assignments = {
                {1, "TP Services et notifications", "Créer un service qui affiche une notification à la fin d'un téléchargement.", 2},
                {2, "Exercices de normalisation", "Série 3 : passer les schémas fournis en 3FN.", 5},
                {1, "Projet final", "Application complète avec base de données, au moins 4 écrans. Rapport de 5 pages.", 21},
                {2, "Requêtes SQL avancées", "Jointures, sous-requêtes et GROUP BY sur la base « bibliothèque ».", -1},
                {3, "Compte rendu TP Sockets", "Client/serveur TCP : code source et captures Wireshark.", 3},
        };
        for (Object[] a : assignments) {
            ContentValues v = new ContentValues();
            v.put(CampusContract.AssignmentEntry.COL_COURSE_ID, (Integer) a[0]);
            v.put(CampusContract.AssignmentEntry.COL_TITLE, (String) a[1]);
            v.put(CampusContract.AssignmentEntry.COL_DESCRIPTION, (String) a[2]);
            v.put(CampusContract.AssignmentEntry.COL_DUE_AT, endOfDayIn((Integer) a[3]));
            v.put(CampusContract.AssignmentEntry.COL_CREATED_AT, now - 3 * day);
            db.insert(CampusContract.AssignmentEntry.TABLE_NAME, null, v);
        }
    }

    /** Historique d'appels de démonstration (8 dernières séances par cours). */
    private static void seedAttendance(SQLiteDatabase db) {
        // {étudiant, cours, statuts des séances (de la plus ancienne à la plus récente)}
        Object[][] history = {
                {"student1", 1, new int[]{0, 0, 1, 0, 0, 0, 0, 0}},
                {"student1", 2, new int[]{0, 2, 0, 0, 2, 1, 0, 2}},
                {"student2", 3, new int[]{0, 0, 0, 2, 0, 0, 1, 0}},
        };
        java.text.SimpleDateFormat fmt = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ROOT);
        for (Object[] h : history) {
            int[] statuses = (int[]) h[2];
            for (int i = 0; i < statuses.length; i++) {
                java.util.Calendar c = java.util.Calendar.getInstance();
                c.add(java.util.Calendar.DAY_OF_YEAR, -3 * (statuses.length - i)); // une séance tous les 3 jours
                ContentValues v = new ContentValues();
                v.put(CampusContract.AttendanceEntry.COL_STUDENT_USERNAME, (String) h[0]);
                v.put(CampusContract.AttendanceEntry.COL_COURSE_ID, (Integer) h[1]);
                v.put(CampusContract.AttendanceEntry.COL_DAY, fmt.format(c.getTime()));
                v.put(CampusContract.AttendanceEntry.COL_STATUS, statuses[i]);
                db.insert(CampusContract.AttendanceEntry.TABLE_NAME, null, v);
            }
        }
    }

    /** Aujourd'hui + n jours, à 23 h 59. */
    private static long endOfDayIn(int days) {
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.add(java.util.Calendar.DAY_OF_YEAR, days);
        c.set(java.util.Calendar.HOUR_OF_DAY, 23);
        c.set(java.util.Calendar.MINUTE, 59);
        c.set(java.util.Calendar.SECOND, 0);
        c.set(java.util.Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    private static void insertUser(SQLiteDatabase db, String username, String role,
                                   String fullName, String semester) {
        ContentValues values = new ContentValues();
        values.put(CampusContract.UserEntry.COL_USERNAME, username);
        values.put(CampusContract.UserEntry.COL_PASSWORD, PasswordHasher.hash(username));
        values.put(CampusContract.UserEntry.COL_ROLE, role);
        values.put(CampusContract.UserEntry.COL_FULL_NAME, fullName);
        values.put(CampusContract.UserEntry.COL_SEMESTER, semester);
        db.insert(CampusContract.UserEntry.TABLE_NAME, null, values);
    }

    /**
     * Migrations incrémentales : les données existantes sont conservées.
     * Pour un futur changement de schéma, incrémenter DB_VERSION et ajouter
     * un bloc "if (oldVersion < N) { ALTER TABLE ... }" à la suite.
     */
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 4) {
            // Schémas antérieurs à la v4 inconnus/incompatibles : seule exception où l'on repart de zéro.
            dropAll(db);
            onCreate(db);
            return;
        }
        if (oldVersion < 5) {
            hashExistingPasswords(db);
        }
        if (oldVersion < 6) {
            // v6 : statut lu / non lu des messages (les anciens messages sont considérés comme lus)
            db.execSQL("ALTER TABLE " + CampusContract.MessageEntry.TABLE_NAME + " ADD COLUMN "
                    + CampusContract.MessageEntry.COL_IS_READ + " INTEGER NOT NULL DEFAULT 0");
            db.execSQL("UPDATE " + CampusContract.MessageEntry.TABLE_NAME + " SET "
                    + CampusContract.MessageEntry.COL_IS_READ + " = 1");
        }
        if (oldVersion < 7) {
            createV7Tables(db);
        }
        if (oldVersion < 8) {
            createV8Tables(db);
        }
    }

    /** v8 : appel / assiduité. */
    private static void createV8Tables(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS " + CampusContract.AttendanceEntry.TABLE_NAME + " (" +
                CampusContract.AttendanceEntry._ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                CampusContract.AttendanceEntry.COL_COURSE_ID + " INTEGER NOT NULL, " +
                CampusContract.AttendanceEntry.COL_DAY + " TEXT NOT NULL, " +
                CampusContract.AttendanceEntry.COL_STUDENT_USERNAME + " TEXT NOT NULL, " +
                CampusContract.AttendanceEntry.COL_STATUS + " INTEGER NOT NULL, " +
                "UNIQUE(" + CampusContract.AttendanceEntry.COL_COURSE_ID + ", "
                + CampusContract.AttendanceEntry.COL_DAY + ", "
                + CampusContract.AttendanceEntry.COL_STUDENT_USERNAME + "))");
    }

    /** v7 : emploi du temps, devoirs et suivi des devoirs rendus. */
    private static void createV7Tables(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS " + CampusContract.SessionEntry.TABLE_NAME + " (" +
                CampusContract.SessionEntry._ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                CampusContract.SessionEntry.COL_COURSE_ID + " INTEGER NOT NULL, " +
                CampusContract.SessionEntry.COL_DAY + " INTEGER NOT NULL, " +
                CampusContract.SessionEntry.COL_START + " INTEGER NOT NULL, " +
                CampusContract.SessionEntry.COL_END + " INTEGER NOT NULL, " +
                CampusContract.SessionEntry.COL_ROOM + " TEXT)");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + CampusContract.AssignmentEntry.TABLE_NAME + " (" +
                CampusContract.AssignmentEntry._ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                CampusContract.AssignmentEntry.COL_COURSE_ID + " INTEGER NOT NULL, " +
                CampusContract.AssignmentEntry.COL_TITLE + " TEXT NOT NULL, " +
                CampusContract.AssignmentEntry.COL_DESCRIPTION + " TEXT, " +
                CampusContract.AssignmentEntry.COL_DUE_AT + " INTEGER NOT NULL, " +
                CampusContract.AssignmentEntry.COL_CREATED_AT + " INTEGER)");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + CampusContract.AssignmentDoneEntry.TABLE_NAME + " (" +
                CampusContract.AssignmentDoneEntry._ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                CampusContract.AssignmentDoneEntry.COL_ASSIGNMENT_ID + " INTEGER NOT NULL, " +
                CampusContract.AssignmentDoneEntry.COL_STUDENT_USERNAME + " TEXT NOT NULL, " +
                CampusContract.AssignmentDoneEntry.COL_DONE_AT + " INTEGER, " +
                "UNIQUE(" + CampusContract.AssignmentDoneEntry.COL_ASSIGNMENT_ID + ", "
                + CampusContract.AssignmentDoneEntry.COL_STUDENT_USERNAME + "))");
    }

    /** v4 → v5 : les mots de passe étaient stockés en clair, on les remplace par leur hash. */
    private static void hashExistingPasswords(SQLiteDatabase db) {
        Cursor cursor = db.query(CampusContract.UserEntry.TABLE_NAME,
                new String[]{CampusContract.UserEntry._ID, CampusContract.UserEntry.COL_PASSWORD},
                null, null, null, null, null);
        try {
            while (cursor.moveToNext()) {
                long id = cursor.getLong(0);
                String password = cursor.getString(1);
                if (PasswordHasher.isHashed(password)) continue;
                ContentValues values = new ContentValues();
                values.put(CampusContract.UserEntry.COL_PASSWORD, PasswordHasher.hash(password));
                db.update(CampusContract.UserEntry.TABLE_NAME, values,
                        CampusContract.UserEntry._ID + " = ?", new String[]{String.valueOf(id)});
            }
        } finally {
            cursor.close();
        }
    }

    private static void dropAll(SQLiteDatabase db) {
        db.execSQL("DROP TABLE IF EXISTS " + CampusContract.UserEntry.TABLE_NAME);
        db.execSQL("DROP TABLE IF EXISTS " + CampusContract.CourseEntry.TABLE_NAME);
        db.execSQL("DROP TABLE IF EXISTS " + CampusContract.AnnouncementEntry.TABLE_NAME);
        db.execSQL("DROP TABLE IF EXISTS " + CampusContract.GradeEntry.TABLE_NAME);
        db.execSQL("DROP TABLE IF EXISTS " + CampusContract.MessageEntry.TABLE_NAME);
    }
}