# Kaleidoscope Client Enhanced (`kaleidoscope_client_enhanced`)

面向全系列 7 个 Kaleidoscope CraftEngine 附属插件（厨房、烧烤、酒馆、世界名酒、中华美食、下界、末地）的**统一多版本 Fabric 客户端增强模组**。单 JAR 即插即用，**无需安装 Fabric API**，直接替代原有的 `KaleidoscopeTundraPrediction` 与 `KaleidoscopePrivateCompanion`（已在 `fabric.mod.json` 声明 `conflicts` 防止重复安装）。

---

## 支持版本与产物

单条命令即可构建全部 **10 个**独立客户端 JAR（输出至 `build/libs/`），无缝覆盖 Minecraft **`1.21`–`26.3` 全部 17 个官方正式版**：

| 覆盖 Minecraft 正式版 | `fabric.mod.json` 范围 | 产物文件名 | 字节码 / Java 要求 | Fabric Loader |
| --- | --- | --- | --- | --- |
| `1.21`、`1.21.1` | `>=1.21 <=1.21.1` | `KaleidoscopeClientEnhanced-<version>+mc1.21.1.jar` | Java 21 (`major 65`) | `>=0.16.0` |
| `1.21.2`、`1.21.3` | `>=1.21.2 <=1.21.3` | `KaleidoscopeClientEnhanced-<version>+mc1.21.3.jar` | Java 21 (`major 65`) | `>=0.16.7` |
| `1.21.4` | `1.21.4` | `KaleidoscopeClientEnhanced-<version>+mc1.21.4.jar` | Java 21 (`major 65`) | `>=0.16.14` |
| `1.21.5` | `1.21.5` | `KaleidoscopeClientEnhanced-<version>+mc1.21.5.jar` | Java 21 (`major 65`) | `>=0.16.10` |
| `1.21.6`、`1.21.7`、`1.21.8` | `>=1.21.6 <=1.21.8` | `KaleidoscopeClientEnhanced-<version>+mc1.21.8.jar` | Java 21 (`major 65`) | `>=0.16.14` |
| `1.21.9`、`1.21.10` | `>=1.21.9 <=1.21.10` | `KaleidoscopeClientEnhanced-<version>+mc1.21.10.jar` | Java 21 (`major 65`) | `>=0.17.2` |
| `1.21.11` | `1.21.11` | `KaleidoscopeClientEnhanced-<version>+mc1.21.11.jar` | Java 21 (`major 65`) | `>=0.18.4` |
| `26.1`、`26.1.1`、`26.1.2` | `~26.1` | `KaleidoscopeClientEnhanced-<version>+mc26.1.jar` | Java 25（去混淆原生映射） | `>=0.18.5` |
| `26.2` | `~26.2` | `KaleidoscopeClientEnhanced-<version>+mc26.2.jar` | Java 25（去混淆原生映射） | `>=0.19.0` |
| `26.3` | `26.3` | `KaleidoscopeClientEnhanced-<version>+mc26.3.jar` | Java 25（去混淆原生映射） | `>=0.19.3` |

---

## 核心功能一览

- **原版风格状态效果 HUD 与物品栏面板**（`ict_kaleidoscope:effect_sync/v1`）
  - 右上角 24×24 原版风格 MobEffect 图标 HUD（区分正面/中性/负面边框与剩余时间闪烁）。
  - 物品栏内统一展示全部 **58 种**公开与私有附属状态效果，支持完整中英文本地化名称与旧版键回退。
- **截图风格注视方块 HUD 卡片**（`ict_kaleidoscope:block_hud/v1`）
  - 注视厨具、酿造桶、酒柜、烧烤架等交互方块时渲染精美信息卡片，支持物品/精灵图标、自定义模型、附魔光效、紧凑网格、进度条、状态行与底部计数提示。
- **酒馆微醺（Tipsy）视觉体验**
  - 还原上游微醺镜头摇晃倾斜（可调倍率）与可开关的暖色微醺暗角（可调强度）。
- **全系列公开 & 私有上游客户端特效整合**
  - 移动与物理预测：冻原行者（含合成雪层）、热带行者、岩浆潜泳视野去雾、多段跳、逆重力、幽灵、船长碰撞、梦境漂浮、航海大师、胀气、草丛潜行渲染。
  - 视觉、动画与交互：烫手食物物品栏角标、厨师村民/僵尸外观、调酒摇酒器/榨油机/交替烤串第一与第三人称动画、烤串同步音效、麻痹准星晃动、垃圾桶座位界面遮罩、哦耶耶音乐、寻宝透视描边、敌意探测、玻璃酒具与画作碰撞箱形状连接。

---

## 客户端配置

配置文件位于游戏目录下的 **`config/kaleidoscope_client_enhanced.json`**（首次启动自动生成，游戏内按 `F3+T` 重载资源时支持热重载）：

```json
{
  "vanillaTopRightEffectHud": true,
  "blockHudEnabled": true,
  "blockHudBottomCounter": true,
  "tipsyRollMultiplier": 1.0,
  "tipsyVignetteEnabled": true,
  "tipsyVignetteStrength": 1.0,
  "hotFoodBadgeEnabled": true,
  "ohhYeYeMusicEnabled": true,
  "treasureSenseXrayEnabled": true
}
```

| 配置项 | 默认值 | 说明 |
| --- | --- | --- |
| `vanillaTopRightEffectHud` | `true` | 是否启用右上角原版风格 24×24 状态效果 HUD |
| `blockHudEnabled` | `true` | 是否启用注视方块 HUD 信息卡片 |
| `blockHudBottomCounter` | `true` | 是否显示方块 HUD 底部计数栏 |
| `tipsyRollMultiplier` | `1.0` | 微醺镜头摇晃倍率（范围 `0.0`–`3.0`，`0` 关闭） |
| `tipsyVignetteEnabled` | `true` | 是否启用微醺暖色暗角 |
| `tipsyVignetteStrength` | `1.0` | 微醺暖色暗角强度（范围 `0.0`–`2.0`） |
| `hotFoodBadgeEnabled` | `true` | 是否显示烫手食物物品角标 |
| `ohhYeYeMusicEnabled` | `true` | 是否启用哦耶耶客户端音乐效果 |
| `treasureSenseXrayEnabled` | `true` | 是否启用寻宝感应方块/实体透视高亮 |

---

## 一键构建

需要 **JDK 25**（`1.21.x` 子模块通过 `--release 21` 编译并输出 Java 21 字节码，`26.1` / `26.2` / `26.3` 子模块编译为 Java 25）：

```bash
# 校验 :common 通信契约，并一次性构建与汇总全部 10 个 MC 版本 JAR 到 build/libs/
./gradlew buildAllClientJars
```

Windows PowerShell 示例：

```powershell
$env:JAVA_HOME = '<path-to-jdk25>'
.\gradlew.bat buildAllClientJars --console=plain
```

> 本地离线开发如需绕过 Loom 对 `26.x` 的联网解析，可额外传递可选参数 `-PtundraClientClasspathFile=<classpath文件> -PtundraClientMixinJar=<mixin.jar>`；默认（含 CI）完全自包含，无需任何额外参数。

---

## 开源协议 / License

本项目采用 [MIT License](LICENSE) 开源发布。
