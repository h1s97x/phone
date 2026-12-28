# Changelog

All notable changes to ZenKit Phone will be documented in this file.

The format is based on Keep a Changelog.

## [0.1.0] — 2026-12-28

### Added

- 仓库骨架：单模块 Android app（`com.zenkit.phone`，应用名「电话」），Kotlin 2.4.21 + Compose 1.7.8 + Material 3 1.4.0 + activity-compose 1.13.0 + lifecycle 2.10.0 + AGP 9.4.1 + Gradle 9.8.2，compileSdk / targetSdk 36、minSdk 26、JVM 17；以 composite build 引用 `zenkit-common`。
- `domain/` 纯 Kotlin 层：
  - 通话记录 / 通话类型 / 分组 / 联系人模型。
  - `PhoneNumber`：保留前导 `+` 的归一化、去掉 `0086` / `86` 的规范化键、中国大陆 11 位手机 3-4-4 与带区号固话格式化、拨号输入渐进格式化（含 `+86` 与 USSD 原样展示）、拨号目标生成与可拨判断。
  - `Pinyin`：零依赖 GBK + GB2312 一级字库边界字拼音首字母。
  - `DialerInput` / `DialKeypad`：3×4 键盘布局、追加（仅数字 / `*` / `#`，上限 20）、长按 0 输入 `+`、退格、清空。
  - `DialMatcher`：号码前缀 → 号码包含 → 拼音首字母 T9（纯 `2–9` 数字）前缀联想，最多 8 条。
  - `ContactSearch`：姓名子串 / 拼音首字母前缀 / 号码片段筛选与首字母稳定排序。
  - `CallLogRules`：联系人目录、号码 / 姓名 / 仅未接筛选、按自然日倒序分组（今天 / 昨天 / M月d日 周X / yyyy年M月d日 周X）、标题回退链、类型文案、时长与时间格式化。
  - `CallCoordinator`：`CALL_PHONE` 已授权直接拨出、未授权或拒绝降级系统拨号盘、号码无效判定。
- `data/` 层：`PhoneRepository` 接口（通话记录默认上限 500 条）、`SystemPhoneRepository`（`CallLog.Calls` 与 `ContactsContract.CommonDataKinds.Phone` 读取）、纯 Kotlin `CallLogAssembler`（类型码映射与时间倒序）、`ContactAssembler`（每联系人取首选号码）、`PermissionGateway` / `AndroidPermissionGateway`（系统权限检查 + `phone_prefs` 记录已请求标记）、`AppContainer`。
- 权限：仅声明 `READ_CALL_LOG`、`READ_CONTACTS`、`CALL_PHONE`（无 `INTERNET`）；通话记录页与联系人页内嵌首次引导、被拒空状态、重新授权、前往系统设置；`onResume` 自动复查并刷新；`SecurityException` 自动回退为被拒状态。
- 呼叫：`CALL_PHONE` 已授权走 `ACTION_CALL`，未授权先申请（授权后直接拨出、拒绝后 `ACTION_DIAL`），`ACTION_CALL` 启动失败自动降级 `ACTION_DIAL`，无可用拨号应用时 Snackbar 提示。
- UI（全简体中文）：
  - 拨号页：号码显示区（占位 / 渐进格式化 / 首个匹配联系人姓名）、联想列表（头像、姓名、格式化号码、行内拨打按钮）、3×4 键盘（0 长按 `+`）、拨打 / 退格（长按清空）与无匹配 / 未授权提示。
  - 通话记录页：标题与计数、搜索框、全部 / 未接胶囊（带计数）、按日分组卡片列表（类型图标、标题、副标题、未接标红、行内拨打按钮）、读取中 / 失败重试 / 空 / 筛选无结果状态。
  - 联系人页：标题与计数、搜索框、联系人卡片列表（彩色首字头像、姓名、格式化号码、行内拨打按钮）、各类状态。
  - 共用：单 Activity + 单根 ViewModel（`StateFlow` + `SharedFlow`）、底部悬浮胶囊导航、Snackbar、返回键回拨号页、加载 / 错误 / 空状态视图、页内权限引导视图。
  - 主题：`ZenKitTheme` + 浅 / 深两套 `PhonePalette`（翡翠绿强调色 `#2FA65A` / `#52C57F`）、`PhoneTypography`、`PhoneShapes`；Canvas 绘制 `AppIcon` 图标集（18 种）；`ContactAvatar` 按姓名哈希取色。
- 接入 ZenKit v2 扩展图标（`phone`，翡翠绿 `#1FB56B`）：`zenkit-app-icons.zip`（v1）不含 `phone` 资产，改用 `zenkit-app-icons-v2/png` 的 `phone-foreground.png` / `phone-background.png` 作为 `mipmap-xxxhdpi` 自适应前景 / 背景层（432×432），`mipmap-anydpi-v26/ic_launcher.xml` 与 `ic_launcher_round.xml` 引用 `@mipmap/ic_launcher_foreground` / `@mipmap/ic_launcher_background`；另由完整图标 `phone.png` 缩放生成 mdpi–xxxhdpi（48 / 72 / 96 / 144 / 192 px）的 `ic_launcher.png` / `ic_launcher_round.png` 传统兜底。
- 单元测试 90 个（10 个文件）：`PhoneNumberTest` 11、`PinyinTest` 5、`DialerInputTest` 6、`DialMatcherTest` 9、`ContactSearchTest` 6、`CallLogRulesTest` 12、`CallCoordinatorTest` 4、`CallLogAssemblerTest` 3、`ContactAssemblerTest` 6、`PhoneViewModelTest` 28。
- 文档：`README.md`、`CHANGELOG.md`、`TODO.md`。

### Verified

- `:app:testDebugUnitTest`：90 个测试全部通过。
- `:app:assembleDebug`：构建成功，`app/build/outputs/apk/debug/app-debug.apk`，10,952,099 字节（约 10.4 MB）。
- `aapt2 dump badging`：包名 `com.zenkit.phone`、版本 0.1.0 (1)、minSdk 26 / targetSdk 36、应用名「电话」、自适应图标指向 `res/mipmap-anydpi-v26/ic_launcher.xml`、权限 `READ_CALL_LOG` / `READ_CONTACTS` / `CALL_PHONE`（无 `INTERNET`）。
- 共享模拟器 `emulator-5554`（1080×2400）：安装、冷启动成功；拨号盘渲染正常，点按数字键后显示 `135` 并提示「没有匹配的联系人」，拨打按钮随输入高亮为实心绿色。

### Not yet verified / Known limitations

- 模拟器随后被并行任务占用，未做完整设备点验：标签页切换与返回键、权限引导与系统权限弹窗、真实通话记录 / 联系人列表与筛选、`ACTION_CALL` / `ACTION_DIAL` 跳转与兜底、深色模式与横屏均未在设备上人工验证。
- 拼音仅首字母（GB2312 一级字库），不支持全拼、首字母子串与多音字纠错；生僻字 / 繁体字首字母无法识别。
- 通话记录一次最多读取 500 条，不合并同一号码的连续记录；联系人每个只显示首选号码。
- 非默认拨号应用（不声明 `ROLE_DIALER`），无通话中界面、双卡选择、来电归属地、拦截名单 / 语音信箱管理。
- 未做 ViewModel 之外层的自动化测试；未做横屏 / 折叠屏 / 大字体验证；仅 debug 构建，无 release 签名与 CI。
