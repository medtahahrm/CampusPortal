# Campus Portal

A campus management app for Android, written in Java. Students, teachers and administrators each get their own space to handle courses, grades, assignments, attendance and messages. All data is stored on the device in SQLite, so the app runs without a server.

The interface is in French.

<p>
  <img src="docs/screenshots/03_student_home.png" width="200" alt="Student home screen with average and attendance">
  <img src="docs/screenshots/08_student_grades.png" width="200" alt="Student grades">
  <img src="docs/screenshots/14_teacher_stats.png" width="200" alt="Course statistics for teachers">
  <img src="docs/screenshots/20_admin_dark.png" width="200" alt="Administration screen in dark theme">
</p>

## Features

**Students**
- Home screen with the next class, overall average, attendance rate, upcoming assignments and latest announcements
- Grades by course, with a simulator that shows the average needed to reach a target
- Transcript export to PDF ([sample](docs/sample_transcript.pdf))
- Weekly timetable, with export of classes and deadlines to the phone's calendar
- Assignments with a reminder 24 hours before the deadline
- Messages with teachers, including read receipts

**Teachers**
- Publish courses and announcements, with file attachments, and assignments
- Enter grades and see course statistics: average, minimum, maximum, pass rate and distribution
- Take attendance from the timetable
- Student profiles with grades, attendance and direct messages

**Administrators**
- Create, search and delete accounts, and reset passwords

**Everyone**
- Light, dark or system theme
- Optional lock with fingerprint or device code

## Documentation

- [Technical report](docs/CampusPortal_Report.pdf) (PDF)
- [Presentation](docs/CampusPortal_Presentation.pptx) (PowerPoint)
- Diagrams: [architecture](docs/diagrams/architecture.png), [screens by role](docs/diagrams/screens.png), [database](docs/diagrams/database.png), [login](docs/diagrams/login_flow.png), [publishing](docs/diagrams/publish_flow.png)

![Main parts of the app](docs/diagrams/architecture.png)

## Security

- Passwords are hashed with PBKDF2 and a random salt for each account
- After 5 failed logins the account is locked for 30 seconds, then longer after each new failure, up to 15 minutes
- The content provider is private to the app, and PDFs are shared through `FileProvider`
- Backups are disabled

## Getting started

You need Android Studio with Android SDK 34. The app runs on Android 7.0 (API 24) or later.

1. Clone the repository and open the folder in Android Studio.
2. Wait for the Gradle sync to finish.
3. Run the `app` configuration on an emulator or a phone.

To build from the command line:

```
./gradlew assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/`.

### Demo accounts

The database is filled with sample data on first launch. For each account, the password is the same as the username.

| Username | Role |
|---|---|
| `student1` | Student, semester 5 |
| `student2` | Student, semester 3 |
| `teacher1` | Teacher |
| `admin` | Administrator |

## Project structure

Everything is under `app/src/main/java/com/example/campusportal/`.

| Package | Contents |
|---|---|
| `data` | SQLite database and migrations, content provider, repository, models and list adapters |
| `student` | Student screens |
| `teacher` | Teacher screens |
| `admin` | Account management |
| `timetable` | Timetable, attendance and calendar export |
| `messaging` | Conversations |
| `export` | PDF transcript |
| `security` | App lock and login protection |
| `service` | Notifications and assignment reminders |
| `ui` | Custom charts, animations and shared UI helpers |

## Built with

Java 8, XML layouts, Material Components, RecyclerView, SQLite, AndroidX Biometric and SplashScreen. The charts are custom views, with no charting library.

## More screenshots

<p>
  <img src="docs/screenshots/09_simulator.png" width="200" alt="Grade target simulator">
  <img src="docs/screenshots/07_student_assignments.png" width="200" alt="Assignments">
  <img src="docs/screenshots/13_attendance_sheet.png" width="200" alt="Attendance sheet">
  <img src="docs/screenshots/11_conversation.png" width="200" alt="Conversation">
</p>
