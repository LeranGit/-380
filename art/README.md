# 站景与声音资源

**Java 0.9.2** 的沿线建筑由 [LocalStation](../src/main/java/rail380/app/LocalStation.java) 和各站空间生成器在游戏内构造。[站景图鉴](../docs/stations.md)不是概念图。候车厅的主题画和站区小幅风景图均由仓库中的 Java 绘图代码构造，不依赖外部图片或纹理包。可在单独的干净源码副本根目录复现；这两条命令会重写该副本的同名 PNG。

```sh
java -Djava.awt.headless=true art/StationArt.java
java -Djava.awt.headless=true art/StationAlbum.java
```

输出位于 `src/main/resources/assets/harmony380/textures/`，分别为 `station_ink.png` 和 `station_plates.png`。直接使用提交的资源构建时无需重画。车站字形与声音有各自的许可说明，不把某一项的许可扩大到整个项目。当前版本沿用 0.9.1 的[离线中英文广播](../docs/voice.md)，另见[音效清单](SOUND.md)和[字形说明](../src/main/resources/HARMONY380-NOTICES.txt)。

>
> **Java 0.9 说明**：新增的小站由 LocalStation 直接生成，弯道使用 Circuit.Path，动态站名字形见 loop_labels.py（Noto Sans CJK，SIL OFL）。现版声音与旧实验完全分开，参见 [SOUND.md](SOUND.md)。构建模组不需要重新生成模型或声音。下文保留早期三站线资源的制作说明，不能据此判断当前线路、操作或音源。

# 模型构建

车厢之间的滑动门、传感器、车号、走廊内衬和过渡踏板由 Java 端 RailScene 与基岩端 bedrock/tools/models.py 分别生成。静态模型导出只包含基础车体。

运行目录为仓库根目录。使用 Python 3、Pillow、NumPy、Noto Sans CJK Bold、DejaVu Sans Bold 和 JDK 21。可用 H380_FONT 指定 Noto 字体文件。

```sh
python3 art/build.py
cp art/models.json src/main/resources/assets/harmony380/models.json
python3 art/upholstery.py
python3 art/cabin.py
python3 art/passenger_info.py
python3 art/station.py
python3 art/terminal.py
python3 art/track.py
python3 art/nose.py
python3 art/check.py
python3 bedrock/tools/models.py
python3 art/preview.py
mkdir -p build
python3 art/export.py build/TongchengEast-380.glb
python3 art/inspect_scene.py build/TongchengEast-380.glb build/TongchengEast-3D.html
bash client/tools/tour.sh
bash client/tools/track-film.sh
bash client/tools/station06.sh
bash client/tools/exit061.sh
```

四条视频命令需要 FFmpeg 与 x264。exit061.sh 读取 0.6.1 的 JAR，station06.sh 保留 0.6 的历史镜头。预览和视频复用 Java 客户端的几何提交路径，经离线光栅化输出。GLB 只导出静态的桐城东站与一列 380A。脚本无须原始实车照片。

## 车体

1 格对应 1 米，车体中心为原点，车头朝局部 +Z。art/models.json 包含四种车的客室、转向架、车身和操纵台。每个元素是 `[x0,y0,z0,x1,y1,z1,"rrggbb"]`。头车保留 549 个长方体，另加曲面外壳。中间车 893 个，受电弓车 923 个。车间距 25.5 米，地板 1.11 米，驾驶眼位为 (0, 2.55, 4.4)。

nose.py 按系列指定纵剖面控制点。对宽度、顶部、肩线、底端和超椭圆指数进行三次插值，近景用更密的横截面和标记。灯组、前窗、雨刷和题字投影至外壳。车钩罩以分缝与椭球端盖表现。曲面为实车照片约束下的造型近似，未使用厂家 CAD 数据。玻璃外观与驾驶员视角分别绘制。车内小件在 24 米外简化，车头 39 米外切换低细节曲面。基岩资源由 bedrock/tools/models.py 从共同数据重建。

## 桐城东

terminal.py 调用 forecourt.py、facade.py、hall.py 和 levels.py 组织站前广场、外立面、室内与高架底部。egress.py 将两座站台的下行楼梯接到一层左侧出口。station.py 负责站台组件和屏蔽门，wayfinding.py 生成站名、电子屏、地面文字和门位。Java 从压缩资源读取可见范围、颜色、标识和碰撞标记，按 20 格网格分组做视锥剔除。所有标识均由离线字形烘焙生成。车厢和站台的参考照片见[实车与实站参考](../docs/references.md)。

重新生成查看器的 41 张后备图需要 Python Playwright 和 Chromium。运行 `python3 art/preview_scene.py build/TongchengEast-380.glb build/TongchengEast-3D.html`。仅重新打包时使用上方的 inspect_scene.py 即可。


## 车内近景

两端从同一份 `cabin.txt` 与 `textures/cabin.png` 读取饮水柜、车窗内衬、座号、地面和显示器。普通车增加 200 个局部件，头车 119 个，每个客室端部有 66 个共用件，另按车号放置饮水柜（37 件）或洗面台（36 件）。饮水机置于各连接处靠大车号一端，朝向固定，不随终点换端反转。每台采用凹入式接水槽和独立出水嘴。车头与中间车的座套纹理和背面桌板由 `upholstery.py` 生成。两份脚本都不需要下载参考照片。

参考 [Wpcpey 的港铁 CRH380A 饮水机照片](https://commons.wikimedia.org/wiki/File:MTR_CRH380A_Train_dispenser_201710.jpg) 和 [中车四方的客室照片](https://www.crrcgc.cc/sfgf/2013-12/05/article_6DE3945F7E2B4887A2D46B0618286261.html)。可见式样用于绘制，机位数量、每排间距、尺寸和操作方式按模组的走道和玩法安排。

## 出站通道广告屏

`python3 -B art/terminal.py` 同时生成通道结构、`posters.txt` 和 `textures/posters.png`。九段屏幕沿两侧墙面铺设，在楼梯口、转角和闸机旁留出通行空间。八幅海报由 `art/posters.py` 绘制，商品名称用于游戏场景。安装 Noto Serif CJK Bold 可得到随包海报中的宋体标题，缺少时使用正文黑体。生成基岩版模型后，可用 `python3 -B verify/posters.py` 校验 70 块屏幕的位置、朝向和三站贴图。

## 0.8.6 客室与出站通道

座椅靠背图仅保留织物和网兜，桌板单独建模。Java 的 Tray 使用预计算的 13 个姿态，基岩版以同步属性驱动锁扣与桌板。车内屏使用同一份 passenger_info.png。上方 64 行是 0 到 380 的速度画面，下方 4 行是可以连续横移的中英文字带。基岩版用独立的渲染控制器改变显示窗位置。

terminal.py 同步生成海报图集和坐标，九段灯箱沿出站地道布置。用 verify/posters.py 检查连续性与两端纹理坐标。
