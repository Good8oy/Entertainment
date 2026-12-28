package com.example.wechatnotifyreader;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.Cursor;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Log;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import java.text.DateFormat;
import java.util.Date;
import java.util.List;

public final class MainActivity extends Activity {
    private static final String TAG = "WechatNotifyMain";
    private static final int REQUEST_PICK_AUDIO = 1001;

    private TextView statusView;
    private TextView listView;
    private Button cancelAlertButton;
    private Switch alertSwitch;
    private TextView audioView;
    private boolean refreshing;

    private final BroadcastReceiver eventReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            refresh();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(createContentView());
    }

    @Override
    protected void onResume() {
        super.onResume();
        registerEventReceiver();
        refresh();
    }

    @Override
    protected void onPause() {
        super.onPause();
        unregisterReceiver(eventReceiver);
    }

    private LinearLayout createContentView() {
        int padding = dp(20);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(padding, padding, padding, padding);
        root.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        TextView title = new TextView(this);
        title.setText("微信通知提醒");
        title.setTextSize(24);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(title);

        statusView = new TextView(this);
        statusView.setTextSize(15);
        statusView.setPadding(0, dp(12), 0, dp(12));
        root.addView(statusView);

        Button permissionButton = new Button(this);
        permissionButton.setText("打开通知使用权设置");
        permissionButton.setAllCaps(false);
        permissionButton.setOnClickListener(v -> openNotificationAccessSettings());
        root.addView(permissionButton);

        Button appSettingsButton = new Button(this);
        appSettingsButton.setText("打开本应用设置");
        appSettingsButton.setAllCaps(false);
        appSettingsButton.setOnClickListener(v -> openAppSettings());
        root.addView(appSettingsButton);

        alertSwitch = new Switch(this);
        alertSwitch.setText("开启声音提醒");
        alertSwitch.setPadding(0, dp(12), 0, dp(4));
        alertSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (refreshing) {
                return;
            }
            AlertSettings.setAlertEnabled(this, isChecked);
            if (!isChecked) {
                AlertPlayer.stop();
            }
            refresh();
        });
        root.addView(alertSwitch);

        Button chooseAudioButton = new Button(this);
        chooseAudioButton.setText("选择提醒音频");
        chooseAudioButton.setAllCaps(false);
        chooseAudioButton.setOnClickListener(v -> openAudioPicker());
        root.addView(chooseAudioButton);

        Button defaultAudioButton = new Button(this);
        defaultAudioButton.setText("使用系统默认音频");
        defaultAudioButton.setAllCaps(false);
        defaultAudioButton.setOnClickListener(v -> {
            AlertSettings.clearCustomAudio(this);
            Log.d(TAG, "Cleared custom alert audio");
            refresh();
        });
        root.addView(defaultAudioButton);

        audioView = new TextView(this);
        audioView.setTextSize(14);
        audioView.setPadding(0, dp(4), 0, dp(8));
        root.addView(audioView);

        Button simulateButton = new Button(this);
        simulateButton.setText("模拟微信消息");
        simulateButton.setAllCaps(false);
        simulateButton.setOnClickListener(v -> simulateWechatMessage());
        root.addView(simulateButton);

        cancelAlertButton = new Button(this);
        cancelAlertButton.setText("取消提醒");
        cancelAlertButton.setAllCaps(false);
        cancelAlertButton.setOnClickListener(v -> {
            AlertPlayer.stop();
            refresh();
        });
        root.addView(cancelAlertButton);

        TextView recentTitle = new TextView(this);
        recentTitle.setText("最近读取到的微信通知");
        recentTitle.setTextSize(18);
        recentTitle.setTypeface(Typeface.DEFAULT_BOLD);
        recentTitle.setPadding(0, dp(20), 0, dp(8));
        root.addView(recentTitle);

        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        scrollView.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1
        ));

        listView = new TextView(this);
        listView.setTextSize(15);
        listView.setLineSpacing(dp(2), 1.0f);
        listView.setGravity(Gravity.START);
        scrollView.addView(listView);
        root.addView(scrollView);

        return root;
    }

    private void registerEventReceiver() {
        IntentFilter filter = new IntentFilter(WechatNotificationListener.ACTION_WECHAT_EVENT);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(eventReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(eventReceiver, filter);
        }
    }

    private void refresh() {
        boolean enabled = isNotificationListenerEnabled();
        boolean alertPlaying = AlertPlayer.isPlaying();
        boolean alertEnabled = AlertSettings.isAlertEnabled(this);
        statusView.setText(enabled
                ? "状态：已授权。收到微信通知时会在本机保存标题和摘要。"
                : "状态：未授权。请在系统设置中允许本应用读取通知。");

        refreshing = true;
        alertSwitch.setChecked(alertEnabled);
        refreshing = false;

        String customAudioName = AlertSettings.getCustomAudioName(this);
        audioView.setText(customAudioName == null || customAudioName.isEmpty()
                ? "提醒音频：系统默认音频"
                : "提醒音频：" + customAudioName);
        cancelAlertButton.setEnabled(alertPlaying);

        List<NotificationEvent> events = EventStore.list(this);
        if (events.isEmpty()) {
            listView.setText("暂无记录。授权后，让微信收到一条新消息通知即可测试。");
            return;
        }

        DateFormat dateFormat = DateFormat.getDateTimeInstance(
                DateFormat.SHORT,
                DateFormat.MEDIUM
        );
        StringBuilder builder = new StringBuilder();
        for (NotificationEvent event : events) {
            builder.append(dateFormat.format(new Date(event.timeMillis))).append('\n');
            if (!event.title.isEmpty()) {
                builder.append(event.title).append('\n');
            }
            if (!event.text.isEmpty()) {
                builder.append(event.text).append('\n');
            }
            builder.append('\n');
        }

        listView.setText(builder.toString().trim());
    }

    private boolean isNotificationListenerEnabled() {
        String enabledListeners = Settings.Secure.getString(
                getContentResolver(),
                "enabled_notification_listeners"
        );
        if (TextUtils.isEmpty(enabledListeners)) {
            return false;
        }

        String[] flattenedNames = enabledListeners.split(":");
        for (String flattenedName : flattenedNames) {
            ComponentName componentName = ComponentName.unflattenFromString(flattenedName);
            if (componentName != null && getPackageName().equals(componentName.getPackageName())) {
                return true;
            }
        }
        return false;
    }

    private void openAudioPicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("audio/*");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        intent.addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(intent, REQUEST_PICK_AUDIO);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_PICK_AUDIO || resultCode != RESULT_OK || data == null) {
            return;
        }

        Uri uri = data.getData();
        if (uri == null) {
            return;
        }

        int flags = data.getFlags() & Intent.FLAG_GRANT_READ_URI_PERMISSION;
        if (flags != 0) {
            getContentResolver().takePersistableUriPermission(uri, flags);
        }

        AlertSettings.setCustomAudio(this, uri, getDisplayName(uri));
        Log.d(TAG, "Selected custom alert audio: " + uri);
        refresh();
    }

    private void simulateWechatMessage() {
        NotificationEvent event = new NotificationEvent(
                System.currentTimeMillis(),
                "模拟联系人",
                "这是一条用于调试提醒播放的模拟微信消息"
        );
        EventStore.add(this, event);
        AlertPlayer.start(this);
        Log.d(TAG, "Simulated WeChat notification");
        refresh();
    }

    private String getDisplayName(Uri uri) {
        try (Cursor cursor = getContentResolver().query(
                uri,
                new String[]{OpenableColumns.DISPLAY_NAME},
                null,
                null,
                null
        )) {
            if (cursor != null && cursor.moveToFirst()) {
                int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (nameIndex >= 0) {
                    String displayName = cursor.getString(nameIndex);
                    if (displayName != null && !displayName.isEmpty()) {
                        return displayName;
                    }
                }
            }
        } catch (RuntimeException ignored) {
        }

        String fallback = uri.getLastPathSegment();
        return fallback == null || fallback.isEmpty() ? "自定义音频" : fallback;
    }

    private void openNotificationAccessSettings() {
        startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
    }

    private void openAppSettings() {
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        intent.setData(Uri.parse("package:" + getPackageName()));
        startActivity(intent);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
