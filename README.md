# 和谐号 Harmony 380

**Java 版 0.9.17-alpha.36** · Minecraft Java 1.21.1 / Fabric · 23 站、27 列、逆时针运行

[**下载 0.9.17（ZIP 助手）**](https://github.com/LeranGit/-380/raw/refs/heads/main/downloads/Harmony380-0.9.17-alpha.36-Download.zip) · [安装与步行乘车](docs/guide-0.9.17.md) · [本版改动与验收](docs/java-0.9.17.md) · [SHA-256](downloads/SHA256SUMS) · [从源码构建](verify/README.md)

解压 ZIP 后打开 **Harmony380.html**，点「获取音库并校验」后保存 **`harmony380-0.9.17-alpha.36.jar`**（19,612,200 字节）。助手仅读取本仓库固定版本的两套广播音库，不登录、不上传文件；最终 JAR 校验通过才提供保存。也可下载完整仓库，离线运行 `python3 -B verify/download.py`，直接导出同一个 JAR。

> [!WARNING]
> 安装前退出游戏并备份原存档和旧 JAR，不要把两个 Harmony 380 同时放进 `mods`。优先在新世界试乘。建线与线路施工会改动沿途实方块，卸载、清线或降版都不会回填；旧三站存档不会自动改成环线。

## 这版有何变化

- **少误停，不让真障碍漏过去。** 轨道检查按车体、轮系、受电弓与方块在游戏中的实际形状判断。向外开且未侵入的活板门和高处半砖不会仅因占了同一个方块格而拦车；真正伸入车道的物体仍会拦停并报位置。
- **日常乘车走实体动线。** 买票后分别走过安检和正确方向的检票闸；站台和列车门绿灯时主动步行上下车。到目的地后票仍在，实际走过出站闸才核销。
- **站房与出入口。** 主站站台电梯可到出站层；小站按两条站台各自的指引走向出口。出口可安全向外通行，不是从街侧反向进站的入口。

环线沿用 **01 舒城东、12 桐城东、23 安庆西** 两端大弯与 20 个沿线站。车次在同站两个站台交替，正常时每站约 2 分钟一趟；同一站台约 4 分钟一趟。区块未就绪、前车距离和实际阻挡都会推迟发车。输入 `/h380 guide all` 查看当前世界站名。

**历史版本：** [0.9.2 下载助手](https://github.com/LeranGit/-380/raw/656053ad8ee2bb6c978661c57c09fecd49df86dc/downloads/Harmony380-0.9.2-alpha.21-Download.zip) · [0.9.2 站景图鉴](docs/stations.md) · [历史基岩版](https://github.com/LeranGit/-380/blob/656053ad8ee2bb6c978661c57c09fecd49df86dc/bedrock/README.md)。图鉴保留当时外观，不代表每个后来版本的实装画面。当前下载是 Java 模组，不能用于手机版基岩版。

[声音来源](art/SOUND.md) · [字形与素材声明](src/main/resources/HARMONY380-NOTICES.txt)。Harmony 380 是非官方模组，并非 Minecraft、铁路运营方或列车厂商的官方产品。
