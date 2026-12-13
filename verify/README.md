# 真实依赖构建

需要 JDK 21、Python 3.10 或以上版本，使用 Python 标准库即可。请在项目根目录执行

```sh
python3 verify/build.py
```

Windows 安装了 Python 启动器时可用 `py -3 verify/build.py`。成功后打印 SHA-256 和文件位置，当前版本为 `build/verified/harmony380-0.9.0-alpha.19.jar`。每次构建以退出码为准，依赖下载失败不会覆盖此前的产物。

## 依赖和边界

- 脚本固定 [Mojang 版本清单](https://piston-meta.mojang.com/mc/game/version_manifest_v2.json) 中的 [1.21.1 元数据](https://piston-meta.mojang.com/v1/packages/c3450e3aea95635510c29b470bb2b720023876e5/1.21.1.json)，核验版本元数据、客户端和各 Java 依赖的 SHA-1。客户端固定为 `30c73b1c5da787909b2f73340419fdf13b9def88`。
- 从 Fabric Maven 获取 [intermediary 1.21.1 v2](https://maven.fabricmc.net/net/fabricmc/intermediary/1.21.1/)、[Tiny Remapper 0.10.4 fat](https://maven.fabricmc.net/net/fabricmc/tiny-remapper/0.10.4/)、[Loader 0.16.14](https://maven.fabricmc.net/net/fabricmc/fabric-loader/0.16.14/)、Sponge Mixin 0.15.5+mixin.0.8.7 和 [Fabric API 0.116.4+1.21.1](https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/0.116.4+1.21.1/)。构建脚本内固定了这些产物在 Maven 发布的 SHA-256 摘要，用于检查下载完整性。
- 用 `net.fabricmc.tinyremapper.Main` 将客户端类转为 `intermediary` 命名，解出 Fabric API 中的嵌套模块，显式设置编译依赖和空源码搜索目录。Java 输入仅取根模块和 `client`、`wire`、`sim`、`geometry` 的生产源码。关闭注解处理器和隐式编译，所有 `stubs` 目录均不参与。
- 仅打包 `rail380/` 下的编译结果、模组资源和 `art/models.json`。不含任何 Minecraft、Fabric 二进制或临时测试类。依赖缓存在用户目录下的 `.cache/harmony380/1.21.1`，每次复核所有文件，缓存完整后可离线执行。临时映射结果会自动删除。
- 该步骤检查真实 API 能否通过编译，包括方法的可见性、实际参数和泛型。它不启动游戏，也无法证明进服、相机和渲染行为。若使用签名占位编译的预览包，真实构建产物应替换原包后独立验证，避免同时安装两个相同 ID 的模组。

## CI

在已签出源码、装有 Python 3 和 JDK 21 的运行器执行以下三步。发布时只选择 `build/verified/*.jar`。

```sh
python3 -B verify/test_build.py
python3 verify/build.py
python3 -B verify/server_smoke.py
```

第一步完全离线，用临时 Java 样例测试下载校验逻辑、源码筛选和重复打包一致性。第二步首次构建要求可访问 Mojang、Minecraft Libraries 和 Fabric Maven。第三步从同一份 Mojang 元数据取官方服务器，按 [Fabric 专用服务端配置](https://meta.fabricmc.net/v2/versions/loader/1.21.1/0.16.14/server/json) 准备运行依赖。程序在独立临时目录中复制构建好的模组，保留 `eula=false`。

检查条件包含 Loader 能发现正确版本、启动期间没有 ERROR、JVM 实际加载服务端入口与网络类，以及服务端正常停在许可提示处。脚本不接受协议，不创建世界，不启动可供联机的服务器。服务端命令执行和乘车另有下方 GameTest；本步骤本身不检查这些功能。

## 完整回归

先按上面的步骤构建。以下三条命令分别复核完整数值试验、固定与自适应预取方案、1.21 的字节码兼容性和服务端入口。

```sh
python3 -B verify/check.py --full
python3 -B verify/compare_prefetch.py
python3 -B verify/compat.py --smoke
```

基岩端还要执行 [基岩构建和脚本测试](../bedrock/README.md)。[工作流示例](ci.example.yml) 汇总了两端的检查命令。它保存在 verify 文件夹中，默认不会启动 GitHub Actions。Java 游戏内乘车结果和服务端、网络及基岩端的测试范围见 [本版验证范围](../README.md)。

## 站内引导与碰撞

构建完成后，在仓库根目录运行。前两条用对应游戏版本的碰撞计算检查四个方向的所有路径，还会执行 TrainContact 检查车身、车门、贯通道、座椅、桌板和车顶。第三条需要 Node.js、Pillow 和 build/verified 中的 Java JAR 与基岩本地检查包，核对六条跟走路线、站台信息、门位编号和基岩贴图边界。另检查一层左侧出站口的高度和朝向、五条闸机通道的双向通行，以及旧门洞是否封闭。

```sh
python3 -B verify/voxel_walk.py
python3 -B verify/voxel_walk.py --mc 1.21
python3 -B verify/station06.py
```


使用 `python3 -B verify/tap_inventory.py` 验证 1.21.1 的药水和背包交换。加 `--mc 1.21` 可复测旧版。运行 `python3 -B art/check_traction.py` 可核对 Java 82 个、基岩旧线 76 个音源的清单、摘要、解码、时长和信号峰值，依赖见 [音效说明](../art/SOUND.md)。

## 0.9 版：真实入口、环线和乘客

在根目录先构建。GameTest 使用 Fabric 原有的单机测试入口、隔离的临时目录和内置的模拟玩家，不连接玩家账号，不读取已有存档。需要 JDK 21 和足够的磁盘与内存。默认按摘要下载并检查依赖；首次运行须能访问构建所用的官方源。游戏测试不替玩家修改许可选项。网络受限时，原版异步请求公钥可能失败，这些实验不涉及线上账号认证。

```sh
python3 -B verify/game_clearance.py
python3 -B verify/game_circuit.py build/verified/harmony380-0.9.0-alpha.19.jar
python3 -B verify/game_ticket.py build/verified/harmony380-0.9.0-alpha.19.jar
python3 -B verify/game_ticket.py build/verified/harmony380-0.9.0-alpha.19.jar --realtime --timeout 600
```

- `game_clearance.py` 检查旧三站入口 `/h380 classic a`。原 0.8.9 在箱子横向离中心 4 格、前方 18 格时也会提示受阻，并在移除后延用失败状态。这是把施工余量误作必需通行截面，以及过时的失败缓存与告警没有及时解除。现在侧面保护方块只保留，体内或受电弓区域的保护方块仍要求停车，清开后重新检查。脚本可选 `--observe old.jar`，用于自行对照早期版本。
- `game_circuit.py` 走 `/h380 demo a`。检查主站、小站、两个大弯接缝的清石、清树、侧面保护方块、侵入净空、玩家占线、移除后续行和保存读回。实际阻挡、区块未就绪、装载任务、玩家及前车间隔用不同原因提示。
- `game_ticket.py` 模拟网络注册及必要的位置输入，用真实命令、原版背包、安检区域、挂载、跳跃包、移动、选座、站台和乘降判定完成行程。无余额不能购票，重复购买不重复扣款；站立按跳跃不入座，经过过道开门，选邻近座位后关门。默认将行车时钟跳到进站前 7 刻以缩短回归。同站票另检查出发时、对面站台不下客，回到原站台才下客。
- `--realtime` 只对出发到第一次停站这一程取消快进，不预热终点。给原版任务队列留出每刻至少 50 ms 的处理窗口；其余购票、搭乘返程和环游票边界仍有场景定位及时间切换。`--ride` 用 GameTest 最高速度压测，`--starve` 故意让主线程在等待时不处理正常队列。后两种模式可能出现较多区块等待，不用于估计正常游戏帧率。可用 `--out` 指向**新建的空目录**保留测试世界、XML 报告及日志。

### 本次发布复核

| 项目 | 范围和结果 |
|---|---|
| 1.21.1，限速测试 | 桐城东到相邻小站 6,364 米，含发车前两刻共 2,059 个时刻，未跳时钟、停等 0 刻，实耗约 109.15 秒；峰值 347.63 km/h，到站后正常下车。仅代表本次测试环境。 |
| 1.21.1，压力对照 | 同段不限速运行时另等 539 刻，按 50 ms 刻间睡眠而不处理原版任务则另等 123 刻，两次均能恢复并到达。不要用这两组非正常刻速结果保证低性能设备上的速度。 |
| 全时刻表，JVM 回归 | 一圈 129,600 刻，27 × 46 = 1,242 次发车，每站 54 次，连续相邻发车相隔 2,400 刻，同站台 4,800 刻。实测无阻挡场景最小车头间距约 9,708 米。 |
| 实体检测，JVM + 游戏依赖 | 对 185,328 个玩家体积位置交叉复核，22,296 个新入侵样本均被拦下，67,392 个明确侧面样本未被误拦。另有 11,520 个方块扫掠截面对照。不是所有可能位置的数学穷举。 |
| 小站与显示 | 20 个站址 × 4 类地貌，共 505,344 个通行采样；112 帧离线渲染输入，含两端弯道与 23 站两侧。台阶、天桥、闸机、门位、候车区、轨道净空均在测试覆盖内。 |
| 限制 | 以上不是实时图形客户端、多人服务器或基岩端的全程实机验收。尚未逐站实乘一整圈。 |

### 重新生成预览

预览使用真实模组里的列车与车站几何、贴图、字形、车辆时刻和合成远景，不需要现有世界。下列示例适用于类 Unix 环境，Windows 的运行时类路径分隔符改为分号。

```sh
mod=build/verified/harmony380-0.9.0-alpha.19.jar
mkdir -p build/preview
java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 -d build/preview -cp "$mod" client/tools/PreviewFilm.java client/tools/RingPreview.java
java -Djava.awt.headless=true -Xmx640m -cp "build/preview:$mod" rail380.client.RingPreview build/preview
```
