<div align="center">

# SimRegion 欢迎给项目star

**免 Root 修改 Android SIM 国家码 · 面向 Android 17+ 与严苛 ROM 的硬件规格级工具**

**简体中文** · [English](README.en.md) · [AI 智能体入口 (CLAUDE.md)](CLAUDE.md)

[![Download APK](https://img.shields.io/badge/GitHub%20Releases-下载%20APK%20v1.0.0-1f6f3b?style=flat-square)](https://github.com/Leon-Ning-san/SimRegion/releases/latest)
[![Android](https://img.shields.io/badge/Android-8.0%20--%2017%2B%20(API%2026--37)-242424?style=flat-square)](app/build.gradle.kts)
[![No Root](https://img.shields.io/badge/Root-不需要%20(Shizuku)-242424?style=flat-square)](https://github.com/RikkaApps/Shizuku)
[![Zero Network](https://img.shields.io/badge/网络权限-零声明%20(完全离线)-141414?style=flat-square&labelColor=242424&color=1f6f3b)](app/src/main/AndroidManifest.xml)
[![AI Native](https://img.shields.io/badge/AI--Native-JSON%20CLI%20%2B%20Skills-242424?style=flat-square)](tools/simregion-cli.py)
[![License](https://img.shields.io/badge/License-Apache--2.0-686868?style=flat-square)](LICENSE)

*不解锁 Bootloader · 不 Root · 不改实体 SIM · 不联网 · 一键安全还原*

<br />

<img src="docs/ui-preview.png" alt="SimRegion 四屏界面预览（脱敏演示数据）：卡槽像素屏、地区技术线稿、五段式链路诊断、本机规格铭牌" width="100%" />

<sub>四屏界面预览（脱敏演示数据）：卡 1 覆写为 <code>JP</code>，卡 2 保持原始 <code>CN</code>，五段式链路探测全绿通过。</sub>

</div>

---

## 为什么做 SimRegion？

很多海外应用、AI 服务与地区化功能在启动时会读取系统报告的 **SIM 国家码（`simCountryIso`）** 来判断用户所在地区。国内双卡用户或出境漫游用户往往会遇到：

- ❌ **不想为了改个地区去解锁 BL / Root 手机**，影响银行应用、系统 OTA 与保修；
- ❌ **老工具在 Android 17 / 新版安全补丁 / 部分大厂 ROM 上直接保存失败**（系统拦截 shell UID 直接调用 `CarrierConfigManager.overrideConfig()`）；
- ❌ **担心误伤实体卡或其他模块配置**，不敢随便写入，还原时又怕把别的工具写进去的 VoLTE / 5G CarrierConfig 一并清空；
- ❌ **报错像黑盒**，失败了只弹一行异常，不知道是权限、Shizuku 还是系统接口签名的问题。

**SimRegion** 用干净透明的工程架构与「白色无影棚里的技术规格书」视觉语言，把这件小事做到极致：

| 对比维度 | 传统 Root / 改机方案 | 早期免 Root 工具 | **SimRegion** |
|---|---|---|---|
| 是否需要 Root / 解锁 BL | 需要 | 不需要（Shizuku） | **不需要（Shizuku）** |
| Android 17 / 严苛固件适配 | 视模块而定 | Shell 直调易被拦截报错 | **三进程 + 短时 Instrumentation 权限委托** |
| 双卡独立管理 | 复杂 | 基础支持 | **双卡独立状态卡 + 10:9 点阵像素仪表盘** |
| 安全还原保护 | 风险较高 | 仅支持少数 MCC 或传空清除 | **55+ 组全球单一国家 MCC 智能识别，绝不传 `null`** |
| 排障与链路透明 | 看日志猜原因 | 无内置自检 | **内置 `D_01–D_05` 五段式实时探测 + 一键复制 JSON** |
| 隐私与安全审计 | 良莠不齐 | 未提供审计门禁 | **零网络权限 · 禁备份 · 内置 `ApkToolSkills` 级静态审计 CLI** |

---

## 核心亮点

### 1. 真·免 Root，原生适配 Android 17+ 权限限制
- 采用 **`:ui` 独立界面进程 + 非导出宿主服务 + Shizuku `UserService` 短时 `Instrumentation`** 三进程协作架构。
- 通过一次性随机 Token + UID 归属核验完成握手后，仅临时委托 `MODIFY_PHONE_STATE` 与 `READ_PHONE_STATE`，以应用自身包身份调用 `CarrierConfigManager.overrideConfig(subId, bundle, false)`，执行结束即自动收回权限，界面进程不受 `--no-restart` 影响。
- Android 14 及以下（API < 35）启动前自动检测是否已有其他 shell 权限委托，绝不干扰设备上的其他工具。

### 2. 严格安全边界：只动一个非持久键
- **只写入 `sim_country_iso_override_string`（`persistent = false`）**：绝不修改实体 SIM、MCC/MNC、IMSI 或运营商名称。
- **绝不传 `null` 清除配置**：还原时仅精准写回原国家码，保留同一卡槽上其他工具写入的 VoLTE / 5G 等 CarrierConfig 项。
- **全球 MCC 智能还原 + SIM 身份锁**：内置 55+ 组单一国家 ITU-T E.212 MCC 映射（涵盖中/港/澳/台/日/韩/新/美/德/法/澳等），即使在安装前国家码已被其他工具改过也能准确还原；对多归属地 MCC（如 `310` / `234`）严格依赖本地 `subId + operatorNumeric` 快照，换卡时拒绝误用旧快照。
- **完全离线零联网**：`AndroidManifest.xml` 仅声明 `READ_PHONE_STATE`，**无 `INTERNET` 权限**，禁用备份（`allowBackup="false"`）与明文流量（`usesCleartextTraffic="false"`）。

### 3. 硬件规格书美学（4 屏极简信息架构）
- **卡槽**：10:9 黑色 5×7 代码点阵像素屏 + 单颗 `#94FF88` 状态 LED + 双卡实时状态与快捷入口。
- **地区**：灰棚 Nano-SIM 尺寸线稿（`FIG. 01`）+ 技术参数格 + 36 个常用地区按洲筛选搜索 + 两位自定义 ISO 码。
- **诊断**：`D_01`–`D_05` 五段式权限与接口波形屏，实时探测 `overrideConfig` 真实反射签名并支持一键复制结构化 JSON。
- **本机**：2×2 带动态条形码的硬件规格铭牌 + 三格点阵读数条 + `FIG. 02` 卡槽对照托盘与安全边界清单。

### 4. AI 原生 JSON CLI 与 Agent Skills
受 [ApkToolSkills](https://github.com/android-security-engineer/ApkToolSkills) 启发，仓库自带面向人机协作与自动化流水线的 AI 原生工具链：
- `tools/simregion-cli.py`：全部命令输出统一结构化 JSON，零日志刮取；支持 `help --format=json` 能力自发现与 `run` / `pipe` 单上下文错误隔离批处理。
- 内置静态 APK 安全门禁（`audit-apk`、`manifest-flags`、`api-surface`、`signing`），基于 OWASP Mobile Top 10 与 `apksigner` 校验 v2/v3 签名及风险分。
- 开箱即用的 Agent Skills：[simregion-audit](skills/simregion-audit/SKILL.md) 与 [simregion-ops](skills/simregion-ops/SKILL.md)。

---

## 三步快速上手

1. **准备 Shizuku**：在手机上安装并启动 [Shizuku](https://github.com/RikkaApps/Shizuku)（支持无线调试免电脑启动，或通过 ADB / Root 启动）。
2. **下载安装并授权**：前往 **[GitHub Releases](https://github.com/Leon-Ning-san/SimRegion/releases/latest)** 下载正式签名版 `SimRegion-v1.0.0-release.apk`（支持 APK Signature Scheme v2/v3 校验），安装后授予「电话状态权限」与「Shizuku 权限」。
3. **选卡改码 / 一键还原**：
   - 在 **「诊断」** 页确认 `D_01–D_05` 五项全部通过；
   - 切到 **「地区」** 页选择目标卡槽与国家/地区（或自定义两位国家码），点击 **「写入国家码」** 立即生效；
   - 需要恢复时点击 **「还原默认」**，系统国家码即刻恢复为物理 SIM 原值。

> **说明**：配置为非持久系统层覆盖，重启手机、开关飞行模式/刷新 SIM 或系统更新后可能自动失效，重新打开应用再次写入即可。网络接入地区（`networkCountryIso`）仍会显示实际基站所在地区，这属于正常现象。

### 新手防呆教程：免电脑启动 Shizuku（Android 11+）

> **开始前确认 2 件事**：① 系统为 **Android 11 及以上**；② 手机已连接 **Wi-Fi**（仅开手机流量无法使用无线调试）。

1. **打开 Shizuku 通知权限（关键！避免弹不出配对输入框）**
   - 进入手机 **设置 → 应用管理 → Shizuku → 通知管理**，打开 **允许通知**。
2. **开启「开发者选项」**
   - 进入 **设置 → 关于手机**，**连续点击 7 次**对应版本号，直到提示「您已处于开发者模式」：
     - **小米 / 红米（HyperOS / MIUI）**：连点「OS 版本 / MIUI 版本」
     - **OPPO / 一加 / 真我（ColorOS）**：进「版本信息」连点「版本号」
     - **vivo / iQOO（OriginOS）**：进「版本信息」连点「软件版本号」
     - **三星 / Pixel / 原生 Android**：连点「版本号 / Build number」
3. **无线配对并启动 Shizuku（只需配对一次）**
   - 打开 **Shizuku** → 找到 **「通过无线调试启动」** → 点 **「配对」** → 点 **「开发者选项」**；
   - 找到 **「无线调试」**，先打开右侧总开关，再**点文字进入「无线调试」详情页**；
   - 点 **「使用配对码配对设备」**，屏幕会弹出 **6 位数字配对码**（**不要关掉此弹窗**）；
   - **直接下拉顶部通知栏**，在 Shizuku 通知里点 **「输入配对码」**，填入 6 位数字并发送；
   - 返回 **Shizuku** 首页点 **「启动」**，顶部显示 **「Shizuku 正在运行」** 即成功。
4. **回到 SimRegion 授权并生效**
   - 打开 **SimRegion**，依次点击 **「始终允许」** 授予电话状态权限与 Shizuku 权限；
   - 切到 **「诊断」** 页确认 5/5 全绿，再到 **「地区」** 页选卡写入目标国家/地区码即可。

<details>
<summary><b>常见翻车急救对照表（点此展开）</b></summary>

| 遇到的问题 | 原因与一秒解决办法 |
|---|---|
| 无线调试打不开 / 提示需要 WLAN | 必须连接 **Wi-Fi**，手机流量不行 |
| 弹出 6 位配对码后，下拉通知栏看不到输入框 | 回到第 1 步给 Shizuku 打开「允许通知」，或把 Shizuku 设为小窗/分屏后再配对 |
| 点「启动」一直转圈或失败 | 进开发者选项把 **「无线调试」关掉再重新打开**，再回 Shizuku 点启动 |
| OPPO / 一加 / 真我授权后操作失败 | 开发者选项最底部找到并开启 **「禁止权限监控」** |
| 手机重启后不能用了 | 正常现象！重启后无需重新配对，重开一次「无线调试」→ 进 Shizuku 点 **「启动」**（3 秒），再回 SimRegion 重新点一次写入即可 |
| 系统为 Android 10 或无 Wi-Fi | 手机开「USB 调试」连接电脑，按 Shizuku 页面「通过连接电脑启动」提示执行官方 `adb` 命令即可 |

</details>

---

## 技术原理（三进程协作流程）

```text
┌─────────────────────────────────────────────────────────────────────────┐
│  [1] :ui 进程 (MainActivity + ShizukuProvider)                          │
│      读取双卡快照 · 保存 subId + MCC/MNC 还原基准 · 发起串行写入请求       │
└───────────────────────────────┬─────────────────────────────────────────┘
                                │ 绑定宿主 & Shizuku UserService (AIDL)
                                ▼
┌─────────────────────────────────────────────────────────────────────────┐
│  [2] Shizuku UserService (Shell / Root UID)                             │
│      执行 /system/bin/am instrument -w -r --no-restart                  │
│           --no-hidden-api-checks --user current                         │
│      校验一次性 UUID Token + 目标 UID 归属 dev.simregion.app             │
│      调用 IActivityManager.startDelegateShellPermissionIdentity()        │
└───────────────────────────────┬─────────────────────────────────────────┘
                                │ 临时委托 MODIFY_PHONE_STATE + READ_PHONE_STATE
                                ▼
┌─────────────────────────────────────────────────────────────────────────┐
│  [3] 默认进程 (InstrumentationHostService + CarrierConfigInstrumentation)│
│      校验实际 simOperator == 预期 MCC/MNC                                │
│      仅写入 PersistableBundle{ sim_country_iso_override_string = iso }   │
│      调用 overrideConfig(subId, bundle, false) 并等待配置重载广播         │
│      结束即自动撤销临时权限委托 · 返回 Base64 结构化 JSON 结果            │
└─────────────────────────────────────────────────────────────────────────┘
```

---

## 本地构建、测试与安全自检

环境要求：Android SDK（API 36）与 JDK 17+（项目使用 Gradle 9.4.1 + AGP 9.1.1，已在 JDK 26 原生实测通过）。

```powershell
# 1. 运行全部 JVM 单元测试并构建 Debug APK
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug

# 2. 构建 Release APK 并执行 Vital Lint
.\gradlew.bat :app:assembleRelease

# 3. 一键运行静态 APK 安全、Manifest 标志与签名审计（输出结构化 JSON）
python tools\simregion-cli.py run skills\simregion-audit\scripts\audit.json --apk app\build\outputs\apk\debug\app-debug.apk

# 4. 运行 CLI 自动化测试
python -m unittest tools\test_cli.py -v

# 5. 连接手机通过 CLI 预检、安装并拉起
python tools\simregion-cli.py run skills\simregion-ops\scripts\preflight.json
python tools\simregion-cli.py deploy --apk app\build\outputs\apk\debug\app-debug.apk
python tools\simregion-cli.py launch
```

### 实测与安全门禁状态

- **真机实测**：已在 Android 双卡真机完成安装、双卡读取、`D_01–D_05` 实时 Probe（命中 `overrideConfig` 接口）以及单卡 `CN → JP` 覆写与系统属性核验。
- **自动化验证**：9/9 Android 单元测试通过、4/4 CLI 集成测试通过、GitHub Actions CI 全绿、Release Vital Lint 0 错误；正式签名 Release APK 通过全部安全不变量（零网络权限、`allowBackup=false`、`unprotectedNonLauncherCount=0`、v2/v3 签名校验通过，OWASP 风险分 **`2/100`**）。

---

## 致谢与开源协议

- 本项目遵循 [Apache License 2.0](LICENSE) 开源协议。
- 核心免 Root SIM 国家码思路与 Android 17 权限委托架构参考并致谢以下开源项目：
  - [Ackites/Nrfr](https://github.com/Ackites/Nrfr)（Apache-2.0）
  - [JHR-deve/Nrfr-Android17](https://github.com/JHR-deve/Nrfr-Android17)（Apache-2.0 / MIT）
  - [Ritel-T/SamsungRegionOverride](https://github.com/Ritel-T/SamsungRegionOverride)（MIT）
- AI 原生 JSON CLI、Agent Skills 与静态安全门禁范式参考并致谢：
  - [android-security-engineer/ApkToolSkills](https://github.com/android-security-engineer/ApkToolSkills)（Apache-2.0）
- 界面视觉体系为独立设计的工业硬件规格书风格，不含任何第三方品牌商标、Logo 或受版权保护的素材。
