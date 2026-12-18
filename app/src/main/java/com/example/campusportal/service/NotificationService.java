package com.example.campusportal.service;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;

/** Service démarré par l'enseignant après une publication : affiche une notification puis s'arrête. */
public class NotificationService extends Service {

    public static final String EXTRA_TITLE = "title";
    public static final String EXTRA_MESSAGE = "message";

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String title = intent != null && intent.getStringExtra(EXTRA_TITLE) != null
                ? intent.getStringExtra(EXTRA_TITLE) : getString(com.example.campusportal.R.string.app_name);
        String message = intent != null && intent.getStringExtra(EXTRA_MESSAGE) != null
                ? intent.getStringExtra(EXTRA_MESSAGE) : "";

        Notifier.show(this, Notifier.CHANNEL_UPDATES, (int) (System.currentTimeMillis() & 0x7fffffff), title, message);

        stopSelf(startId);
        return START_NOT_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
