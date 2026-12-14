# 车内广播与滚屏

[回首页](../README.md)　·　[基础音效](../art/SOUND.md)　·　[站名与图鉴](stations.md)　·　[工程验收](../verify/README.md)

**本版 JAR 内置完整的离线广播**。不接麦克风，不读系统语音，不需要联网、密钥或额外的资源包。以下三段直接取自发布 JAR，均为 Ogg Vorbis 单声道。

[试听 · 下一站青石麓](line091/next_191.ogg)　·　[试听 · 全列禁烟](line091/safety.ogg)　·　[试听 · 即将到达青石麓](line091/near_191.ogg)

| 中文 | 英文提示 | 英文站名 |
|---|---|---|
| ![下一站](line091/next.png) | ![Next station](line091/english.png) | ![Qingshilu](line091/pinyin.png) |
| ![禁烟](line091/smoke.png) | ![到达](line091/near.png) | ![仅显示时速](line091/speed.png) |

## 何时响，何时不响

本例以青石麓为目的站。每段音频按**提示音 → 中文 → 英文**合为一条流，避免低帧率下重复排队。游戏以列车本段的行驶时钟计时，下面的秒数按每秒 20 刻计算，不是现实时间计时器。

| 触发 | 双语文案 | 音频 |
|---|---|---|
| 开车后 80 刻，约 4 秒 | 下一站 青石麓 / Next station Qingshilu | `pa.next_191` |
| 开车后 400 刻，约 20 秒 | 本次列车全列禁烟 / Smoking is prohibited throughout the train | `pa.safety` |
| 到站前 480 刻，约 24 秒 | 即将到达 青石麓 / Arriving at Qingshilu | `pa.near_191` |
| 其余行驶时间 | 实时时速 | **无时速语音**。牵引声和走行声仍按车辆状态播放。 |
| 站停 | 本站 / Now at | 无额外重复口播。 |

一个提示窗口占 170 刻，中文和英文分段平移，在完整短语处停留。滚屏和车内双语文字同时取自同一个站名索引；车站号与音库编号不同。声音只发给当前乘车客户端。同一时刻的数据包重复到达、同一段内换座或停车等待，均不会反复触发；离车后停止播放。进入某一提示已经超过 20 刻，不追播过期内容。过短的自建单线区间容不下的提示会省略。两端大弯前后站名虽然相同，但使用的是不同的行车区间。

**听不到时**，确认自己的客户端加载的是 `harmony380 0.9.1-alpha.20`，处于客车乘坐状态，未暂停，游戏主音量不为零，资源包未替换本模组的 `sounds.json`。看不到全句时可查聊天栏的“列车广播”文字。对照试听样本可以区分本机播放问题和资源本身的读音。

## 名称和音源

- 三个固定主站，加 20 个前缀 × 4 类地貌 × 5 个尾字，共 [403 组中英文名称](../src/main/resources/assets/harmony380/pa.tsv)。每组各有“下一站”和“即将到达”两段，另有一段禁烟提示，共 **807 段**。专名在英文句子中保留汉语读法，主站方向字译作 East / West。台词、提示旋律、读音表与编排为本项目制作，与历史视频采样无关。
- 语音采用 [hexgrad/Kokoro-82M-v1.1-zh](https://huggingface.co/hexgrad/Kokoro-82M-v1.1-zh) 的[固定 ONNX 版本](https://huggingface.co/onnx-community/Kokoro-82M-v1.1-zh-ONNX/tree/6cc0f0d2ebe369a68b0df87c2b65c1af8c0ac3e3)。模型卡标示 Apache-2.0，并说明中文专业训练数据由 LongMaoData 授予模型团队使用。只混合 `zf_001`、`zf_008`、`zf_019` 三组中文风格向量，不使用车上广播原录音、旧版视频音轨或真人仿声素材。
- 游戏包和仓库不附模型、风格向量、第三方播音录音或系统字体文件。模型许可不代表对其全部输出作统一的 CC0 声明。**只有[基础音效清单](../art/PUBLIC_SOUND.md)列出的 82 段**适用该清单的 CC0 声明，单独的广播音库不在其中。本说明不替整个代码仓库或历史版本授予新的许可。
- 站名和滚屏字形取自 Noto Sans CJK SC Bold 2.004，标注和 SIL OFL 1.1 见[JAR 内的声明](../src/main/resources/HARMONY380-NOTICES.txt)。

## 复现与检查

**编译不需要重做语音。** [构建器](../verify/build.py)核验 [预告和禁烟音库](../art/pa-next.zip)、[到站音库](../art/pa-near.zip)的文件集合、大小、每段 SHA-256、[清单](../art/pa-manifest.json)与站名表，最后生成流式声音事件并展开到 `assets/harmony380/sounds/announcement/`。若只改代码，直接运行：

```sh
python3 -B verify/build.py
python3 -B verify/check_pa.py build/verified/harmony380-0.9.1-alpha.20.jar
```

第二条命令从成品复核 82 + 807 个文件和全部事件映射，再调用 **Minecraft 1.21.1 自带的 JOrbis 解码器**逐条解码 807 段。实际合计 77,984,211 个单声道 16 kHz 样本，每段 5.3903–6.8268 秒，最大样本幅度 20,238 / 32,768，最长连续低电平约 0.458 秒。解码成功、文本匹配和播放触发正确**不能替代逐句人工试听**；合成声的专名、连读及多音字仍可能有偏差。

### 只在修改发音时重新生成

以仓库根目录为工作目录。示例环境：Python 3，`onnxruntime==1.22.0`、`numpy==2.3.5`、`scipy==1.17.0`、`Pillow==13.0.0`，FFmpeg 7.1.6（带 libvorbis），Noto Sans CJK Bold 字库，CPU 推理。不同平台的编码器、数值库、线程实现或字库可能改变重新合成文件的字节；需要重现 JAR 时务必保留与源码一起提交的音库。

1. 从上面的固定 ONNX 仓库版本取 `onnx/model.onnx`、`tokenizer.json`、`voices/zf_001.bin`、`voices/zf_008.bin`、`voices/zf_019.bin`，将五个文件按文件名平放在仓库外的同一目录。模型与向量各自的 SHA-256 固定在 [pa_voice.py](../art/pa_voice.py) 开头。
2. 给生成器一个**全新缓存目录**和一个独立输出目录。它先按读音表在完整句中合成中文，再依音素帧定位站名边界，避免直接按静音长度切掉首音。改变脚本、语速或发音表后勿混用旧缓存。
3. `--limit 3` 只适合试音。确认后去掉限制生成完整 807 段。先比较名称、读音、抽听和摘要，再把输出目录中的 `pa-next.zip`、`pa-near.zip` 与 `pa-manifest.json` 一起换入 `art/`。用上面的命令重新构建、验证，最后按[游戏测试](../verify/README.md)核对车内时序。

```sh
python3 -B art/pa_voice.py /path/to/model-files /path/to/new-cache /path/to/out
# 仅当站名或字形改变时需要这两步。H380_FONT 可指向 NotoSansCJK-Bold.ttc。
python3 -B art/loop_labels.py
python3 -B art/pa_led.py
```

代码入口：[站名索引](../src/main/java/rail380/app/Circuit.java) · [区间和事件去重](../src/main/java/rail380/app/PassengerInfo.java) · [客户端播放](../src/main/java/rail380/client/Cab.java) · [滚屏字形裁剪](../client/src/main/java/rail380/client/Marquee.java) · [JAR 声学校验](../verify/AcousticProbe.java)
