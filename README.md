# Hollow Frost · 终末雪原

简体中文 · [English](README.en.md)

**Minecraft Java 1.21.1 · NeoForge 21.1.268 · Java 21 · Hollow Frost 2.11.4**

《终末雪原》是一款受つくみず《少女终末旅行》启发的非官方 Minecraft 世界生成模组。你从一间半塌的避难所醒来，门外停着一辆双座履带车。沿雪地里时断时续的公路前进，在废弃街区收集补给，再到支撑柱里寻找通往上层的电梯。

## 世界与玩法

- **三层主世界**　默认街面位于 Y=64、304 和 544。底层遍布工业管道，中层以住宅和交通设施为主，顶层能看到浅色高塔。主世界可建造高度为 −64 至 2031。
- **17 种等权布局**　城市可以沿河岸、环路或多个中心展开。纪念碑城单独生成整齐的混凝土高碑阵。其他城市各有一座可进入的大图书馆。出城路向旷野延伸数百格后逐渐断裂。
- **立体探索**　沿地面道路与三层高架穿行，进入楼内、车站和地下街区。天坑会切开地下大厅，断桥和残梯有时需要自己搭路。旷野里散落着废弃村落、铁塔和车辆残骸。
- **跨层交通**　支撑柱内设螺旋阶梯和 Create 升降机。约一成电梯自供电，一成需要接入 FE，其余为报废井。进入轿厢后用滚轮选层，右键操作面板确认。
- **照明**　履带车前灯随车头转向。车灯和固定探照灯的光斑从中心向边缘渐暗。可放置的探照灯支持调节方向和俯角，最远照射 32 格，接收红石信号时关闭。

## 安装与必需前置

1. 准备 Minecraft Java 1.21.1、NeoForge 21.1.268 和 Java 21。
2. 将 `hollow-frost-neoforge-1.21.1-2.11.4.jar` 与下表九个独立 JAR 放进实例的 `mods/`。联机时客户端与服务器使用相同版本。
3. 新建普通世界。模组自带主世界高度配置，与 Beyond Y 冲突。升级前备份旧存档，旧区块与早期 Sable 机械车保留原状。已有的 `hollowfrost:half_track` 会使用新版尾梯与碰撞，无需重新生成。

| 必需模组 | 版本 | 文件名 |
| --- | --- | --- |
| Copycats+ | 3.0.11+mc.1.21.1-neoforge | `copycats-3.0.11+mc.1.21.1-neoforge.jar` |
| Create | 6.0.10 | `create-1.21.1-6.0.10.jar` |
| Create Aeronautics | 1.3.3 | `create-aeronautics-bundled-1.21.1-1.3.3.jar` |
| Create: Connected | 1.3.4-mc1.21.1 | `create_connected-1.3.4-mc1.21.1.jar` |
| Create Crafts & Additions | 1.6.0 | `createaddition-1.6.0.jar` |
| Drive-By-Wire | 0.3.0 | `drivebywire-0.3.0.jar` |
| FramedBlocks | 10.6.3 | `FramedBlocks-10.6.3.jar` |
| Sable | 2.0.6 | `sable-neoforge-1.21.1-2.0.6.jar` |
| Tracks | 1.0.1 | `tracks-neoforge-1.21.1-1.0.1.jar` |

Create 自带 Flywheel、Ponder 和 Registrate。Aeronautics 包含 Simulated 和 Offroad。其余内嵌库也随对应模组加载。请按表中版本安装，避免重复添加内嵌组件。

## 驾驶与装载

在新世界避难所南门外找车，默认车位约为 X=−5、Z=10。每个新主世界交付一次。旧存档可用管理员命令 `/summon hollowfrost:half_track ~ ~ ~` 在空地放置新车。

| 操作 | 效果 |
| --- | --- |
| 从车尾向前走 | 三级踏板可直接走上，平地无需跳跃。支持 Lithium 0.15.4，安装与否均可 |
| 右键前座或车身前半段 | 坐上驾驶位。若已有人驾驶，改坐空闲的后座 |
| 右键后座或车尾踏板 | 可单独坐后座。后座不接管驾驶，前座仍可上人 |
| W / S | 前进、倒车，松开减速。平地满速前进约 6.73 格/秒，相当于原版疾跑的 1.2 倍 |
| 左右移动鼠标 | 车头跟随驾驶员的水平方向，停车时可原地转向。上下看和后座视角不影响方向。 |
| Shift | 下车 |
| 右键车尾木箱，或潜行右键车身 | 打开 27 格尾箱，物品随车辆保存 |
| 右键车头中央的圆灯 | 开关探照灯 |

避难所补给箱里有配对好的 Create 红石遥控器。手持遥控器对空右键进入控制模式，使用 W、S、A、D 驾驶，空格制动，再次右键退出。驾驶位上松开遥控按键后，左右移动鼠标即可重新接管方向。遥控需要车辆所在区块已加载，并处于同一维度的无线范围内。

## 可选扩展

### Cold Sweat 温度兼容

想启用体温生存玩法时，将 `ColdSweat-2.4.5.jar` 和独立兼容模组 `hf-coldsweat-neoforge-1.21.1-1.0.0.jar` 一起放入 `mods/`，然后重启游戏。联机时两端都安装。温度系统由 Cold Sweat 提供，兼容模组使用其数据接口为五种群系设置昼夜基础温度。

| 群系 | 午夜 | 正午 |
| --- | ---: | ---: |
| 岩石高地 | −24 °C | −11 °C |
| 冰冻荒原 | −13 °C | −1 °C |
| 废墟区 | −9 °C | 3 °C |
| 融水河道 | 2 °C | 11 °C |
| 灰烬荒原 | 6 °C | 28 °C |

实际环境温度还会受天气、热源和周围群系影响。移除兼容包后，Cold Sweat 会恢复默认的群系温度计算。

### 霜线 Frostline 32×32 材质包

将 `Hollow-Frost-Frostline-32x-1.0.0.zip` 原样放入客户端的 `resourcepacks/`。在「选项 → 资源包」中启用霜线，并将它排在「模组资源」上方。材质包为混凝土、玻璃、积雪、铜和 Create 工业铁等方块增加接缝、风化与色差。启用期间，其他世界里的同种方块也会采用这些材质。

## 寻路

有命令权限时，输入 `/locate structure hollowfrost:` 后按 Tab 查看完整列表。定位结果对应世界生成时的位置。

```mcfunction
/locate structure hollowfrost:shelter
/locate structure hollowfrost:grand_library
/locate structure hollowfrost:memorial_rows
/locate structure hollowfrost:self_powered_lift
```

## 从源码构建

设置 `JAVA_HOME` 指向 JDK 21。把九个前置 JAR 放入仓库的 `run/mods/`，或将 `HF_MODS_DIR` 指向已有模组目录。保留上表文件名，构建时会核对 [SHA-256 清单](gradle/dependencies.sha256)。Gradle Wrapper 首次运行需要联网。

| 环境 | 在仓库根目录执行 |
| --- | --- |
| Windows PowerShell | `.\gradlew.bat clean build` |
| Linux / macOS | `sh gradlew clean build` |

默认由 ModDevGradle 获取开发依赖。也可以将 `HF_MC_HOME` 指向含 `versions/` 和 `libraries/` 的本地游戏目录，使用已安装的 NeoForge 类库。默认实例名为 `1.21.1-NeoForge`，可用 `-Pprofile=实例名` 指定。

构建产物位于 `build/libs/hollow-frost-neoforge-1.21.1-2.11.4.jar`。温度兼容模组和霜线材质包分别独立发布。

## 原作与版权

原作《少女终末旅行》（少女終末旅行）由 **つくみず** 创作，动画由 **WHITE FOX** 制作。原作、角色、美术与动画的版权归原作者及各自权利人所有。

项目仅为非官方免费同人作品，不涉及任何商业盈利，严禁任何个人或渠道进行商用行为。

Hollow Frost 的原创代码按 [MIT 许可证](LICENSE) 发布。Minecraft、NeoForge 和各前置模组的版权及许可归各自作者或权利人所有。
