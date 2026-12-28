# HyperOS 4 夜间保护验证 / Night protection validation

This branch adapts [rsps1008’s PR #13](https://github.com/ReedGAOOO/FCMGuard-HyperOS/pull/13) for the v2 dashboard and service. The hypothesis for [#17](https://github.com/ReedGAOOO/FCMGuard-HyperOS/issues/17) still needs device evidence. The original issue has no ROM build, log or reproduction steps.

## 真机检查

1. 记录测试机型、完整 ROM 版本、Android 版本、GMS 版本和网络类型。确认推送白天正常。仅使用自己的测试机和测试消息。不要在反馈中粘贴账号、设备标识、通知正文或完整包名清单。
2. 默认关闭夜间保护。记录原有白名单是否含 GMS、启动前后的值是否一致。分别测试仅自动保护、仅夜间保护、两者开启及全部关闭。两者关闭后确认服务不再运行。检查切换常驻通知、返回主界面、重启后，两个开关是否独立。
3. 夜间保护开启后，记录检查结果。重复检查时，正常名单应保持不变。撤销修改设置权限，点击检查并修复，确认显示失败。关闭开关，重新授权并处理剩余豁免。原有 GMS 条目不能丢失。外部改动后不应静默移除不确定的条目。
4. 在同一台手机交替进行至少两晚对照、两晚实验。保持自动保护开启，仅改变夜间保护，尽量固定 Wi-Fi、信号、应用版本、充电状态、息屏时间和电池策略。使用固定时刻、相同优先级的测试推送，记录发送、实际收到和次日解锁时间。过夜时不连接调试线。
5. 分别统计到达条数、漏收条数、解锁后集中到达条数、延迟中位数和每小时待机掉电。记录是否有夜间网络切换。先在一台 HyperOS 4 实机验证，再在其他构建复测。若无收益或耗电增加明显，关闭并确认清理。保留默认关闭，直至证据充分。

## What to verify

Use the same HyperOS 4 phone, network, notification priority, screen-off period and battery policy. Alternate at least two baseline nights with two enabled nights, changing only the night switch. Compare receipt timestamps, missing messages, unlock bursts and battery loss per hour. Repeat on another ROM build. Check both switches independently, foreground and quiet modes, reboot, permission revocation, cleanup and pre-existing membership.

The stock Android emulators cover installation and launch. JVM tests exercise simulated settings and failures. Neither tests Xiaomi’s freezer, the actual FCM socket or overnight delivery.

## Limits

- A null value on an unrecognized build is insufficient evidence to create a vendor setting. With no readable boot count, only activation requests an initial refresh.
- The local rollback journal records the prior and expected values before a write. Android Settings has no atomic compare-and-set. A concurrent change between read and write or another app taking ownership of the exact same value cannot always be detected.
- Force-stop suspends monitoring. The fallback is in-process and does not wake the phone. A ROM can ignore broadcasts. Disable and resolve cleanup before removing app data or uninstalling.
