# Java 0.9.17 · 构建与验收

当前源码对应 **0.9.17-alpha.36**，Minecraft Java **1.21.1**、Java 21、Fabric。旧版 0.9.2 的图鉴、参数与当时的复现步骤仍可查看[历史构建文档](https://github.com/LeranGit/-380/blob/656053ad8ee2bb6c978661c57c09fecd49df86dc/verify/README.md)。

## 不编译时

完整仓库里运行 `python3 -B verify/download.py`。脚本只读取下载助手与仓库的两套普通广播 ZIP，不联网，不安装或启动游戏；输出 `build/exported/harmony380-0.9.17-alpha.36.jar`，不会覆盖不同内容的旧文件。Windows 可用 `py -3 verify/download.py`。

## 从源码构建

在仓库根目录使用 Python 3.10+ 和 OpenJDK 21：

```sh
python3 -B verify/build.py
python3 -B verify/check.py --full
python3 -B verify/release.py
```

首次构建从官方 Mojang 与 Fabric 源获取锁定依赖、逐一核对摘要。脚本不分发 Minecraft 代码或第三方依赖。构建产物在 `build/verified/`。单纯构建后的 JAR 版本和资源可检查；与发行件逐字节相同还取决于 JDK、换行及压缩参数。发行件在隔离环境同源重复编译后一致，精确 SHA-256 见[校验清单](../downloads/SHA256SUMS)。不要为通过检查擅改清单。

`verify/release.py` 核对 ZIP、重组版本、JAR 名称、成员和摘要，并与本地重构建产物逐字节比较。若只要核对下载而暂不编译，可以使用 `python3 -B verify/release.py --package-only`。它不运行 Minecraft 客户端。

[本版改动与隔离验收](../docs/java-0.9.17.md)说明实际客户端、独立 Fabric 服务端及纯几何回归的不同口径。旧两套音库与基础音效未变，[素材来源](../art/SOUND.md)依旧适用。
