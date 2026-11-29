**Endless Biomes Bug Fixes** is a non-invasive bug-fix, performance, and mod-compatibility addon for **Endless Biomes**, fixing permanent Hex loops, item dupes, server lag, worldgen issues, and visual glitches while keeping original gameplay intact.

## What It Fixes
- **Hex & Crash Fixes**: Fixes Hex effects staying permanently stuck at `0:00` after drinking milk (and `/hexclear` wiping good buffs), fixes Hex of Perplexion item duping/deletion and crashes, fixes dedicated server crashes, and repairs double-offset teleport desyncs.
- **Dimension Transfer & Worldgen**: Replaces broken End Poem transfers on End Altars / Void Bottles with safe teleportation and fast altar search, improves End biome injection coexistence with other End mods, and prevents chunkgen errors and End City carving.
- **Server TPS & Entities**: Eliminates heavy per-tick Void Gust and huge block/entity scan lag, idle block self-scheduling, and packet/command spam; fixes entity categories and clamps oversized 64–96 chunk entity tracking ranges.
- **Combat, Tools, Maps & Loot**: Fixes Battle Frisbee dupes/deletions, Spring Pad slam-downs, invisible Void Rise particles, wrong recipes/loot tables, and Anklor Flesh saturation; adds map colors for 89 blocks and standard tags for modular tools.
- **Rendering & Localization**: Fixes Hex of Truth HUD OpenGL leaks, restores Sentinel/Anklor animations and spinning frisbees, repairs broken models, fixes Enchantment Descriptions keys, and localizes hardcoded tooltips and messages (`en_us` / `zh_cn`).

All major fixes can be toggled in `endlessbiomesbugfix-common.toml` and `endlessbiomesbugfix-client.toml`.  
Source Code: https://github.com/hp3081925122/endless-biomes-bug-fixes

---

**Endless Biomes Bug Fixes（无尽群系 Bug 修复）** 是面向 **无尽群系（Endless Biomes）** 的非侵入式漏洞修复、性能优化与兼容性补丁模组，在保留原版玩法的前提下修复诅咒死循环、刷物、卡顿、世界生成与渲染缺陷。

## 修复内容
- **诅咒与崩溃修复**：根治喝牛奶后诅咒永久卡在 `0:00` 死循环及 `/hexclear` 误清正面 Buff，修复困惑诅咒刷物/吞物与崩溃、专服崩溃，以及攻击传送二次偏移错位。
- **跨维传送与世界生成**：将末地祭坛与虚空瓶误触发终末之诗改为安全切维与极速祭坛搜索，加固末地群系注入以提升与其他末地模组的共存稳定性，并防止结构越界报错与挖穿末地城。
- **服务端卡顿与实体优化**：消除虚空风暴及超大范围方块/实体扫描卡顿、闲置方块自调度与发包/命令刷屏，修正实体分类并将 64~96 区块异常追踪半径收敛至标准范围。
- **战斗、地图、工具与战利品**：修复战斗飞盘刷盘/吞盘、弹簧垫反向猛砸、真理引导粒子不可见、错配方与安克洛肉异常饱和度，补齐 89 个方块地图色并将硬编码工具校验改为标准标签。
- **渲染与中英文汉化**：修复真理覆盖层 OpenGL 状态泄漏，恢复哨兵/安克洛动画与飞盘旋转，修复损坏模型与附魔描述键名拼写，并本地化硬编码提示与界面文本（内置中英文）。

所有主要修复项均可在 `endlessbiomesbugfix-common.toml` 与 `endlessbiomesbugfix-client.toml` 中独立开关。  
源码仓库：https://github.com/hp3081925122/endless-biomes-bug-fixes
