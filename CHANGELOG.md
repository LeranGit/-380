# 和谐号 Harmony 380 · 版本记录

当前公开成品：[**0.9.17-alpha.36 的全部已实现功能**](docs/features-0.9.17.md) · [用户指南](docs/guide-0.9.17.md) · [23 站完整目录](docs/stations-0.9.17.md)。以下是**版本之间**的设计和验证沿革，不是当前功能清单。

- **GitHub 提交**：链接指向当时已经存在的真实提交，不倒填提交日期或重写历史。
- **历史候选 / 封档**：追溯至留存的构建包、源码和说明；首次整理入仓并不使它成为历史 Git 发布。撤回方案明确标注。旧成品不在此次文档更新中重新上架。
- **证据类型**：原生 Minecraft 客户端、Fabric 游戏服夹具、纯几何/算法断言单列；通过其中一项不等于原存档、所有光影或多人已验。已核归档名称及 SHA-256 见[归档校验清单](docs/history/archive-checksums.md)。

## 0.9：环线、站苑和完整乘车路径

| 版本 | 主要变化 | 证据入口 |
| --- | --- | --- |
| **0.9.17-alpha.36** | 清障从整格判碰改成真实形状与车体净空检查；兼顾弯道、跨格物体和含液保护。 | [源码提交](https://github.com/LeranGit/-380/commit/318a154abb2578071b5079cc4413da871b199c38) · [本版验收](docs/java-0.9.17.md) · [历史详情](docs/history/0.9.md#0917-alpha36) |
| 0.9.16-alpha.35 | 出站实体翼单向：向外可应急，街侧拒绝反向，不借用别人的开门。核销仍要踏过出口。 | [历史封档](docs/history/0.9.md#0916-alpha35) |
| 0.9.15-alpha.34 | 小站去除出站折返，分站台指引；卫生间动线、陈设和真实洗手台。 | [历史封档](docs/history/0.9.md#0915-alpha34) |
| 0.9.14-alpha.33 | 三主站把两站台的六处装饰电梯变为可步行使用的出站梯，保留旧大厅梯和楼梯。 | [历史封档](docs/history/0.9.md#0914-alpha33) |
| 0.9.13-alpha.32 | 站员处理售票/寄存/方向和提前出站菜单，闸机仍由旅客自己走。 | [历史封档](docs/history/0.9.md#0913-alpha32) |
| 0.9.12-alpha.31 | 修站厅看不见列车、部分共面抖动和双轨显隐与安全状态耦合。 | [历史封档](docs/history/0.9.md#0912-alpha31) |
| 0.9.11-alpha.30 | 大厅梯可自己走入、按键选层与走出；真井道保护、原版位置交还。 | [历史封档](docs/history/0.9.md#0911-alpha30) |
| 0.9.10-alpha.29 | 复验跨车厢和蹲姿同步，修显式回原车和真实碰撞边界。 | [历史封档](docs/history/0.9.md#0910-alpha29) |
| 0.9.9-alpha.28 | 走动取消旧隐形载体，车内相对移动、近排动作入座、座桌联动及起身。 | [历史封档](docs/history/0.9.md#099-alpha28) |
| 0.9.8-alpha.27 | 步行实际过检票闸/车门、门翼动画、空碰撞假障碍不拦车。 | [历史封档](docs/history/0.9.md#098-alpha27) |
| 0.9.7-alpha.26 | 仅更换舒城东和安庆西照搬的前广场，桐城东和 20 小站不改。 | [历史封档](docs/history/0.9.md#097-alpha26) |
| 0.9.6-alpha.25 | 23 站前广场试验，后因范围过宽撤回，**未进入后续线路**。 | [撤回记录](docs/history/0.9.md#096-alpha25-撤回方案) |
| 0.9.5-alpha.24 | 车票延至真正出站时核销；20 小站房间、展台和分站动线；明确提前结束。 | [历史封档](docs/history/0.9.md#095-alpha24) |
| 0.9.4-alpha.23 | 独立舒城东站房、同班原车回登、座椅朝向修正、跨站手稿盖章与归档、两端全弯验证。 | [历史封档](docs/history/0.9.md#094-alpha23) |
| 0.9.3-alpha.22 | 站务村民与小记、站号访问、40 处小站空间、共面/玻璃处理、默认保护与村屋可选施工。 | [历史封档](docs/history/0.9.md#093-alpha22) |
| 0.9.2-alpha.21 | 20 座各异的立体站苑，楼层与安检关联，变地貌继续适配。 | [源码提交](https://github.com/LeranGit/-380/commit/656053ad8ee2bb6c978661c57c09fecd49df86dc) · [历史图鉴](docs/stations.md) · [历史详情](docs/history/0.9.md#092-alpha21) |
| 0.9.1-alpha.20 | 20 可步行小站、离线双语播报、经校验的下载助手。 | [源码提交](https://github.com/LeranGit/-380/commit/3899ec8603ee6a5429e1ab219e8ec41df0547d34) · [历史详情](docs/history/0.9.md#091-alpha20) |
| 0.9.0-alpha.19 | 初版逆时针 23 站、27 列、双大弯与分车调度，保留旧三站。 | [源码提交](https://github.com/LeranGit/-380/commit/d838dea21e38689a68bc28c9ad2cbfae351257da) · [历史详情](docs/history/0.9.md#090-alpha19) |

## 0.1–0.8：建模、旧三站、乘客室与碰撞

[**早期版本逐项说明**](docs/history/early.md)。旧 Java 与基岩版并非完全同功能；历史图和测试不是当前版保证。

| 版本 | 主要变化 | 已有来源 |
| --- | --- | --- |
| 0.8.9-alpha.18.fix1 | 旧双线真阻挡与周边保护格区别、等候原因更准确、去障逐刻复查。 | [封档记录](docs/history/early.md#089-alpha18fix1) |
| 0.8.9-alpha.18 | 逐车头预取、扫掠清树/开路；Java 横移、选座、原车恢复。 | [封档记录](docs/history/early.md#089-alpha18) |
| 0.8.8-alpha.17 | 补实体碰撞、活动设施随位置；占线停车。 | [源码提交](https://github.com/LeranGit/-380/commit/a4ab14e2b7926234a4d19d74804800abd08331b7) |
| 0.8.7-alpha.16 | 允许施工的山体通道、衬砌照明、双线轨桥可步行。 | [源码提交](https://github.com/LeranGit/-380/commit/5d86ee3326406d7459aa64aacc0e447517012631) |
| 0.8.6-alpha.15 | 三站双线、交互桌板、宽屏及双语播报、两端公开安装。 | [源码提交](https://github.com/LeranGit/-380/commit/0eb9f8de6d83a70a5055e83badf14600bec38f1e) |
| 0.8.5-alpha.14 | 贯通道布局、金属踏板、饮水机与车厢陈设。 | [封档记录](docs/history/early.md#085-alpha14) |
| 0.8.4-alpha.13 | 七处饮水机，用原版空瓶换随机药水。 | [封档记录](docs/history/early.md#084-alpha13) |
| 0.8.3-alpha.12 | 八节车走动、七处贯通道与十四组感应门。 | [封档记录](docs/history/early.md#083-alpha12) |
| 0.8.2-alpha.11 | 早期起步声试听试验，旧音素材不重新分发。 | [封档记录](docs/history/early.md#082-alpha11) |
| 0.8.1-alpha.10 | 四车型的内外合成牵引声试听版。 | [封档记录](docs/history/early.md#081-alpha10) |
| 0.8.0-alpha.9 | 初期三站两车相向开行、折返和票务，固定海拔，无自动开挖。 | [封档记录](docs/history/early.md#080-alpha9) |
| 0.6.1-alpha.7 | 桐城东两站台接到一层左侧出站口。 | [源码提交](https://github.com/LeranGit/-380/commit/5ef1cc7bafacea79a3dc02680d639ccb0c1036cf) |
| 0.6.0-alpha.6 | 两侧横向扶梯、电子屏、14 处门的地标和导视。 | [源码提交](https://github.com/LeranGit/-380/commit/75fb8f8c933e709137d785848e36f99d3e721e4b) |
| 0.5.0-alpha.5 | 重建桐城东两层候车厅、平层站台通道和过线天桥。 | [源码提交](https://github.com/LeranGit/-380/commit/386b52a120ed471885220551899b04eda9cfe58f) |
| 0.4.0-alpha.4 | 无砟轨道、钢轨、扣件与远近景渲染。 | [源码提交](https://github.com/LeranGit/-380/commit/72e49c540cda3127b33e1240d2d1b54abab7310f) |
| 0.3.0-alpha.3 | 多视角重建桐城东和 CRH380 车头、实体可走通道。 | [源码提交](https://github.com/LeranGit/-380/commit/2785a8c47644d6940b06e77841b79e50b15b6a06) |
| 0.2.0-alpha.2 | 完善客室、两端站台及车门/站台屏蔽门联动。 | [源码提交](https://github.com/LeranGit/-380/commit/3745c6f7288e1e0b0e6028a658d3adad73fa02d9) |
| 0.1.0-alpha.1 | 第一个 Java Fabric 与基岩试验包，含列车、几何和试车记录。 | [源码提交](https://github.com/LeranGit/-380/commit/332b9a6a164b74841f2771ead3b1947418e4e411) |

0.6.1 与 0.8.0 之间的空号在已核公开 Git 历史及定向归档中没有足够证据，不填猜测的版本。已有[站房查看器](https://github.com/LeranGit/-380/commit/b88593e3e08239e7a88c1aad4943f0e306c62674)和[离线双语音库](https://github.com/LeranGit/-380/commit/b03fd195f23a1d9b5f6e67c44e7e2e9a6535ee66)附属提交仍保留。
