# 简体中文版开场 · 逐帧轮廓重绘

## 成片预览

**PUKEY GODDESS SHOT TRICK**　·　40.54 秒　·　24 帧/秒　·　立体声

https://github.com/user-attachments/assets/2286f3cf-f6d3-4321-accd-58078d66d26f

[下载 1080p 成片（160 MB）](https://github.com/Good8oy/Entertainment/raw/refs/heads/main/Video/PUKEY_GODDESS_SHOT_TRICK/media/SC_Redrawn.mp4) · [单独打开 720p 带声预览](https://github.com/user-attachments/assets/2286f3cf-f6d3-4321-accd-58078d66d26f)

<details>
<summary>展开全片无声动图（4.2 MB）</summary>

![简体中文开场重绘全片](media/SC_Preview.webp)

</details>

## 制作说明

本工程以用户提供的影片为直接描摹依据。图像、文字、演出、歌词和音乐均沿用原作表达。这里的“重绘”指程序用轮廓和色阶重新渲染，没有重新设计角色或逐张手绘。声音是参考录音的频谱重合成，保留人声及伴奏的录音特征。

## 从仓库重新渲染

下载完整的 `Video` 文件夹并进入该目录。为方便在 GitHub 保存，973 帧数据分装在 `frames/` 下的 68 个独立 ZIP 中，文件名标示起始帧号。运行 `unpack.py` 可校验压缩包并恢复 `paths/`。如果某帧在本地有改动，脚本会停止以保留改动。使用随附的声音参数即可合成音轨，渲染无需原 MP4。

使用 Python 3.13、numpy 2.3.4、opencv-python-headless 5.1.0.95 和含 libx264、AAC 的 FFmpeg 9.1，在解压后的工程目录运行。输出会替换同名结果。

```
python -m pip install numpy==2.3.4 opencv-python-headless==5.1.0.95
python unpack.py
python render.py
python sound.py
python finish.py
```

如 FFmpeg 不在系统 PATH 中，可在 render.py 和 finish.py 后面传入 ffmpeg.exe 的完整路径。

- paths 存放 0000 到 0972 共 973 个压缩轮廓文件。每一帧由亮度和两个色度分量的分级闭合多边形组成，绘制时从空画面开始按色阶依次填充。它们未按人物、道具分层。
- trace.py 内的 unpack 解码每层的通道、色阶、顶点和轮廓边界，draw 用于重绘。render.py 生成无声画面。导出 24 帧/秒的 1080p 画面，并加入少量合成颗粒。
- partials.npz 为立体声中置与侧向分量的短时频谱参数。sound.py 利用所选谱峰和相邻频点重新叠加声音。finish.py 生成带声音的 MP4。
- generate.py 和 sound.py --analyse 用于从头分析，常规渲染无需执行。前者需要 ../Opening/T_PRERENDER_OP_SC.mp4 和空的 paths 目录，后者需要由源片解码的双声道 48 kHz 小端浮点 reference.f32。
- ssim.log 是本次全片 973 帧画面的比较记录。参考原片按 BT.601 转到 BT.709 后比较，SSIM 均值 0.980776。该指标不评价声音或创作独立性。

