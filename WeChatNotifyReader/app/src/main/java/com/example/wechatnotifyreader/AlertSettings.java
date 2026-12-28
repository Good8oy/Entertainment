package com.example.wechatnotifyreader;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;

final class AlertSettings {
    private static final String PREFS_NAME = "alert_settings";
    private static final String KEY_ALERT_ENABLED = "alert_enabled";
    private static final String KEY_CUSTOM_AUDIO_URI = "custom_audio_uri";
    private static final String KEY_CUSTOM_AUDIO_NAME = "custom_audio_name";

    private AlertSettings() {
    }

    static boolean isAlertEnabled(Context context) {
        return prefs(context).getBoolean(KEY_ALERT_ENABLED, true);
    }

    static void setAlertEnabled(Context context, boolean enabled) {
        prefs(context).edit().putBoolean(KEY_ALERT_ENABLED, enabled).apply();
    }

    static Uri getCustomAudioUri(Context context) {
        String rawUri = prefs(context).getString(KEY_CUSTOM_AUDIO_URI, "");
        if (rawUri == null || rawUri.isEmpty()) {
            return null;
        }
        return Uri.parse(rawUri);
    }

    static String getCustomAudioName(Context context) {
        return prefs(context).getString(KEY_CUSTOM_AUDIO_NAME, "");
    }

    static void setCustomAudio(Context context, Uri uri, String displayName) {
        prefs(context).edit()
                .putString(KEY_CUSTOM_AUDIO_URI, uri.toString())
                .putString(KEY_CUSTOM_AUDIO_NAME, displayName)
                .apply();
    }

    static void clearCustomAudio(Context context) {
        prefs(context).edit()
                .remove(KEY_CUSTOM_AUDIO_URI)
                .remove(KEY_CUSTOM_AUDIO_NAME)
                .apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }
}
