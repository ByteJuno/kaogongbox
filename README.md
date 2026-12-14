# 考公小盒 (KaoGongBox)

纯离线原生 Android 考公速记小游戏盒子（Kotlin + Jetpack Compose，`minSdk 26` / `targetSdk 36`），在碎片时间轻松巩固高频考点。

## 功能特色

### 1. 游戏盒子首页
- **可扩展架构**：通过 `GameRegistry` 统一注册小游戏模块，底层 `BoxStorage` 按游戏 ID 隔离本地存储。
- **每日练习统计**：自动统计今日完成局数、连续打卡天数与累计练习局数。
- **柔和视听反馈**：内置无外部音频依赖的 PCM 合成木鱼/五声音阶提示音与分场景震动反馈，支持在首页或游戏内随时开关。

### 2. 首款内置小游戏：百化分消消乐
- **4×6 清新马卡龙棋盘**：淡粉百分数卡片 + 淡紫上下分数线卡片，配对成功原地留白不移位；误触同色卡片自动切换选中，异色配错红框抖动提示。
- **38 组考公高频百化分**：
  - **基础整数（19 组）**：`1/2` 到 `1/20`
  - **高频小数（19 组）**：`1/1.5`、`1/2.7`、`1/3.5`、`1/4.5`、`1/8.5`、`1/10.5` 等资料分析常见小数分母
- **4 种练习模式 + 自动弱项强化**：支持 `全部混合` / `基础整数` / `高频小数` / `弱项强化`；系统自动记录配错、提示次数与慢反应卡片，并在弱项模式中优先抽题。
- **百化分对照表 & 通关复盘**：内置可按 `全部 / 整数 / 小数 / 弱项` 筛选的助记对照表，通关时展示用时、准确率、最高连击及本局易错卡片速览。

## 扩展更多小游戏

在 `app/src/main/java/com/kaogongbox/core/GameRegistry.kt` 中注册新的 `MiniGameSpec` 即可接入首页，游戏存档可通过 `BoxStorage.getGameString(gameId, key)` / `putGameString(gameId, key, value)` 自动隔离持久化。

## 本地构建与测试

需要 JDK 21 与 Android SDK（在 `local.properties` 配置 `sdk.dir`）：

```powershell
# 运行 JVM 单元测试
$env:JAVA_HOME = "D:\DevTools\Java\jdk-21"
.\gradlew.bat testDebugUnitTest

# 构建正式版签名 APK
.\gradlew.bat assembleRelease
```
