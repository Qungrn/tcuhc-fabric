TC UHC in fabric
------------

<3 gp: https://github.com/Gamepiaynmo/TC-UHC

## 地下模式（UNDERGROUND）

**请用独立的 UHC 服务器和新存档测试。** 原项目启动时会清理缺少 `preload` 标记的世界目录。请先备份，不要直接使用已有生存服的存档。

1. 使用 Minecraft 1.18.1、Fabric Loader 0.12.12 和 JDK 17。在服务端的 `mods` 目录放入构建产物中的正式 JAR，确保只安装一个 TC UHC 版本。
2. 管理员输入 `/uhc config`，在配置书中将 Game Mode 切换为 `UNDERGROUND`。也可在停服时将 `uhc.properties` 中的 `gameMode` 设为 `UNDERGROUND`。
3. 设置队伍数量和分队方式，让所有玩家选队或旁观，然后输入 `/uhc start` 并按提示确认。

地下模式开局后，参赛者和旁观者全程享有夜视和跳跃提升 II。头顶空间充足时，玩家能从平地跳上两格高的平台，跳不上三格高的平台。死亡、重连或喝牛奶后两种效果会自动恢复。比赛结束后停止续期。

玩家在主世界 Y=-44 至 26 的独立照明房间出生。每局随机选择起始层，在 15 个高度间轮换，同队玩家的房间上下分布。倒计时结束时，每位参赛者的经验等级设为 100 级，获得效率 100 钻石镐、64 个 TNT、打火石、无限 I 爆破弓、一支普通箭和终圈指南针。保留普通箭即可反复射击，弓和镐会消耗耐久。

### 随机附魔书

出生房装备箱、抗火箱、隐身箱、速度箱、金苹果箱和爆破弓升级核心箱，每箱独立有 1/3 的概率额外生成 1 本附魔书。每本从 Minecraft 1.18.1 的全部原版附魔中等概率选一种，使用该附魔的原版最高等级，包括宝藏附魔和诅咒。可在铁砧上将附魔书用于兼容的装备。

旧地图中，仍保留原始物品的补给房和工坊宝箱会在玩家靠近时参与一次抽取。已搜刮或改放物品的箱子不会补书，重启不会重新抽取。100 级经验只在开局发放，复活时不会重置。

爆破弓命中实体或方块时爆炸。命中岩壁还会沿射击方向开出约 6 格通道，可以横跨空洞继续开挖。基岩会挡住通道，开路效果不会清除液体。近距离爆炸会伤到自己。

沿用普通模式的淘汰和复活规则。复活时优先使用个人出生层，已超出安全范围时改到圈内其他安全高度。复活时若背包里没有终圈指南针，会补发一枚，其他开局装备只发放一次。地下模式中，从 5 格及以内高度落地免受普通摔落伤害，超过 5 格时受到原摔落伤害的三分之一。

水平缩圈沿用原设置。垂直安全区从 Y=-64 至 100 开始，下限始终为 Y=-64，上限从开局起逐步下降，到洞穴关闭时间（默认第 85 分钟）降至 Y=-24 并保持。计分板显示实时安全高度，越界每秒受到 1 点基础伤害。

### 终圈指南针

每局开局时按最后阶段开始时的预计边界大小随机选定最终圈心，所有参赛者的终圈指南针都指向这个位置。进入最终阶段时，边界按原定时间和大小向该位置收拢。无需放置磁石。

在主世界用主手或副手拿着指南针，快捷栏上方每秒显示到最终圈心的水平距离，以及到达 Y=-24 或更低位置还需下降的格数。当前安全区仍在移动，途中也要留意边界。管理员可在开局后用 `/give @s minecraft:compass{TcUhcFinalCompass:1b} 1` 测试，手持后会自动绑定本局圈心。

### 地下补给房

开局后，主世界在玩家附近的已加载区域按种子分批生成补给房，旁观巡图也会触发生成，原来已预生成的区块也适用。每个 32×32 格区域最多新生成一间。相邻区域的宝箱分布在不同高度带，分别为 Y=-56 至 -37、-32 至 -13、-8 至 11、16 至 35。旧版补给房会保留，分层补给房使用单独的生成记录。房间有深板岩砖地面、四根彩色立柱和海晶灯，每箱有一件下表中的补给和一个 TNT 快速铺设器。

| 立柱颜色 | 补给 |
| --- | --- |
| 橙色 | 抗火药水 ×1 |
| 紫色 | 隐身药水 ×1 |
| 浅蓝色 | 速度药水 ×1 |
| 黄色 | 普通金苹果 ×1 |

金苹果补给箱的基础概率为 2%。前 9 个符合条件的箱子均未出金苹果时，第 10 个必出。全图累计最多 5 个金苹果补给箱，开箱、破坏箱子、重启都不会重置计数。此限制只针对地下补给房，不影响其他来源的金苹果。

遇到边界、液体、已有容器等障碍时，每个区域在相同高度带内最多尝试 8 个位置，换点不会重复抽奖。生成记录随世界保存。旧版补给箱在玩家靠近后检查，仍保留原始双药水和铺设器、没有其他物品的箱子会更新为新配置并计入抽奖。已搜刮的箱子不会补货。

### 爆炸弓 Pro Max

寻找绿色立柱、紫水晶屋顶的地下工坊。每座工坊都有工作台，箱内固定有 1 枚「爆破弓升级核心」，再随机放入 1 颗末影珍珠或 1 枚遁影石，两者各有 50% 的概率。每个 32×32 格区域最多生成一座工坊，独立于补给房，位置处在另一高度带。旧版工坊仍保留原始物品的箱子会在玩家靠近时更新一次，已取走的奖励不会因更新或重启而补回。

收集 3 枚核心后，在任意 3×3 工作台正中央放一把开局爆破弓或普通弓。按下图每格放 1 枚核心，点代表留空。普通紫水晶碎片不能代替核心。配方只在地下模式对局中生效，需要手动摆放。

```text
三连发         多重射击
核 · ·         核 核 核
核 弓 ·         · 弓 ·
核 · ·         · · ·
```

- 三连发也可以放在最右列。松弦时先发一箭，随后每隔 4 游戏刻（约 0.2 秒）沿原方向再发一箭，共 3 箭。
- 多重射击也可以放在最下排。左、中、右同时发射，侧箭各偏 12°。
- 普通爆破弓的单箭爆炸威力为 1.5，最大伤害半径约 3 格。两种 Pro Max 的单箭爆炸威力均为 1.0，最大伤害半径约 2 格。实际伤害受距离和遮挡影响。三种弓命中方块时，除爆炸外，每支箭还会沿飞行方向向前采样约 6 格，开出截面为 3×3 的通道。多重射击的三条通道合起来可能更宽。每次只按一次普通拉弓消耗箭和耐久。原弓的附魔和耐久会保留，已升级的弓不能再次升级或切换分支。

管理员测试时，可用 `/give @s minecraft:amethyst_shard{TcUhcBowCore:1b} 3` 获取 3 枚带标记的核心。指令生成的物品显示为普通紫水晶碎片。

### 遁影石

地下模式对局中，在主世界手持遁影石右键，立即将自己随机传送到周围 15～25 格的地下落点。水平距离至少 15 格，含高差的直线距离最多 25 格。落点在当前安全区内，只使用已加载区块，脚下有可站立的实心方块，脚部和头部有两格空气，周围 3 格内没有其他非旁观玩家。

成功后清空速度与摔落距离，冷却 1 秒，生存模式消耗 1 枚。找不到合适落点时保留道具，不会挖开地形。管理员可用 `/give @s minecraft:heart_of_the_sea{TcUhcEscapeStone:1b,display:{Name:'{"text":"遁影石"}'}} 1` 测试，普通海洋之心没有传送功能。

### TNT 快速铺设器

手持铺设器，朝目标方向右键。以脚部高度和水平朝向为准，在正前方及右侧相邻一列的第 2、4、6……30 格各放一排，共 15 排、30 个 TNT。沿途普通岩石会被挖开。最远一排的两个 TNT 会同时点燃，4 秒后爆炸，后续按原版规则连锁。使用后请立即后撤。

每个道具自带一次铺设所需的 TNT，不扣背包里的 TNT。成功后冷却 4 秒，生存模式消耗一个铺设器。整条路线需要在已加载区域和世界边界内，遇到容器、液体、基岩、带电位置等障碍时整次取消，保留道具。

管理员可在地下模式开局后用 `/give @s minecraft:prismarine_shard{TcUhcTntDeployer:1b} 1` 获取测试用铺设器。指令生成的物品显示为海晶碎片，普通海晶碎片没有铺设功能。

运行 `gradlew.bat build` 可编译并执行测试。正式 JAR 位于 `build/libs`，文件名不含 `dev` 或 `sources`。开发服需要 LazyDFU、Carpet 和 Lithium 时，可用 `gradlew.bat runServer -PdevMods`。

Changes:

- Modified emerald trade: 1 -> \[3, 6\]
- Reduced the effect duration of oxeye daisy suspicious stew to +1 hp
- Librarian villager has only maximum trade amount 1 for each enchant book trades
- (1.16+) Added netherite scrap trade: 1 -> \[20, 32\]
- Make the stronghold closer to (0, 0)
- Nether fortress or bastion remnant will be chosen randomly, the chosen one will and only will be generated at nether (0, 0)
  - The not-chosen one will generate vanillaly
  - Bastion remnant is allowed to be generated in basalt deltas biome
- Lighting sound will be played when a player dies
- You can right click a wither skeleton skull block with a moral item to respawn the player
- End crystal deals more damage with less distance to player
  - Its damage now scales with difficulty

New structures

- Ender Pyramid
  - Similar to Ender Altar, but with more challenging layout and more bonus
- Greenhouse
  - Generated in biomes which don't rain
  - There some plants e.g. flowers and mushroom inside
- Villain House
  - Generated in forests
  - Spawns 1~2 villains. A villain can be a witch, a vindicator or a pillager

In dev branch
- 1.18.x
