package com.example.wechatnotifyreader;

import android.app.Notification;
import android.content.Intent;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.util.Log;

public final class WechatNotificationListener extends NotificationListenerService {
    private static final String TAG = "WechatNotifyListener";
    static final String WECHAT_PACKAGE = "com.tencent.mm";
    static final String ACTION_WECHAT_EVENT =
            "com.example.wechatnotifyreader.ACTION_WECHAT_EVENT";
    private static final long DUPLICATE_WINDOW_MS = 2000L;

    private String lastSignature = "";
    private long lastPostTime = 0L;

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (sbn == null || !WECHAT_PACKAGE.equals(sbn.getPackageName())) {
            return;
        }

        Notification notification = sbn.getNotification();
        if (notification == null || notification.extras == null) {
            return;
        }

        if ((notification.flags & Notification.FLAG_ONGOING_EVENT) != 0
                || (notification.flags & Notification.FLAG_GROUP_SUMMARY) != 0) {
            return;
        }

        NotificationEvent event = extractEvent(notification.extras, sbn.getPostTime());
        if (event.title.isEmpty() && event.text.isEmpty()) {
            return;
        }

        if (isDuplicate(event)) {
            return;
        }

        EventStore.add(this, event);
        Log.d(TAG, "Captured WeChat notification title=" + event.title + ", text=" + event.text);
        AlertFilterConfig.Decision decision = AlertFilterConfig.evaluate(
                this,
                event.title,
                event.timeMillis
        );
        if (decision.shouldAlert) {
            AlertPlayer.start(this);
        } else {
            Log.d(TAG, "Skip alert: " + decision.reason);
        }

        Intent intent = new Intent(ACTION_WECHAT_EVENT);
        intent.setPackage(getPackageName());
        sendBroadcast(intent);
    }

    private synchronized boolean isDuplicate(NotificationEvent event) {
        String signature = event.title + "\n" + event.text;
        long delta = Math.abs(event.timeMillis - lastPostTime);
        if (signature.equals(lastSignature) && delta <= DUPLICATE_WINDOW_MS) {
            return true;
        }
        lastSignature = signature;
        lastPostTime = event.timeMillis;
        return false;
    }

    private static NotificationEvent extractEvent(Bundle extras, long postTime) {
        String title = clean(extras.getCharSequence(Notification.EXTRA_TITLE));
        String text = clean(extras.getCharSequence(Notification.EXTRA_TEXT));
        String bigText = clean(extras.getCharSequence(Notification.EXTRA_BIG_TEXT));
        String subText = clean(extras.getCharSequence(Notification.EXTRA_SUB_TEXT));

        String body = !bigText.isEmpty() ? bigText : text;
        if (!subText.isEmpty() && !body.contains(subText)) {
            body = body.isEmpty() ? subText : body + " " + subText;
        }

        return new NotificationEvent(postTime, title, body);
    }

    private static String clean(CharSequence value) {
        if (value == null) {
            return "";
        }
        return value.toString()
                .replace('\n', ' ')
                .replace('\r', ' ')
                .trim();
    }
}
