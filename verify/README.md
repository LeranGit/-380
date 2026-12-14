# Java 0.9.2 · 构建、验收与复现

[玩家首页](../README.md)　·　[乘车与命令](../docs/guide.md)　·　[站苑图鉴](../docs/stations.md)　·　[音源](../docs/voice.md)

## 离线导出（不需要编译）

下载完整源码并解压后，在项目根目录运行 `python3 -B verify/download.py`（Windows：`py -3 verify/download.py`）。只用 Python 3.10+ 标准库，不联网。输出为 `build/exported/harmony380-0.9.2-alpha.21.jar`，若目标已有不同内容则拒绝覆盖。也可打开[下载助手 ZIP](../downloads/Harmony380-0.9.2-alpha.21-Download.zip)里的 HTML，在离线选项中选本仓库 `art/` 下的 `pa-next.zip` 和 `pa-near.zip`，不需要把素材装进游戏。

### 下载助手如何复核

- 同一版本只维护一份广播素材。两组普通 ZIP 可单独解压试听，浏览器与 Python 读取它们的原始已压缩音频字节。下载助手内置其余 JAR 内容和固定排布表，不执行下载内容，也无需第三方库或重新压缩。线上模式只请求本项目[固定提交](https://github.com/LeranGit/-380/commit/b03fd195f23a1d9b5f6e67c44e7e2e9a6535ee66)的两个公开资源，禁止重定向，不发送登录信息。
- [页面源码](download.html)与[封装工具](download.py)均可审阅。分别校验音库大小和 SHA-256，再验完整 JAR 的文件长度与 SHA-256。建议将得出的指纹另与 [SHA256SUMS](../downloads/SHA256SUMS) 比较。它是内容一致性检查，不代表外部签名。
- 普通测试用下方 `verify/build.py` 独立重编，再用 `verify/release.py` 与导出结果逐字节比较。维护者需在确认源码、音库摘要和发行 JAR 摘要后用 `python3 -B verify/download.py --freeze` 重新生成 ZIP，核对新助手摘要再单独登记。`--freeze` 不发布文件、不改动已登记的摘要。

## 真实依赖构建

需要 JDK 21、Python 3.10 或以上版本，使用 Python 标准库即可。请在项目根目录执行

```sh
python3 verify/build.py
```

Windows 安装了 Python 启动器时可用 `py -3 verify/build.py`。成功后打印 SHA-256 和文件位置，当前版本为 `build/verified/harmony380-0.9.2-alpha.21.jar`。每次构建以退出码为准，依赖下载失败不会覆盖此前的产物。

## 依赖和边界

- 脚本固定 [Mojang 版本清单](https://piston-meta.mojang.com/mc/game/version_manifest_v2.json) 中的 [1.21.1 元数据](https://piston-meta.mojang.com/v1/packages/c3450e3aea95635510c29b470bb2b720023876e5/1.21.1.json)，核验版本元数据、客户端和各 Java 依赖的 SHA-1。客户端固定为 `30c73b1c5da787909b2f73340419fdf13b9def88`。
- 从 Fabric Maven 获取 [intermediary 1.21.1 v2](https://maven.fabricmc.net/net/fabricmc/intermediary/1.21.1/)、[Tiny Remapper 0.10.4 fat](https://maven.fabricmc.net/net/fabricmc/tiny-remapper/0.10.4/)、[Loader 0.16.14](https://maven.fabricmc.net/net/fabricmc/fabric-loader/0.16.14/)、Sponge Mixin 0.15.5+mixin.0.8.7 和 [Fabric API 0.116.4+1.21.1](https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/0.116.4+1.21.1/)。构建脚本内固定了这些产物在 Maven 发布的 SHA-256 摘要，用于检查下载完整性。
- 用 `net.fabricmc.tinyremapper.Main` 将客户端类转为 `intermediary` 命名，解出 Fabric API 中的嵌套模块，显式设置编译依赖和空源码搜索目录。Java 输入仅取根模块和 `client`、`wire`、`sim`、`geometry` 的生产源码。关闭注解处理器和隐式编译，所有 `stubs` 目录均不参与。
- 仅打包 `rail380/` 下的编译结果、模组资源、`art/models.json` 和经逐项摘要验证后展开的离线广播。不含任何 Minecraft、Fabric 二进制或临时测试类。依赖缓存在用户目录下的 `.cache/harmony380/1.21.1`，每次复核所有文件，缓存完整后可离线执行。临时映射结果会自动删除。
- 该步骤检查真实 API 能否通过编译，包括方法的可见性、实际参数和泛型。它不启动游戏，也无法证明进服、相机和渲染行为。若使用签名占位编译的预览包，真实构建产物应替换原包后独立验证，避免同时安装两个相同 ID 的模组。

## CI

在已签出源码、装有 Python 3 和 JDK 21 的运行器执行以下三步。发布时只选择 `build/verified/*.jar`。

```sh
python3 -B verify/test_build.py
python3 verify/build.py
python3 -B verify/server_smoke.py
```

第一步完全离线，用临时 Java 样例测试下载校验逻辑、源码筛选、广播清单校验、拒绝未列出的音轨和重复打包一致性。第二步首次构建要求可访问 Mojang、Minecraft Libraries 和 Fabric Maven。第三步从同一份 Mojang 元数据取官方服务器，按 [Fabric 专用服务端配置](https://meta.fabricmc.net/v2/versions/loader/1.21.1/0.16.14/server/json) 准备运行依赖。程序在独立临时目录中复制构建好的模组，保留 `eula=false`。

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


使用 `python3 -B verify/tap_inventory.py` 验证 1.21.1 的药水和背包交换。加 `--mc 1.21` 可复测旧版。运行 `python3 -B art/check_traction.py` 可核对 Java 82 个基础音效、基岩旧线 76 个音源的清单、摘要、解码、时长和信号峰值，依赖见 [音效说明](../art/SOUND.md)。

## 0.9 版：真实入口、环线和乘客

在根目录先构建。GameTest 使用 Fabric 原有的单机测试入口、隔离的临时目录和内置的模拟玩家，不连接玩家账号，不读取已有存档。需要 JDK 21 和足够的磁盘与内存。默认按摘要下载并检查依赖；首次运行须能访问构建所用的官方源。游戏测试不替玩家修改许可选项。网络受限时，原版异步请求公钥可能失败，这些实验不涉及线上账号认证。

```sh
python3 -B verify/game_clearance.py
python3 -B verify/game_circuit.py build/verified/harmony380-0.9.2-alpha.21.jar
python3 -B verify/game_ticket.py build/verified/harmony380-0.9.2-alpha.21.jar
python3 -B verify/game_ticket.py build/verified/harmony380-0.9.2-alpha.21.jar --realtime --timeout 600
```

- `game_clearance.py` 检查旧三站入口 `/h380 classic a`。原 0.8.9 在箱子横向离中心 4 格、前方 18 格时也会提示受阻，并在移除后延用失败状态。这是把施工余量误作必需通行截面，以及过时的失败缓存与告警没有及时解除。现在侧面保护方块只保留，体内或受电弓区域的保护方块仍要求停车，清开后重新检查。脚本可选 `--observe old.jar`，用于自行对照早期版本。
- `game_circuit.py` 走 `/h380 demo a`。检查主站、小站、两个大弯接缝的清石、清树、侧面保护方块、侵入净空、玩家占线、移除后续行和保存读回。实际阻挡、区块未就绪、装载任务、玩家及前车间隔用不同原因提示。
- `game_ticket.py` 模拟网络注册及必要的位置输入，用真实命令、原版背包、安检区域、挂载、跳跃包、移动、选座、站台和乘降判定完成行程。无余额不能购票，重复购买不重复扣款；站立按跳跃不入座，经过过道开门，选邻近座位后关门。默认将行车时钟跳到进站前 7 刻以缩短回归。同站票另检查出发时、对面站台不下客，回到原站台才下客。
- `--realtime` 只对出发到第一次停站这一程取消快进，不预热终点。给原版任务队列留出每刻至少 50 ms 的处理窗口；其余购票、搭乘返程和环游票边界仍有场景定位及时间切换。`--ride` 用 GameTest 最高速度压测，`--starve` 故意让主线程在等待时不处理正常队列。后两种模式可能出现较多区块等待，不用于估计正常游戏帧率。可用 `--out` 指向**新建的空目录**保留测试世界、XML 报告及日志。

## 本版复核

本轮验收直接使用 `harmony380-0.9.2-alpha.21.jar`，不是把开发目录的几份源码拼到探针里。SHA-256 为 `05f724d8a540dd2d65c8b165f106e3979f987af3839d9a3e1970f6700b7a3e1b`。校验值证明字节一致，**不等同于发行者数字签名**。

| 项目 | 范围和结果 |
|---|---|
| Fabric 1.21.1，Loader 0.16.14，API 0.116.4 | 桐城东至青石畈。按上限 20 TPS，含发车前两刻推进 2,059 刻，未发生等待，实耗约 105.23 秒，峰值 347.63 km/h。下车后重新买票、验票，能反向登车。 |
| Fabric 1.21.1，Loader 0.20.0，API 0.116.19 | 桐城东至青石田，推进 2,059 刻，未发生等待，实耗约 106.27 秒。两组站名因本次随机量不同，都在第 80、400、1577 刻给出下一站、禁烟、接近目的站三条提示，无时速口播。 |
| 检票与线路 | 两套环境分别跑了 `district`、`ticket --realtime`、`circuit`。有票 / 无票、同坐标不同楼层、地下厅与街面定位、过检后乘车、新站液体施工范围内外和停工、双端大弯、受阻再放行、存读档。旧三站另测 `classic a`。 |
| 二十站，布局和地形 | 20 站 × 4 类地貌，共 80 个布局；2,650–5,790 个部件，1,065,720 个几何通行采样，每个布局另核车体净空和 28 个门位。另有 320 个极限高度布局、320 组非整数原点与方向的施工检查，覆盖未加载、失败重试、台阶、高檐、受保护方块及边界外保留。 |
| Mojang 碰撞求解 | 20 站 × 4 地貌 × 4 朝向 × 客户端/服务端碰撞路径，5,760 条生产层路径，4,294,056 次 VoxelShape 移动，最大升降 0.483600 格，1,280 次关门阻挡和 1,280 次开门通过。不是对每个点位的穷举。 |
| 游戏内站区 | 每套环境实测 20 站、163,815 次模拟玩家原生 Entity.move；20 处实心屏障均挡住，20 站独立互动可选、可离开，最大被测布局为 5,780 件。核对 23 站名、每座新站的导览、厅内与站前落点及开挖边界。 |
| 全时刻表，JVM | 一圈 129,600 刻，27 × 46 = 1,242 次发车，单站 54 次，连续相邻发车相隔 2,400 刻，同站台 4,800 刻。无阻挡场景最小车头间距约 9,708 米。 |
| 车体与玩家 | 185,328 个玩家体积位置，22,296 个新入侵样本全部拦下，67,392 个明确侧面样本未误拦。另有 11,520 个方块扫掠截面对照。 |
| 车厢显示与声音 | 112 帧场景输入；403 个站名、1,612 个滚屏窗口 × 每窗 170 刻；完整环线 138 次提示、三站线方向与股道组合 24 次，重复包、晚包、站停、时速对照。游戏原有解码器从成品解码 807 段广播，另核对 82 段基础音效。见[音源说明](../docs/voice.md)。 |
| 边界 | 独立游戏世界使用模拟玩家，站区间采用场景定位。测试通过 `/h380 buy` 与服务端交互，未逐一由真人点击购票界面。没有声称从第 1 站实乘 108 分钟、逐个站名经真人听辨、在多用户长服或所有光影组合下稳定。两次短程结果不可外推至所有电脑。 |

### 站苑和目标运行环境

```sh
mod=build/verified/harmony380-0.9.2-alpha.21.jar
python3 -B verify/check_pa.py "$mod"
python3 -B verify/game_district.py "$mod" --voxel-only
python3 -B verify/game_district.py "$mod" --timeout 990
java -cp "$mod" verify/district/StationAreas.java
# 额外的 Loader 0.20.0、Fabric API 0.116.19+1.21.1 矩阵
python3 -B verify/loader020.py
python3 -B verify/loader020.py district "$mod" --timeout 990
python3 -B verify/loader020.py circuit "$mod"
python3 -B verify/loader020.py ticket "$mod" --realtime --timeout 620
```

- `game_district.py --voxel-only` 使用游戏依赖与正式 `Platform` 代码，验证双侧轨道入口、反向步行、步行天桥、地下通路、公共游线与屏蔽门，**不启动世界**。去掉该参数则在临时 Fabric 世界执行 `/h380 demo a`、暂停调度，依次把模拟玩家放到所测站区，调用原生移动求解。在外阶、公共区和高檐放入标记方块，检查应开挖的空间、底板以下和站外不应清除的物体，用 `/h380 hall`、`/h380 plaza`、`/h380 guide` 核对每个入口。与验证票务的生存模式行程是两种测试。
- `game_ticket.py` 的广播部分把真实模拟乘客挂载后的列车状态经正式包编、解码与客户端 `Speaker` 选句。检查触发时刻、目的站和重复事件；配合独立的 `check_pa.py` 验音库，**没有替玩家操作物理声卡**。
- `loader020.py` 从[对应 Fabric 服务端清单](https://meta.fabricmc.net/v2/versions/loader/1.21.1/0.20.0/server/json)固定依赖及摘要，单独测试运行时。无参数只做许可证提示前的入口检查，附场景名才跑相应 GameTest。
- `StationAreas.java` 度量站前局部同标高承托面并集，口径见[图鉴](../docs/stations.md#规模如何比较)。`LocalStation` 给出共享空间数据；`StationAccess` 用实际锚点和标高识别售票、安检与站台，而不是把同一水平坐标的高廊、地下层都当作站台。`Circuit.layout` 对旧线单站检查顶底界限；`StationDistrict` 保留不够高时的紧凑方案。`LoopWorks` 按站苑实际几何生成逐列高度掩码，分段推进、优先处理入口与玩家附近，不把两层间的空白直接填成整柱开挖范围。

### 验证旧线读取

不访问游戏存档。以下示例在全新临时目录生成测试数据，写出和读入分别在不同 JVM 进程中执行。写入过程**会运行指定版本的代码**，只使用来源可信、经过核验的旧版 JAR。

```sh
mod=build/verified/harmony380-0.9.2-alpha.21.jar
old=downloads/harmony380-0.9.0-alpha.19.jar
work="$(mktemp -d)"
java -cp "$old" verify/CheckRing.java write "$work/ring"
java -cp "$mod" verify/CheckRing.java read "$work/ring"
java -cp "$old" verify/CheckShuttle.java write "$work/shuttle"
java -cp "$mod" verify/CheckShuttle.java read "$work/shuttle"
```

环线用 0.9.0 和 0.9.1 各写出 16 组样例；每版各核对 368 个站名、432 组列车状态及重存字节，16 次故意破坏校验和都被拒绝。三站线用 0.8.8、0.9.0、0.9.1 各写出 16 组，重存字节也与本版相同。可把上面的 `old` 换成由 [0.9.1 源码](https://github.com/LeranGit/-380/tree/3899ec8603ee6a5429e1ab219e8ec41df0547d34) 导出的 JAR，在另一新建临时目录复验。该结果针对线路二进制格式，不代表所有旧世界与新施工区域之间都没有冲突。

### 重新生成预览

发布页使用本版 JAR 内的渲染几何、贴图和字形，以合成背景展示站房。`book` 取样 20 个站址各两镜头及 4 个单幅视角，`showcase` 复现售票厅、站台、车厢和滚屏。展示用站名和地貌样例固定，灯色取游戏时刻 6000 和 18000；远山、地面和阴影由预览工具绘制，不能当作游戏画面或帧率测试。下例为类 Unix 环境，Windows 的类路径分隔符改为分号。

```sh
mod=build/verified/harmony380-0.9.2-alpha.21.jar
mkdir -p build/preview
java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 -d build/preview -cp "$mod" client/tools/PreviewFilm.java client/tools/RingPreview.java
java -Djava.awt.headless=true -Xmx768m -cp "build/preview:$mod" rail380.client.RingPreview build/looks book
java -Djava.awt.headless=true -Xmx768m -cp "build/preview:$mod" rail380.client.RingPreview build/looks showcase
```

### 核对下载页与构建件

```sh
python3 -B verify/release.py
# 还要以本次构建的 JAR 重新渲染并逐字节比较公开图像：
python3 -B verify/release.py --render
```

逐项复核当前版本、下载链接、相对文档路径、校验值、预览引用、全部音效数、JAR 元数据、资源路径和 CRC，比较发布 JAR 与本机重构建 JAR 的每个字节。`--render` 会另开空目录，重绘本版 24 张 JPG、4 张 PNG、6 张沿用的滚屏预览以及两张站内图集；不修改仓库图片。该步骤要求**与发行环境一致**，发布时为 Linux x86-64、OpenJDK 21.0.13.1、Python 3.12.16、zlib 1.3.2、LF 检出。不同 JDK 发行版、换行或压缩实现可能产生二进制差异；若失败先查差异，不自动更新校验值。
