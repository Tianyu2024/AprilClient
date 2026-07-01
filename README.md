# 🌸 April Client — 次世代 MC 1.8.8 极限性能优化客户端
> **The Next-Gen Performance-Driven Minecraft 1.8.9 Client.**

[//]: # ([![Minecraft]&#40;https://img.shields.io/badge/Minecraft-1.8.9-bf55ec.svg&#41;]&#40;https://minecraft.net/&#41;)

[//]: # ([![License]&#40;https://img.shields.io/badge/License-MIT-green.svg&#41;]&#40;LICENSE&#41;)

[//]: # ([![Author]&#40;https://img.shields.io/badge/Author-CN__tianyu-blue.svg&#41;]&#40;https://github.com/&#41;)

[//]: # ([![Stage]&#40;https://img.shields.io/badge/Stage-Active%20Development-orange.svg&#41;]&#40;&#41;)

---

## 📖 简介 / Introduction

**April Client** 是一款专为 Minecraft 1.8.9（特别是 Hypixel 等大型多人服务器玩家）深度定制的底层性能优化客户端。由独立开发者 **CN_tianyu** 独自一人手搓并重构完成。

不同于市面上仅停留在修改渲染层面的传统 Mod，April 深入 Java 虚拟机（JVM）底层、内存逃逸分析（Escape Analysis）以及 Netty 网络管线。通过重构原生不合理的旧版代码结构，最大程度减轻 1.8.9 频繁 GC 导致的微卡顿（Stutter），压榨出 CPU 与显卡的极限性能。

**April Client** is a cutting-edge, performance-driven client custom-built for Minecraft 1.8.9, optimized heavily for massive multiplayer environments like Hypixel. Built entirely by a solo developer, **CN_tianyu**.

Unlike traditional mods that only touch the rendering layer, April dives straight into JVM internals, Object Escape Analysis, and Netty pipelines. By refactoring the legacy Mojang codebase, we significantly reduce GC-induced stutters and maximize system potential.

---

## ⚡ 核心优化特性 / Core Optimizations

### 1. 🧠 AABB 原地无对象开销变形 (In-Place AABB Mutation)
* **中文**: 彻底打破原版 `AxisAlignedBB` 的 `final` 属性限制。在 `Entity` 物理碰撞及运动计算（`moveEntity`）中引入 `ThreadLocal` 局部变量复用池与原地修改技术（`offsetInPlace`），将高频的 `new AxisAlignedBB` 对象创建行为降到了最低，**使垃圾回收（GC）引起的内存抖动暴跌**。
* **English**: Refactored `AxisAlignedBB` to support mutability. Introduced a thread-local variable reuse pool and in-place modification techniques (`offsetInPlace`) within high-frequency physics/movement loops (`moveEntity`), bypassing redundant memory allocations and **drastically smoothing out GC spikes**.

### 2. 👁️ 短路式高级视锥体裁剪 (Short-Circuit Frustum Culling)
* **中文**: 优化了 `RenderGlobal` 的地形和实体 BFS 可见性搜索算法。利用 Java 短路求值（Short-circuit evaluation）特性，将计算最沉重的视锥相交测试（`isBoundingBoxInFrustum`）挪到最后一步。在超高渲染距离下，**有效降低不必要的 CPU 矩阵剔除开销**。
* **English**: Revamped the Terrain & Entity BFS culling pipeline in `RenderGlobal`. Utilizing Java's short-circuit evaluation, the expensive `isBoundingBoxInFrustum` checks are deferred to the absolute last stage. **Reduces redundant CPU culling overhead** under extreme render distances.

### 3. 🧵 异步 Netty 数据包安全预处理 (Asynchronous Packet Pre-Scheduling)
* **中文**: 针对大流量地图区块包（`S21` / `S26`）进行管道重构。利用专属的守护线程池进行异步拦截与任务预排队，随后通过 `IThreadListener` 安全投递回主线程，在完美保持线程安全的前提下，**消除因瞬时大流量包导致的画面死帧（Lag Spikes）**。
* **English**: Re-engineered packet processing for high-traffic data (`S21`/`S26`). Utilizing a custom Daemon Thread Pool for async interception and pre-scheduling, packets are then safely dispatched to the main thread via `IThreadListener`, **eliminating severe lag spikes** while preserving full thread safety.

### 4. 🧹 智能静默垃圾回收控制 (Smart Silent GC Scheduler)
* **中文**: 内置低延迟智能 GC 控制器。在关闭 UI、切换世界等玩家无感的“安全期”异步通知 `System.gc()`。配合特定的 G1 垃圾回收器优化参数，保证游戏帧时间（Frame Time）平稳。
* **English**: Integrated a low-latency silent GC scheduler. Triggers garbage collection asynchronously during imperceptible "safe windows" (e.g., closing containers or unloading worlds) to keep frame times highly consistent.

---

## 🚀 推荐 JVM 启动参数 / Recommended VM Options

为了达到 April 的极限免卡顿表现，请在你的启动器中加入以下 **G1 GC** 参数：
To unlock April's full potential, copy and paste these low-latency **G1 GC** flags into your launcher:

```text
-XX:+UseG1GC -XX:MaxGCPauseMillis=10 -XX:G1ReservePercent=15 -XX:InitiatingHeapOccupancyPercent=45 -XX:G1HeapRegionSize=16m -XX:+UnlockExperimentalVMOptions -XX:G1NewSizePercent=30 -XX:G1MaxNewSizePercent=40 -XX:G1MixedGCLiveThresholdPercent=90