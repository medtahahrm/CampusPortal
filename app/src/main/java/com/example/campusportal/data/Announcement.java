package com.example.campusportal.data;

public class Announcement {
    public long id;
    public long courseId;
    public String courseTitle;
    public String text;
    public long timestamp;
    public String fileUri;

    public Announcement(long id, long courseId, String courseTitle, String text, long timestamp, String fileUri) {
        this.id = id;
        this.courseId = courseId;
        this.courseTitle = courseTitle;
        this.text = text;
        this.timestamp = timestamp;
        this.fileUri = fileUri;
    }
}