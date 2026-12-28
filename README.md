# ZenKit 电话（ZenKit Phone）

对标 ColorOS 17 系统电话的 Android 原生拨号应用，全简体中文界面，贴合国内使用习惯：拨号盘（号码 / 拼音首字母 T9 联想）、系统通话记录（按时间分组、按号码或姓名筛选）、联系人快速搜索与一键拨打。读取系统通话记录与联系人（`CallLog` / `ContactsContract`），纯本地、无网络权限、无账号、无广告、无统计。

> 当前状态：**v0.1.0 MVP 已可构建**（debug APK 已产出，90 个 JVM 单元测试全部通过；在共享模拟器上完成了安装、启动与拨号盘输入冒烟，其余界面与呼叫跳转尚未在设备上点验，详见「验证结果」）。

## 功能

### 拨号盘

- 经典 3×4 键盘：`2–9` 带字母、`1` 无字母、`0` 长按输入国际前缀 `+`，支持 `*` / `#`。
- 输入规则：最多 20 个字符；11 位手机号按 `3-4-4` 渐进格式化，`+86` 开头保留区号前缀，含 `*` / `#` 的 USSD 号码原样显示。
- 联想匹配（已授予联系人权限时）：
  - 号码片段：先匹配号码前缀，再匹配号码包含（`0086` / `86` 归一化后比对）。
  - 拼音首字母 T9：纯数字输入 `2–9` 时，按姓名首字母对应的 T9 数字序列做前缀匹配（如 `97` → 张三，`973` → 张三丰）。
  - 最多展示 8 条；点按联想项把号码填入拨号盘等待确认，点按右侧绿色拨打按钮直接呼叫。
- 底部操作区：绿色拨打按钮（号码不可拨打时置灰）与退格键（点击删一位，长按清空）；拨号盘无需任何权限即可使用，未授权联系人时显示引导文案。
- 未输入时顶部显示「输入号码」占位；有联想结果时在号码上方显示首个匹配联系人姓名。

### 通话记录

- 读取系统 `CallLog.Calls`（`_ID` / `NUMBER` / `CACHED_NAME` / `TYPE` / `DATE` / `DURATION`），按时间倒序，一次最多读取 **500** 条。
- 类型映射：呼入、呼出、未接、语音信箱、已拒接、已拦截、其他（映射为「通话」）。
- 按自然日分组：`今天` / `昨天` / `M月d日 周X` / `yyyy年M月d日 周X`（跨年按公历年判断）；分组头带日期与条数。
- 标题优先顺序：系统缓存姓名 → 本机联系人姓名（按规范化号码匹配）→ 格式化号码 → 「未知号码」。
- 副标题：呼入 / 呼出显示「呼入 / 呼出 · 通话时长或未接通 · HH:mm」，其余类型显示「未接来电 / 已拒接 / 已拦截 / 语音信箱 · HH:mm」；未接来电整行标红。
- 筛选：搜索框按号码或姓名（含联系人姓名、规范化号码片段）筛选；「全部 / 未接」胶囊带计数，可与搜索叠加；无结果时提供「清除筛选」。
- 状态兜底：读取中、读取失败（可重试）、还没有通话记录、没有匹配的通话记录；点按整行或右侧拨打按钮呼叫该号码。

### 联系人

- 读取系统 `ContactsContract.CommonDataKinds.Phone`（`CONTACT_ID` / `DISPLAY_NAME` / `NUMBER` / `IS_PRIMARY`），每个联系人只保留一个号码：优先首选号码，其次第一条有效号码；无姓名时用格式化号码代替。
- 列表按姓名拼音首字母稳定排序；展示彩色首字头像、姓名与格式化号码。
- 搜索：姓名子串（忽略大小写）、拼音首字母前缀（如 `ls` → 李四）、号码片段（含 `+86` / `0086` 归一化）。
- 点按整行或右侧拨打按钮发起呼叫；状态兜底：读取中、读取失败（可重试）、还没有联系人、没有找到匹配的联系人（可「清除搜索」）。

### 权限引导与呼叫

- 仅声明 `READ_CALL_LOG`、`READ_CONTACTS`、`CALL_PHONE`，**没有 `INTERNET` 权限**。
- 通话记录页与联系人页内嵌权限引导：首次进入显示用途说明与授权按钮；被拒绝后显示「需要…权限」空状态，可重新授权或「前往系统设置」；从系统设置返回时 `onResume` 自动复查权限并刷新数据。
- 启动瞬间与权限检查中显示加载态；读取时遇到 `SecurityException`（权限被收回）自动切回被拒状态并清空数据。
- 呼叫流程：`CALL_PHONE` 已授权时直接拨出（`ACTION_CALL`）；未授权时先申请权限，授权后直接拨出，拒绝后降级为打开系统拨号盘（`ACTION_DIAL`）；`ACTION_CALL` 启动失败（无拨号能力或权限被收回）自动降级到 `ACTION_DIAL`；无可用拨号应用时 Snackbar 提示；空输入 / 无效号码给出中文提示。

### 视觉与交互

- Jetpack Compose + Material 3，单 Activity + 单个根 ViewModel（`StateFlow` 状态 + `SharedFlow` 事件，`MutableSharedFlow(extraBufferCapacity = 16)` + `tryEmit`）。
- 主题基于共享库 `zenkit-common` 的 `ZenKitTheme` / `ZenKitColors` / `ZenKitShapes`，本应用补充浅 / 深两套 `PhonePalette`：强调色取图标同色系的翡翠绿（浅色 `#2FA65A` / 深色 `#52C57F`），背景沿用 `ZenKitColors` 的 `#E3E4E6`（深色 `#1E1E20`），`PhoneTypography` 字体层级与 18dp 圆角卡片，深色模式跟随系统。
- 底部悬浮胶囊导航（拨号 / 通话记录 / 联系人），选中项为浅绿胶囊底 + 深绿图标；非拨号页按返回键回到拨号页。
- 卡片列表按分组采用 18dp / 5dp 聚合圆角；空状态 / 错误状态使用居中徽标 + 中文说明 + 胶囊按钮。
- 仅图标资源使用 ZenKit v2 统一图标（`phone`，翡翠绿 `#1FB56B`，45° 斜置听筒）：`zenkit-app-icons-v2/png/phone-foreground.png` / `phone-background.png` 作为 `mipmap-xxxhdpi` 自适应前景 / 背景层（432×432），`mipmap-anydpi-v26/ic_launcher.xml` 与 `ic_launcher_round.xml` 引用 `@mipmap/ic_launcher_foreground` / `@mipmap/ic_launcher_background`；另由完整图标 `phone.png` 缩放生成 mdpi–xxxhdpi（48 / 72 / 96 / 144 / 192 px）的 `ic_launcher.png` / `ic_launcher_round.png` 传统兜底。`zenkit-app-icons.zip`（v1）中不含 `phone` 资产，故改用 v2 扩展套件，未保留占位图标。

### 首版明确未做

- 成为默认拨号应用（不声明 `ROLE_DIALER`，不实现 `InCallService`、来电界面、通话中界面）。
- 双卡选择 SIM、通话中录音 / 录音管理、视频通话。
- 来电归属地（未内置离线归属地库）。
- 通话记录合并同一号码的连续记录、分页 / 增量加载、删除单条记录；联系人每个只显示首选号码，不能切换其他号码。
- 全拼搜索（`zhangsan`）、拼音首字母子串 / T9 子串联想、多音字纠错、生僻字首字母识别。
- 拦截名单 / 语音信箱管理、快捷拨号、号码复制、联系人编辑。

## 技术栈

- Kotlin 2.4.21 + Jetpack Compose（显式 1.7.8）+ Material 3 1.4.0 + activity-compose 1.13.0
- AGP 9.4.1（内置 Kotlin）+ Gradle 9.8.2，JVM 17
- minSdk 26 / targetSdk 36 / compileSdk 36
- ViewModel：`lifecycle-viewmodel-compose` / `lifecycle-runtime-compose` 2.10.0（`collectAsStateWithLifecycle`）
- 共享设计系统：`com.zenkit:common` 0.1.0（本仓库不修改，通过 `-PzenkitCommonPath=F:/code/h1s97x/zenkit-common` 以 composite build 引用）
- 依赖原则：除 Compose / AndroidX / `zenkit-common` 外不引入额外三方库（不依赖 libphonenumber、Room、DataStore 等）；测试只用 `kotlin("test-junit")`
- 数据来源：系统 `CallLog` 与 `ContactsContract`，不设本地数据库
- 界面文案：未使用多语言资源体系，`res/values/strings.xml` 仅含 `app_name`（电话），界面中文文案直接写在 Compose 代码中

## 权限与隐私

- `AndroidManifest.xml` 只声明 `android.permission.READ_CALL_LOG`、`android.permission.READ_CONTACTS`、`android.permission.CALL_PHONE`，**未声明 `INTERNET`**，无任何网络代码。
- 除系统通话记录与联系人外不保存任何数据；仅在 `SharedPreferences`（`phone_prefs`）中按权限记录 `requested_<权限名>` 布尔值，用于区分首次引导与被拒空状态。
- 无账号、无云同步、无崩溃上报、无埋点。

## 模块与目录

```text
app/src/main/kotlin/com/zenkit/phone/
  MainActivity.kt              单 Activity，edge-to-edge，onResume 触发权限复查与数据刷新
  PhoneApplication.kt          持有 AppContainer
  domain/                      纯 Kotlin 业务逻辑（不依赖 Android，全部可 JVM 单测）
    model/PhoneModels.kt       通话记录、通话类型、分组、联系人模型
    format/PhoneNumber.kt      号码归一化、去 0086/86 规范化键、中国大陆格式化、渐进格式化、拨号目标与可拨判断
    index/Pinyin.kt            零依赖拼音首字母（GBK 编码 + GB2312 一级字库边界字）
    dialer/DialerInput.kt      3×4 键盘布局常量与拨号输入纯规则（追加 / 长按 0 / 退格 / 长度上限）
    dialer/DialMatcher.kt      号码前缀·包含匹配 + 拼音首字母 T9 映射前缀匹配
    contacts/ContactSearch.kt  联系人搜索（姓名子串 / 首字母前缀 / 号码片段）与首字母排序
    calllog/CallLogRules.kt    联系人目录、筛选、按日分组、中文标题 / 时间 / 时长格式化
    calllog/CallCoordinator.kt 呼叫落地策略（直接拨出 / 跳系统拨号盘兜底 / 无效）
  data/                        系统数据读取与权限网关
    PhoneRepository.kt         仓库接口（默认上限 500 条）
    SystemPhoneRepository.kt   CallLog 与 ContactsContract 查询实现
    CallLogAssembler.kt        Cursor 行 → 通话记录模型的纯 Kotlin 装配器与类型码映射
    ContactAssembler.kt        联系人 × 号码行 → 每联系人首选号码的纯 Kotlin 聚合器
    PermissionGateway.kt       权限与「是否已请求」接口
    AndroidPermissionGateway.kt  系统权限检查 + SharedPreferences 记录
    AppContainer.kt            轻量手动依赖容器
  permissions/PhonePermissions.kt  三个运行时权限常量、检查与应用详情设置跳转
  ui/
    PhoneViewModel.kt          拨号、通话记录 / 联系人加载与筛选、权限状态、呼叫下发
    PhoneUiState.kt            界面状态、权限状态枚举、标签页、事件模型
    PhoneApp.kt                根界面、权限弹窗启动、事件收集（Snackbar / 呼叫 / 拨号盘跳转）、底部胶囊导航
    PhoneIntents.kt            ACTION_CALL / ACTION_DIAL 跳转
    screen/DialerScreen.kt     拨号盘：号码显示、联想列表、键盘、拨打 / 退格
    screen/CallLogScreen.kt    通话记录：搜索、全部 / 未接胶囊、分组列表、各类状态
    screen/ContactsScreen.kt   联系人：搜索、列表、各类状态
    screen/PermissionViews.kt  页内权限引导与被拒视图、检查中视图
    components/PhoneIcons.kt   Canvas 绘制的 AppIcon 图标集（18 种）
    components/ContactAvatar.kt  按姓名哈希取色的圆形首字头像
    components/PhoneComponents.kt  胶囊按钮、筛选胶囊、搜索框、行内拨打按钮、状态徽标、标题与分组头
    theme/PhoneTheme.kt        浅 / 深色 PhonePalette、PhoneShapes、PhoneTypography 与 Material 3 配色映射
app/src/main/res/
  values/strings.xml           应用名（电话）
  values/themes.xml            无 ActionBar 的启动主题
  mipmap-anydpi-v26/           自适应图标（ic_launcher / ic_launcher_round）
  mipmap-xxxhdpi/              自适应前景 / 背景层 PNG（432×432）与传统图标（192）
  mipmap-mdpi … xxhdpi/        传统兜底 PNG（48 / 72 / 96 / 144）
app/src/test/java/com/zenkit/phone/
  domain/PhoneNumberTest.kt     11 个用例
  domain/PinyinTest.kt          5 个用例
  domain/DialerInputTest.kt     6 个用例
  domain/DialMatcherTest.kt     9 个用例
  domain/ContactSearchTest.kt   6 个用例
  domain/CallLogRulesTest.kt    12 个用例
  domain/CallCoordinatorTest.kt 4 个用例
  data/CallLogAssemblerTest.kt  3 个用例
  data/ContactAssemblerTest.kt  6 个用例
  ui/PhoneViewModelTest.kt      28 个用例（假仓库 / 假权限网关，覆盖状态流转、筛选、权限与呼叫事件）
```

## 构建与测试

环境要求：JDK 17、Android SDK（compileSdk 36）。需搭配本地 `zenkit-common` 源码：

```bash
# 单元测试（90 个）
./gradlew :app:testDebugUnitTest -PzenkitCommonPath=F:/code/h1s97x/zenkit-common --console=plain

# 构建 debug APK（产物：app/build/outputs/apk/debug/app-debug.apk）
./gradlew :app:assembleDebug -PzenkitCommonPath=F:/code/h1s97x/zenkit-common --console=plain
```

本机 C 盘空间紧张时建议把 Gradle 缓存放到其他盘，并可加 `--offline` 复用已有缓存：`GRADLE_USER_HOME=F:/gradle ./gradlew ... --offline`。

## 验证结果

- `:app:testDebugUnitTest`：**90 个测试全部通过**（10 个测试文件，BUILD SUCCESSFUL）。
- `:app:assembleDebug`：**构建成功**，APK 约 10.4 MB（10,952,099 字节，`app/build/outputs/apk/debug/app-debug.apk`）。
- `aapt2 dump badging` 核对产物：包名 `com.zenkit.phone`、版本 0.1.0 (1)、minSdk 26 / targetSdk 36、应用名「电话」、`android:icon` 指向 `res/mipmap-anydpi-v26/ic_launcher.xml`、权限为 `READ_CALL_LOG`、`READ_CONTACTS`、`CALL_PHONE`（另含 AndroidX 自动合并的 `com.zenkit.phone.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`），无 `INTERNET`。
- **共享模拟器冒烟（部分通过）**：在 `emulator-5554`（1080×2400）上安装并冷启动成功（`TotalTime` 约 10.1 s），拨号盘页面正常渲染（占位文案、键盘、悬浮胶囊导航）；点按数字键后输入显示为 `135`，提示「没有匹配的联系人」，拨打按钮随输入变为实心绿色高亮。截图保存在 `build/verify/`（已被 `.gitignore` 忽略）。
- **未在设备上验证的部分**：模拟器随后被并行任务占用（前台先后为相机、文件管理、录音机），未抢占，因此以下内容仅通过编译与单测验证，尚未人工点验：标签页切换与返回键、通话记录 / 联系人页的权限引导与系统权限弹窗、系统设置返回刷新、真实通话记录与联系人的列表渲染与筛选、`ACTION_CALL` / `ACTION_DIAL` 跳转与兜底、深色模式与横屏。

## 已知限制与风险

- **拼音首字母**：仅覆盖 GB2312 一级汉字（常用字），二级字库生僻字与繁体字被跳过 / 归入 `#`；多音字取 GB2312 排序读音（如「曾」按 Z 处理）。不支持全拼（`zhangsan`），拼音首字母与 T9 只支持前缀匹配（不支持子串）。
- **拨号联想顺序**：号码前缀 → 号码包含 → T9 首字母前缀，三类合计最多 8 条；T9 仅在输入全为数字且每位都在 `2–9` 时启用（含 `0` / `1` 的纯数字输入不参与 T9）。
- **呼叫依赖系统**：本应用不是默认拨号应用，拨出与来电界面由系统电话应用接管；`CALL_PHONE` 被拒或设备无拨号能力时走 `ACTION_DIAL` / 提示。未做模拟器上的实际拨号验证。
- **通话记录一次读取上限 500 条**：不做分页 / 增量加载，也不合并同一号码的连续记录；完全按系统 `CallLog` 原始行展示。
- **联系人每个只取一个号码**：优先 `IS_PRIMARY`，否则第一条有效号码；无号码的联系人与纯非数字号码行会被跳过。
- **ViewModel 之外无自动化测试**：`SystemPhoneRepository`、`AndroidPermissionGateway` 与所有 Compose 界面依赖设备实测。
- **未做配置变更与小屏适配的专门验证**：横屏、折叠屏、超大字体的界面表现未实测。
- **仅在 debug 签名下构建**：未配置 release 签名与混淆规则；仓库暂无 `.cnb.yml` CI，未创建远端。

## 对共享库 zenkit-common 的建议（本次未修改）

本次只复用 `ZenKitTheme`、`ZenKitColors`、`ZenKitShapes`，以下内容先在本应用本地实现，建议在出现第二个同类工具复用时再下沉：

- 语义色板扩展：`surfaceAlt`、`accentSoft` / `onAccentSoft`、`danger` / `dangerSoft`、`hairline`、`scrim`，以及浅 / 深两套完整取值。
- 字体层级：页面大标题、卡片标题、正文、辅助说明、胶囊标签的统一 `Typography`。
- 通用组件：Canvas 图标集、胶囊按钮（`PillButton`）、筛选胶囊、搜索框、分组头、状态徽标、页内权限引导视图。
- 纯 Kotlin 工具：`Pinyin`（拼音首字母）、`PhoneNumber`（号码格式化与规范化）。
