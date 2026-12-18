package com.example.campusportal.data;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public class Grade {

    /** "15" pour 15.0, "15,5" pour 15.5 (format français, 2 décimales max). */
    public static String formatScore(double score) {
        return new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.FRANCE)).format(score);
    }

    public long id;
    public String studentUsername;
    public String studentName;
    public long courseId;
    public String courseTitle;
    public String examName;
    public double score;
    public String date;

    public Grade(long id, String studentUsername, String studentName, long courseId,
                 String courseTitle, String examName, double score, String date) {
        this.id = id;
        this.studentUsername = studentUsername;
        this.studentName = studentName;
        this.courseId = courseId;
        this.courseTitle = courseTitle;
        this.examName = examName;
        this.score = score;
        this.date = date;
    }
}