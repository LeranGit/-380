# Harmony380 0.9 · 可公开分发的原创列车音效

此包的 **82 个 Ogg** 都由同目录的 `public_rail_audio.py` 从数学信号合成。没有录音输入，没有实车视频采样，没有 Google 译音，没有云端语音、真实播音员、声音克隆或需要另行分发的声音模型。A/B/C/D 是游戏中的四种音色设计，不声称复刻了对应真实车型的开关频率或牵引曲线。

**音频许可：CC0 1.0 Universal。** 此声明仅适用于下面公开名单中的此次新生成 Ogg，不适用于旧私有发行包、来源未明的历史同名文件、源码的其他部分或任何第三方录音。生成器依赖的 Python、NumPy、SciPy、Java、FFmpeg/libvorbis 不打入音频交付件，生成器也不读取这些软件的示例音频。

许可全文：https://creativecommons.org/publicdomain/zero/1.0/legalcode

## 名单、事件和时序

| 文件名和事件（均不带扩展名，域名 `harmony380`） | 数量 | 时长、用途 |
|---|---:|---|
| `motor_[abcd]_[in\|out]_00` 至 `07` | 64 | 4.23 秒，每 4 秒开始一段，重叠 0.23 秒 |
| `rolling_[in\|out]_0` 至 `2` | 6 | 4.23 秒，三段轮播，只留滚动及风气流 |
| `door_open`, `door_close` | 2 | 0.65 秒，舱门滑轨/密封条摩擦 |
| `closing`, `gate_alarm`, `gate_pass`, `issued` | 4 | 0.915、0.125、0.265、0.310 秒 |
| `pa_sc`, `pa_tc`, `pa_aq`, `pa_smoke` | 4 | 保持 7 秒音轨接口，提示音主体约头 1.5 秒，后续留白供字幕 |
| `brake_in`, `brake_out` | 2 | 4.23 秒，可选新增低速制动与卸压声；旧 Java 无此事件 |

A 用低而柔和的双层升调；B 的两次音色过渡更明显；C 的并行双音与拍频更显著；D 的调制有更粗的电机纹理。室内高频衰减，带短反射；站外保留齿轮和宽带走行质感。所有相邻启动片共享连续波形，片间包络互补。按 6 倍时间缩放的普通环线 6,364 m 区间，电机淡出由速度驱动，约 23.241 秒抵达 200 km/h 时电机已归零，余下约 9 秒仍是连续过渡，最后接滚动循环。

`motor_*_08…25.ogg` 不在公开名单内。若在旧版基础上打包，不要仅覆盖前八段就全目录打包；请只打包重新生成的 82 项，把旧端的历史包单独留存。可用 `--events` 的输出代替旧 `sounds.json` 的相关条目；若合并其他自主素材，必须单独检查其来源。调用方应将启动段上限改为 8，旧长直线建议按速度映射新片段或衰减至走行，而不是 32 秒后无条件停止电机。制动音不能循环触发，宜在已明显减速且约低速 20–35 km/h 时每车次/区间触发一次，仅在需要该效果时注册。

## 旧线提示旋律的字幕（非 0.9.1 广播）

本页只描述 82 段基础音效。下表四种旋律是基础音库保留的旧接口；当前 Java 乘车选句已改用[单独的 807 段双语语音](../docs/voice.md)，不依靠这四段旋律报动态站名。

| 事件 | 字幕中文 | English |
|---|---|---|
| `pa_sc` | 下一站，舒城东。 | Next station: Shucheng East. |
| `pa_tc` | 下一站，桐城东。 | Next station: Tongcheng East. |
| `pa_aq` | 下一站，安庆西。 | Next station: Anqing West. |
| 三个报站音任一，可按站号轮换 | 下一站：{站名}。 | Next station: {station}. |
| `pa_smoke` | 本次列车全列禁烟。 | Smoking is prohibited throughout the train. |
| `closing`（可选字幕） | 车门即将关闭，请勿靠近。 | Doors closing. Please stand clear. |

## 复现

在项目根目录运行。需要 Python 3、NumPy、SciPy、JDK 21、带 libvorbis 的 FFmpeg。默认两个编码进程，同一段由单线程编码；不要求录音、网络、外部 Python 模型或管理员权限。默认只写你指定的暂存目录，可用以下事件清单和 SHA-256 清单做公开包筛选和验证：

```sh
python3 -B art/public_rail_audio.py /tmp/h380-release-sounds \
  --manifest /tmp/h380-release-audio.json \
  --events /tmp/h380-release-events.json
```

落盘为单声道 Vorbis：牵引、走行、播报和刹车为 24 kHz；亚秒门/闸机为 44.1 kHz。配置默认主线 6,364 m / 350 km/h；换气象、建筑、站名或随机世界种子不会改变音轨，不读取 Minecraft 世界。随机数种子固定，FFmpeg 采用 bitexact 模式；要逐字节比较时应沿用相同编码器版本和环境。
