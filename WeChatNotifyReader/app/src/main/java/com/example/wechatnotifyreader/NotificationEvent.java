package com.example.wechatnotifyreader;

final class NotificationEvent {
    final long timeMillis;
    final String title;
    final String text;

    NotificationEvent(long timeMillis, String title, String text) {
        this.timeMillis = timeMillis;
        this.title = title;
        this.text = text;
    }
}
