package com.example.campusportal.data;

public class Course {
    public long id;
    public String title;
    public String teacherName;
    public String description;
    public String fileUri;
    public String semester;

    public Course(long id, String title, String teacherName, String description, String fileUri) {
        this(id, title, teacherName, description, fileUri, null);
    }

    public Course(long id, String title, String teacherName, String description, String fileUri, String semester) {
        this.id = id;
        this.title = title;
        this.teacherName = teacherName;
        this.description = description;
        this.fileUri = fileUri;
        this.semester = semester;
    }
}
