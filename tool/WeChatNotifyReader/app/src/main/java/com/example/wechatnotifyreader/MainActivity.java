package com.example.wechatnotifyreader;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class MainActivity extends Activity {
    private static final String TAG = "WechatNotifyMain";
    private static final int REQUEST_PICK_AUDIO = 1001;
    private static final int MAX_RENDERED_EVENTS = 40;

    private static final class Palette {
        final boolean dark;
        final int bg;
        final int surface;
        final int surfaceVariant;
        final int outlineSubtle;
        final int outline;
        final int primary;
        final int onPrimary;
        final int tonalBg;
        final int onTonal;
        final int textPrimary;
        final int textSecondary;
        final int textMuted;
        final int successBg;
        final int successText;
        final int warnBg;
        final int warnText;
        final int infoBg;
        final int infoText;
        final int errorBg;
        final int onError;
        final int disabledBg;
        final int disabledText;
        final int rippleSurface;
        final int ripplePrimary;

        private Palette(
                boolean dark,
                String bg, String surface, String surfaceVariant,
                String outlineSubtle, String outline,
                String primary, String onPrimary,
                String tonalBg, String onTonal,
                String textPrimary, String textSecondary, String textMuted,
                String successBg, String successText,
                String warnBg, String warnText,
                String infoBg, String infoText,
                String errorBg, String onError,
                String disabledBg, String disabledText,
                String rippleSurface, String ripplePrimary
        ) {
            this.dark = dark;
            this.bg = Color.parseColor(bg);
            this.surface = Color.parseColor(surface);
            this.surfaceVariant = Color.parseColor(surfaceVariant);
            this.outlineSubtle = Color.parseColor(outlineSubtle);
            this.outline = Color.parseColor(outline);
            this.primary = Color.parseColor(primary);
            this.onPrimary = Color.parseColor(onPrimary);
            this.tonalBg = Color.parseColor(tonalBg);
            this.onTonal = Color.parseColor(onTonal);
            this.textPrimary = Color.parseColor(textPrimary);
            this.textSecondary = Color.parseColor(textSecondary);
            this.textMuted = Color.parseColor(textMuted);
            this.successBg = Color.parseColor(successBg);
            this.successText = Color.parseColor(successText);
            this.warnBg = Color.parseColor(warnBg);
            this.warnText = Color.parseColor(warnText);
            this.infoBg = Color.parseColor(infoBg);
            this.infoText = Color.parseColor(infoText);
            this.errorBg = Color.parseColor(errorBg);
            this.onError = Color.parseColor(onError);
            this.disabledBg = Color.parseColor(disabledBg);
            this.disabledText = Color.parseColor(disabledText);
            this.rippleSurface = Color.parseColor(rippleSurface);
            this.ripplePrimary = Color.parseColor(ripplePrimary);
        }

        static Palette light() {
            return new Palette(
                    false,
                    "#F8F9FA", "#FFFFFF", "#EDF2FA",
                    "#E0E3EB", "#C4C7C5",
                    "#0B57D0", "#FFFFFF",
                    "#D3E3FD", "#041E49",
                    "#1F1F1F", "#444746", "#747775",
                    "#E6F4EA", "#137333",
                    "#FEF7E0", "#B06000",
                    "#E8F0FE", "#1967D2",
                    "#D93025", "#FFFFFF",
                    "#E3E3E3", "#8E918F",
                    "#26000000", "#33FFFFFF"
            );
        }

        static Palette dark() {
            return new Palette(
                    true,
                    "#121316", "#1E1F24", "#282A30",
                    "#2E3138", "#5E6368",
                    "#A8C7FA", "#062E6F",
                    "#004A77", "#C2E7FF",
                    "#E3E3E3", "#C4C7C5", "#8E918F",
                    "#0F3D24", "#81C995",
                    "#422C00", "#FDD663",
                    "#0D3059", "#A8C7FA",
                    "#F2B8B5", "#601410",
                    "#2B2D33", "#747775",
                    "#33FFFFFF", "#26000000"
            );
        }
    }

    private Palette palette;

    private TextView themeModeChip;
    private TextView statusChipView;
    private TextView statusDescView;
    private Switch alertSwitch;
    private TextView audioView;

    private TextView filterChipView;
    private TextView filterStatusView;
    private Button editGroupContactsButton;

    private Switch scheduleSwitch;
    private TextView scheduleChipView;
    private TextView scheduleStatusView;
    private Button startTimeButton;
    private Button endTimeButton;
    private Button daysButton;

    private Button cancelAlertButton;
    private TextView recentCountView;
    private LinearLayout eventsContainer;

    private boolean refreshing;

    private final BroadcastReceiver eventReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            refresh();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        boolean dark = resolveDarkMode();
        setTheme(dark
                ? android.R.style.Theme_Material_NoActionBar
                : android.R.style.Theme_Material_Light_NoActionBar);
        super.onCreate(savedInstanceState);
        palette = dark ? Palette.dark() : Palette.light();
        applySystemBarAppearance(dark);
        setContentView(createContentView());
    }

    private boolean resolveDarkMode() {
        int mode = AlertSettings.getThemeMode(this);
        if (mode == AlertSettings.THEME_DARK) {
            return true;
        }
        if (mode == AlertSettings.THEME_LIGHT) {
            return false;
        }
        int nightMask = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return nightMask == Configuration.UI_MODE_NIGHT_YES;
    }

    private void applySystemBarAppearance(boolean dark) {
        getWindow().setBackgroundDrawable(new ColorDrawable(palette.bg));
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        View decor = getWindow().getDecorView();
        int flags = decor.getSystemUiVisibility();
        if (dark) {
            flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                flags &= ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
        } else {
            flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
        }
        decor.setSystemUiVisibility(flags);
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

    private View createContentView() {
        int horizontalPad = dp(16);
        int verticalPad = dp(16);

        ScrollView pageScroll = new ScrollView(this);
        pageScroll.setFillViewport(true);
        pageScroll.setBackgroundColor(palette.bg);
        pageScroll.setVerticalScrollBarEnabled(false);
        pageScroll.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(horizontalPad, verticalPad, horizontalPad, verticalPad);
        root.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));
        pageScroll.setOnApplyWindowInsetsListener((view, insets) -> {
            int leftInset;
            int topInset;
            int rightInset;
            int bottomInset;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                android.graphics.Insets systemBars =
                        insets.getInsets(WindowInsets.Type.systemBars());
                leftInset = systemBars.left;
                topInset = systemBars.top;
                rightInset = systemBars.right;
                bottomInset = systemBars.bottom;
            } else {
                leftInset = insets.getSystemWindowInsetLeft();
                topInset = insets.getSystemWindowInsetTop();
                rightInset = insets.getSystemWindowInsetRight();
                bottomInset = insets.getSystemWindowInsetBottom();
            }
            root.setPadding(
                    horizontalPad + leftInset,
                    verticalPad + topInset,
                    horizontalPad + rightInset,
                    verticalPad + bottomInset + dp(12)
            );
            return insets;
        });

        // --- Header (Google Large Top App Bar Style) ---
        LinearLayout headerBox = new LinearLayout(this);
        headerBox.setOrientation(LinearLayout.VERTICAL);
        headerBox.setPadding(dp(4), dp(4), dp(4), dp(14));

        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText("微信通知提醒");
        title.setTextSize(28);
        title.setTextColor(palette.textPrimary);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        title.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        titleRow.addView(title);

        themeModeChip = createPillChip("", palette.surfaceVariant, palette.textPrimary);
        themeModeChip.setPadding(dp(12), dp(6), dp(12), dp(6));
        themeModeChip.setOnClickListener(v -> showThemePickerDialog());
        titleRow.addView(themeModeChip);
        headerBox.addView(titleRow);

        LinearLayout chipRow = new LinearLayout(this);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        chipRow.setPadding(0, dp(8), 0, 0);

        statusChipView = createPillChip("", palette.successBg, palette.successText);
        chipRow.addView(statusChipView);
        headerBox.addView(chipRow);

        statusDescView = new TextView(this);
        statusDescView.setTextSize(13);
        statusDescView.setTextColor(palette.textSecondary);
        statusDescView.setPadding(0, dp(6), 0, 0);
        headerBox.addView(statusDescView);

        root.addView(headerBox);

        // --- Card 1: Audio & Permissions ---
        LinearLayout audioCard = createCard();
        audioCard.addView(createCardTitle("声音与权限"));

        alertSwitch = new Switch(this);
        alertSwitch.setText("开启声音提醒");
        alertSwitch.setTextSize(16);
        alertSwitch.setTextColor(palette.textPrimary);
        alertSwitch.setPadding(0, dp(8), 0, dp(6));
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
        audioCard.addView(alertSwitch);

        audioView = new TextView(this);
        audioView.setTextSize(13);
        audioView.setTextColor(palette.textSecondary);
        audioView.setPadding(0, 0, 0, dp(12));
        audioCard.addView(audioView);

        LinearLayout audioRow = createButtonRow();
        Button chooseAudioButton = createTonalButton("选择提醒音频");
        chooseAudioButton.setOnClickListener(v -> openAudioPicker());
        audioRow.addView(chooseAudioButton);
        audioRow.addView(createHorizontalSpacer(dp(8)));

        Button defaultAudioButton = createOutlinedButton("恢复默认音频");
        defaultAudioButton.setOnClickListener(v -> {
            AlertSettings.clearCustomAudio(this);
            Log.d(TAG, "Cleared custom alert audio");
            refresh();
        });
        audioRow.addView(defaultAudioButton);
        audioCard.addView(audioRow);

        audioCard.addView(createDivider(dp(12)));

        LinearLayout permRow = createButtonRow();
        Button permissionButton = createOutlinedButton("通知使用权");
        permissionButton.setOnClickListener(v -> openNotificationAccessSettings());
        permRow.addView(permissionButton);
        permRow.addView(createHorizontalSpacer(dp(8)));

        Button appSettingsButton = createOutlinedButton("应用设置");
        appSettingsButton.setOnClickListener(v -> openAppSettings());
        permRow.addView(appSettingsButton);
        audioCard.addView(permRow);

        root.addView(audioCard);

        // --- Card 2: Contact Filter Groups ---
        LinearLayout groupCard = createCard();
        LinearLayout groupHeaderRow = new LinearLayout(this);
        groupHeaderRow.setOrientation(LinearLayout.HORIZONTAL);
        groupHeaderRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView groupTitle = createCardTitle("提醒对象");
        groupTitle.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        groupHeaderRow.addView(groupTitle);

        filterChipView = createPillChip("全部联系人", palette.infoBg, palette.infoText);
        groupHeaderRow.addView(filterChipView);
        groupCard.addView(groupHeaderRow);

        filterStatusView = new TextView(this);
        filterStatusView.setTextSize(13);
        filterStatusView.setTextColor(palette.textSecondary);
        filterStatusView.setPadding(0, dp(8), 0, dp(12));
        groupCard.addView(filterStatusView);

        LinearLayout groupRow = createButtonRow();
        Button manageGroupsButton = createTonalButton("切换 / 管理配置组");
        manageGroupsButton.setOnClickListener(v -> showManageGroupsDialog());
        groupRow.addView(manageGroupsButton);
        groupRow.addView(createHorizontalSpacer(dp(8)));

        editGroupContactsButton = createOutlinedButton("选择提醒联系人");
        editGroupContactsButton.setOnClickListener(v -> onEditGroupContactsClicked());
        groupRow.addView(editGroupContactsButton);
        groupCard.addView(groupRow);

        root.addView(groupCard);

        // --- Card 3: Schedule ---
        LinearLayout scheduleCard = createCard();
        LinearLayout scheduleHeaderRow = new LinearLayout(this);
        scheduleHeaderRow.setOrientation(LinearLayout.HORIZONTAL);
        scheduleHeaderRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView scheduleTitle = createCardTitle("定时提醒");
        scheduleTitle.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        scheduleHeaderRow.addView(scheduleTitle);

        scheduleChipView = createPillChip("全天候", palette.surfaceVariant, palette.textSecondary);
        scheduleHeaderRow.addView(scheduleChipView);
        scheduleCard.addView(scheduleHeaderRow);

        scheduleSwitch = new Switch(this);
        scheduleSwitch.setText("仅在指定时间段开启提醒");
        scheduleSwitch.setTextSize(15);
        scheduleSwitch.setTextColor(palette.textPrimary);
        scheduleSwitch.setPadding(0, dp(8), 0, dp(4));
        scheduleSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (refreshing) {
                return;
            }
            AlertFilterConfig.setScheduleEnabled(this, isChecked);
            refresh();
        });
        scheduleCard.addView(scheduleSwitch);

        scheduleStatusView = new TextView(this);
        scheduleStatusView.setTextSize(13);
        scheduleStatusView.setTextColor(palette.textSecondary);
        scheduleStatusView.setPadding(0, 0, 0, dp(12));
        scheduleCard.addView(scheduleStatusView);

        LinearLayout scheduleRow = createButtonRow();
        startTimeButton = createSurfaceButton("开始 22:00");
        startTimeButton.setOnClickListener(v -> showTimePicker(true));
        scheduleRow.addView(startTimeButton);
        scheduleRow.addView(createHorizontalSpacer(dp(8)));

        endTimeButton = createSurfaceButton("结束 08:00");
        endTimeButton.setOnClickListener(v -> showTimePicker(false));
        scheduleRow.addView(endTimeButton);
        scheduleRow.addView(createHorizontalSpacer(dp(8)));

        daysButton = createSurfaceButton("每天");
        daysButton.setOnClickListener(v -> showDaysPickerDialog());
        scheduleRow.addView(daysButton);
        scheduleCard.addView(scheduleRow);

        root.addView(scheduleCard);

        // --- Card 4: Quick Control & Test ---
        LinearLayout controlCard = createCard();
        controlCard.addView(createCardTitle("快捷测试与控制"));

        LinearLayout controlRow = createButtonRow();
        LinearLayout.LayoutParams controlRowParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        controlRowParams.topMargin = dp(10);
        controlRow.setLayoutParams(controlRowParams);

        Button simulateButton = createPrimaryButton("模拟微信消息");
        simulateButton.setOnClickListener(v -> simulateWechatMessage());
        controlRow.addView(simulateButton);
        controlRow.addView(createHorizontalSpacer(dp(10)));

        cancelAlertButton = createOutlinedButton("取消提醒");
        cancelAlertButton.setOnClickListener(v -> {
            AlertPlayer.stop();
            refresh();
        });
        controlRow.addView(cancelAlertButton);
        controlCard.addView(controlRow);

        root.addView(controlCard);

        // --- Card 5: Recent Notifications ---
        LinearLayout recentCard = createCard();
        LinearLayout recentHeaderRow = new LinearLayout(this);
        recentHeaderRow.setOrientation(LinearLayout.HORIZONTAL);
        recentHeaderRow.setGravity(Gravity.CENTER_VERTICAL);
        recentHeaderRow.setPadding(0, 0, 0, dp(8));

        TextView recentTitle = createCardTitle("最近微信通知");
        recentTitle.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        recentHeaderRow.addView(recentTitle);

        recentCountView = createPillChip("0 条", palette.surfaceVariant, palette.textSecondary);
        recentHeaderRow.addView(recentCountView);
        recentCard.addView(recentHeaderRow);

        eventsContainer = new LinearLayout(this);
        eventsContainer.setOrientation(LinearLayout.VERTICAL);
        recentCard.addView(eventsContainer);

        root.addView(recentCard);

        pageScroll.addView(root);
        return pageScroll;
    }

    private AlertDialog.Builder createDialogBuilder() {
        int themeResId = palette.dark
                ? android.R.style.Theme_DeviceDefault_Dialog_Alert
                : android.R.style.Theme_DeviceDefault_Light_Dialog_Alert;
        return new AlertDialog.Builder(this, themeResId);
    }

    private void showThemePickerDialog() {
        String[] labels = {"跟随系统", "浅色模式", "深色模式"};
        int currentMode = AlertSettings.getThemeMode(this);
        createDialogBuilder()
                .setTitle("外观主题")
                .setSingleChoiceItems(labels, currentMode, (dialog, which) -> {
                    if (which != currentMode) {
                        AlertSettings.setThemeMode(this, which);
                        dialog.dismiss();
                        recreate();
                    } else {
                        dialog.dismiss();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private String formatThemeChipLabel() {
        int mode = AlertSettings.getThemeMode(this);
        if (mode == AlertSettings.THEME_DARK) {
            return "深色";
        }
        if (mode == AlertSettings.THEME_LIGHT) {
            return "浅色";
        }
        return "跟随系统";
    }

    private LinearLayout createCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18), dp(16), dp(18), dp(16));
        card.setBackground(createRoundedBackground(palette.surface, 24, palette.outlineSubtle, 1));
        card.setElevation(palette.dark ? 0 : dp(1));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        params.bottomMargin = dp(12);
        card.setLayoutParams(params);
        return card;
    }

    private TextView createCardTitle(String text) {
        TextView title = new TextView(this);
        title.setText(text);
        title.setTextSize(16);
        title.setTextColor(palette.textPrimary);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return title;
    }

    private TextView createPillChip(String text, int bgColor, int textColor) {
        TextView chip = new TextView(this);
        chip.setText(text);
        chip.setTextSize(12);
        chip.setTextColor(textColor);
        chip.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        chip.setPadding(dp(10), dp(4), dp(10), dp(4));
        chip.setBackground(createRoundedBackground(bgColor, 16, 0, 0));
        return chip;
    }

    private void updatePillChip(TextView chip, String text, int bgColor, int textColor) {
        chip.setText(text);
        chip.setTextColor(textColor);
        chip.setBackground(createRoundedBackground(bgColor, 16, 0, 0));
    }

    private LinearLayout createButtonRow() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));
        return row;
    }

    private View createHorizontalSpacer(int widthPx) {
        View spacer = new View(this);
        spacer.setLayoutParams(new LinearLayout.LayoutParams(widthPx, 1));
        return spacer;
    }

    private View createDivider(int verticalMarginPx) {
        View divider = new View(this);
        divider.setBackgroundColor(palette.outlineSubtle);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(1)
        );
        params.topMargin = verticalMarginPx;
        params.bottomMargin = verticalMarginPx;
        divider.setLayoutParams(params);
        return divider;
    }

    private Button createPrimaryButton(String text) {
        return createStyledButton(
                text, palette.primary, palette.onPrimary, 0, palette.ripplePrimary);
    }

    private Button createTonalButton(String text) {
        return createStyledButton(
                text, palette.tonalBg, palette.onTonal, 0, palette.rippleSurface);
    }

    private Button createOutlinedButton(String text) {
        return createStyledButton(
                text, palette.surface, palette.primary, palette.outline, palette.rippleSurface);
    }

    private Button createSurfaceButton(String text) {
        return createStyledButton(
                text, palette.surfaceVariant, palette.textPrimary, 0, palette.rippleSurface);
    }

    private Button createStyledButton(
            String text,
            int bgColor,
            int textColor,
            int strokeColor,
            int rippleColor
    ) {
        Button button = new Button(this);
        button.setText(text);
        button.setAllCaps(false);
        button.setTextSize(14);
        button.setTextColor(textColor);
        button.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        button.setStateListAnimator(null);
        button.setMinHeight(dp(42));
        button.setMinimumHeight(dp(42));
        button.setPadding(dp(12), dp(8), dp(12), dp(8));
        button.setSingleLine(true);
        button.setEllipsize(TextUtils.TruncateAt.END);
        button.setBackground(createPillRipple(bgColor, strokeColor, rippleColor));
        button.setLayoutParams(new LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f
        ));
        return button;
    }

    private void updateCancelButtonStyle(boolean playing) {
        cancelAlertButton.setEnabled(playing);
        if (playing) {
            cancelAlertButton.setText("停止响铃");
            cancelAlertButton.setTextColor(palette.onError);
            cancelAlertButton.setBackground(
                    createPillRipple(palette.errorBg, 0, palette.ripplePrimary));
        } else {
            cancelAlertButton.setText("取消提醒");
            cancelAlertButton.setTextColor(palette.disabledText);
            cancelAlertButton.setBackground(
                    createRoundedBackground(palette.disabledBg, 22, 0, 0));
        }
    }

    private Drawable createPillRipple(int bgColor, int strokeColor, int rippleColor) {
        GradientDrawable content = createRoundedBackground(
                bgColor,
                22,
                strokeColor,
                strokeColor != 0 ? 1 : 0
        );
        GradientDrawable mask = createRoundedBackground(Color.WHITE, 22, 0, 0);
        return new RippleDrawable(ColorStateList.valueOf(rippleColor), content, mask);
    }

    private GradientDrawable createRoundedBackground(
            int bgColor,
            int radiusDp,
            int strokeColor,
            int strokeDp
    ) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setCornerRadius(dp(radiusDp));
        drawable.setColor(bgColor);
        if (strokeDp > 0 && strokeColor != 0) {
            drawable.setStroke(dp(strokeDp), strokeColor);
        }
        return drawable;
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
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
        boolean scheduleEnabled = AlertFilterConfig.isScheduleEnabled(this);

        themeModeChip.setText("主题：" + formatThemeChipLabel());

        if (enabled) {
            updatePillChip(statusChipView, "● 通知监听已授权", palette.successBg, palette.successText);
            statusDescView.setText("收到微信通知时会自动保存标题与摘要，并按规则触发提醒。");
        } else {
            updatePillChip(statusChipView, "● 未授权通知使用权", palette.warnBg, palette.warnText);
            statusDescView.setText("请先在下方点击「通知使用权」，允许本应用读取通知。");
        }

        refreshing = true;
        alertSwitch.setChecked(alertEnabled);
        scheduleSwitch.setChecked(scheduleEnabled);
        refreshing = false;

        String customAudioName = AlertSettings.getCustomAudioName(this);
        audioView.setText(customAudioName == null || customAudioName.isEmpty()
                ? "当前音频：系统默认提醒音"
                : "当前音频：" + customAudioName);
        updateCancelButtonStyle(alertPlaying);

        // Contact filter summary
        AlertFilterConfig.ContactGroup activeGroup = AlertFilterConfig.getActiveGroup(this);
        if (activeGroup == null) {
            updatePillChip(filterChipView, "全部联系人", palette.infoBg, palette.infoText);
            filterStatusView.setText("不限发送者，所有微信新消息均会触发声音提醒。");
            editGroupContactsButton.setText("新建并选联系人");
        } else {
            updatePillChip(
                    filterChipView,
                    activeGroup.name + " · " + activeGroup.contacts.size() + "人",
                    palette.infoBg,
                    palette.infoText
            );
            filterStatusView.setText("仅提醒以下联系人" + formatContactPreview(activeGroup.contacts));
            editGroupContactsButton.setText("编辑组成员");
        }

        // Schedule summary
        int startMin = AlertFilterConfig.getStartMinute(this);
        int endMin = AlertFilterConfig.getEndMinute(this);
        int daysMask = AlertFilterConfig.getDaysMask(this);
        String startText = AlertFilterConfig.formatMinute(startMin);
        String endText = AlertFilterConfig.formatMinute(endMin);
        String daysText = AlertFilterConfig.formatDaysMask(daysMask);
        startTimeButton.setText("开始 " + startText);
        endTimeButton.setText("结束 " + endText);
        daysButton.setText(daysText);

        if (!scheduleEnabled) {
            updatePillChip(scheduleChipView, "全天候生效", palette.surfaceVariant, palette.textSecondary);
            scheduleStatusView.setText("未开启时段限制（已预设时段："
                    + startText + " – " + endText + "，" + daysText + "）");
        } else {
            boolean activeNow = AlertFilterConfig.isWithinSchedule(this, System.currentTimeMillis());
            if (activeNow) {
                updatePillChip(scheduleChipView, "● 当前生效中", palette.successBg, palette.successText);
            } else {
                updatePillChip(scheduleChipView, "未到提醒时段", palette.warnBg, palette.warnText);
            }
            scheduleStatusView.setText("生效时段：" + startText + " – " + endText
                    + "（" + daysText + "）");
        }

        renderEvents(EventStore.list(this));
    }

    private void renderEvents(List<NotificationEvent> events) {
        eventsContainer.removeAllViews();
        recentCountView.setText(events.size() + " 条");

        if (events.isEmpty()) {
            TextView emptyView = new TextView(this);
            emptyView.setText("暂无记录。授权后，让微信收到一条新消息或点击上方“模拟微信消息”即可测试。");
            emptyView.setTextSize(14);
            emptyView.setTextColor(palette.textMuted);
            emptyView.setPadding(0, dp(8), 0, dp(4));
            eventsContainer.addView(emptyView);
            return;
        }

        DateFormat dateFormat = DateFormat.getDateTimeInstance(
                DateFormat.SHORT,
                DateFormat.SHORT
        );
        int count = Math.min(events.size(), MAX_RENDERED_EVENTS);
        for (int i = 0; i < count; i++) {
            NotificationEvent event = events.get(i);
            if (i > 0) {
                eventsContainer.addView(createDivider(dp(8)));
            }

            LinearLayout itemLayout = new LinearLayout(this);
            itemLayout.setOrientation(LinearLayout.VERTICAL);
            itemLayout.setPadding(0, dp(2), 0, dp(2));

            LinearLayout topRow = new LinearLayout(this);
            topRow.setOrientation(LinearLayout.HORIZONTAL);
            topRow.setGravity(Gravity.CENTER_VERTICAL);

            TextView senderView = new TextView(this);
            senderView.setText(event.title.isEmpty() ? "微信通知" : event.title);
            senderView.setTextSize(15);
            senderView.setTextColor(palette.textPrimary);
            senderView.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            senderView.setSingleLine(true);
            senderView.setEllipsize(TextUtils.TruncateAt.END);
            senderView.setLayoutParams(new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            topRow.addView(senderView);

            TextView timeView = new TextView(this);
            timeView.setText(dateFormat.format(new Date(event.timeMillis)));
            timeView.setTextSize(12);
            timeView.setTextColor(palette.textMuted);
            timeView.setPadding(dp(8), 0, 0, 0);
            topRow.addView(timeView);
            itemLayout.addView(topRow);

            if (!event.text.isEmpty()) {
                TextView bodyView = new TextView(this);
                bodyView.setText(event.text);
                bodyView.setTextSize(14);
                bodyView.setTextColor(palette.textSecondary);
                bodyView.setPadding(0, dp(3), 0, 0);
                bodyView.setLineSpacing(dp(2), 1.0f);
                itemLayout.addView(bodyView);
            }

            eventsContainer.addView(itemLayout);
        }

        if (events.size() > count) {
            TextView moreHint = new TextView(this);
            moreHint.setText("仅展示最近 " + count + " 条（共保存 " + events.size() + " 条）");
            moreHint.setTextSize(12);
            moreHint.setTextColor(palette.textMuted);
            moreHint.setGravity(Gravity.CENTER_HORIZONTAL);
            moreHint.setPadding(0, dp(12), 0, dp(2));
            eventsContainer.addView(moreHint);
        }
    }

    private String formatContactPreview(List<String> contacts) {
        if (contacts == null || contacts.isEmpty()) {
            return "：暂未添加成员，请点击右侧“编辑组成员”。";
        }
        int showCount = Math.min(contacts.size(), 4);
        StringBuilder sb = new StringBuilder("：");
        for (int i = 0; i < showCount; i++) {
            if (i > 0) {
                sb.append("、");
            }
            sb.append(contacts.get(i));
        }
        if (contacts.size() > showCount) {
            sb.append(" 等 ").append(contacts.size()).append(" 人");
        }
        return sb.toString();
    }

    private void showManageGroupsDialog() {
        List<AlertFilterConfig.ContactGroup> groups = AlertFilterConfig.listGroups(this);
        String activeId = AlertFilterConfig.getActiveGroupId(this);

        CharSequence[] items = new CharSequence[groups.size() + 1];
        int checkedIndex = 0;
        items[0] = "全部联系人（不限对象）";
        for (int i = 0; i < groups.size(); i++) {
            AlertFilterConfig.ContactGroup group = groups.get(i);
            items[i + 1] = group.name + "（" + group.contacts.size() + " 人）";
            if (group.id.equals(activeId)) {
                checkedIndex = i + 1;
            }
        }

        AlertDialog.Builder builder = createDialogBuilder()
                .setTitle("切换或管理提醒配置组")
                .setSingleChoiceItems(items, checkedIndex, (dialog, which) -> {
                    if (which == 0) {
                        AlertFilterConfig.setActiveGroupId(this, "");
                    } else {
                        AlertFilterConfig.ContactGroup selected = groups.get(which - 1);
                        AlertFilterConfig.setActiveGroupId(this, selected.id);
                    }
                    refresh();
                    dialog.dismiss();
                })
                .setPositiveButton("新建配置组", (dialog, which) -> showCreateGroupDialog(true))
                .setNegativeButton("关闭", null);

        AlertFilterConfig.ContactGroup activeGroup = AlertFilterConfig.getActiveGroup(this);
        if (activeGroup != null) {
            builder.setNeutralButton("重命名/删除当前组",
                    (dialog, which) -> showGroupActionsDialog(activeGroup));
        }

        builder.show();
    }

    private void showGroupActionsDialog(AlertFilterConfig.ContactGroup group) {
        String[] actions = {"编辑成员", "重命名配置组", "删除配置组"};
        createDialogBuilder()
                .setTitle("管理配置组「" + group.name + "」")
                .setItems(actions, (dialog, which) -> {
                    if (which == 0) {
                        showContactSelectorDialog(group);
                    } else if (which == 1) {
                        showRenameGroupDialog(group);
                    } else if (which == 2) {
                        createDialogBuilder()
                                .setTitle("删除配置组")
                                .setMessage("确定删除「" + group.name + "」吗？删除后将切回全部联系人模式。")
                                .setPositiveButton("删除", (d, w) -> {
                                    AlertFilterConfig.deleteGroup(this, group.id);
                                    refresh();
                                })
                                .setNegativeButton("取消", null)
                                .show();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void showCreateGroupDialog(boolean openContactPickerAfter) {
        EditText input = createPillEditText("例如：家人、重要工作群、导师");

        createDialogBuilder()
                .setTitle("新建提醒配置组")
                .setView(wrapWithPadding(input))
                .setPositiveButton("创建", (dialog, which) -> {
                    String name = input.getText().toString().trim();
                    if (name.isEmpty()) {
                        Toast.makeText(this, "请输入配置组名称", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    AlertFilterConfig.ContactGroup created =
                            AlertFilterConfig.createGroup(this, name);
                    AlertFilterConfig.setActiveGroupId(this, created.id);
                    refresh();
                    if (openContactPickerAfter) {
                        showContactSelectorDialog(created);
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void showRenameGroupDialog(AlertFilterConfig.ContactGroup group) {
        EditText input = createPillEditText("输入新的配置组名称");
        input.setText(group.name);
        input.setSelection(group.name.length());

        createDialogBuilder()
                .setTitle("重命名配置组")
                .setView(wrapWithPadding(input))
                .setPositiveButton("保存", (dialog, which) -> {
                    String newName = input.getText().toString().trim();
                    if (newName.isEmpty()) {
                        Toast.makeText(this, "名称不能为空", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    AlertFilterConfig.renameGroup(this, group.id, newName);
                    refresh();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private EditText createPillEditText(String hint) {
        EditText input = new EditText(this);
        input.setHint(hint);
        input.setSingleLine(true);
        input.setTextSize(15);
        input.setTextColor(palette.textPrimary);
        input.setHintTextColor(palette.textMuted);
        input.setPadding(dp(16), dp(12), dp(16), dp(12));
        input.setBackground(createRoundedBackground(palette.surfaceVariant, 24, 0, 0));
        return input;
    }

    private void onEditGroupContactsClicked() {
        AlertFilterConfig.ContactGroup activeGroup = AlertFilterConfig.getActiveGroup(this);
        if (activeGroup == null) {
            showCreateGroupDialog(true);
        } else {
            showContactSelectorDialog(activeGroup);
        }
    }

    private void showContactSelectorDialog(AlertFilterConfig.ContactGroup group) {
        Set<String> selected = new LinkedHashSet<>(group.contacts);
        Set<String> candidates = new LinkedHashSet<>(group.contacts);
        candidates.addAll(EventStore.listKnownTitles(this));

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(20), dp(12), dp(20), dp(8));

        TextView selectedCountView = new TextView(this);
        selectedCountView.setTextSize(13);
        selectedCountView.setTextColor(palette.infoText);
        selectedCountView.setPadding(0, 0, 0, dp(10));
        layout.addView(selectedCountView);

        LinearLayout searchRow = createButtonRow();
        EditText searchInput = createPillEditText("搜索联系人或输入名称");
        searchInput.setLayoutParams(new LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f
        ));
        searchRow.addView(searchInput);
        searchRow.addView(createHorizontalSpacer(dp(8)));

        Button addButton = new Button(this);
        addButton.setText("添加");
        addButton.setAllCaps(false);
        addButton.setTextSize(14);
        addButton.setTextColor(palette.onTonal);
        addButton.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        addButton.setStateListAnimator(null);
        addButton.setPadding(dp(16), dp(10), dp(16), dp(10));
        addButton.setBackground(createPillRipple(palette.tonalBg, 0, palette.rippleSurface));
        searchRow.addView(addButton);
        layout.addView(searchRow);

        ScrollView listScroll = new ScrollView(this);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(300)
        );
        scrollParams.topMargin = dp(10);
        listScroll.setLayoutParams(scrollParams);

        LinearLayout checkListContainer = new LinearLayout(this);
        checkListContainer.setOrientation(LinearLayout.VERTICAL);
        listScroll.addView(checkListContainer);
        layout.addView(listScroll);

        Runnable renderList = () -> {
            String query = searchInput.getText().toString().trim().toLowerCase(Locale.ROOT);
            selectedCountView.setText("配置组「" + group.name + "」· 已选 " + selected.size() + " 人");
            checkListContainer.removeAllViews();

            int shown = 0;
            for (String candidate : candidates) {
                if (!query.isEmpty() && !candidate.toLowerCase(Locale.ROOT).contains(query)) {
                    continue;
                }
                CheckBox checkBox = new CheckBox(this);
                checkBox.setText(candidate);
                checkBox.setTextSize(15);
                checkBox.setTextColor(palette.textPrimary);
                checkBox.setChecked(selected.contains(candidate));
                checkBox.setPadding(dp(6), dp(10), dp(6), dp(10));
                checkBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
                    if (isChecked) {
                        selected.add(candidate);
                    } else {
                        selected.remove(candidate);
                    }
                    selectedCountView.setText("配置组「" + group.name
                            + "」· 已选 " + selected.size() + " 人");
                });
                checkListContainer.addView(checkBox);
                shown++;
            }

            if (shown == 0) {
                TextView empty = new TextView(this);
                empty.setText(query.isEmpty()
                        ? "暂无历史微信联系人，可在上方输入微信备注名后点击“添加”。"
                        : "未在历史记录中找到匹配项，可直接点击上方“添加”加入当前搜索词。");
                empty.setTextSize(13);
                empty.setTextColor(palette.textMuted);
                empty.setPadding(dp(4), dp(12), dp(4), dp(12));
                checkListContainer.addView(empty);
            }
        };

        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                renderList.run();
            }
        });

        addButton.setOnClickListener(v -> {
            String manualName = searchInput.getText().toString().trim();
            if (manualName.isEmpty()) {
                Toast.makeText(this, "请先输入联系人或群名称", Toast.LENGTH_SHORT).show();
                return;
            }
            candidates.add(manualName);
            selected.add(manualName);
            searchInput.setText("");
            renderList.run();
        });

        renderList.run();

        createDialogBuilder()
                .setTitle("选择提醒联系人")
                .setView(layout)
                .setPositiveButton("保存", (dialog, which) -> {
                    AlertFilterConfig.updateGroupContacts(
                            this,
                            group.id,
                            new ArrayList<>(selected)
                    );
                    refresh();
                })
                .setNeutralButton("清空已选", (dialog, which) -> {
                    AlertFilterConfig.updateGroupContacts(this, group.id, new ArrayList<>());
                    refresh();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void showTimePicker(boolean isStart) {
        int currentMinute = isStart
                ? AlertFilterConfig.getStartMinute(this)
                : AlertFilterConfig.getEndMinute(this);
        int hour = currentMinute / 60;
        int minute = currentMinute % 60;
        int themeResId = palette.dark
                ? android.R.style.Theme_DeviceDefault_Dialog_Alert
                : android.R.style.Theme_DeviceDefault_Light_Dialog_Alert;

        new TimePickerDialog(
                this,
                themeResId,
                (view, selectedHour, selectedMinute) -> {
                    int nextMinute = selectedHour * 60 + selectedMinute;
                    int start = isStart ? nextMinute : AlertFilterConfig.getStartMinute(this);
                    int end = isStart ? AlertFilterConfig.getEndMinute(this) : nextMinute;
                    AlertFilterConfig.setScheduleRange(this, start, end);
                    AlertFilterConfig.setScheduleEnabled(this, true);
                    refresh();
                },
                hour,
                minute,
                true
        ).show();
    }

    private void showDaysPickerDialog() {
        String[] labels = {"周一", "周二", "周三", "周四", "周五", "周六", "周日"};
        int currentMask = AlertFilterConfig.getDaysMask(this);
        boolean[] checked = new boolean[labels.length];
        for (int i = 0; i < labels.length; i++) {
            checked[i] = (currentMask & (1 << i)) != 0;
        }

        createDialogBuilder()
                .setTitle("选择重复星期")
                .setMultiChoiceItems(labels, checked, (dialog, which, isChecked) ->
                        checked[which] = isChecked)
                .setPositiveButton("保存", (dialog, which) -> {
                    int nextMask = 0;
                    for (int i = 0; i < checked.length; i++) {
                        if (checked[i]) {
                            nextMask |= (1 << i);
                        }
                    }
                    AlertFilterConfig.setDaysMask(this, nextMask);
                    refresh();
                })
                .setNeutralButton("全选每天", (dialog, which) -> {
                    AlertFilterConfig.setDaysMask(this, AlertFilterConfig.ALL_DAYS_MASK);
                    refresh();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private LinearLayout wrapWithPadding(View child) {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(dp(20), dp(14), dp(20), dp(6));
        container.addView(child);
        return container;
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

        if ((data.getFlags() & Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0) {
            try {
                getContentResolver().takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                );
            } catch (SecurityException error) {
                Log.w(TAG, "Persistable URI permission not granted: " + uri, error);
            }
        }

        AlertSettings.setCustomAudio(this, uri, getDisplayName(uri));
        Log.d(TAG, "Selected custom alert audio: " + uri);
        refresh();
    }

    private void simulateWechatMessage() {
        AlertFilterConfig.ContactGroup activeGroup = AlertFilterConfig.getActiveGroup(this);
        String simulatedSender = (activeGroup != null && !activeGroup.contacts.isEmpty())
                ? activeGroup.contacts.get(0)
                : "模拟联系人";
        long now = System.currentTimeMillis();
        NotificationEvent event = new NotificationEvent(
                now,
                simulatedSender,
                "这是一条用于调试提醒播放的模拟微信消息"
        );
        EventStore.add(this, event);
        AlertFilterConfig.Decision decision =
                AlertFilterConfig.evaluate(this, event.title, now);
        if (decision.shouldAlert) {
            AlertPlayer.start(this);
            Log.d(TAG, "Simulated WeChat notification triggered alert");
        } else {
            Toast.makeText(this, "未触发响铃：" + decision.reason, Toast.LENGTH_SHORT).show();
            Log.d(TAG, "Simulated WeChat notification skipped alert: " + decision.reason);
        }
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
