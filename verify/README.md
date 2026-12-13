# 真实依赖构建

需要 JDK 21、Python 3.10 或以上版本，使用 Python 标准库即可。请在项目根目录执行

```sh
python3 verify/build.py
```

Windows 安装了 Python 启动器时可用 `py -3 verify/build.py`。成功后打印 SHA-256 和文件位置，当前版本为 `build/verified/harmony380-0.8.8-alpha.17.jar`。每次构建以退出码为准，依赖下载失败不会覆盖此前的产物。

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

检查条件包含 Loader 能发现正确版本、启动期间没有 ERROR、JVM 实际加载服务端入口与网络类，以及服务端正常停在许可提示处。脚本不接受协议，不创建世界，不启动可供联机的服务器。服务端命令执行和乘车仍需另行实测。

## 完整回归

先按上面的步骤构建。以下三条命令分别复核完整数值试验、固定与自适应预取方案、1.21 的字节码兼容性和服务端入口。

```sh
python3 -B verify/check.py --full
python3 -B verify/compare_prefetch.py
python3 -B verify/compat.py --smoke
```

基岩端还要执行 [基岩构建和脚本测试](../bedrock/README.md)。[工作流示例](ci.example.yml) 汇总了两端的检查命令。它保存在 verify 文件夹中，默认不会启动 GitHub Actions。Java 游戏内乘车结果和服务端、网络及基岩端的测试范围见 [本版验证范围](../README.md)。

## 站内引导与碰撞

构建完成后，在仓库根目录运行。前两条用对应游戏版本的碰撞计算检查四个方向的所有路径，还会执行 TrainContact 检查车身、车门、贯通道、座椅、桌板和车顶。第三条需要 Node.js、Pillow 和 downloads 中的两个安装包，核对六条跟走路线、站台信息、门位编号和基岩贴图边界。另检查一层左侧出站口的高度和朝向、五条闸机通道的双向通行，以及旧门洞是否封闭。

```sh
python3 -B verify/voxel_walk.py
python3 -B verify/voxel_walk.py --mc 1.21
python3 -B verify/station06.py
```


使用 `python3 -B verify/tap_inventory.py` 验证 1.21.1 的药水和背包交换。加 `--mc 1.21` 可复测旧版。运行 `python3 -B art/check_traction.py` 可单独复算四种车型的音量变化，依赖见 [音效说明](../art/SOUND.md)。
