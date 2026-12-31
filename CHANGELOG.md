# Changelog

All notable changes to Phone will be documented in this file.

The format is based on Keep a Changelog.

## [Unreleased]

## [0.0.6] - 2027-01-01

本版本为 CI 与覆盖率工程铺设：补齐 PR 检查流水线并启用 Kover 覆盖率门槛；不改变业务功能、不新增运行时依赖；版本号由 0.0.5 升至 0.0.6（`VERSION_CODE=6`）。

### Added

- CNB `.cnb.yml` 新增 `main.pull_request` 的 `pull-request-check` 流水线：PR 创建、重新打开或源分支推送时，与 `main.push` 的 `build-and-test` 一样运行 `:app:testDebugUnitTest`、`:app:assembleDebug`、`:app:ktlintCheck`、`:app:koverXmlReportDebug`、`:app:koverVerifyDebug`；`sync-to-github` 仍仅在 `main.push` 执行，PR 作业不引用密钥。
- `app/build.gradle.kts` 新增 Kover debug 变体验证规则：行覆盖率最低 30%（`minBound(30)`），低于门槛时 `:app:koverVerifyDebug` 失败并阻断流水线；Kover 插件保持 `0.9.11`，未新增运行时依赖。
- `README.md` 新增「CI 与覆盖率」说明；`docs/ENGINEERING.md` 更新为当前 14 个测试类 / 177 项单测与最新覆盖率基线；`TODO.md` 同步 0.0.6 工程记录与未验证项。

### Changed

- 覆盖率基线（2027-01-01，`:app` debug 变体，仅 JVM 单测）：行 33.74%（1639 / 4858）、指令 34.11%（16363 / 47973）、分支 38.26%（813 / 2125）、方法 40.83%（187 / 458）、类 42.45%（45 / 106）。门槛 30% 低于当前行覆盖率约 3.7 个百分点，用于防止覆盖率回退；统计范围包含 Compose UI、系统数据层实现与 `BuildConfig` 等，不含 `androidTest` / 真机插桩。
- 版本号 `0.0.5` → `0.0.6`（`VERSION_CODE=6`）；未申请 `INTERNET` 权限，未引入第三方 SDK。

### 验证

- 单元测试 177 个全部通过（14 个测试类，0 失败 / 0 跳过）；`:app:testDebugUnitTest`、`:app:assembleDebug`、`:app:ktlintCheck`、`:app:koverXmlReportDebug`、`:app:koverVerifyDebug` 均通过；`app/build/outputs/apk/debug/app-debug.apk` 大小 10,898,567 字节（约 10.4 MB），SHA-256 `5aea12489662976d75cae066de380249facfbe18af452b1b704b7f31fcef2dd4`，版本 `0.0.6`（`VERSION_CODE=6`）；未在 CNB 远端触发流水线，未在真机 / 模拟器上实测。

## [0.0.5] - 2026-12-31

### Added

- 快速拨号与语音信箱快捷位：拨号盘长按 `1`–`9` 打开设置弹层，键位 `1` 为「语音信箱」、其余为「快速拨号 2–9」，支持保存、拨打与清除绑定号码，已绑定键位在键盘右上角显示小圆点；绑定号码经归一化与合法性校验（仅接受可选 `+`、数字及空格 / 括号 / 横线且不超过输入上限，拒绝空内容、`-1`、USSD 与字母），并通过 `SharedPreferences` 仅在本机持久化。
- 姓氏多音字拼音：新增常见单姓与复姓读音覆盖（如「曾」读 `zeng`、「单」读 `shan`、「解」读 `xie`、「仇」读 `qiu`、「区」读 `ou`、「查」读 `zha`，以及「尉迟」「长孙」「万俟」「单于」「澹台」「令狐」等常见复姓），仅作用于姓名开头，联系人首字母分组、搜索与拨号 T9 联想同步生效。
- 繁体字与生僻姓名字拼音：新增人工整理的常用繁体字到简体字映射（474 项）与常见生僻姓名字补充读音（107 项，如「鑫」「淼」「焱」「垚」「贇」「鈺」「瑄」「曦」等），支持繁体姓名与含生僻名字字的联系人首字母、全拼搜索及 A-Z 分组；未收录字符保持原有回落与 `#` 分组。

### Changed

- `Pinyin` 在首字母 / 全拼解析前统一应用繁体字映射与补充读音表，并保留姓氏多音字仅作用于姓名开头的规则；联系人索引、搜索与拨号联想复用同一套规则。
- 拨号盘提示、输入校验与本地存储扩展到快速拨号；README / TODO 同步新能力与人工整理拼音表的覆盖范围说明。

### 验证

- 单元测试 177 个全部通过（0 失败 / 0 跳过；163 → 177，新增 14 个：`QuickDialTest` 3 个覆盖键位与标题、号码归一化、非法输入拒绝；`PhoneViewModelTest` 3 个覆盖快速拨号设置 / 清除 / 持久化、非法号码拒绝、快捷拨打；`PinyinTest` 6 个覆盖姓氏多音字、复姓、仅姓名开头生效、`surnameInitialOf`、繁体映射与生僻名字字；`ContactSearchTest` 2 个覆盖姓氏搜索与繁体 / 生僻字搜索）；`:app:testDebugUnitTest`、`:app:assembleDebug`、`:app:ktlintCheck` 均通过；`app/build/outputs/apk/debug/app-debug.apk` 大小 10,898,571 字节（约 10.4 MB），SHA-256 `0f0093e01cfdd34601466b11f7182267eaf9419ef56ebfd8700500ffa5d4b1d3`，版本 `0.0.5`（`VERSION_CODE=5`）；`aapt2 dump badging` 确认包名 `com.zenkit.phone`、targetSdk 36、应用名「电话」、权限 `READ_CALL_LOG` / `READ_CONTACTS` / `CALL_PHONE`（无 `INTERNET`）；未在真机 / 模拟器上实测。

## [0.0.4] - 2026-12-31

### Added

- 通话记录合并明细：合并行保留每次通话的系统记录 id、时间与时长（`CallLogCall`），右侧新增圆形展开 / 收起按钮，展开后按时间倒序列出每次通话时间与「通话 X 分 Y 秒」/「未接来电」；长按详情弹层同步展示「通话明细」列表并支持内容滚动；单条未合并记录保持原样。
- 联系人 A-Z 索引与快速滚动：新增纯 Kotlin `ContactIndex`，按姓名拼音首字母分为 A-Z 分组（非字母 / 数字归入 `#`），收藏联系人集中在顶部「收藏」分组；联系人列表使用吸顶分组头，右侧 24dp 索引栏列出 A-Z / `#`，支持点按与按住上下拖动快速跳转，触发触感反馈，当前分组字母高亮并在屏幕中央短暂显示；搜索词或联系人加载状态变化时自动回到列表顶部。

### Changed

- 通话记录合并规则保持原有累计时长与次数语义，同时保留逐次明细供展开与详情查看；单条记录与既有构造方式保持兼容（`calls` 默认空列表，回退为当前记录本身）。
- 联系人搜索 / 排序结果改为按 `ContactIndex.sections` 输出分组，收藏联系人不再重复出现在字母分组中。

### 验证

- 单元测试 163 个全部通过（0 失败 / 0 跳过；155 → 163，新增 8 个：`CallLogRulesTest` 合并明细保留且最新优先 / 单条回退 1 个、逐次时间与详情文案（含未接来电）1 个；`PhoneViewModelTest` 合并后保留每次通话明细 1 个；新增 `ContactIndexTest` 5 个，覆盖首字母映射、收藏置顶与 A-Z / `#` 分组、空列表 / 全收藏 / 同字母排序、分组偏移与字母索引映射、可见项反查分组）；`:app:testDebugUnitTest`、`:app:assembleDebug`、`:app:ktlintCheck` 均通过；`app/build/outputs/apk/debug/app-debug.apk` 大小 10,865,799 字节（约 10.4 MB），SHA-256 `d98c76a438b32c6e67a4db77e446d8b99f564425ef16fffe31b68444edefe5ad`，版本 `0.0.4`（`VERSION_CODE=4`）；`aapt2 dump badging` 确认包名 `com.zenkit.phone`、targetSdk 36、应用名「电话」、权限 `READ_CALL_LOG` / `READ_CONTACTS` / `CALL_PHONE`（无 `INTERNET`）；未在真机 / 模拟器上实测。

## [0.0.3] - 2026-12-31

### Added

- 通话记录搜索：支持姓名、拼音首字母 / 全拼前缀（允许空格，如 `zs` / `zhang san` / `zhangsan`）、T9 数字（如 `97` 命中「张三」）及已解析联系人名下的全部号码；未授予联系人权限时仍可用记录缓存姓名做拼音与 T9 搜索。
- 底部导航：通话记录页签新增未接来电角标，0 时隐藏，1–99 显示具体数字，超过 99 显示 `99+`。
- 拨号盘快捷操作：拨号盘上方新增「粘贴」「新建联系人」「发短信」三个紧凑按钮；粘贴仅在点击时读取剪贴板，严格校验可选 `+`、数字与空格 / 括号 / 横线组成的 5–15 位常规号码；输入常规号码后新建联系人与短信启用，缺少对应系统应用时提示；新增 `Clipboard` 图标。

### Changed

- 拨号盘、通话记录搜索框与空状态提示同步新能力说明。

### 验证

- 单元测试 155 个全部通过（0 失败 / 0 跳过；147 → 155，新增 8 个：通话记录拼音 / T9 / 全部号码搜索 3 个、剪贴板号码校验 1 个、ViewModel 搜索与粘贴 3 个、未接角标文案边界 1 个）；`:app:testDebugUnitTest`、`:app:assembleDebug`、`:app:ktlintCheck` 均通过；`app/build/outputs/apk/debug/app-debug.apk` 大小 10,833,031 字节（约 10.3 MB），版本 `0.0.3`（`VERSION_CODE=3`）；未在真机 / 模拟器上实测。

## [0.0.2] - 2026-12-30

### Added

- 拨号联想：新增 T9 子串命中（排序：号码前缀 → T9 前缀 → 号码包含 → T9 子串），联想覆盖联系人全部号码，长按联想项复制号码。
- 通话记录：长按记录打开详情（类型、号码、完整时间、时长、合并次数），支持复制号码、发短信、新建联系人、直接拨打；列表底部支持「加载更多」分页（每次 +500，上限 5000 条）；识别系统「外部接听」类型（type=7）；记录页右上角新增系统通话设置快捷入口。
- 联系人：支持多号码（去重、首选号码优先），点击多号码联系人先弹出号码选择；收藏联系人置顶并显示星标；有照片时显示缩略图头像（LRU 缓存）；支持全拼前缀搜索（如 `zhangsan`）。
- 应用联动：联系人查询读取系统 `ContactsProvider` 并新增 `LOOKUP_KEY` 投影（不建私有通讯录副本，内存缓存）；通话记录列表 / 详情、拨号联想、联系人页点击头像或姓名优先显式打开 ZenKit 联系人（`com.zenkit.contacts`），携带自定义 scheme `zenkitcontact://contact/{lookupKey}?id=...` 与联系人 extras，随后回退系统联系人 `VIEW` lookup / 联系人 id URI，仍失败展示应用内联系人详情；通话记录列表与详情解析并展示系统联系人头像（保留类型小徽标），详情支持「查看联系人」「编辑联系人」；联系人页右上角新增「打开联系人应用」入口；只装「电话」时功能照常可用。
- 进程重建恢复：通过 `SavedStateHandle` 保存并恢复页签、拨号输入、通话记录 / 联系人搜索词、「仅未接」筛选、分页上限与待拨号码；待拨号码只消费一次，异常存储值回落默认。

### Changed

- 通话记录合并规则扩展为同一天内同一号码、同一类型的全部记录合并（含非相邻记录），不同类型或不同日期不合并。
- 拨号联想排序调整并支持 T9 子串；联系人搜索覆盖全部号码并按收藏优先排序。
- 通话记录列表有匹配联系人时以联系人头像（叠加通话类型小徽标）替代纯类型图标，未匹配记录仍使用类型图标。
- `CHANGELOG.md` 开头说明去掉 ZenKit 前缀（历史条目未改动）。
- 版本号升级为 `0.0.2`（`VERSION_CODE=2`）。

### Fixed

- 修正外部接听记录副标题重复显示类型、丢失通话时长的问题。
- 修正未知 / 私密号码 `-1`（含前后空格）被当作号码 `1` 参与通话记录筛选、联系人目录与合并的问题，并统一在号码解析入口拦截：`-1` 不可参与拨号联想、联系人搜索、通话记录匹配 / 合并，也不能作为呼叫目标；未知号码仍可按标题「未知」筛选并展示为「未知号码」。
- 修正拨号联想、联系人搜索与通话记录搜索中输入未完成的 `+86` 前缀（如 `+86 138`）无法匹配本地号码的问题；完整号码与 `0086` 前缀行为不变。
- 修正联系人搜索查询中含空格（如 `zhang san`、`z s`）时拼音首字母 / 全拼不命中的问题，比对时忽略查询中的空白字符。
- 修正进程重建恢复时若存储值类型异常（如整型写成字符串）会抛出 `ClassCastException` 的问题：改为先读取任意类型再安全判断，异常存储值回落默认；跳转应用详情设置页时补充捕获 `SecurityException`，避免个别定制系统崩溃。

### 验证

- 单元测试 147 个全部通过（0 失败 / 0 跳过；本轮 122 → 147，新增 25 个：`+86` 部分前缀、拼音空格查询、长按 `0` / 退格、固话分组格式化、自定义 scheme 编码、联想去重与分隔符、通话记录 / 联系人组装边界、权限被收回与重试保留数据、延迟加载后应用搜索与联想、未知号码 `-1` 的筛选 / 联想 / 呼叫 / 组装边界、进程重建恢复的类型异常兜底等）；`:app:assembleDebug` 通过，`app/build/outputs/apk/debug/app-debug.apk` 大小 10,994,315 字节（约 10.5 MB）；未在真机 / 模拟器上实测。

## [0.0.1] - 2026-12-29

### 变更

- 套件统一发布：版本号统一为 `0.0.1`（`VERSION_NAME=0.0.1`，`VERSION_CODE=1`），与 ZenKit 其余 App 对齐。
- 包名 / `applicationId` 未改动，功能与代码逻辑无变更。

## [0.2.0] — 2026-12-29

### Added

- 视觉与动效升级（对标 ZenKit 首批 v2 标准）：
  - `PhoneMotion`：统一动效时长（150 / 260 / 420 ms）与弹簧参数；`Modifier.pressScale` 按压回弹修饰符；`Reveal` 入场动效（淡入 + 上移归位，支持错峰延迟，列表项滚动回屏不重播）；`PhoneHaptics` / `rememberPhoneHaptics` 统一触感反馈（点按、切换、长按、确认、拒绝）。
  - `PhoneComponents` 升级：`PillButton` / `FilterPill` / `RowCallButton` 加入按压缩放与触感，`PillButton` 主按钮带强调色投影、背景与文字颜色随启用状态过渡；`PhoneSearchField` 增加聚焦高亮描边与清空按钮按压反馈；新增 `StateBadge`（渐变圆形图标徽标）、`ListCenteredState`（空态 / 错误态缩放淡入）、`ScreenHeader`（标题 + 副标题）、`ListSectionHeader`（强调色竖条 + 数量）。
  - `ListLoadingSkeleton`：列表加载骨架屏（1300 ms 线性流光、浅 / 深两套刷色、分组卡片圆角占位）。
  - `ContactAvatar`：纵向渐变圆底 + 顶部高光 + 细描边。
- 通话记录：同一号码、同一类型的连续记录合并为一行，副标题显示「共 N 次」并累加通话时长（`CallLogRules.merge` 与 `CallLogRules.subtitle`）；「未接」计数与筛选仍按原始记录统计。

### Changed

- 主题：`PhoneTheme` 重做配色层次——浅色强调色 `#1FB56B` / 深色 `#52C57F`，新增 `surfaceAlt`、`accentSoft`、`onAccentSoft`、`dangerSoft`、`hairline`、`scrim`、`shimmerBase`、`shimmerHighlight`；`PhoneShapes` 新增 `Card`（22dp）、`CardSmall`（18dp）、分组行 `groupedRow`（首尾 20dp / 组内 4dp）、`Pill`、`Control`（16dp）、`Menu`（20dp）；`PhoneTypography` 对齐 ZenKit 标准。
- 拨号页：键盘按键改为 66dp 圆形卡片 + 按压回弹与触感；号码显示区与匹配姓名切换加入淡入 + 上下滑动过渡；联想列表改为分组卡片 + 错峰入场；拨打按钮随可拨状态变色并带投影；长按 0 输入 `+`、长按退格清空保留并补充触感。
- 通话记录页：标题 + 计数副标题、搜索框、全部 / 未接胶囊、粘性日期分组头、分组卡片行（按压缩放 + 触感）；内容状态（加载骨架屏 / 错误重试 / 空 / 筛选无结果 / 列表）淡入切换；副标题统一由 `CallLogRules.subtitle` 生成并展示合并次数。
- 联系人页：标题 / 搜索 / 分组卡片列表 / 状态视图同步升级，联系人行 62dp 按压回弹与触感。
- 权限引导：权限检查中改为双圈扩散脉冲（1400 ms）；引导页图标投影 + 标题 / 描述 / 权限要点 / 按钮 / 备注依次错峰入场；被拒时展示「重新授权」与「前往系统设置」。
- 底部胶囊导航：选中项底色与文字颜色过渡、图标弹性放大、按压缩放与触感；页签切换横向滑入淡入 + 退出淡出，并通过 `SaveableStateHolder` 保留各页签滚动状态；Snackbar 改为 18dp 圆角并适配深浅底色。
- 单元测试：95 个（`CallLogRulesTest` 12 → 16，`PhoneViewModelTest` 28 → 29）。

### Fixed

- 深色模式冷启动闪屏为白底：新增 `values-night` 深色窗口主题与窗口背景色（浅色 `#E3E4E6` / 深色 `#1E1E20`），与 Compose 主题背景一致，首帧前不再闪白。

### Verified

- `:app:testDebugUnitTest`：95 个测试全部通过（新增 5 个用例：连续同号码同类型记录的合并 / 不同类型与未知号码不合并 / 乱序与短列表 / 副标题含类型、次数与时间；ViewModel 分组内连续记录合并与「仅未接」筛选）。
- `:app:assembleDebug`：构建成功，`app/build/outputs/apk/debug/app-debug.apk`，大小 10,718,343 字节（约 10.2 MB）。
- `aapt2 dump badging`：包名 `com.zenkit.phone`、版本 0.2.0 (2)、targetSdk 36、应用名「电话」、启动 Activity `com.zenkit.phone.MainActivity`、自适应图标 `res/mipmap-anydpi-v26/ic_launcher.xml`，权限 `READ_CALL_LOG` / `READ_CONTACTS` / `CALL_PHONE`（无 `INTERNET`）。

### Not yet verified / Known limitations

- 本轮按排期只做代码、单测与构建验证，未上机实测（模拟器实测留待统一安排）：`TODO.md` P0 的标签页切换与返回键、权限引导与系统弹窗、真实通话记录 / 联系人数据与筛选、`ACTION_CALL` / `ACTION_DIAL` 兜底、深色模式、横屏 / 超大字体 / 不同分辨率、桌面图标，以及按压回弹、错峰入场、脉冲、骨架屏等动效的实际观感均未在设备上确认。
- 通话记录只合并同一号码、同一类型的连续记录，不同类型或中间夹有其他号码的记录不合并；一次最多读取 500 条，不支持删除单条记录。
- 拼音仅首字母（GB2312 一级字库），不支持全拼、首字母子串与多音字纠错；生僻字 / 繁体字首字母无法识别；联系人每个只显示首选号码。
- 非默认拨号应用（不声明 `ROLE_DIALER`），无通话中界面、双卡选择、来电归属地、拦截名单 / 语音信箱管理。
- 仅 debug 构建，无 release 签名与 CI 产物；未做 Compose UI 仪器化测试。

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
