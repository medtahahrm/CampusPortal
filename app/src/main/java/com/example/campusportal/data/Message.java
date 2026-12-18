package com.example.campusportal.data;

public class Message {
    public long id;
    public String senderUsername;
    public String receiverUsername;
    public String text;
    public String type;
    public long timestamp;
    public boolean read;
    /** Nom complet de l'expéditeur (résolu à l'affichage, peut être null). */
    public String senderName;

    public Message(long id, String senderUsername, String receiverUsername, String text, String type, long timestamp) {
        this(id, senderUsername, receiverUsername, text, type, timestamp, true);
    }

    public Message(long id, String senderUsername, String receiverUsername, String text, String type,
                   long timestamp, boolean read) {
        this.id = id;
        this.senderUsername = senderUsername;
        this.receiverUsername = receiverUsername;
        this.text = text;
        this.type = type;
        this.timestamp = timestamp;
        this.read = read;
    }
}
