# Endless Biomes Bug Fixes

A comprehensive, non-invasive bug-fix, performance optimization, and compatibility addon for **Endless Biomes**.

## Repository Structure

- [`1201-forge-endlessbiomesbugfix/`](1201-forge-endlessbiomesbugfix/) — Minecraft `1.20.1` Forge edition (requires Endless Biomes `1.6.0+`)

## Highlights

- **Critical Gameplay & Crash Fixes**:
  - Fixes the infamous **Hex + Milk permanent `0:00` loop** (accurately halves hex duration on milk cure, clears `<= 1 tick` remnants, and cleans legacy persisted `*Ticks` NBT keys on login/death).
  - Fixes **Hex of Perplexion** item duplication, item deletion, and non-player `IndexOutOfBoundsException` crashes by performing atomic server-side slot swaps with proper container syncing.
  - Fixes **End Altar / Void Bottle** dimension transfers sending fake `WIN_GAME` packets (triggering the End Poem) and replaces the 587,520-block synchronous altar scan with a chunk-section fast scan plus safe fallback platform.
  - Fixes **9 dedicated-server `Minecraft.getInstance()` crashes** (`checkGamemode`), **`LoadedCoreItem#isFoil` null-player crashes** in multiplayer/menus, **Shiftling & Vwooping** `ServerPlayer` double-offset teleport desyncs, **Battle Frisbee** shield-deflect duplication & ownerless frisbee deletion, **Frisboom** double explosions, **Penumbral Spring Pad** downward slam from high falls, **Shared Pain** recursion/kill-stealing, **Anklor Flesh** misconfigured `8.0F` (96-point) saturation (corrected to `0.8F`, configurable), **Hex of Truth** invisible guide particles (`amplifier >= 1` typo) & bottle-capture wiping the full effect, and **64-bit world seed truncation** causing Void Rise chance noise to always return `0`.
- **Server & Client Performance Optimizations**:
  - Eliminates server-side `VoidGustRises` 48,000 `isEmptyBlock` + 1,280 noise calls/tick per player, `BlockTickerEntity` 262,144-block dual-side scans, `RadonBlock` unsorted/full-entity `AABB` scans, `AltarPodiumSpawn` / `ArkanRuinSpawn` infinite 10-tick self-scheduling, `RuinousAltar` `sendBlockUpdated` floods, and `workQueue` delayed-task leaks.
  - Fixes `MobCategory` misassignments on 4 entities and converges 10 entities from `64–96` chunk tracking ranges down to standard `6–10` chunks.
  - Hardens Endless Biomes' built-in End Biomes injection plugin (thread-safe `ConcurrentHashMap`, cached reflection, duplicate weight guards, null `LevelStem` checks, and safer surface-rule merging for better compatibility with `TheEndBiomeSource`-based End mods such as End's Phantasm and Unusual End).
- **Worldgen, Rendering, Datapacks & Localization**:
  - Clamps `StructureFeature` and altar/ruin structure placement to the 3×3 `WorldGenRegion` bounds, fixes `ArkanBungle` negative `Math.pow` `NaN` carving through End Cities, stops `high_slipstone_spawning` from overwriting End Cities, and removes deleted-block remnants from `slipstone_ruins.nbt`.
  - Fixes `HexTruthOverlay` 11 GL state leaks, `ModelSentinel` frozen fists, `ModelAnklorNewNew` tail animation axis, non-spinning frisbee projectile renderers, per-frame emissive `RenderType` allocations, and broken custom models (`reachingmarula.json`, `penumbra_door.json`).
  - Assigns accurate `MapColor` values to all 89 `MapColor.NONE` blocks, restores light occlusion on 8 wooden blocks and `noCollission` on 6 buttons/pressure plates, fixes modular tool harvesting/stripping/carving via standard tags & `ToolActions`, repairs `arkan_wall_recipe_1` outputting slabs, adds data-driven block/entity loot tables with Looting & Shears support, fixes `enchant.endlessbiomes.*.desc` typo for Enchantment Descriptions, and localizes 45+ hardcoded English tooltips (`en_us` & `zh_cn`).

---

# Endless Biomes Bug Fixes（无尽群系 Bug 修复）

面向 **无尽群系（Endless Biomes）** 的非侵入式 Bug 修复、性能优化与兼容性附属模组。

## 目录结构

- [`1201-forge-endlessbiomesbugfix/`](1201-forge-endlessbiomesbugfix/) — Minecraft `1.20.1` Forge 版本（要求 Endless Biomes `1.6.0+`）

## 核心内容

- **严重玩法与崩溃修复**：
  - 根治社区高频反馈的 **喝牛奶后诅咒永久卡在 `0:00` 无限复发** 问题（喝奶时精准减半持续时间，彻底清除 `<= 1 tick` 残留，并在登录/死亡时自动清理旧存档遗留的 `*Ticks` 键）。
  - 根治 **困惑诅咒（Hex of Perplexion）** 双端随机不同步导致的**物品复制/吞物**与非玩家实体越界崩溃，改为纯服务端原子交换槽位并同步背包。
  - 修复 **末地祭坛/虚空瓶切维**误发 `WIN_GAME` 触发终末之诗的问题，并将单刻 587,520 格同步方块扫描重构为基于 `LevelChunkSection#maybeHas` 的极速扫描与兜底平台。
  - 修复 **9 处物理专用服 `Minecraft.getInstance()` 崩溃**、`LoadedCoreItem#isFoil` 空玩家崩溃、位移灵与 `Vwooping` 附魔的 `ServerPlayer` 二次偏移传送错位、战斗飞盘盾反刷盘与无主吞盘、爆裂飞盘二次连爆、半影弹簧垫高空反向猛砸、共享之痛缺重入锁与抢击杀、安克洛肉 `8.0F`（96 点）错填饱和度（修正为 `0.8F`，可配置）、真理诅咒引导粒子死代码与装瓶清空整段效果，以及 64 位种子噪声截断导致虚空涌动概率恒为 `0` 等严重缺陷。
- **双端性能优化与兼容加固**：
  - 消除虚空风暴服务端每玩家每刻 48,000 次 `isEmptyBlock` 空跑、`BlockTickerEntity` 双端 262,144 格扫描、氡块全实体排序扫描、2 个占位块 10 tick 永久自调度、破败祭坛 `sendBlockUpdated` 泛洪与 `workQueue` 延迟队列泄漏。
  - 修正 4 个实体的 `MobCategory` 错配，并将 10 种实体的 `64~96` 区块追踪半径收敛至原版标准的 `6~10` 区块。
  - 加固原模组内置 End Biomes 群系注入插件的并发安全、反射缓存、重复权重与 `LevelStem` 判空及地表规则合并，显著提升与 `End's Phantasm`、`Unusual End` 等基于 `TheEndBiomeSource` 的末地群系模组共存稳定性。
- **世界生成、渲染、数据包与本地化**：
  - 为 `StructureFeature` 及祭坛/遗迹放置补充 3×3 `WorldGenRegion` 裁剪框，修复 `ArkanBungle` 负底数 `Math.pow` `NaN` 挖穿末地城、阻止 `high_slipstone_spawning` 覆盖末地城并清理 `slipstone_ruins.nbt` 残留已删方块。
  - 修复真理诅咒 HUD 覆盖层 11 处 GL 状态泄漏、哨兵双拳卡死、安克洛摆尾轴错误、2 种飞盘投射物不旋转、发光层每帧重建 `RenderType` 与缺失模型贴图（`reachingmarula.json`、`penumbra_door.json`）。
  - 为全部 89 个缺失 `MapColor` 的方块补齐地图色，修复 8 个木质方块漏光与 6 个按钮/压力板碰撞箱，改用标准标签与 `ToolActions` 完整兼容模块化工具挖掘/去皮/雕刻，修正 `arkan_wall_recipe_1` 错出半砖，补齐支持抢夺/剪刀的方块与实体 JSON 战利品表，修复附魔描述键名拼写错误，并内置 45+ 处硬编码英文 Tooltip 的中英双语本地化。
