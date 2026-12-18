package com.example.campusportal.data;

/** Un devoir à rendre. */
public class Assignment {
    public long id;
    public long courseId;
    public String courseTitle;
    public String title;
    public String description;
    public long dueAt;
    /** Vue étudiant : l'étudiant connecté l'a marqué comme rendu. */
    public boolean done;
    /** Vue enseignant : nombre d'étudiants qui l'ont rendu. */
    public int doneCount;

    public Assignment(long id, long courseId, String courseTitle, String title, String description, long dueAt) {
        this.id = id;
        this.courseId = courseId;
        this.courseTitle = courseTitle;
        this.title = title;
        this.description = description;
        this.dueAt = dueAt;
    }

    public boolean isOverdue() {
        return !done && dueAt < System.currentTimeMillis();
    }
}
