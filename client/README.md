# 客户端渲染与离线验证

**0.9.1 的入口**：[环线场景](src/main/java/rail380/client/RailScene.java)、[滚屏](src/main/java/rail380/client/Marquee.java)、[乘客广播](../src/main/java/rail380/client/Cab.java)。[二十站预览](../docs/stations.md)、[复现方法](../verify/README.md#重新生成预览)及[音源说明](../docs/voice.md)对应当前 JAR。

下文保留早期单线和三站版的坐标、资源与实验细节，不能将其中的折返、站名或提示音理解为 23 站环线的当前行为。

## 场景

整列共用一个车鼻里程。以线路正向为坐标正向，折返时运行符号取负，沿原线路递减。第 i 节中心里程为 `s − sign × (12.75 + 25.5 × i)`，其中 i 从 0 到 7。转向架中心距使用 17.5 米，刚性车体的位置和角度由两个支点确定。两端使用相同的车头模型，尾端改为红灯。两架受电弓位于第 3、6 节，接触线高 5.582 格。四款模型都是游戏化八车编组，具体车轮造型、驾驶台及涂装由美术模型给出。

第一人称乘坐时，从摄像机相对驾驶位的纵向残差反解车鼻里程，最多迭代三次。依据实际座位选择前、后车头，投影过程始终沿线路正向。若纵向差超出 128 米，则采用同步里程。该操作只修正车体相对视角的位置，服务器仍然负责乘坐和区块加载。第三人称和旁观者使用同步时钟。

线路按 32 米分段，远处只保存段中点。绘制时剔除距离超过 288 米或视锥外的段，384 米外释放细分缓存。相邻梁段共享端点。112 米外略去轨枕等小件，车内小件只在 24 米内完整绘制，76 米外使用简化网格。用双精度世界坐标减摄影机坐标后，再转浮点顶点。每个车体长方体最多发送面向视点的三面。高架和接触网采用场景绘制，站台用临时碰撞面承托未骑乘的玩家。桥墩固定向下延伸 80 米，未探测地形，线路过高时桥墩可能悬空。每个站台单元和对应车辆共享停车姿态，门位采用相同的里程偏移。

## 接口核查

渲染走 [Fabric API 的 AFTER_ENTITIES](https://github.com/FabricMC/fabric-api/blob/1.21.1/fabric-rendering-v1/src/client/java/net/fabricmc/fabric/api/client/rendering/v1/WorldRenderEvents.java)，复用 [WorldRenderContext](https://github.com/FabricMC/fabric-api/blob/1.21.1/fabric-rendering-v1/src/client/java/net/fabricmc/fabric/api/client/rendering/v1/WorldRenderContext.java) 的相机、矩阵栈、视锥和缓冲。生产代码直接使用 1.21.1 intermediary 名称。映射来自 [Yarn 1.21.1](https://github.com/FabricMC/yarn/tree/1.21.1/mappings/net/minecraft/client/render)。

| 接口 | 生产符号 |
|---|---|
| Camera.getPos / isThirdPerson | class_4184.method_19326 / method_19333 |
| Vec3d.x / y / z | class_243.field_1352 / field_1351 / field_1350 |
| MatrixStack.peek | class_4587.method_23760 |
| Frustum.isVisible(Box) | class_4604.method_23093(class_238) |
| VertexConsumerProvider.getBuffer | class_4597.getBuffer |
| RenderLayer.getDebugQuads | class_1921.method_49042 |
| VertexConsumer.vertex(Entry, x, y, z) / color(argb) | class_4588.method_56824 / method_39415 |

## 复算

`RailSceneTest` 从正式资源读取四款模型。它检查正反向及两个驾驶位的 368 次曲线投影、视锥剔除、远距剔除、八万米长线和大世界坐标。场景顶点计数模拟最宽的视锥条件，跳过显卡上传。计时仅覆盖 CPU 生成和计数，不含游戏帧间调度、光影模组或 OpenGL。

执行 `bash client/tools/preview.sh` 可重新生成 19 秒无声演示，需要 JDK 21、FFmpeg、DejaVu Sans、Noto Sans CJK SC。三个镜头截取同一条内置弯线不同运行时段，用演示模式加减速和实际模型。离线光栅器额外绘制了田野、山峰、光照和字幕，未调用 Minecraft。镜头只用于观察车体造型与运动，不能评估真实游戏帧率、乘客网络抖动或区块加载速度。

执行 `bash client/tools/station-preview.sh` 可生成七镜头的站台和客室预览。模型中玻璃在车体之后绘制，复用同一帧的可见性结果。
