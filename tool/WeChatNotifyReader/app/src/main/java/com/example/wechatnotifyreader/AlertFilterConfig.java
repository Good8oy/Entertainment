package com.example.wechatnotifyreader;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

final class AlertFilterConfig {
    private static final String PREFS_NAME = "alert_filter_config";
    private static final String KEY_GROUPS = "contact_groups";
    private static final String KEY_ACTIVE_GROUP_ID = "active_group_id";
    private static final String KEY_SCHEDULE_ENABLED = "schedule_enabled";
    private static final String KEY_START_MINUTE = "schedule_start_minute";
    private static final String KEY_END_MINUTE = "schedule_end_minute";
    private static final String KEY_DAYS_MASK = "schedule_days_mask";

    static final int ALL_DAYS_MASK = 0x7F; // Bit 0 = Monday ... Bit 6 = Sunday
    private static final int DEFAULT_START_MINUTE = 22 * 60; // 22:00
    private static final int DEFAULT_END_MINUTE = 8 * 60;    // 08:00

    static final class ContactGroup {
        final String id;
        final String name;
        final List<String> contacts;

        ContactGroup(String id, String name, List<String> contacts) {
            this.id = id;
            this.name = name;
            this.contacts = contacts;
        }
    }

    static final class Decision {
        final boolean shouldAlert;
        final String reason;

        Decision(boolean shouldAlert, String reason) {
            this.shouldAlert = shouldAlert;
            this.reason = reason;
        }
    }

    private AlertFilterConfig() {
    }

    static synchronized List<ContactGroup> listGroups(Context context) {
        String raw = prefs(context).getString(KEY_GROUPS, "[]");
        List<ContactGroup> result = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(raw);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.optJSONObject(i);
                if (obj == null) {
                    continue;
                }
                String id = obj.optString("id", "");
                String name = obj.optString("name", "");
                if (id.isEmpty() || name.isEmpty()) {
                    continue;
                }
                List<String> contacts = new ArrayList<>();
                JSONArray contactsArr = obj.optJSONArray("contacts");
                if (contactsArr != null) {
                    for (int j = 0; j < contactsArr.length(); j++) {
                        String contact = contactsArr.optString(j, "").trim();
                        if (!contact.isEmpty()) {
                            contacts.add(contact);
                        }
                    }
                }
                result.add(new ContactGroup(id, name, contacts));
            }
        } catch (JSONException ignored) {
        }
        return result;
    }

    static synchronized ContactGroup getActiveGroup(Context context) {
        String activeId = getActiveGroupId(context);
        if (activeId.isEmpty()) {
            return null;
        }
        for (ContactGroup group : listGroups(context)) {
            if (group.id.equals(activeId)) {
                return group;
            }
        }
        return null;
    }

    static synchronized String getActiveGroupId(Context context) {
        return prefs(context).getString(KEY_ACTIVE_GROUP_ID, "");
    }

    static synchronized void setActiveGroupId(Context context, String groupId) {
        prefs(context).edit()
                .putString(KEY_ACTIVE_GROUP_ID, groupId == null ? "" : groupId)
                .apply();
    }

    static synchronized ContactGroup createGroup(Context context, String name) {
        String trimmed = name == null ? "" : name.trim();
        if (trimmed.isEmpty()) {
            trimmed = "未命名配置组";
        }
        List<ContactGroup> groups = listGroups(context);
        ContactGroup created = new ContactGroup(
                UUID.randomUUID().toString(),
                trimmed,
                new ArrayList<>()
        );
        groups.add(created);
        saveGroups(context, groups);
        return created;
    }

    static synchronized void renameGroup(Context context, String groupId, String newName) {
        String trimmed = newName == null ? "" : newName.trim();
        if (trimmed.isEmpty()) {
            return;
        }
        List<ContactGroup> groups = listGroups(context);
        List<ContactGroup> updated = new ArrayList<>(groups.size());
        for (ContactGroup group : groups) {
            if (group.id.equals(groupId)) {
                updated.add(new ContactGroup(group.id, trimmed, group.contacts));
            } else {
                updated.add(group);
            }
        }
        saveGroups(context, updated);
    }

    static synchronized void updateGroupContacts(
            Context context,
            String groupId,
            List<String> contacts
    ) {
        Set<String> unique = new LinkedHashSet<>();
        if (contacts != null) {
            for (String item : contacts) {
                if (item != null) {
                    String trimmed = item.trim();
                    if (!trimmed.isEmpty()) {
                        unique.add(trimmed);
                    }
                }
            }
        }
        List<ContactGroup> groups = listGroups(context);
        List<ContactGroup> updated = new ArrayList<>(groups.size());
        for (ContactGroup group : groups) {
            if (group.id.equals(groupId)) {
                updated.add(new ContactGroup(group.id, group.name, new ArrayList<>(unique)));
            } else {
                updated.add(group);
            }
        }
        saveGroups(context, updated);
    }

    static synchronized void deleteGroup(Context context, String groupId) {
        List<ContactGroup> groups = listGroups(context);
        List<ContactGroup> updated = new ArrayList<>(groups.size());
        for (ContactGroup group : groups) {
            if (!group.id.equals(groupId)) {
                updated.add(group);
            }
        }
        saveGroups(context, updated);
        if (getActiveGroupId(context).equals(groupId)) {
            setActiveGroupId(context, "");
        }
    }

    static boolean isScheduleEnabled(Context context) {
        return prefs(context).getBoolean(KEY_SCHEDULE_ENABLED, false);
    }

    static void setScheduleEnabled(Context context, boolean enabled) {
        prefs(context).edit().putBoolean(KEY_SCHEDULE_ENABLED, enabled).apply();
    }

    static int getStartMinute(Context context) {
        return prefs(context).getInt(KEY_START_MINUTE, DEFAULT_START_MINUTE);
    }

    static int getEndMinute(Context context) {
        return prefs(context).getInt(KEY_END_MINUTE, DEFAULT_END_MINUTE);
    }

    static void setScheduleRange(Context context, int startMinute, int endMinute) {
        prefs(context).edit()
                .putInt(KEY_START_MINUTE, clampMinute(startMinute))
                .putInt(KEY_END_MINUTE, clampMinute(endMinute))
                .apply();
    }

    static int getDaysMask(Context context) {
        return prefs(context).getInt(KEY_DAYS_MASK, ALL_DAYS_MASK);
    }

    static void setDaysMask(Context context, int mask) {
        prefs(context).edit().putInt(KEY_DAYS_MASK, mask & ALL_DAYS_MASK).apply();
    }

    static boolean isWithinSchedule(Context context, long nowMillis) {
        if (!isScheduleEnabled(context)) {
            return true;
        }
        int daysMask = getDaysMask(context);
        if (daysMask == 0) {
            return false;
        }

        int start = getStartMinute(context);
        int end = getEndMinute(context);

        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(nowMillis);
        int currentMinute = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE);
        int todayBit = calendarDayToBitIndex(cal.get(Calendar.DAY_OF_WEEK));

        if (start == end) {
            return (daysMask & (1 << todayBit)) != 0;
        }

        if (start < end) {
            return (daysMask & (1 << todayBit)) != 0
                    && currentMinute >= start
                    && currentMinute < end;
        }

        // Overnight window (e.g., 22:00 - 08:00)
        if (currentMinute >= start) {
            return (daysMask & (1 << todayBit)) != 0;
        }
        if (currentMinute < end) {
            int yesterdayBit = (todayBit + 6) % 7;
            return (daysMask & (1 << yesterdayBit)) != 0;
        }
        return false;
    }

    static Decision evaluate(Context context, String title, long nowMillis) {
        if (!AlertSettings.isAlertEnabled(context)) {
            return new Decision(false, "声音提醒开关已关闭");
        }

        if (!isWithinSchedule(context, nowMillis)) {
            return new Decision(false, "当前不在设定的提醒时间段内");
        }

        ContactGroup activeGroup = getActiveGroup(context);
        if (activeGroup != null) {
            if (activeGroup.contacts.isEmpty()) {
                return new Decision(false, "当前配置组「" + activeGroup.name + "」尚未选择联系人");
            }
            String safeTitle = title == null ? "" : title.trim();
            String lowerTitle = safeTitle.toLowerCase(Locale.ROOT);
            boolean matched = false;
            for (String target : activeGroup.contacts) {
                String lowerTarget = target.toLowerCase(Locale.ROOT);
                if (!lowerTarget.isEmpty()
                        && (lowerTitle.equals(lowerTarget) || lowerTitle.contains(lowerTarget))) {
                    matched = true;
                    break;
                }
            }
            if (!matched) {
                return new Decision(
                        false,
                        "发送者「" + safeTitle + "」不在配置组「" + activeGroup.name + "」中"
                );
            }
        }

        return new Decision(true, "");
    }

    static String formatMinute(int minuteOfDay) {
        int clamped = clampMinute(minuteOfDay);
        int hour = clamped / 60;
        int minute = clamped % 60;
        return String.format(Locale.US, "%02d:%02d", hour, minute);
    }

    static String formatDaysMask(int daysMask) {
        int mask = daysMask & ALL_DAYS_MASK;
        if (mask == ALL_DAYS_MASK) {
            return "每天";
        }
        if (mask == 0) {
            return "未选择星期";
        }
        if (mask == 0x1F) {
            return "工作日";
        }
        if (mask == 0x60) {
            return "周末";
        }
        String[] labels = {"周一", "周二", "周三", "周四", "周五", "周六", "周日"};
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < labels.length; i++) {
            if ((mask & (1 << i)) != 0) {
                if (sb.length() > 0) {
                    sb.append("、");
                }
                sb.append(labels[i]);
            }
        }
        return sb.toString();
    }

    private static int calendarDayToBitIndex(int calendarDayOfWeek) {
        switch (calendarDayOfWeek) {
            case Calendar.MONDAY:
                return 0;
            case Calendar.TUESDAY:
                return 1;
            case Calendar.WEDNESDAY:
                return 2;
            case Calendar.THURSDAY:
                return 3;
            case Calendar.FRIDAY:
                return 4;
            case Calendar.SATURDAY:
                return 5;
            case Calendar.SUNDAY:
            default:
                return 6;
        }
    }

    private static int clampMinute(int minute) {
        if (minute < 0) {
            return 0;
        }
        if (minute >= 24 * 60) {
            return 24 * 60 - 1;
        }
        return minute;
    }

    private static void saveGroups(Context context, List<ContactGroup> groups) {
        JSONArray array = new JSONArray();
        for (ContactGroup group : groups) {
            JSONObject obj = new JSONObject();
            try {
                obj.put("id", group.id);
                obj.put("name", group.name);
                JSONArray contactsArr = new JSONArray();
                for (String contact : group.contacts) {
                    contactsArr.put(contact);
                }
                obj.put("contacts", contactsArr);
                array.put(obj);
            } catch (JSONException ignored) {
            }
        }
        prefs(context).edit().putString(KEY_GROUPS, array.toString()).apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }
}
