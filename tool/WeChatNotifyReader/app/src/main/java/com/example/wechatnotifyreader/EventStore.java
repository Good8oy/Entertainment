package com.example.wechatnotifyreader;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

final class EventStore {
    private static final String PREFS_NAME = "wechat_notification_events";
    private static final String KEY_EVENTS = "events";
    private static final int MAX_EVENTS = 100;

    private EventStore() {
    }

    static synchronized void add(Context context, NotificationEvent event) {
        JSONArray events = readArray(context);
        JSONArray next = new JSONArray();
        next.put(toJson(event));

        int copyCount = Math.min(events.length(), MAX_EVENTS - 1);
        for (int i = 0; i < copyCount; i++) {
            next.put(events.optJSONObject(i));
        }

        prefs(context).edit().putString(KEY_EVENTS, next.toString()).apply();
    }

    static synchronized List<NotificationEvent> list(Context context) {
        JSONArray events = readArray(context);
        List<NotificationEvent> result = new ArrayList<>();

        for (int i = 0; i < events.length(); i++) {
            JSONObject item = events.optJSONObject(i);
            if (item == null) {
                continue;
            }
            result.add(new NotificationEvent(
                    item.optLong("timeMillis"),
                    item.optString("title"),
                    item.optString("text")
            ));
        }

        return result;
    }

    static synchronized List<String> listKnownTitles(Context context) {
        List<NotificationEvent> events = list(context);
        Set<String> titles = new LinkedHashSet<>();
        for (NotificationEvent event : events) {
            if (event.title == null) {
                continue;
            }
            String title = event.title.trim();
            if (title.isEmpty() || "模拟联系人".equals(title)) {
                continue;
            }
            titles.add(title);
        }
        return new ArrayList<>(titles);
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    private static JSONArray readArray(Context context) {
        String raw = prefs(context).getString(KEY_EVENTS, "[]");
        try {
            return new JSONArray(raw);
        } catch (JSONException ignored) {
            return new JSONArray();
        }
    }

    private static JSONObject toJson(NotificationEvent event) {
        JSONObject item = new JSONObject();
        try {
            item.put("timeMillis", event.timeMillis);
            item.put("title", event.title);
            item.put("text", event.text);
        } catch (JSONException ignored) {
        }
        return item;
    }
}
