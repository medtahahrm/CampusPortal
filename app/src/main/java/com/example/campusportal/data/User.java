package com.example.campusportal.data;

public class User {
    public long id;
    public String username;
    public String role;
    public String fullName;
    public String semester;

    public User(long id, String username, String role, String fullName, String semester) {
        this.id = id;
        this.username = username;
        this.role = role;
        this.fullName = fullName;
        this.semester = semester;
    }
}