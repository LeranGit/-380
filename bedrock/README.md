# 基岩版开发说明

脚本使用 @minecraft/server 2.0.0。BP 是行为包，RP 是资源包。默认坐标基准为线路起始端，编组低里程端的车头朝反向，高里程端车头朝正向。折返时只变更激活方向，乘客的物理车厢与实体槽位不变。

从仓库根目录执行以下命令。需要已完成 Java 构建、JDK 21、Python 3（Pillow、Noto Sans CJK Bold 字体）、Node.js 20 以上和 npm。打包只收录资源和行为目录下的 JSON、JS 和 PNG。

```sh
python3 bedrock/tools/models.py
java -cp build/verified/harmony380-0.4.0-alpha.4.jar bedrock/tools/Export.java bedrock/BP/scripts/timetable.js
npm --prefix bedrock install --ignore-scripts
npm --prefix bedrock run typecheck
node bedrock/tools/check.mjs
python3 bedrock/tools/package.py
```

模型由 art/models.json 转换为基岩几何文件，米制坐标放大 16 倍，局部车鼻映射到模型的负 Z 轴。车头用分层方块、从曲面烘焙的三向颜色投影及独立图集。桐城东站用 tc_track、tc_hall 和 tc_square 三个固定实体，在各自锚点所在区块可用时显示。每 4 段桥面有一段带桥墩及接触网支架。线路和轨迹用 Java 控制器输出的三次 Hermite 节点重建。check.mjs 逐刻调用 Java 所构建的类作对照，另外用内存实体和区块可用性替身检验四种编组往返、等待、进度恢复、暂停及清理。

基岩端不持有 Java 版区块票。脚本先查询座位和车体目标区块，再尝试移动驾驶实体。每刻最多新增 3 个实体，常驻上限为 8 辆车、最多 30 段桥面和附近 8 个站台单元，每个站房实体占用一个桥面名额。每个站台单元长 25.5 米，使用同步属性 h380:opening 驱动车门和屏蔽门骨骼。车体属性正负号代表开启哪一侧。新建线路时先给 65 刻的待发时间，启动 go 才倒数。pave 只在明确执行时填充所选站台单元下方的空气方块。靠近车头时，尾部可能已经超过可见范围。走出加载区域的实体按 transient 规则清理，列车逻辑仍保留。此版本需要在目标设备继续验证贴图方向、乘客姿态、跨区块和移动端帧率。
