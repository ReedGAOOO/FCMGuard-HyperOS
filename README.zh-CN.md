<p align="center">
  <a href="README.md">English</a> · <a href="README.zh-CN.md"><strong>简体中文</strong></a>
</p>

<p align="center">
  <img src="docs/icon.svg" width="180" alt="FCM Guard 图标" />
</p>

# FCM Guard for HyperOS

**一个轻量、免 Root 的 HyperOS 3 / HyperOS 4 后台守护工具，用于让 Google Play 服务持续保留在小米免限制名单中，从而提升 FCM 推送可靠性。**

**适用范围：** 中国大陆销售、运行 **HyperOS 3 或 HyperOS 4 中国版 ROM** 的 Xiaomi / Redmi / POCO 手机，且 Google Play 服务已经正常安装并可使用。

<p align="center">
  <a href="https://github.com/ReedGAOOO/FCMGuard-HyperOS/releases/latest/download/FCMGuard-HyperOS.apk"><strong>直接下载最新版 APK</strong></a>
  ·
  <a href="https://github.com/ReedGAOOO/FCMGuard-HyperOS/releases/latest">查看最新 Release</a>
</p>

## 2.0 新功能

<table>
  <tr>
    <td align="center" width="33%"><img src="docs/images/v2-themes.gif" width="240" alt="主题面板从主题胶囊中展开，选择樱花粉、琥珀橙时背后页面跟着换色" /></td>
    <td align="center" width="33%"><img src="docs/images/v2-status.gif" width="240" alt="上滑时状态卡吸顶、小卡堆叠，连续甩动切换，再展开" /></td>
    <td align="center" width="33%"><img src="docs/images/v2-dark.gif" width="240" alt="App 打开时系统切换深色模式再切回，页面淡入淡出" /></td>
  </tr>
  <tr>
    <td valign="top"><b>9 套主题，实时预览</b><br />点击 <b>主题</b> 胶囊，打开大图预览面板。选中后背后的页面淡入淡出换成新主题。</td>
    <td valign="top"><b>状态一目了然</b><br />上滑时状态卡吸顶，小卡像通知一样叠起来，可以连续甩动切换。红色小卡点一下就能去修复。<b>立即守护</b> 就在状态右侧。</td>
    <td valign="top"><b>浅色、深色与毛玻璃</b><br />毛玻璃头部使用系统 GPU 模糊。深浅色跟随系统并淡入淡出切换。标题中的 FCM 使用谷歌标志色。</td>
  </tr>
</table>

<sub>以上为原生 Android 15 模拟器上的真实录屏，开启了“显示点按操作”（<code>tools/record_demos.sh</code>）。状态显示“需要处理”，是因为模拟器上没有 HyperOS 为 FCM Guard 自身提供的白名单。</sub>

2.0 还包括：

- **自检：** FCM Guard 自己不在免限制白名单，或自启动被关闭时，状态会变红提醒。
- **流畅切换：** 切换主题、浅色/深色、语言和毛玻璃时整页淡入淡出，不再闪一下。
- **底层优化：**
  - 每次打开 App 不再让守护服务重复工作：不再重新注册监听，也不再重跑完整检查。
  - FCM 应用扫描移出界面线程。
  - 减少多余的窗口和 AppOps 调用。
  - 正式包开启 R8 优化。
- **从 1.5.x 升级：** 需要先卸载旧版。2.0 改用了新的签名密钥。

## 亮点

- **免 Root / Shizuku** — 仅使用用户可手动授权的 **修改系统设置** 权限，不依赖 Root、持续 ADB、无障碍、VPN、悬浮窗或设备管理员。
- **对金融 App 更友好** — 整体保持低权限设计，避免引入更容易触发安全敏感 App 风控的高权限方案。
- **低后台耗电** — 主要采用精确事件监听，30 分钟兜底检查仅在进程内运行，不会主动唤醒休眠手机。
- **只在必要时重连** — 白名单修复或夜间规则刷新经回读确认后，以及用户主动操作时，才请求重连。
- **常驻通知可选** — 前台模式使用可见但静音的通知渠道提升进程存活率，也可切换为静默纯后台模式。
- **FCM App 助手** — 扫描可能依赖 Firebase/GCM 的 App；当 HyperOS 允许读取厂商 AppOps 时，会只读显示自启动状态，并在用户从系统设置返回后自动复查。
- **原生深色模式** — 支持 跟随系统 / 浅色 / 深色，默认 **跟随系统**。
- **9 套主题** — 经典、澎湃蓝、守护青、暮光靛、谷歌经典、樱花粉、琥珀橙、石墨、极光，均有浅色与深色版本。点击语言按钮下方的 **主题** 胶囊，会展开一个面板，可左右滑动查看每套主题的整页大预览。
- **10 种主流语言** — 英语、简体中文、繁体中文、法语、日语、韩语、西班牙语、葡萄牙语、德语、俄语，接入 Android 原生应用语言机制。
- **小屏适配** — 响应式布局自动检查 320–480dp 宽度，包含 Xiaomi 17 级别的 393dp profile。

## 快速使用

> 遇到安装错误 -29？请先看 [Android 14 及以上安装排查](#install-help)。

1. 直接从 **GitHub Releases** 下载并安装最新版 APK。从 v1.5.x 升级到 v2.0 及以后版本时，需要先卸载旧版（新版本改用了新的签名密钥）。
2. 首次打开时，HyperOS 会弹出权限确认列表（FCM Guard 有意使用 targetSdk 22，系统会要求确认旧式权限）。请保持 **修改系统设置**（必需）和 **读取已安装应用列表**（仅 FCM App 助手扫描时使用）开启；其余项目（桌面快捷方式、锁屏显示、后台弹出界面、剪贴板、媒体音量、动作传感器、动态壁纸等）均未使用，保持关闭即可。
3. 打开 FCM Guard。若状态卡中 **修改系统设置** 仍显示 **未授权**，点击 **授予“修改系统设置”**。
4. 点击一次状态右侧的 **立即守护**。
5. 开启 **自动保护**。
6. 在 HyperOS 中为 FCM Guard 开启 **自启动**，并将电池策略设为 **无限制**。FCM Guard 会自行检查：在它进入无限制白名单（HyperOS 会把电池策略为“无限制”的应用放在这里）且自启动未被关闭之前，状态卡中的 **本应用白名单** / **本应用自启动** 小块显示为红色，状态为 **需要处理**。点击红色小块即可跳转到对应设置。
7. 如果最看重后台可靠性，建议保持 **常驻通知** 开启。如果 Android / HyperOS 禁用了 FCM Guard 通知，App 会引导进入系统通知设置，使前台通知真正可见。
8. 可选：使用 **FCM App 助手** 扫描可能依赖 FCM 的 App。若当前 HyperOS 允许读取自启动状态，列表会标记 已开启 / 部分开启 / 未开启 / 未知，并在你从 **在 HyperOS 中统一配置** 返回后自动重新检查；若 ROM 不允许读取，FCM Guard 会明确显示“未知 / 不可读取”，而不是猜测。
9. 可选：点击 **打开 FCM 诊断**，进入 Google Play 服务诊断界面，检查 `mtalk.google.com:5228` 连接状态。
10. 如果只有某个 App 仍出现通知延迟，而其他 FCM App 正常，请单独调整该 App 的后台策略。对于 **WhatsApp** 等即时通讯 App，建议设置为：**WhatsApp → 电池优化 / 省电策略 → 无限制（No restrictions）**；若系统提供自启动选项，也建议为该 App 开启 **自启动**。
11. 为减少金融 App 的兼容风险，除非确有需要，建议保持开发者选项 / USB 调试 / 无线调试关闭。

### 系统兼容性

| 系统 | 当前适配范围 |
| --- | --- |
| 中国版 HyperOS 3、4 | 主要适配目标。需要 Google Play 服务可用，具体行为取决于 ROM 构建版本。 |
| HyperOS 1、2 | 尚未验证。安装成功也不能说明系统会使用同一白名单。 |
| 其他系统或地区版本 | 未确认使用相同机制。请勿手动创建不存在的设置项。 |

在旧版 HyperOS 上，先查看当前白名单，并在系统电池设置中切换一个测试应用的“无限制”选项，随后恢复原设置。若列表没有相应变化或始终为空，先不要开启自动保护。反馈时请附机型、完整系统版本、Android 版本和列表是否随之变化，无需提供完整包名列表。

<a id="install-help"></a>

### Android 14 及以上安装失败（-29）

仅凭 -29 不能判断原因。[Android 14](https://developer.android.com/about/versions/14/behavior-changes-all#minimum-target-api-level) 和 [Android 15](https://developer.android.com/about/versions/15/behavior-changes-all#minimum-target-api-level) 可能拦截目标 SDK 为 22 的新安装。直接提高目标 SDK 会影响部分系统的私有白名单写入。

仅在自己的测试设备上安装**来源可信的官方包或自行构建的 APK**。使用新版 [Platform Tools](https://developer.android.com/tools/releases/platform-tools)，开启 USB 调试，仅授权一台可信电脑，在 APK 所在目录执行 `adb install -r FCMGuard-HyperOS.apk`。**仅当**输出包含 `INSTALL_FAILED_DEPRECATED_SDK_VERSION` 和 `found 22` 时，可使用 Android 提供的单次测试安装选项。

```sh
adb install -r --bypass-low-target-sdk-block FCMGuard-HyperOS.apk
```

也可在项目根目录使用 Python 3 安装助手。它先尝试正常安装，只有显式指定下列参数且命中上述错误时，才重试一次。

```sh
python3 tools/install_fcmguard.py --allow-legacy-target FCMGuard-HyperOS.apk
```

这一选项允许安装使用旧权限模型的应用。安装后请检查权限、撤销 USB 调试授权并关闭调试，日常使用无需连接电脑。遇到签名冲突、设备管理限制或其他错误，请单独排查。不要为排查 -29 直接卸载旧版。反馈时请附机型、完整系统版本和去除设备标识的安装报错。

> FCM Guard 主要针对中国版 HyperOS 3 和 HyperOS 4：Google 服务本身可以正常使用，但 PowerKeeper / Greezer 仍可能在后台限制 GMS，造成 FCM 推送延迟或中断。

---

# 技术原理

## 核心机制

在受影响的 HyperOS 设备上，小米的 PowerKeeper / Greezer 可能重建私有系统设置：

```text
Settings.System.MILLET_NO_RESTRICT_APP
```

如果其中缺少 `com.google.android.gms`，Google Play 服务可能被当作普通后台进程处理，从而导致长期保持的 FCM/MCS 连接被中断。

FCM Guard 会读取当前逗号分隔列表，保留所有已有包名，仅在缺失时追加 `com.google.android.gms`。

```mermaid
%%{init: {'theme':'base','themeVariables': {'background':'#ffffff','primaryColor':'#ffffff','primaryTextColor':'#000000','primaryBorderColor':'#000000','lineColor':'#000000'}}}%%
flowchart TD
    A[监听 MILLET_NO_RESTRICT_APP] --> B[读取当前值]
    B --> C{是否包含 GMS?}
    C -- 是 --> D[不做任何写入]
    C -- 否 --> E[保留现有包名]
    E --> F[追加 com.google.android.gms]
    F --> G[仅写入一次]
    G --> H[best-effort FCM 重连]
    classDef bw fill:#ffffff,stroke:#000000,color:#000000,stroke-width:1.5px;
    class A,B,C,D,E,F,G,H bw;
```

## 为什么使用 `targetSdk 22`

FCM Guard 有意保持 `compileSdk 35` + `targetSdk 22`。现代 compile SDK 让项目继续使用当前 Android 构建工具，而旧 target 保留对 Xiaomi 厂商私有 `Settings.System` key 的兼容写入路径，因此可以仅依靠用户授予的 **修改系统设置** 权限完成修复，而不需要 Root / Shizuku。

## HyperOS 4 夜间保护（实验性）

如果 Google Play 服务仍在 MILLET 名单中，但夜间收不到推送，可在 HyperOS 4 测试机上尝试 **保护设置 → 夜间保护**。此开关独立于自动保护，**默认关闭**。额外豁免全天生效，可能增加耗电。推送正常时建议保持关闭。

此机制参考 [rsps1008 的 PR #13](https://github.com/ReedGAOOO/FCMGuard-HyperOS/pull/13)，精确匹配 `com.miui.game.allowlist` 中的 Google Play 服务包名。首次开启及检测到系统重启时，可能通过切换尾部分隔符请求刷新系统缓存。写入后会回读完整设置，再尝试请求解冻和重连。名单中有对应条目，仍无法证明服务正在运行或推送已送达。

清除应用数据或卸载前，请先关闭夜间保护，让应用撤回自身的修改。原本就有的 Google Play 服务条目会保留。如果名单被外部改动，请点“处理剩余豁免”，不确定时选“保留现状”。若权限已被撤销，重新授权“修改系统设置”后可重试清理。详见[真机验证清单](docs/night-protection.md)。

## 低功耗设计

- 每项已启用的规则仅监听对应设置项，共用一个服务。
- 设置变化后约 400 ms 防抖。
- 使用 30 分钟进程内兜底，而不是高频轮询。
- 不使用 `AlarmManager`、周期精确闹钟或 WakeLock 进行兜底检查。
- MILLET 中已有目标包名时不改写。修复时沿用原分隔格式，回读核对包名。
- 夜间保护的恢复请求有频率限制，失败后可在后续检查时重试。

## 常驻通知

开启常驻通知后，`GuardService` 会作为前台服务运行。当前版本改为独立的 `IMPORTANCE_LOW` 静音通知渠道，因此通知会保持可见，但不会发声或振动。

由于项目为了 Xiaomi 私有设置写入而刻意保持 `targetSdk 22`，Android 13+ 的通知权限弹窗时机由系统控制。如果通知已经被系统关闭，FCM Guard 会直接引导进入本 App 的系统通知设置页面。

## FCM 诊断

**打开 FCM 诊断** 现在优先启动当前 Google Play 服务使用的 Activity：

```text
com.google.android.gms/com.google.android.gms.gcm.GcmDiagnostics
```

同时保留旧版 `GTalkServiceDiagnostics` 作为兼容 fallback，并会最后尝试在 Google Play 服务的可见 Activity 中寻找诊断入口。

## FCM App 助手

扫描器会检查标准 manifest 信号，例如：

```text
com.google.firebase.MESSAGING_EVENT
com.google.android.c2dm.intent.RECEIVE
```

匹配意味着该 App **很可能** 使用 FCM/GCM，但不代表它的每一条通知都一定来自 FCM。

对于检测到的 App，FCM Guard 会尝试**只读**查询 Xiaomi 自启动相关的厂商 AppOps（`10008` 与 `10053`）。如果系统允许可靠读取，界面会显示：

- **已开启** — 两个自启动 AppOps 都是 allow。
- **部分开启** — 一个 allow，另一个明确为 ignore。
- **未开启** — 两个都明确为 ignore。
- **未知** — HyperOS 阻止了查询、返回了无法安全解释的默认 / 厂商状态，或没有暴露可靠结果。

FCM Guard **不会把“未知”当成“未开启”**。如果所有检测到的 App 都只能得到未知状态，逐 App 列表会自动隐藏，只保留检测数量和 **在 HyperOS 中统一配置** 入口，避免展示没有实际帮助的伪状态。用户从 HyperOS 设置页返回后，如果扫描结果仍展开，状态会自动重新读取。

整个过程不会程序化修改任何其他 App 的自启动状态，也不会引入 Shizuku / Root / ADB 权限。

## 单 App 推送仍可能受后台策略影响

FCM Guard 保护的是 **Google Play 服务 / FCM 传输层**，但不会绕过 HyperOS 对每个接收 App 单独施加的后台限制。某些 App——尤其是 **WhatsApp** 这类即时通讯 App——可能把 FCM 用作唤醒 / tickle 信号，之后仍需要自己的进程获得后台执行时间、建立网络连接、同步消息并生成本地通知。

因此，如果 FCM 诊断连接正常、YouTube / X 等其他 App 推送也正常，但只有某个 App 持续延迟，请优先检查该 App 自身的后台策略。对于 WhatsApp，建议：

**WhatsApp → 电池优化 / 省电策略 → 无限制（No restrictions）**

如果当前 HyperOS 版本提供该 App 的 **自启动** 开关，也建议开启。无需把所有 App 都设为无限制，只针对实际出现延迟的 App 调整即可。

## 外观、语言与屏幕适配

- 跟随系统 / 浅色 / 深色三种外观模式。
- 主题：点击头部的 **主题**。面板从胶囊中展开，选择后保持打开以便对比，点击面板外或按返回键收起。每套主题的浅色和深色版本都做过对比度检查（文字达到 WCAG AA），由 `tools/gen_palettes.py` 从 `tools/palettes.json` 生成。
- 切换主题、浅色/深色、语言和毛玻璃时整页淡入淡出，不再闪一下：切换前截取一次页面，叠在新页面上渐隐（系统关闭动画时跳过）。
- 毛玻璃头部与状态卡：Android 12+ 上使用系统 GPU 模糊（`RenderEffect`，不截图、不做 CPU 模糊）。遵循 HyperOS 高级材质的机型分级，省电模式下自动暂停，可在 **外观** 中关闭，其他情况保持原有的不透明样式。
- 10 种原生 App 语言：英语、简中、繁中、法语、日语、韩语、西班牙语、葡萄牙语、德语、俄语。
- compact 与较大宽度分别使用响应式资源参数。
- CI 自动检查 320、360、393、411、430、480dp 宽度，包括 Hero / Status overlap 与同心圆角几何关系。

## 权限与隐私

FCM Guard 使用 `WRITE_SETTINGS`、`RECEIVE_BOOT_COMPLETED`、前台服务 / 通知支持，以及针对 FCM/GCM handler、Google Play 服务和小米安全中心的窄范围 package visibility。

FCM Guard **不需要** Root、Shizuku、持续 ADB、无障碍、VPN、悬浮窗、设备管理员、账号读取或网络流量抓取。

## 局限性

本项目依赖 Xiaomi 当前 HyperOS 的具体实现。未来如果 PowerKeeper / Greezer、私有设置 key、App 管理页面或厂商 AppOps 行为发生变化，本方案可能需要同步调整。FCM 重连、FCM App 识别和自启动状态读取都属于 best-effort，因为 Android 没有向普通第三方 App 提供保证这些厂商私有行为的公开 API。

FCM Guard 只能保护共享的 GMS / FCM 连接，不能保证 HyperOS 一定为每个接收 App 提供足够的后台执行时间和网络权限。对于 WhatsApp 等仍出现延迟的 App，可能仍需要单独设置 **电池优化 → 无限制**。

## 参考与致谢

PowerKeeper / Greezer 行为与 `MILLET_NO_RESTRICT_APP` 修复思路最初由 **HyperOS FCM Fix** 项目进行了系统性调查与公开记录：

- HyperOS FCM Fix（`dingwen07`）：https://github.com/dingwen07/hyperos-fcm-fix
- 技术调查文档：https://github.com/dingwen07/hyperos-fcm-fix/blob/main/docs/xiaomi-hyperos-gms-fcm-greezer-investigation.md

FCM Guard 是独立实现，设计重点是无需 Shizuku / Root、权限尽量少、事件驱动和更低待机后台活动。本仓库没有复制 HyperOS FCM Fix 的源代码。

## 构建

GitHub Actions 会自动检查响应式布局并构建经 R8 优化、已签名的 release APK。push 到 `main` 时还会自动创建 / 更新对应版本的 GitHub Release；feature branch 可先进行构建验证，再合并发布。

需要先测试再转正时，在 Actions 中手动运行 **Build APK**（Run workflow），选择对应分支并勾选 **Publish this build as a GitHub pre-release**。该版本会以预发布版（pre-release）发布，GitHub 不会把预发布版标记为 Latest，下方固定下载地址仍提供当前稳定版。之后合并到 `main` 时，预发布版会被正式版替换。

签名密钥从仓库 Secrets（`SIGNING_KEYSTORE_BASE64`、`SIGNING_KEYSTORE_PASSWORD`、`SIGNING_KEY_ALIAS`，可选 `SIGNING_KEY_PASSWORD`）读取，生成方法见英文 README 的 *Release signing*。未配置时 `main` 会拒绝发布，以免用户因签名不一致而无法覆盖升级。

手机用户建议直接使用固定最新版地址：

**https://github.com/ReedGAOOO/FCMGuard-HyperOS/releases/latest/download/FCMGuard-HyperOS.apk**

## License

MIT License — 见 [LICENSE](LICENSE)。
