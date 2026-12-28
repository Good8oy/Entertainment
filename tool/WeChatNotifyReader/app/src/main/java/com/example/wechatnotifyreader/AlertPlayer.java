package com.example.wechatnotifyreader;

import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.net.Uri;
import android.provider.Settings;
import android.util.Log;

import java.io.IOException;

final class AlertPlayer {
    private static final String TAG = "WechatNotifyAlert";
    private static MediaPlayer mediaPlayer;

    private AlertPlayer() {
    }

    static synchronized void start(Context context) {
        if (!AlertSettings.isAlertEnabled(context)) {
            Log.d(TAG, "Alert disabled; skip playback");
            stop();
            return;
        }

        if (isPlaying()) {
            Log.d(TAG, "Alert already playing");
            return;
        }

        Context appContext = context.getApplicationContext();
        Uri customUri = AlertSettings.getCustomAudioUri(appContext);
        if (customUri != null && startWithUri(appContext, customUri)) {
            Log.d(TAG, "Started custom alert audio: " + customUri);
            return;
        }

        Uri defaultUri = resolveDefaultAlertUri();
        if (startWithUri(appContext, defaultUri)) {
            Log.d(TAG, "Started default alert audio: " + defaultUri);
        }
    }

    private static boolean startWithUri(Context appContext, Uri uri) {
        MediaPlayer player = new MediaPlayer();
        try {
            player.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build());
            player.setDataSource(appContext, uri);
            player.setLooping(true);
            player.setOnErrorListener((mp, what, extra) -> {
                stop();
                Intent intent = new Intent(WechatNotificationListener.ACTION_WECHAT_EVENT);
                intent.setPackage(appContext.getPackageName());
                appContext.sendBroadcast(intent);
                return true;
            });
            player.prepare();
            player.start();
            mediaPlayer = player;
            return true;
        } catch (IOException | RuntimeException error) {
            Log.w(TAG, "Failed to start alert audio: " + uri, error);
            player.release();
            return false;
        }
    }

    static synchronized void stop() {
        if (mediaPlayer == null) {
            return;
        }

        try {
            if (mediaPlayer.isPlaying()) {
                mediaPlayer.stop();
            }
        } catch (IllegalStateException ignored) {
        } finally {
            mediaPlayer.release();
            mediaPlayer = null;
            Log.d(TAG, "Stopped alert audio");
        }
    }

    static synchronized boolean isPlaying() {
        try {
            return mediaPlayer != null && mediaPlayer.isPlaying();
        } catch (IllegalStateException ignored) {
            mediaPlayer = null;
            return false;
        }
    }

    private static Uri resolveDefaultAlertUri() {
        Uri alarm = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
        if (alarm != null) {
            return alarm;
        }

        Uri notification = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
        if (notification != null) {
            return notification;
        }

        return Settings.System.DEFAULT_NOTIFICATION_URI;
    }
}
