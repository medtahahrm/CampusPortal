package com.example.campusportal.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Reçoit l'annonce interne "nouveau contenu publié" et prévient l'écran abonné
 * (ex. mise à jour de la pastille des messages non lus).
 */
public class CampusUpdateReceiver extends BroadcastReceiver {

    public static final String ACTION_NEW_CONTENT = "com.example.campusportal.ACTION_NEW_CONTENT";
    public static final String EXTRA_TYPE = "type";

    public interface OnUpdateListener {
        void onUpdate(String type);
    }

    private final OnUpdateListener listener;

    public CampusUpdateReceiver(OnUpdateListener listener) {
        this.listener = listener;
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        if (listener != null) listener.onUpdate(intent.getStringExtra(EXTRA_TYPE));
    }
}
