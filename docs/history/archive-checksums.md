# 历史归档校验

[版本索引](../../CHANGELOG.md) · [早期详情](early.md) · [0.9 各版详情](0.9.md)

“源码封档”是核对过的原始文件名和 SHA-256，不表示该候选当年已经发到 GitHub。此表不重新发布旧二进制、完整私人测试资料或早期来源不明的音频。公共可下载版本用[仓库下载校验表](../../downloads/SHA256SUMS)和各自原始提交。没有字节或原说明证据的项目留空，不以近似版本的校验值替代。SHA-256 仅校验内容，不是发布者签名。

## 早期未单独公开的记录

| 版本 | 经读验的实际封档文件 | 原始 ZIP SHA-256 | 成品 JAR 记录 |
| --- | --- | --- | --- |
| 0.8.0-alpha.9 | `Harmony380-0.8.0-Source.zip` | `6dbbb1c619882dc478d9b5b177aa65bc4fbf7debf654281bab574f9021b7ce13` | —；本表只核源码封档 |
| 0.8.1-alpha.10 | `Harmony380-0.8.1-Source.zip` | `154a605062b65ccf442f051e944eb955d14b349b6d98cc3822769986e306455f` | —；本表只核源码封档 |
| 0.8.2-alpha.11 | `Harmony380-0.8.2-Source.zip` | `431d03e765aa645b006fccc834d1636f6cb5635ab94205d3733f5440d802434f` | —；本表只核源码封档 |
| 0.8.3-alpha.12 | `Harmony380-0.8.3-Source.zip` | `309e993ae8cec8ac5451cfe06002df62ab45790eb0802c0726ff315bf851a580` | —；本表只核源码封档 |
| 0.8.4-alpha.13 | `Harmony380-0.8.4-Source.zip` | `f667bc1526c7c456ab719f479a488b516e13a461f2becba44671108ae80b8ff0` | —；本表只核源码封档 |
| 0.8.5-alpha.14 | `Harmony380-0.8.5-Source.zip` | `5782a6719a777cfc386fe57ba7d57522f752482fc613fa0885dfd47f3c7224ef` | —；本表只核源码封档 |
| 0.8.9-alpha.18 | `Harmony380-Java-089.zip` | `f78271d46f646886fc7712764985ee81bf7e2f6564c20b38532e2bd819c26780` | `1066aa782e8f44372648d3c4bd2161e99ff8dbd0083050be0c48f606116275ad`（包内 JAR） |
| 0.8.9-alpha.18 | `Harmony380-0.8.9-Changes.zip` | `0741661fbb6db668d00bfc1cf9d772a9c7766fb9fc92b34a85cb339cbea7755e` | 对应补丁，以 0.8.8 公开提交为基线 |
| 0.8.9-alpha.18.fix1 | `Harmony380-Java-089-fix1-Source.zip` | `5070346a416cb49aa2521ecba41b1f98b334d09b1c5790c9b3a7148468f74044` | `4cf6b4ca534c4f8e7be42ae9d5147e81c217a32a987bc1b9ba9ba229610e7904`（独立安装 ZIP 内 JAR） |

## 0.9：独立封档、增量或公开基线

0.9.3 与 0.9.4 的成品值取自各自归档内部发布说明，不冒称此次重编两版。0.9.3 的源码 ZIP 是对 0.9.2 `656053ad…` 的补丁；0.9.4、0.9.5 与撤回的 0.9.6 是同一基线的各自累计覆盖包；0.9.7 定向补丁只基于 0.9.5。0.9.8 起下表列各自完整构建输入的归档。0.9.17 对应当前公开的历史提交，文档补编不改变该 JAR。

| 版本 | 经读验的实际封档文件 | 原始 ZIP SHA-256 | 成品 JAR SHA-256 |
| --- | --- | --- | --- |
| 0.9.3-alpha.22 | `Harmony380-093-SourceDelta.zip` | `a9021afc89444993a3be74d9eb2d3d91a075af8ac5eed7c362776b75b0272f1b` | `a1005013ce6b18361c4e18a002d6c990368121e1c9d82d7fdea8ac8e4214497a`（原说明） |
| 0.9.4-alpha.23 | `Harmony380-094-SourceDelta.zip` | `71811b00b940eb78c9643251617e760ae7acc5a66a567ab1a9389eaa94a55ed1` | `07d58879519ece67f88720d5a870c230e71a7274a209bb7372aa66a942fcb373`（原说明） |
| 0.9.5-alpha.24 | `Harmony380-095-SourceDelta.zip` | `5329942c5cf52bff067c7c740d15027300d9b5647ae478402d1436097d2f8abc` | `f96b9f9f127363ac2b0be81b46528dfd88323c85f2c6dd8e6586cb6d92218065` |
| 0.9.6-alpha.25 | `Harmony380-096-SourceDelta.zip` | `4c9915f2caef8a84352564591863cb40a7cc3ea24b9feed4515fa132586778ff` | `0e80bb13d7b85a2f7c5c5f96bff1d1c49cebd38fc459d73ef14b936fdfccaf61`（撤回） |
| 0.9.7-alpha.26 | `Harmony380-097-Forecourts-Source.zip` | `dbb012788db6efff545c8c8ac282f22ba9ba3a41177b2b7b912a031ac064c939` | `f250e90f4cbd7bb1a0f280ab5f28de290f094b9139bb6831786ce29a1fcbbea1` |
| 0.9.8-alpha.27 | `Harmony380-098-Fabric-Source.zip` | `7409b564d70e2e165c3caed257ba66030cbcd67ce2df6ec502c44dcd47ff2131` | `34e6de71418b6395cef7c5c191024bfeec833dd05f466c9201b70da3b209716c` |
| 0.9.9-alpha.28 | `Harmony380-099-Fabric-Source.zip` | `83f7b70c9eaa5f3c2d250e6024d579c7a57b5b89bbfa49c68a6798a1ca9a3334` | `241132fc321ed5c2536d2517e68d6aa3dc320fbeb5185edafc5b18cb5bcf29f7` |
| 0.9.10-alpha.29 | `Harmony380-0910-Fabric-Source.zip` | `d58aeb2d344911782eb190b2a98dde0ce76f0f5e1a87eb7f3f23e6e2d82d0ec0` | `4a95ff57d8d3cf06d6347cc66276a741d9e434ba591bf4cdb1396c7e6b6d5df7` |
| 0.9.11-alpha.30 | `Harmony380-0911-Fabric-Source.zip` | `e59d17bbfdeab37ee3688b09b0c50923d6fcd277b0b27c36cd0ad7e642f7e45c` | `c10efda711d76090201f35d6dd2f5373e10eed73c9d044a5cc517b3f21bd552c` |
| 0.9.12-alpha.31 | `Harmony380-0912-Fabric-Source.zip` | `c97fcac5359e5347dae5138bdedd8f655776ad3641bed3d4259787dc9482ac73` | `676cf08f6a0201e5c08a116090707a0f6faee154630afa49aacf8f0aa7db02c1` |
| 0.9.13-alpha.32 | `Harmony380-0913-Fabric-Source.zip` | `90bc5a71d603f278da41bfa46ef096383005110029ccc9a9e26a6b98dba4eeb9` | `01f61fbe7c1d107e7970bf835ce3b2066a25dcdb054611d45f6ae0649a4d5967` |
| 0.9.14-alpha.33 | `Harmony380-0914-Source.zip` | `875b340d6b6b812d65ce31959af777f4001768245f498800ac9f90ddeccb937e` | `4b0993b97d090b1d0f184172246c9511fe450752387369109199528916b1aa5a` |
| 0.9.15-alpha.34 | `Harmony380-0915-Source.zip` | `cf5678a9615de914f8b52ea68cac6574227bb34d21e2616baa6b11669cc1f7a0` | `dc878867942668434acd23eb785e3e7c2b22d4998bf66f2dccfa52b150ae2eb0` |
| 0.9.16-alpha.35 | `Harmony380-0916-Source.zip` | `e0ea27e30918969dde67029033dd8dbbd49406cde1ddf2f1f6c91a8bf754bff9` | `734cff1cd2a9f3a9d0f267fc48a31c3bb669e60e1a3aaacc12c288135be1df31` |
| 0.9.17-alpha.36 | `Harmony380-0917-Source.zip` | `1c24f55f74b351e484fdae4ca8bdac921aeca59dd26a8e5421eb9a4ff16e3e21` | `de4f6cd7a7857deb34f4f7c9cae349dd62ddd582e76839598e1f7393fec5a771` |

公共发行资料使用已知发布提交。0.9.17 对应 [318a154…](https://github.com/LeranGit/-380/commit/318a154abb2578071b5079cc4413da871b199c38)：[下载助手 ZIP](https://raw.githubusercontent.com/LeranGit/-380/318a154abb2578071b5079cc4413da871b199c38/downloads/Harmony380-0.9.17-alpha.36-Download.zip)，助手 ZIP SHA-256 为 `94b3ec989bbd11963b4328c53d40d9f06c00f9fc291eb39f9788c84e53f7bd03`，与上表 JAR 不是同一个文件。完整仓库可离线使用 `python3 -B verify/download.py` 复原同一 JAR；从源码编译见[项目构建说明](../../verify/README.md)。
