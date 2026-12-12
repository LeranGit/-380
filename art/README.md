# 模型构建

![车头对照](preview.png)

运行目录为仓库根目录。使用 Python 3、Pillow、NumPy、Noto Sans CJK Bold、DejaVu Sans Bold 和 JDK 21。可用 H380_FONT 指定 Noto 字体文件。

```sh
python3 art/build.py
python3 art/station.py
python3 art/terminal.py
python3 art/track.py
python3 art/nose.py
python3 art/check.py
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

1 格对应 1 米，车体中心为原点，车头朝局部 +Z。art/models.json 包含四种车的客室、转向架、车身和操纵台。每个元素是 `[x0,y0,z0,x1,y1,z1,"rrggbb"]`。头车保留 547 个长方体，另加曲面外壳。中间车 905 个，受电弓车 935 个。车间距 25.5 米，地板 1.11 米，驾驶眼位为 (0, 2.55, 4.4)。

nose.py 按系列指定纵剖面控制点。对宽度、顶部、肩线、底端和超椭圆指数进行三次插值，近景用更密的横截面和标记。灯组、前窗、雨刷和题字投影至外壳。车钩罩以分缝与椭球端盖表现。曲面为实车照片约束下的造型近似，未使用厂家 CAD 数据。玻璃外观与驾驶员视角分别绘制。车内小件在 24 米外简化，车头 39 米外切换低细节曲面。基岩资源由 bedrock/tools/models.py 从共同数据重建。

## 桐城东

terminal.py 调用 forecourt.py、facade.py、hall.py 和 levels.py 组织站前广场、外立面、室内与高架底部。egress.py 将两座站台的下行楼梯接到一层左侧出口。station.py 负责站台组件和屏蔽门，wayfinding.py 生成站名、电子屏、地面文字和门位。Java 从压缩资源读取可见范围、颜色、标识和碰撞标记，按 20 格网格分组做视锥剔除。所有标识均由离线字形烘焙生成。近似尺寸、资料出处和验证过程见[桐城东站记录](../docs/tongcheng-061.md)。

重新生成查看器的 41 张后备图需要 Python Playwright 和 Chromium。运行 `python3 art/preview_scene.py build/TongchengEast-380.glb build/TongchengEast-3D.html`。仅重新打包时使用上方的 inspect_scene.py 即可。
