# Entertainment

三个可以独立使用的小工具。点击工具名查看使用步骤，或直接打开对应的源码目录。

| 工具 | 运行环境 | 用途 | 源码 |
| --- | --- | --- | --- |
| [微信通知提醒](#微信通知提醒) | Android 8.0 及以上 | 收到微信通知后循环播放自选音频，直到手动取消 | [WeChatNotifyReader](tool/WeChatNotifyReader/) |
| [Bilibili 乱序播放](#bilibili-乱序播放) | Chrome、Edge | 在分 P、合集、番剧或播单中随机播放下一条 | [bilibili-shuffle](tool/plugins/bilibili-shuffle/) |
| [Codex 窗口切换](#codex-窗口切换) | Windows、PowerShell、Codex 桌面端 | 打开 Bilibili，按需或定时切回 Codex | [codex-bilibili-focus](tool/plugins/codex-bilibili-focus/) |

手机用户可直接下载 APK。使用浏览器扩展或 Windows 脚本时，请先[下载仓库 ZIP](https://github.com/Good8oy/Entertainment/archive/refs/heads/main.zip) 并解压，或用 Git 克隆仓库。以下路径均从包含 `tool/` 的仓库根目录算起。

## 微信通知提醒

1. 在手机上下载并安装 [调试版 APK](tool/WeChatNotifyReader/WeChatNotifyReader-debug.apk?raw=true)。也可以用 Android Studio 打开 `tool/WeChatNotifyReader`，等待 Gradle 同步完成后运行 `app`。
2. 打开应用，点击「打开通知使用权设置」，在系统设置中启用「微信通知提醒服务」。
3. 返回应用，开启声音提醒。使用默认铃声，或点击「选择提醒音频」指定本地文件。
4. 点击「模拟微信消息」试听，再点击「取消提醒」停止播放。关闭声音提醒后，可再次模拟消息，确认只新增记录而不响铃。

**模拟消息只测试应用内流程。** 要验证通知权限，请让微信收到一条会出现在系统通知栏的新消息，再查看应用记录。应用只读取微信通知公开的文字，不读取聊天历史。若微信隐藏了消息内容，应用也无法显示原文。最近 100 条记录保存在本机。

## Bilibili 乱序播放

1. 在 Chrome 地址栏输入 `chrome://extensions`，或在 Edge 输入 `edge://extensions`。
2. 开启「开发者模式」，点击「加载已解压的扩展程序」，选择 `tool/plugins/bilibili-shuffle`，即包含 `manifest.json` 的目录。
3. 打开有多个条目的 Bilibili 播放页，点击浏览器工具栏中的扩展图标，开启乱序播放。
4. 在页面右下角查看识别出的列表。可以手动随机跳转，也可以等当前视频播完后自动切换。扩展会尽量避免在同一轮中重复播放。

在扩展弹窗里收起或隐藏右下角面板不会停止乱序播放。要恢复原来的播放方式，请关闭乱序开关。

## Codex 窗口切换

先打开 Codex 桌面端，在仓库根目录打开 PowerShell。运行以下命令，浏览器会打开 Bilibili，10 秒后脚本会尝试把 Codex 窗口切回前台：

```powershell
.\tool\plugins\codex-bilibili-focus\scripts\Invoke-BilibiliBreak.ps1 -ReturnDelaySeconds 10
```

把 `10` 改成需要等待的秒数。不传这个参数时，脚本只打开网页，不会自动切回。也可以分两次执行：

```powershell
# 开始休息时打开 Bilibili
.\tool\plugins\codex-bilibili-focus\scripts\Open-BilibiliBreak.ps1

# 需要返回时切回 Codex
.\tool\plugins\codex-bilibili-focus\scripts\Focus-Codex.ps1
```

**定时器不检测任务是否完成。** 若希望在任务开始时打开网页、最终回复前切回窗口，请让 Codex 在该任务中按 [技能说明](tool/plugins/codex-bilibili-focus/skills/bilibili-focus/SKILL.md) 调用两个脚本。仅下载仓库不会让所有对话自动执行此流程。
