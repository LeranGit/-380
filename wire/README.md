# 车地通信

本层只传服务端下发的快照和线路。没有客户端上报的车速或位置。两端先在共同入口调用一次 `Link.install()` 注册 `harmony380:train_v1`，客户端随后通过 `Receiver.install(consumer, onDisconnect)` 注册接收和清理函数。Fabric 将接收回调调度到客户端渲染线程。独立服务器只需加载 `Link`。

服务端线程调用 `Link.send(player, data)`。返回 `true` 表示已交给 Fabric 排队，无法据此判断客户端是否已收到。缺少接收通道或数据超过 16,383 字节时返回 `false`，不排队。排队前复制发送数组，允许调用者立即复用缓冲区。接收端使用带长度上限的 `PacketByteBuf.readByteArray(max)`，上层负责校验载荷内的版本、点数、数值与状态转换。

## 复核

在项目根目录运行 `python3 wire/verify.py`，需要 Python 3 和 JDK 21。先用最小接口声明编译实际发送和接收代码，再为测试进程临时替换网络实现。固定种子 380 的 1,000 次内存回环传递 8,233,281 字节，覆盖空包、最大包、调用方立即改写缓冲、收发超限、通道缺失、重复注册和断开回调。测试不经过真实游戏、Netty、网络压缩或物理线路，不能推导帧率或实测延迟。

`stubs/` 只表达 1.21.1 的编译期签名，不能打进模组。与上游对照时要注意 `PayloadTypeRegistry.register` 返回 `CustomPayload.Type`，`Event.register` 泛型擦除后接收 `Object`，`PacketCodec.ofStatic` 是接口的静态方法。可对编译后的类执行 `javap -p -c -s` 核对。

- [Yarn CustomPayload](https://maven.fabricmc.net/docs/yarn-1.21.1+build.3/net/minecraft/network/packet/CustomPayload.html)
- [Yarn PacketCodec](https://maven.fabricmc.net/docs/yarn-1.21.1+build.3/net/minecraft/network/codec/PacketCodec.html)
- [Yarn PacketByteBuf](https://maven.fabricmc.net/docs/yarn-1.21.1+build.3/net/minecraft/network/PacketByteBuf.html)
- [Fabric 1.21.1 服务端通信](https://github.com/FabricMC/fabric-api/tree/1.21.1/fabric-networking-api-v1/src/main/java/net/fabricmc/fabric/api/networking/v1)
- [Fabric 1.21.1 客户端通信](https://github.com/FabricMC/fabric-api/tree/1.21.1/fabric-networking-api-v1/src/client/java/net/fabricmc/fabric/api/client/networking/v1)
