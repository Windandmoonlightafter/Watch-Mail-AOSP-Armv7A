<div align="center">

# 腕邮 WearMail · AOSP 方屏适配版

**面向 Android 8.1 / ARMv7A 32 位 / 方形屏幕 320dpi AOSP 智能手表的适配版本**

多账户统一收件箱 · IMAP 收信 · SMTP 发信 · 新邮件通知 · 手机扫码配置 · Outlook OAuth2

![AOSP](https://img.shields.io/badge/OS-AOSP%208.1%20(API%2027)-3DDC84)
![ABI](https://img.shields.io/badge/ABI-armeabi--v7a%20(32--bit)-orange)
![Screen](https://img.shields.io/badge/Screen-Square%20320dpi-blue)
![Kotlin](https://img.shields.io/badge/Kotlin-2.1.0-7F52FF)
![Compose](https://img.shields.io/badge/Compose-Wear%201.5.6-4285F4)
![APK](https://img.shields.io/badge/release%20APK-1.9%20MB-informational)

</div>

---

## 与上游的关系

本仓库适配自 **[haloged/Watch-Mail](https://github.com/haloged/Watch-Mail)**（腕邮 WearMail，MIT License，Copyright © 2026 haloged）。

上游面向 **466 × 466 圆形表盘、Wear OS 3.0+（API 30+）** 设计；本仓库将其改造为 **非 Wear OS 的 AOSP 方屏手表** 可用版本。核心邮件协议、加密存储、扫码配置、通知与同步逻辑均沿用上游，主要改动集中在构建配置、系统兼容性声明和 UI 布局。

> 上游的 `docs/` 目录（`TECHNICAL.md` / `ARCHITECTURE.md` / `UI_SPEC.md` / `TESTING.md`）描述的是圆屏 Wear OS 版设计，涉及屏幕尺寸、圆屏留白与 Wear OS 特性的部分请以本 README 为准。

## AI 参与声明

本适配分支自 fork 之后的**全部具体代码改动、依赖兼容性核查、APK 编译与签名、单元测试执行、说明文档撰写，以及 GitHub 仓库的创建、推送与可见性管理，均由 AI 助手（WorkBuddy）全程完成**。仓库所有者负责提出适配需求、提供目标设备参数并在实际手表上验证安装与登录效果；本项目未经过人工逐行代码审查或商业级真机测试，使用前请自行评估。

## 核心功能（沿用上游）

- **多账户统一收件箱**：Gmail / Outlook / QQ / 163 等预设加自定义服务器，IMAP 收信、SMTP 发信，按时间倒序合并展示（账户筛选、未读标记、下拉刷新）；
- **配置不靠手表打字**：手机扫码（手表起一个一次性 token 的局域网 HTTP 服务并显示二维码）或在手表上手动/自动探测服务器参数；
- **凭据只存密文**：Android Keystore + AES-256-GCM 加密落盘（含 OAuth2 refresh token），日志不写敏感值，全程 TLS/STARTTLS；
- **Outlook OAuth2 设备码流**：手表显示短码与二维码，手机扫码完成授权；
- **手机配套应用「腕邮手机」**（`:phone` 模块）：手表「设置 → 手机云通知」扫码同步账户配置，由手机收信并发出通知；手机端只同步与提醒，不提供查看邮件界面。

## 适配目标设备

| 项目 | 参数 |
|---|---|
| 系统 | Android 8.1（API 27）定制 AOSP，**32 位用户态**（非 Wear OS） |
| 指令集 | **ARMv7A / armeabi-v7a** |
| 屏幕 | 1.6 英寸**方形** AMOLED，320dpi（约 360 × 360 px ≈ 180 × 180 dp） |
| 内存 | 1 GB RAM + 32 GB ROM |

> 说明：本项目面向 32 位用户态系统编译，仅产出 `armeabi-v7a` 单 ABI 包；若后续用于 64 位用户态设备，可按需放开 `arm64-v8a`。

## 适配改动一览

| 类别 | 改动 |
|---|---|
| **Android 8.1** | `minSdk = targetSdk = 27`；Java 8 字节码 + 核心库脱糖（`desugar_jdk_libs 2.1.3`）；`phone` 模块同步降级 |
| **ARMv7A** | `abiFilters += "armeabi-v7a"`，APK 内原生库仅 `lib/armeabi-v7a/libandroidx.graphics.path.so` |
| **AOSP 非 Wear OS** | 移除 `android.hardware.type.watch` 必需声明、`com.google.android.wearable` 共享库、`standalone` 元数据与 `windowSwipeToDismiss`；弧形 `TimeText` 改为标准 Android 时间文字 |
| **方屏 320dpi** | `CircularMetrics` / `CircularSafeLazyColumn` 从圆弧弦长模型改为矩形安全区（统一 8dp 水平边距）；收缩各页顶部/底部遮罩与留白；`CircularMetricsTest` 同步更新为方屏断言 |
| **小屏比例** | 主题层统一 `0.90` 倍密度缩放，字号、间距、图标、触控区等比收紧，保持整体视觉比例一致 |
| **软键盘兼容** | 移除 `windowFullscreen`（避免 Android 8.1 下 `adjustResize` 被忽略）；根容器加 `imePadding()`；`WearTextField` 获焦后通过 `BringIntoViewRequester` 自动滚入可见区 |
| **产物** | R8 压缩 + 默认调试证书 v2 签名，`versionName = 1.2.6-armv7a-sq320`，约 1.9 MB，可直接侧载安装 |

## 构建

环境要求：**JDK 17**、**Android SDK Platform 35**、**Build Tools 35.0.0**（`compileSdk = 35`，运行时最低 API 27）。

```bash
export JAVA_HOME=/path/to/jdk-17
export ANDROID_HOME=/path/to/android-sdk

# 手表端 release 包（推荐）
./gradlew :app:assembleRelease
# 输出：app/build/outputs/apk/release/app-release.apk

# 单元测试
./gradlew :app:testDebugUnitTest
```

> release 包目前使用 Android 默认调试证书签名，便于直接安装；正式分发请替换为自己的签名配置（见 `app/build.gradle.kts` 中的 `signingConfigs`）。

## 使用与登录

**先省掉手表打字**：添加账户页顶部的「用手机扫码配置」可让手机与手表连同一 Wi-Fi 后在手机浏览器填写全部信息，手表端零输入。

常见邮箱凭据要求：

| 邮箱 | 登录方式 |
|---|---|
| QQ / Foxmail / 163 / 126 | 网页端开启 **IMAP/SMTP 服务**，生成 **16 位授权码 / 客户端授权密码**，在手表密码栏填授权码（**不是**网页登录密码） |
| Gmail | 开启两步验证后生成**应用专用密码**；需要注意 AOSP 8.1 系统根证书可能过旧 |
| Outlook / Hotmail / Office 365 | 微软已停用 IMAP/SMTP 密码登录，**必须 OAuth2** |

**Outlook OAuth2 配置**（本构建未内置 Microsoft 客户端 ID）：

1. 在 [Azure 门户](https://portal.azure.com) → Microsoft Entra ID → 应用注册 → 新注册，账户类型选「任何组织目录中的账户和个人 Microsoft 账户」；
2. 复制「应用程序(客户端) ID」；进入「身份验证」→「高级设置」→ **允许公共客户端流 = 是** → 保存；
3. 手表「设置 → Outlook OAuth2」填入该客户端 ID（租户默认 `common`）；
4. 添加账户选择 Outlook 预设 → OAuth2 → 「获取授权码」，手表显示短码与二维码，手机扫码完成微软授权即可。

## 已知限制

- **未在真机完成全量验证**：代码已通过编译、R8 优化与单元测试，但方屏布局与输入法联动效果需以目标设备实机为准。
- **全屏定制输入法**：若设备输入法完全覆盖屏幕且不向系统上报软键盘高度（IME insets），应用可做到获焦自动上移，但无法强制改变输入法行为；遇到遮挡时可换用非全屏输入法或关闭其全屏模式。
- **AOSP 8.1 系统根证书较旧**：连接使用新证书链的邮件服务器可能出现 `PKIX path building failed` / `Trust anchor for certification path not found`，需更新系统 `ca-certificates` 或安装新根证书。
- **应用内更新**：更新检查沿用上游的 GitHub Releases 逻辑，与本适配版的 ABI / API 不兼容，请勿通过应用内更新覆盖安装本版本。
- **32 位用户态**：只能安装 `armeabi-v7a` 包；若第三方原生库仅提供 `arm64-v8a`，无法在此系统上使用。

## 项目结构

```
app/src/main/java/com/wm/wearmail/
├── core/      AppContainer · Logs · RotaryBus · WearMailApp
├── model/     Account · EmailMeta · Draft · ProviderPresets · AuthChoice · OAuthTokens
├── mail/      ImapClient · SmtpClient · ServerProbe · MailError · oauth/
├── data/      crypto/ · db/ · prefs/ · repo/
├── sync/      SyncEngine · SyncService · SyncWorker
├── notify/    NotificationCenter · NotificationDiagnostics
├── pairing/   PairingController · ConfigWebServer · PairingPage · PairingExport · QrCodeRenderer
├── update/    UpdateCenter · GitHubUpdateChecker · ApkDownloader · ApkInstaller
├── ui/        theme/ · kit/ · nav/ · screen/{inbox,detail,compose,accounts,settings}
└── util/      TimeFormat
phone/src/main/java/com/wm/wearmail/phone/
├── data/      PairingUrl · SyncedAccount（配置解析）· PhoneStore（加密存储）
├── net/       ConfigSync（拉取手表配置）
├── notify/    MailNotifier（新邮件通知）
├── service/   MailSyncService（前台收信）
└── ui/        MainActivity（扫码同步 + 状态页）
tools/         static_checks.py · test_summary.py · mirrors-init.gradle
docs/          上游圆屏 Wear OS 版技术文档（尺寸相关请以本 README 为准）
```

## 分支说明

- `main`：默认分支，与 `adapt/aosp-armv7a-square320` 一致，即当前适配版；
- `upstream-original`：上游 `haloged/Watch-Mail` 原始代码快照，便于 diff 对照与后续合并上游更新。

## 许可证

MIT License — 沿用上游版权声明，详见 [LICENSE](LICENSE)：

```
MIT License
Copyright (c) 2026 haloged
```

## 免责声明

本项目为基于上游开源项目独立实现的适配版本，与 Microsoft、Google 及任何硬件厂商无任何关联；Outlook、Wear OS、Android 等名称与商标归各自所有者。请自行确认你的邮箱服务商条款允许第三方客户端通过 IMAP/SMTP 访问。
