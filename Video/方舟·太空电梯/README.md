# 方舟 · 太空电梯

[下载 1440p 成片](Nantianmen_v2/Nantianmen_v2_1440p.mp4) · [Blender 工程](Cinema.blend)

![片尾画面](Nantianmen_v2/preview.jpg)

影片长约 106 秒，2560 × 1440，24 fps。视频通过 Git LFS 管理。克隆仓库后执行 `git lfs pull` 获取完整视频。

## 打开工程

使用 Blender 5.3 打开 Cinema.blend，将 mix.wav 保持在同一目录。三维场景由 Blender 渲染，片尾、调色和声音在外部合成。参考片来自《流浪地球 2》，保留了原片音轨和片尾题字。新增题字为“南天门计划·中国”。

## 制作与校验

以下命令在本目录运行。环境为 Windows、Blender 5.3、OptiX、Python 3、NumPy、FFmpeg、FFprobe 和 .NET Framework 4.x。运行片尾脚本还需华文中宋。

```powershell
python Nantianmen_v2/check.py
```

修改片尾时先生成最后 185 帧。编辑 titles.py 的 drawtext 文字，运行后生成 Revised_1440p.mp4。

```powershell
blender -b Cinema.blend -P gpu.py -s 2365 -e 2549 -a
& "$env:WINDIR\Microsoft.NET\Framework64\v4.0.30319\csc.exe" /nologo /platform:x64 /optimize+ /out:Detail.exe Detail.cs
python Nantianmen_v2/titles.py
python Nantianmen_v2/check.py
```

全片从 Cinema.blend 重新渲染时预留约 70 GB。以下步骤输出基础视频。片尾脚本默认沿用已发布版本前 2364 帧及音轨。

```powershell
python queue.py blender
blender -b Cinema.blend -P project.py
python process.py
python encode.py
```

main.py 和几何、灯光、摄影机脚本保留了从早期模型搭建场景的过程，需要未收录的 Ascent_HD.blend。直接从 Cinema.blend 渲染无需旧模型。仓库未收录原片、1080p 成片和逐帧缓存。
