# 舒城东站房与步行动线

`Terminal.at(0,true)` 返回独立舒城东站房。环线和经典三站线共用这个站房；单线旧示范和其他主站仍载入 `Terminal.EAST`。本设计不是实景复刻。既有高架落客路、低位公交/停车广场、两侧扶梯、安检、连廊、升降机及站台位置不变。

站房改为青石配折茶叶檐和琉璃天窗。上层有朝轨道的观车廊，沿廊还可到阅览区与茶山庭；过检前可到问路休息区和地方旧影廊，过检后另有长桌、苗园、旧图、长候车带。桐城东/安庆西替换候车厅两层最外一排座为四种可步入休息角，保留中央与横向行走线。家具可物理接近；这不表示家具已经接入互动按钮、交易或 NPC 行为。

## 复现

`python3 -B art/terminal.py` 生成两座资产；`python3 -B art/loop_labels.py` 补齐站房标牌字形。可用 `python3 -B art/export.py shucheng.glb --shucheng` 生成静态展示模型，不能替代实机。

- `python3 -B verify/shucheng/check.py paths.tsv` 从打包使用的二进制读取碰撞，检查广场到车站的双侧人行路线、安检、候车区、站台、两层电梯门前的净空与实体、近轨屏蔽门开闭和字形覆盖。
- 用 Java 21 与真实 1.21.1 intermediary/Fabric 依赖一起编译 `verify/VoxelWalk.java`、`verify/shucheng/VoxelShucheng.java`，再运行 `java -cp <编译输出、模组、游戏及依赖> VoxelShucheng paths.tsv`。调用实装 `Platform.shapes` 加载环线，使用游戏实际 `VoxelShape` 运算，在四朝向、两端模拟推进。它不模拟列车上下客、联机状态、地形或鼠标键盘。
