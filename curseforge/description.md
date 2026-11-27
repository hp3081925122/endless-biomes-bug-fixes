**Endless Biomes Bug Fixes** is a non-invasive bug-fix, performance optimization, and mod-compatibility addon for **Endless Biomes**. All major fix categories are configurable in `endlessbiomesbugfix-common.toml` and `endlessbiomesbugfix-client.toml`.

### Critical Gameplay & Stability Fixes
- **Hex & Milk Infinite `0:00` Loop**: Completely fixes the bug where drinking milk left Hex effects permanently stuck at `0:00` and reapplying forever (even across reloads). Milk now cleanly halves active Hex durations, clears `<= 1 tick` remnants, and cleans legacy persisted `*Ticks` data on login/death. Also fixes `/hexclear` wiping beneficial buffs.
- **Hex of Perplexion Item Dupe / Deletion & Crash**: Replaces unsynchronized dual-side random slot swapping with atomic server-side `ServerPlayer` swaps plus proper container syncing, preventing item duplication, item loss, and non-player `IndexOutOfBoundsException` crashes.
- **End Altar & Void Bottle Dimension Transfer**: Replaces raw `WIN_GAME` packets (which falsely triggered the End Poem and desynced players) with safe cross-dimension teleportation and a fallback landing platform, and replaces the 587,520-block synchronous End Altar search with a fast chunk-section scan.
- **Dedicated Server & Multiplayer Crash Fixes**: Eliminates 9 dedicated-server `Minecraft.getInstance()` crashes in gamemode checks, guards `LoadedCoreItem#isFoil` against null players in menus/creative search, and fixes `ServerPlayer` double-offset teleport desyncs on Shiftling attacks and the `Vwooping` enchantment.
- **Combat, Projectiles & Items**:
  - Fixes Battle Frisbee shield-deflect item duplication, ownerless frisbee deletion, shared static `PROJECTILE_ITEM` corruption, arrow-count underflow, missing lifetime caps, and Frisboom double explosions.
  - Fixes Penumbral Spring Pad slamming players downward when falling from height, Shared Pain recursive damage loops and kill-stealing, Hex of Truth invisible Void Rise guide particles (`amplifier >= 1` typo), Void Air bottling erasing the entire Truth effect, 64-bit world seed truncation freezing Void Rise chance at `0`, and Anklor Flesh's misconfigured `8.0F` (96-point) saturation (corrected to `0.8F`, toggleable in config).

### Performance & Compatibility Improvements
- **Major Server TPS Optimizations**: Eliminates server-side `VoidGustRises` running 48,000 `isEmptyBlock` checks + 1,280 noise samples per player per tick, replaces `BlockTickerEntity`'s 262,144-block dual-side scan and `RadonBlock`'s full-entity sorted AABB scans, stops `AltarPodiumSpawn` / `ArkanRuinSpawn` infinite 10-tick self-scheduling, removes `RuinousAltar` `sendBlockUpdated` network floods and `performPrefixedCommand` overhead, and hardens `workQueue` against task leaks and exceptions.
- **Entity Categories & Tracking Ranges**: Fixes 4 utility/entity `MobCategory` misassignments and converges 10 entities from excessive `64–96` chunk tracking ranges down to standard `6–10` chunks.
- **End Biomes Plugin Hardening**: Fixes thread-safety (`ConcurrentHashMap`), reflection overhead, duplicate biome weight registration, null `LevelStem` crashes, and safer surface-rule merging in Endless Biomes' End biome injector for smoother coexistence with other `TheEndBiomeSource`-based End mods (such as End's Phantasm and Unusual End). *(Note: Mods that completely replace the End dimension with a `multi_noise` biome source, such as Nullscape, remain architecturally incompatible by design.)*
- **Modular Tools, Recipes, Loot & Map Visibility**:
  - Replaces hardcoded `PickaxeItem`, `AxeItem`, and `Items.SHEARS` checks on Vwooper, log stripping, and pumpkin carving with standard tags and `ToolActions` so modded/modular tools work seamlessly.
  - Assigns accurate `MapColor` values to all 89 previously invisible (`MapColor.NONE`) blocks for vanilla maps and minimaps, fixes light leakage on 8 wooden blocks, and restores `noCollission` on 6 buttons/pressure plates.
  - Fixes `arkan_wall_recipe_1` mistakenly crafting slabs, fixes `penumbral_vines` frisbee duplication and misplaced `penumbral_vines_end` loot table, migrates hardcoded block/entity drops to data-driven JSON loot tables with Looting & Shears support, and adds 34 missing standard block/item tags.

### Worldgen, Client Rendering & Localization
- **Worldgen Protection**: Adds 3×3 `WorldGenRegion` bounding-box clamping and safe template loading to `StructureFeature` and altar/ruin placement, prevents `ArkanBungle` negative `Math.pow` `NaN` holes and `high_slipstone_spawning` from carving through End Cities, and removes deleted-block remnants from `slipstone_ruins.nbt`.
- **Client Rendering Fixes**: Fixes 11 GL render-state leaks in `HexTruthOverlay`, restores `ModelSentinel` fist animations and `ModelAnklorNewNew` tail axis, enables projectile spin on Battle Frisbee & Penumbral Disk renderers, caches sentinel emissive `RenderType` instances, and repairs broken custom models (`reachingmarula.json`, `penumbra_door.json`).
- **Full Localization**: Fixes the `enchant.endlessbiomes.*.desc` key typo for Enchantment Descriptions and replaces 45+ hardcoded English tooltips, altar names, and command messages with translatable keys (built-in `en_us` and `zh_cn`).

---

**Endless Biomes Bug Fixes（无尽群系 Bug 修复）** 是一款面向 **无尽群系（Endless Biomes）** 的非侵入式 Bug 修复、性能优化与模组兼容附属模组。所有主要修复模块均可在 `endlessbiomesbugfix-common.toml` 与 `endlessbiomesbugfix-client.toml` 中按需开关。

### 严重玩法与稳定性修复
- **诅咒喝牛奶永久卡在 `0:00` 死循环**：彻底根治喝牛奶后各类诅咒永久停在 `0:00` 无限复发（重进存档甚至重装仍残留）的问题；喝牛奶现在会精准将诅咒剩余时间减半并彻底清除 `<= 1 tick` 残留，同时在登录/死亡时自动清理旧存档遗留的 `*Ticks` 键；并修复 `/hexclear` 误清正面 Buff 的问题。
- **困惑诅咒（Hex of Perplexion）复制/吞物与崩溃**：将原版双端各自随机换格重构为纯服务端 `ServerPlayer` 原子交换槽位并同步容器，彻底消除物品复制、吞物及非玩家实体越界崩溃。
- **末地祭坛与虚空瓶安全切维**：将原版直接发送 `WIN_GAME` 数据包（误触发终末之诗并导致玩家状态异常）替换为安全跨维度传送与兜底落脚平台，并将单刻 587,520 格同步搜索末地祭坛重构为基于区块段标记的极速扫描。
- **专用服务端与联机崩溃修复**：修复 9 处游戏模式检测直调 `Minecraft.getInstance()` 导致的物理专用服崩溃，为 `LoadedCoreItem#isFoil` 补齐空玩家判空，并修复位移灵攻击与 `Vwooping` 附魔的 `ServerPlayer` 二次偏移传送错位。
- **战斗、弹射物与物品修复**：
  - 修复战斗飞盘盾反无限刷盘、无主吞盘、静态 `PROJECTILE_ITEM` 污染、插箭计数下溢、缺失飞行寿命上限，以及爆裂飞盘二次连爆。
  - 修复半影弹簧垫高空下坠反向猛砸、共享之痛反伤递归与抢击杀、真理诅咒引导粒子因 `amplifier >= 1` 错判而完全不显示、虚空空气装瓶误清空整段真理效果、64 位世界种子截断致虚空涌动概率恒为 `0`，以及安克洛肉饱和度错填 `8.0F`（96 点）的问题（修正为 `0.8F`，支持配置关闭）。

### 性能优化与模组兼容
- **服务端 TPS 大幅优化**：消除虚空风暴服务端每玩家每刻 48,000 次 `isEmptyBlock` + 1,280 次噪声空跑，重构 `BlockTickerEntity` 双端 262,144 格扫描与氡块全实体排序扫描，停用 2 个占位块的 10 tick 永久自调度，消除破败祭坛 `sendBlockUpdated` 泛洪与 `performPrefixedCommand` 命令开销，并加固 `workQueue` 防止任务泄漏与异常击穿。
- **实体分类与追踪半径收敛**：修正 4 种实体的 `MobCategory` 错配，并将 10 种实体原本高达 `64~96` 区块的追踪半径收敛至标准的 `6~10` 区块。
- **内置 End Biomes 群系插件加固**：修复原模组末地群系注入插件的并发安全（`ConcurrentHashMap`）、高频反射开销、重复权重注册、`LevelStem` 空指针与地表规则覆盖问题，显著改善与 `End's Phantasm`、`Unusual End` 等基于 `TheEndBiomeSource` 的末地群系模组共存稳定性。*（注：像 Nullscape 这样直接用 `multi_noise` 替换末地维度的模组属于底层架构互斥，本补丁不会强行覆写数据包。）*
- **工具兼容、配方、战利品与地图显示**：
  - 将 `Vwooper` 挖掘、4 种原木去皮与南瓜雕刻中硬编码的 `PickaxeItem`/`AxeItem`/`Items.SHEARS` 替换为标准标签与 `ToolActions`，完整兼容各类模组与模块化工具。
  - 为全部 89 个缺失 `MapColor` 的方块补齐地图色（修复原版地图与小地图隐形），修复 8 个木质方块漏光与 6 个按钮/压力板碰撞箱。
  - 修复 `arkan_wall_recipe_1` 错出半砖、修复 `penumbral_vines` 刷盘与错放目录的 `penumbral_vines_end` 战利品表，将硬编码掉落迁入支持抢夺与剪刀的标准 JSON 战利品表，并补齐 34 组缺失标准标签。

### 世界生成、客户端渲染与本地化
- **世界生成保护**：为 `StructureFeature` 及祭坛/遗迹放置补充 3×3 `WorldGenRegion` 裁剪框与安全模板加载，修复 `ArkanBungle` 负底数 `Math.pow` 产生 `NaN` 挖穿末地城、阻止 `high_slipstone_spawning` 覆盖末地城，并清理 `slipstone_ruins.nbt` 残留已删方块。
- **客户端渲染修复**：修复真理诅咒覆盖层 11 处 GL 渲染状态泄漏、哨兵模型双拳僵死、安克洛模型摆尾轴错误、战斗飞盘/半影圆盘投射物不旋转、发光层每帧新建 `RenderType`，以及 `reachingmarula.json` 与 `penumbra_door.json` 模型贴图报错。
- **全面本地化**：修复附魔描述键名 `enchant.endlessbiomes.*.desc` 拼写错误以兼容 Enchantment Descriptions，并将 45+ 处硬编码英文物品提示、祭坛名称与命令反馈改为标准翻译键（内置简体中文与英文语言包）。
