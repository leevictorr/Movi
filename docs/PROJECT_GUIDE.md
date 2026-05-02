# Movi 项目完整指南

> 跨境 P2P 微物流 Android 应用 — 一份覆盖架构、领域模型、UI、后端、测试与运行手册的综合文档。
> 仓库根: `/Users/yubowang/Downloads/Movi`
> 更新日期: 2026-04-30

---

## 目录

1. [项目定位与团队](#1-项目定位与团队)
2. [技术栈与依赖](#2-技术栈与依赖)
3. [仓库结构总览](#3-仓库结构总览)
4. [构建与本地运行](#4-构建与本地运行)
5. [Android Manifest 与权限](#5-android-manifest-与权限)
6. [应用入口与 DI](#6-应用入口与-di)
7. [Firestore Schema](#7-firestore-schema)
8. [领域模型 (`domain/model`)](#8-领域模型-domainmodel)
9. [数据层 (`data/repository`)](#9-数据层-datarepository)
10. [服务层 (`service`、`config`)](#10-服务层-serviceconfig)
11. [UI 层与导航](#11-ui-层与导航)
12. [关键业务规则](#12-关键业务规则)
13. [Cloud Functions (`functions/`)](#13-cloud-functions-functions)
14. [测试 (`app/src/test`)](#14-测试-appsrctest)
15. [CI / GitHub Actions](#15-ci--github-actions)
16. [失败提示语统一表](#16-失败提示语统一表)
17. [Sprint 计划与负责人](#17-sprint-计划与负责人)
18. [常见问题与排错](#18-常见问题与排错)
19. [后续可扩展点](#19-后续可扩展点)

---

## 1. 项目定位与团队

**Movi (Mobility and Movement)** 是一个面向香港-深圳跨境通勤者的 P2P 微物流 Android 应用。

- **Carriers (承运人)**: 在他们本来就要走的跨境通勤路线上,顺路携带小件物品赚零花钱。
- **Requesters (寄件人)**: 用低成本拿到当日同城/跨境的小件代送。

**Group 2 — 6 名成员**: Huang Zhan、Lee Victor、Liu Yunfeng、Lyu Zhongyan、Wang Wanlin、Wang Yubo。
应用包名: `com.group2.movi`,版本: `1.0.0` (`versionCode = 1`)。

---

## 2. 技术栈与依赖

### 平台
- **Android**: minSdk = 26 (Android 8.0),targetSdk/compileSdk = 34 (Android 14)
- **Java**: 17
- **Kotlin**: 2.2.10,JVM target 17
- **AGP (Android Gradle Plugin)**: 9.1.1

### 核心库
| 类别 | 库 | 版本 |
|------|-----|------|
| UI | Jetpack Compose BOM | `2024.06.00` |
| UI | Material3 + material-icons-extended | (随 BOM) |
| UI | Material Components (XML 主题) | `1.12.0` |
| 导航 | navigation-compose | `2.7.7` |
| DI | Hilt | `2.57.1` |
| DI | hilt-navigation-compose | `1.2.0` |
| Firebase | firebase-bom | `33.1.2` |
| Firebase | auth / firestore / storage / messaging / functions | (随 BOM) |
| 地图 | maps-compose | `4.3.3` |
| 地图 | play-services-maps | `18.2.0` |
| 地图 | play-services-location | `21.3.0` |
| 地图 | Places SDK | `3.5.0` |
| 图片 | Coil | `2.6.0` |
| 序列化 | kotlinx-serialization-json | `1.6.3` |
| 协程 | kotlinx-coroutines-{android, play-services} | `1.8.1` |
| DataStore | datastore-preferences | `1.1.1` |

### 测试
- JUnit `4.13.2`
- kotlinx-coroutines-test `1.8.1`
- MockK `1.13.11`
- AndroidX test ext / espresso / compose ui-test

### Gradle 关键配置 (`gradle.properties`)
- `android.useAndroidX=true`,`kotlin.code.style=official`,`android.nonTransitiveRClass=true`
- `android.builtInKotlin=false`,`android.newDsl=false` — 显式应用 Kotlin 插件,禁用 AGP 9 的新 DSL 默认值,以匹配本项目脚本。
- JVM args: `-Xmx2048m -Dfile.encoding=UTF-8`

### Secrets Gradle Plugin
[app/build.gradle.kts:122-125](../app/build.gradle.kts#L122-L125) 配置:
```
secrets {
    propertiesFileName = "local.properties"
    defaultPropertiesFileName = "local.defaults.properties"
}
```
把 `local.properties` 中的 `MAPS_API_KEY` 注入 `BuildConfig` 与 `AndroidManifest.xml` 的 `${MAPS_API_KEY}` 占位。

---

## 3. 仓库结构总览

```
Movi/
├── CLAUDE.md                     # 给 Claude 的简要指令 (compact 与日期)
├── README.md                     # 项目对外 README
├── build.gradle.kts              # 顶层插件版本声明
├── settings.gradle.kts           # 仅 include :app
├── gradle.properties             # JVM/Kotlin/Android DSL 配置
├── gradlew, gradlew.bat          # Wrapper 脚本
├── firebase.json                 # 仅声明 functions 源目录
├── local.defaults.properties     # MAPS_API_KEY=DISABLED 占位
├── local.properties.template     # 用户参考模板
├── .gitignore                    # 忽略 build/、IDE、google-services.json、jks
├── .github/workflows/android.yml # CI 入口
├── docs/PROJECT_GUIDE.md         # 本文档
├── functions/
│   ├── index.js                  # Cloud Functions: verifyRealName + sendTaskStatusNotification
│   └── package.json              # node 20 + firebase-admin 13 + firebase-functions 6
└── app/
    ├── google-services.json      # (gitignored) Firebase 配置
    ├── build.gradle.kts          # Android 应用模块
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml
        │   ├── res/
        │   │   ├── drawable/, mipmap-*/, xml/, values/
        │   │   │   ├── colors.xml      # XML 主题颜色
        │   │   │   ├── strings.xml     # app_name, tagline
        │   │   │   └── themes.xml      # Theme.Movi (statusBar 颜色)
        │   └── java/com/group2/movi/
        │       ├── MoviApplication.kt
        │       ├── MainActivity.kt
        │       ├── config/MapsConfig.kt
        │       ├── di/FirebaseModule.kt
        │       ├── service/
        │       │   ├── MoviFirebaseMessagingService.kt
        │       │   ├── MoviLocalNotifier.kt
        │       │   └── NotificationPermission.kt
        │       ├── domain/model/
        │       │   ├── Task.kt
        │       │   ├── User.kt
        │       │   ├── Message.kt          (含 Review)
        │       │   ├── Compliance.kt
        │       │   ├── PreferenceProfile.kt
        │       │   ├── Trust.kt
        │       │   └── TaskMatching.kt
        │       ├── data/repository/
        │       │   ├── AuthRepository.kt
        │       │   ├── UserRepository.kt
        │       │   ├── TaskRepository.kt
        │       │   ├── ChatRepository.kt
        │       │   ├── ReviewRepository.kt
        │       │   ├── UserPreferenceRepository.kt
        │       │   └── VerificationRepository.kt
        │       └── ui/
        │           ├── auth/      (Splash/Login/Register/EmailVerify + ViewModel)
        │           ├── home/      (HomeScreen + TaskDetailScreen + 2 ViewModel)
        │           ├── post/      (PostTaskScreen + ViewModel,4 步向导)
        │           ├── tasks/     (MyTasks/TaskProgress/Chat/DeliveryConfirm + 4 ViewModel)
        │           ├── profile/   (Profile/EditProfile/Schedule/Earnings/Reviews/RealNameVerify + 2 ViewModel)
        │           ├── components/(LoadingBox, EmptyState, Pill, Avatar, InfoRow, TrustBadgeDisplay, AddressDisplay, PlacePickerField)
        │           ├── theme/     (MoviPrimary 等色板, MoviTheme, MoviTypography)
        │           └── navigation/(Screen 路由常量, MoviNavHost)
        └── test/java/com/group2/movi/
            ├── config/MapsConfigTest.kt
            ├── data/repository/TaskRepositoryRulesTest.kt
            ├── domain/model/{ComplianceCheckerTest, TaskMatchingCorridorTest, TrustRulesTest}.kt
            ├── service/NotificationPermissionRulesTest.kt
            ├── testutil/MainDispatcherRule.kt
            └── ui/{auth, home, post, profile, tasks}/  (8 个测试文件)
```

---

## 4. 构建与本地运行

### 一次性配置
1. 安装 **Android Studio Ladybug (2024.2)** 或更新版本,JDK 17。
2. `File → Open` 打开 `Movi/`,等首次 Gradle 同步。
3. 把团队共享的 `app/google-services.json` 放到 `app/` 下 (注意此文件 gitignored)。
4. 在 `local.properties` 里加入:
   ```properties
   sdk.dir=<本机 Android SDK 路径>
   MAPS_API_KEY=<团队共享 Maps Key>
   ```
   若不存在,可复制 `local.properties.template`。

### 开发常用命令 (统一用 wrapper)
```bash
./gradlew app:compileDebugKotlin
./gradlew app:testDebugUnitTest
./gradlew app:lintDebug
./gradlew app:build
# 一条命令跑全套本地校验
./gradlew app:compileDebugKotlin app:testDebugUnitTest app:lintDebug app:build
```

### 没有 Maps Key 时的优雅降级
- `MAPS_API_KEY=DISABLED` (或缺省) 仍可编译 + 启动。
- Home 的 Map 视图禁用,改为提示卡片。
- Places Autocomplete 禁用,但可在 PostTask / Schedule 用「🔗 粘贴」对话框输入 Maps URL 或 `lat,lng` 原始坐标。
- 检测逻辑见 [config/MapsConfig.kt](../app/src/main/java/com/group2/movi/config/MapsConfig.kt) — 把空串、`DISABLED`、`YOUR_MAPS_API_KEY`、`YOUR_SHARED_MAPS_API_KEY` 视为占位。

### CI / 全新克隆环境
README §Verification 里给出的 placeholder 模板 `app/google-services.json` 可让 CI 编译通过。完整脚本与 `.github/workflows/android.yml` 一致,见 [§15](#15-ci--github-actions)。

---

## 5. Android Manifest 与权限

[app/src/main/AndroidManifest.xml](../app/src/main/AndroidManifest.xml) 申请以下权限:

| 权限 | 用途 |
|------|------|
| `INTERNET` | Firebase / Maps / Places |
| `ACCESS_NETWORK_STATE` | 离线兜底 |
| `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` | 路线匹配与地图定位 (运行期申请) |
| `POST_NOTIFICATIONS` | Android 13+ 推送通道 |
| `READ_MEDIA_IMAGES` | 选取头像 / 任务图 / 聊天图 |

**Application 配置**:
- `android:name=".MoviApplication"`,`android:usesCleartextTraffic="false"`
- 主题 `@style/Theme.Movi`,根据 `themes.xml` 状态栏使用 `movi_primary` 深蓝。

**关键组件**:
- `MainActivity` — 唯一 Compose Activity,`adjustResize`,LAUNCHER。
- `MoviFirebaseMessagingService` — 监听 `com.google.firebase.MESSAGING_EVENT`,处理 FCM。
- `<meta-data android:name="com.google.android.geo.API_KEY" android:value="${MAPS_API_KEY}" />` — 由 secrets-gradle-plugin 在编译时注入。

---

## 6. 应用入口与 DI

### `MoviApplication`
[app/src/main/java/com/group2/movi/MoviApplication.kt](../app/src/main/java/com/group2/movi/MoviApplication.kt) — 标记 `@HiltAndroidApp`。

`onCreate()` 做两件事:
1. 打印当前使用的 Firebase 项目 ID 与 google_app_id (`processDebugGoogleServices` 任务生成的 string 资源,便于团队确认大家用的是同一个 Firebase 项目)。
2. 若 `MapsConfig.apiKey != null`,调用 `Places.initializeWithNewPlacesApiEnabled(this, key)`。

### `MainActivity`
[MainActivity.kt](../app/src/main/java/com/group2/movi/MainActivity.kt) — `@AndroidEntryPoint`,`enableEdgeToEdge()`。
内部 `NotificationPermissionRequester` Composable:Android 13+ 在第一次启动时自动请求 `POST_NOTIFICATIONS`,使用 `rememberSaveable` 标记 `askedThisSession` 防止重复弹窗。

### `FirebaseModule` ([di/FirebaseModule.kt](../app/src/main/java/com/group2/movi/di/FirebaseModule.kt))
`@Module @InstallIn(SingletonComponent::class)` 提供 5 个单例:
- `FirebaseAuth`、`FirebaseFirestore`、`FirebaseStorage`、`FirebaseMessaging`、`FirebaseFunctions`

所有 Repository 都通过 `@Inject constructor` 接受这些单例,业务无需手动 `Firebase.xxx`。

---

## 7. Firestore Schema

```
users/{uid}                    Movi 用户文档
  displayName: String
  email: String
  profilePhotoUrl: String?
  role: List<String>            ["requester", "carrier"] 默认两者皆是
  isVerified: Boolean           Firebase 邮箱验证
  rating: Double                平均星级 0..5
  totalReviews: Int
  totalEarnings: Double
  tasksCompleted: Int
  realNameVerification: {       由 Cloud Function verifyRealName 写入
    realName, idCardNumberHash (sha256), idCardLast4,
    verifiedAt, verificationProvider }?
  trustScore: Int               0..100, 见 §12
  trustBadge: String            BRONZE | SILVER | GOLD | PLATINUM
  fcmToken: String?
  createdAt: Timestamp
  commuteSchedule: List<{
    daysOfWeek: List<String>    新格式: 多日子集
    dayOfWeek: String           legacy 单日字符串,兼容用
    departureTime: String       legacy "HH:mm",当前未参与匹配
    port: String                legacy 字段
    direction: HK_TO_SZ | SZ_TO_HK
    originLocation: GeoPoint?
    originAddress: String
    destinationLocation: GeoPoint?
    destinationAddress: String
  }>

tasks/{taskId}
  requesterId, requesterName, requesterRating
  carrierId?, carrierName?
  status: OPEN | ACCEPTED | PICKED_UP | DELIVERED | CONFIRMED | CANCELLED | DISPUTED
  category: FOOD | PARCEL | DOCUMENT | MEDICINE | OTHER
  title, description, itemPhotoUrl?
  pickupLocation: GeoPoint?,  pickupAddress: String
  dropoffLocation: GeoPoint?, dropoffAddress: String
  crossingPort: String              # legacy 占位字段
  direction: HK_TO_SZ | SZ_TO_HK
  requiredBefore: Timestamp?
  offeredPrice: Double, declaredItemValueHkd: Double?
  finalPrice: Double?               # accept 时冻结 = offeredPrice
  escrowHeld: Boolean
  escrowStatus: NOT_HELD | HELD | RELEASED | DISPUTED
  escrowHoldAmount: Double
  deliveryPin: String               # accept 时生成 6 位
  deliveryQrToken: String           # MOVI-<taskIdLast6>-<pin>
  customsDeclaration: Boolean       # 寄件人签署的合规承诺
  isUrgent: Boolean
  requesterReviewed: Boolean
  carrierReviewed: Boolean
  createdAt, acceptedAt?, pickedUpAt?, deliveredAt?
  escrowHeldAt?, escrowReleasedAt?

  tasks/{taskId}/messages/{msgId}
    senderId, senderName, text, messageType (TEXT|IMAGE)
    imageUrl?, imageLabel? (e.g. "Item photo" / "Invoice")
    sentAt: Timestamp, isRead: Boolean

reviews/{reviewId}                  # reviewId = "<taskId>_<reviewerId>" 防重复
  taskId, reviewerId, reviewerName, revieweeId
  reviewerRole: REQUESTER | CARRIER
  revieweeRole: REQUESTER | CARRIER
  rating: Int 1..5, comment: String, createdAt: Timestamp

user_interactions/{auto}            # 偏好画像原始事件
  userId, taskId
  action: VIEW | ACCEPT | COMPLETE
  taskCategory, taskPrice, matchPercent
  timestamp
```

**Storage 路径约定**:
- 头像: `profile_photos/{uid}.jpg`
- 任务图: `task_photos/{uuid}.jpg`
- 聊天图: `chat_images/{uuid}.jpg`

---

## 8. 领域模型 (`domain/model`)

### 8.1 `Task.kt`
- `data class Task` — 与 Firestore `tasks/{taskId}` 一一映射,`@DocumentId` 标在 `taskId`。
- 4 个常量对象:
  - `TaskStatus`: `OPEN`、`ACCEPTED`、`PICKED_UP`、`DELIVERED`、`CONFIRMED`、`CANCELLED`、`DISPUTED`
  - `TaskCategory`: `FOOD`、`PARCEL`、`DOCUMENT`、`MEDICINE`、`OTHER`,`ALL = listOf(...)`
  - `EscrowStatus`: `NOT_HELD`、`HELD`、`RELEASED`、`DISPUTED`
  - `CrossingPort`: `FUTIAN`、`LO_WU`、`HUANGGANG`、`LOK_MA_CHAU`、`HEUNG_YUEN_WAI`,`label(port)` 给中文/口岸全名 (legacy,当前匹配已不使用)

### 8.2 `User.kt`
- `data class User` 含 `commuteSchedule: List<CommuteEntry>`、`realNameVerification: RealNameVerification?`、`trustScore`、`trustBadge`。
- `data class CommuteEntry` — 同时存 `daysOfWeek` 列表与 legacy 单日字段。
- `ORDERED_DAYS_OF_WEEK = ["MONDAY", ..., "SUNDAY"]`、`WORKDAY_DAYS = take(5)`、`WEEKEND_DAYS = takeLast(2)`。
- `normalizeDaysOfWeek(values)` — 大小写、有效性、按周一→周日排序。
- `shortDayLabel(day)` — 转 `Mon/Tue/...`。
- `summarizeDaysOfWeek(values)` — 全 5 个工作日 → "Weekdays",全 2 个周末 → "Weekend",其余按短名拼接。
- `CommuteEntry.normalizedDaysOfWeek()` 与 `scheduleDaySummary()` 扩展。

### 8.3 `Message.kt`
- `data class Message`、`MessageType.TEXT/IMAGE`。
- `data class Review` 与 `ReviewRole.REQUESTER/CARRIER`。

### 8.4 `Trust.kt` — 信任分与徽章
```
DEFAULT_TRUST_SCORE = 40

calculateTrustScore(isEmailVerified, hasRealNameVerification, rating, totalReviews, tasksCompleted)
  = (40
     + (isEmailVerified ? 5 : 0)
     + (hasRealNameVerification ? 10 : 0)
     + round(rating/5 * 20)
     + min(totalReviews, 10)
     + min(tasksCompleted, 15))
    .coerceIn(0, 100)

trustBadgeFor(score):
  0..59  → BRONZE
  60..74 → SILVER
  75..89 → GOLD
  90..100→ PLATINUM
```
- `trustScoreFor(user)` 是包装糖。
- `RealNameVerification` 字段: `realName`、`idCardNumberHash` (SHA-256)、`idCardLast4`、`verifiedAt`、`verificationProvider`。

### 8.5 `Compliance.kt` — 海关合规检查
- `enum ComplianceAlertType`: `PROHIBITED_ITEM`、`DECLARATION_REQUIRED`、`DOCUMENTATION_REQUIRED`、`VALUE_WARNING`、`INSURANCE_RECOMMENDATION`
- `enum ComplianceSeverity`: `BLOCKING`、`WARNING`、`INFO`
- `ComplianceAlert(type, severity, title, message, suggestedAction)`
- 中英双语禁词约 26 条 (枪、刀、毒品、假货、象牙、活体、鲜肉、现金等)。
- `CATEGORY_RULES` 为每个分类配置:
  - `FOOD`: declaration > HKD 1000
  - `MEDICINE`: declaration > HKD 1500,**需要文档**
  - `PARCEL`: declaration > HKD 4000
  - `DOCUMENT`: 仅 INFO 级警告
  - `OTHER`: declaration > HKD 2000
- `ComplianceChecker.checkTaskCompliance(task)`:
  1. 命中禁词 → 唯一一条 `BLOCKING` 警报,直接返回。
  2. 否则:加 INFO 类 + (Medicine 加 WARNING 文档提醒) + 超阈值加 VALUE_WARNING + 价值 ≥ HKD 3000 加 INSURANCE_RECOMMENDATION。

### 8.6 `PreferenceProfile.kt` — 个性化偏好画像
- `data class PreferenceProfile(userId, topCategories, medianAcceptedPriceHkd, sampleSize, lastUpdated)`,`PreferenceProfile.empty(uid)` 工厂。
- `enum InteractionAction`: `VIEW`、`ACCEPT`、`COMPLETE`
- `InteractionContext(category, price, matchPercent)`
- `UserInteraction` — 持久化事件,`parsedAction` 容错解析。

### 8.7 `TaskMatching.kt` — 路线匹配核心
| 函数 | 作用 |
|------|------|
| `extractGeoPoint(raw)` | 从 Google Maps URL / `lat,lng` / `?q=lat,lng` / `@lat,lng` 提取 `GeoPoint` |
| `commuteCorridor(entry)` | 把 `CommuteEntry` 还原成 `[origin, destination]` 直线段;origin 或 destination 缺失返回空 |
| `taskRoutePoints(task)` | `[pickup, dropoff]`,缺一返回空 |
| `pointToSegmentKm(p, a, b)` | 等距长方投影法,误差 <0.5% (HK/SZ bbox 内) — 点到线段最短距离(km) |
| `corridorDeviationKm(task, entry)` | pickup + dropoff 各自到通勤段最短距离之和,不含中点 |
| `averageRouteDeviationKm(task, entry)` | pickup 与 dropoff 偏差的均值,作为路线重叠估算的核心 |
| `matchPercentForDeviationKm(deviationKm)` | 分段插值: 0–3km → 100%; 3–5 → 100→90; 5–8 → 90→75; 8–12 → 75→60; 12–20 → 60→35; ≥20 → 0 |
| `routeOverlapPercent(task, entry)` | `matchPercentForDeviationKm(averageDeviationKm(...))` |
| `findBestMatch(task, schedule, nowMillis)` | 反方向条目过滤;在剩余条目里取 `score` (即 matchPercent/100) 最高的 `TaskMatchInsight` |
| `calculateEnhancedMatch(task, schedule, preferences)` | 把 baseMatch + 偏好分组合: route 0.65 + category 0.20 + price 0.15 |
| `enhancedMatchReason(insight)` | 路线理由 + ("preferred category", "good price fit") |
| `countMatchingCarriers(task, carriers)` | 排除 requester 自己后,统计 `matchPercent ≥ HIGH_ROUTE_MATCH_PERCENT (75)` 的承运人数 |

`TaskMatchInsight(score, matchPercent, routeOffsetKm, scheduleSummary, reason, corridorMatch)`、
`EnhancedMatchInsight(baseMatch, factors, compositeScore)` 与 `EnhancedMatchFactors(routeScore, categoryScore, priceScore)` 是结果数据类。

**关键阈值**: `HIGH_ROUTE_MATCH_PERCENT = 75`

---

## 9. 数据层 (`data/repository`)

所有 Repository 都标记 `@Singleton @Inject constructor(...)`,优先用 `firestore.runTransaction` 保证一致性,集合实时观测一律用 `callbackFlow + addSnapshotListener + awaitClose { reg.remove() }`。

### 9.1 `AuthRepository`
| 方法 | 行为 |
|------|------|
| `currentUser`、`isLoggedIn` | 直接读 `FirebaseAuth.currentUser` |
| `authStateFlow()` | 监听 `AuthStateListener` |
| `register(name, email, pw)` | 创建 Auth 用户 → 发送邮箱验证 → Firestore `users/{uid}` 写入新 `User` |
| `login(email, pw)` | 登录后 `reload()` 取最新 `isEmailVerified` |
| `sendPasswordReset(email)` | `auth.sendPasswordResetEmail` |
| `resendVerification()` | `currentUser.sendEmailVerification` |
| `reloadUser()` | 邮箱已验证时,在事务里重新计算 `trustScore`/`trustBadge` 并写回 |
| `logout()` | `auth.signOut()` |
| `Companion.isValidEmail(email)` | 简单 RegEx 校验 |

### 9.2 `UserRepository`
| 方法 | 行为 |
|------|------|
| `getUser(uid)` | 一次性读 |
| `observeUser(uid)` | Snapshot listener |
| `observeUsersWithCommuteSchedule(excludeUid)` | 全量 `users` 监听,过滤掉自己且要求 `commuteSchedule` 非空 — 用于路线统计 |
| `updateDisplayName / updateFcmToken` | 单字段 update |
| `uploadProfilePhoto(uid, uri)` | `storage/profile_photos/{uid}.jpg` 上传 → 写回 `profilePhotoUrl` |
| `saveCommuteSchedule` | 整体覆写 list |
| `addCommuteEntry / removeCommuteEntry` | `FieldValue.arrayUnion / arrayRemove` 增删一条 |

### 9.3 `TaskRepository` ★核心
所有写操作都在事务里,严格状态机。

| 方法 | 关键约束 |
|------|---------|
| `observeOpenTasks(category?)` | `whereEqualTo("status", OPEN)` + 可选 category;`limit(50)`;客户端按 `createdAt` 倒序 |
| `observeTasksAsRequester / observeTasksAsCarrier(uid)` | by `requesterId` / `carrierId` |
| `observeTask(taskId)` | 单文档实时 |
| `getTask(taskId)` | 一次性 |
| `uploadItemPhoto(uri)` | 上 `task_photos/{uuid}.jpg`,不同于头像 |
| `postTask(task)` | 强制 `status=OPEN`、`createdAt=now()` 后 `add()` |
| `acceptTaskAtomic(taskId, carrierId, carrierName)` | **事务**:校验 `OPEN` 且 carrier ≠ requester → 写 `ACCEPTED`、`acceptedAt`、`finalPrice = offeredPrice`、`escrowHeld=true`、`escrowStatus=HELD`、`escrowHoldAmount`、`escrowHeldAt` → 生成 6 位 PIN (`100000..999999`) 与 `MOVI-<taskIdLast6>-<pin>` QR token |
| `markPickedUp(taskId)` | 必须从 `ACCEPTED` 状态 |
| `markDelivered(taskId)` | 必须从 `PICKED_UP` 状态 |
| `confirmReceipt(taskId, code)` | **事务**:状态需 `DELIVERED + escrow HELD` (`canConfirmReceipt`),code 与 `deliveryPin` 或 `deliveryQrToken` 任一相符 → 写 `CONFIRMED + RELEASED + escrowReleasedAt`,carrier 的 `totalEarnings += amount`、`tasksCompleted += 1`、重算 `trustScore/Badge` |
| `cancelTask(taskId)` | 仅在 `OPEN` 时,改 `CANCELLED + escrowHeld=false + NOT_HELD` |
| `raiseDispute(taskId)` | 写 `DISPUTED + escrowStatus=DISPUTED` (非事务,简单 update) |

**`canConfirmReceipt(status, escrowStatus)`** (顶层 internal 函数,被测试):
仅当 `status == DELIVERED && escrowStatus == HELD` 返回 `true`。

### 9.4 `ChatRepository`
- `messages(taskId)` 子集合:`tasks/{taskId}/messages`。
- `uploadChatImage(uri)` → `storage/chat_images/{uuid}.jpg`。
- `observeMessages(taskId)` 客户端按 `sentAt` 升序。
- `sendMessage(...)` 自动决定 `messageType` (有 `imageUrl` 即 `IMAGE`)。

### 9.5 `ReviewRepository`
- `reviews/{taskId}_{reviewerId}` — 文档 ID 设计天然防重复评分。
- `postReview(review)` **事务**:
  1. 若已存在 → `IllegalStateException("You already reviewed this task.")`
  2. 重算 `users/{revieweeId}.rating`(滚动平均) 与 `totalReviews`,刷新 `trustScore/Badge`
  3. 写 review,把 `tasks/{taskId}.requesterReviewed` 或 `carrierReviewed` 置 `true`
- `observeReviewsForUser(uid)` 客户端按 `createdAt` 倒序。

### 9.6 `UserPreferenceRepository`
- 集合 `user_interactions`。
- `recordTaskInteraction(...)` 写入一行行为日志。
- `observePreferenceProfile(userId)`:
  - 监听最近 200 条事件,按 90 天回看窗口过滤。
  - 每个 `taskId` 取最强行为 (VIEW=1 < ACCEPT=2 < COMPLETE=3)。
  - 仅保留 `ACCEPT/COMPLETE` 当 "positive";按 category 计数取 top 2;positive price 列表取中位数。
  - 输出 `PreferenceProfile(userId, topCategories, medianAcceptedPriceHkd, sampleSize, lastUpdated)`。

### 9.7 `VerificationRepository`
- `verifyRealName(uid, realName, idCardNumber)`:
  - 调 Cloud Function `verifyRealName` (Aliyun 中间层)。
  - 解析返回 `realName / idCardNumberHash / idCardLast4 / verificationProvider`,本地补 `verifiedAt = now()`。
  - **事务**:把 `RealNameVerification` 写入 `users/{uid}.realNameVerification`,重算 trust。

---

## 10. 服务层 (`service`、`config`)

### 10.1 `MapsConfig` ([config/MapsConfig.kt](../app/src/main/java/com/group2/movi/config/MapsConfig.kt))
- `placeholderValues = ["", "DISABLED", "YOUR_MAPS_API_KEY", "YOUR_SHARED_MAPS_API_KEY"]`
- `configuredApiKey(rawValue)`: trim 后命中占位 → `null`。
- `apiKey: String?` 来自 `BuildConfig.MAPS_API_KEY`。
- `isConfigured: Boolean`。

### 10.2 `MoviFirebaseMessagingService`
- `onNewToken(token)` 写到 `users/{uid}.fcmToken`。
- `onMessageReceived(message)`:
  - 提取 `notification.title/body` 或 `data.title/body`。
  - 没通知权限直接 `return` (Android 13+ 的运行期权限)。
  - 通道按 `data.type` 分流:
    - `TASK_STATUS_CHANGE` → `movi_task_updates` (HIGH)
    - `CHAT_MESSAGE` → `movi_chat` (HIGH)
    - 其他 → `movi_default` (DEFAULT)
  - 点击意图带 `notificationType` + `taskId`,启动 `MainActivity`。

### 10.3 `MoviLocalNotifier`
- `showMatchReady(taskTitle, count)`:本地通知"路线重叠"。
- 通道 `movi_matching` (HIGH),BigText 样式。
- `MyTasksViewModel` 检测到 requester 任务的"高匹配 carrier 数量"上升时调用。

### 10.4 `NotificationPermission`
- `hasNotificationPermission(context)`:Android 13 (TIRAMISU) 以下默认允许;之上检查 `POST_NOTIFICATIONS`。
- `canPostNotifications(sdkInt, permissionGranted)` 是被测试的纯函数。

---

## 11. UI 层与导航

### 11.1 `Screen.kt` — 路由常量
| 类 | route |
|----|-------|
| `Splash` | `splash` |
| `Login`、`Register`、`EmailVerify` | 顶层 |
| 底部 4 tab | `home`、`post`、`my_tasks`、`profile` |
| 详情 | `task_detail/{taskId}`、`task_progress/{taskId}`、`chat/{taskId}`、`delivery_confirm/{taskId}` |
| Profile 子页 | `edit_profile`、`real_name_verify`、`schedule`、`earnings`、`reviews` |

`bottomNavRoutes` 限定底栏只在 4 个 tab 上显示。

### 11.2 `MoviNavHost`
- `startDestination = Screen.Splash.route`。
- 根据当前路由动态显示底栏 (`MoviBottomBar`),用 4 个 `NavigationBarItem`,使用 `popUpTo(startDestination, saveState=true) + launchSingleTop + restoreState`。
- 详情页的 ViewModel 以 `hiltViewModel(entry)` 携 `taskId` 注入。
- Splash 三分支跳转:`onLoggedInVerified → Home`、`onLoggedInUnverified → EmailVerify`、`onNotLoggedIn → Login`。

### 11.3 主题 (`ui/theme`)
- 调色板 [Color.kt](../app/src/main/java/com/group2/movi/ui/theme/Color.kt):
  - `MoviPrimary #1A5276` (深蓝)、`MoviSecondary #2E86C1`、`MoviAccent #17A589` (青蓝绿)、`MoviWarning #D4AC0D`、`MoviError #C0392B`,`MoviSurface/Background/OnSurface/Outline` 灰度系。
  - 暗色版本: `MoviPrimaryDark #7FB3D5`、`MoviBackgroundDark #121212`、`MoviSurfaceDark #1E1E1E`。
- [Theme.kt](../app/src/main/java/com/group2/movi/ui/theme/Theme.kt) `MoviTheme` 跟随系统暗色,设置状态栏色为 `colorScheme.primary`。
- [Type.kt](../app/src/main/java/com/group2/movi/ui/theme/Type.kt) — 7 级 Typography,默认 `FontFamily.Default`。
- XML 主题 `Theme.Movi` 仅设置状态栏色作为 fallback。

### 11.4 共享组件 (`ui/components/`)
| 组件 | 作用 |
|------|------|
| `LoadingBox(modifier)` | 居中转圈占位 |
| `EmptyState(title, subtitle, icon="📭")` | 空态卡片 |
| `Pill(text, color, textColor=White)` | 圆角药丸标签 |
| `Avatar(url, name, sizeDp=40)` | URL 优先,否则取首字母两位 |
| `InfoRow(label, value)` | 120dp 标签宽度的两列展示 |
| `TrustBadgeDisplay(badge, score)` | 圆点 + 文字徽章,色按 `BRONZE/SILVER/GOLD/PLATINUM` 区分 |
| `displayablePlace(address, fallback)` | 净化 Google 地址,跳过 Plus Code、邮编、generic 地区名,把 "Nan Shan Qu" → "Nanshan",超 30 字符截断 |
| `PlacePickerField` | Places Autocomplete + 「🔗 粘贴 Maps 链接」回退,country 限定 HK/CN |

### 11.5 各模块 UI 详解

#### Auth 模块 (`ui/auth/`)
- **AuthViewModel** ([AuthViewModel.kt](../app/src/main/java/com/group2/movi/ui/auth/AuthViewModel.kt)):
  - State: `sealed interface AuthUiState { Idle, Loading, Error(message), Notice(message), Success, NeedsVerification }`
  - 行为: `login`、`register` (校验姓名 ≥2、有效邮箱、密码 ≥6、二次确认)、`sendPasswordReset` (notice 而非 error)、`resendVerification`、`checkVerified(onVerified)`、`logout`
  - 登录/注册成功后立即 `syncFcmToken()` 把 token 写回 Firestore。
  - `friendlyError(raw)` 把 Firebase 异常映射成中文友好提示。
- **SplashScreen**: 1.2 秒动画,根据 Auth + `reload()` 三分支跳转,Logo "MOVI" + tagline。
- **LoginScreen**: Email/Password + 显示密码切换 + "Forgot password" + 登录按钮 + 注册入口。
- **RegisterScreen**: 姓名/Email/PW/PW2 → 成功后跳转 `EmailVerify`。
- **EmailVerifyScreen**: "I have verified my email" / "Resend" / "Use a different account"。

#### Home 模块 (`ui/home/`)
- **HomeViewModel** ([HomeViewModel.kt](../app/src/main/java/com/group2/movi/ui/home/HomeViewModel.kt)):
  - 三流合并: `rawTasks` (随选定 category 切换 `flatMapLatest`) + `me` (当前用户) + `preferences` (画像)
  - `buildDiscoverFeed(...)` (顶层 internal 函数,有专门测试):
    - 把 task 分到三类: `MATCHED` (≥75%)、`UNMATCHED`、`OWN` (自己发的)
    - matched 用 `compareByDescending { compositeScore } thenBy { matchPercent } thenBy { isUrgent } thenBy { createdAt }`
    - 没用通勤路线时,unmatched 用 `fallbackTaskComparator` (urgent + 时间)
    - 最终顺序: matched → unmatched → own
  - `quickAcceptTask(taskId)` 接受任务并记 `ACCEPT` 行为。
- **HomeScreen** ([HomeScreen.kt](../app/src/main/java/com/group2/movi/ui/home/HomeScreen.kt)):
  - 顶栏 "Discover tasks" + Snackbar 反馈
  - `DiscoverToolbar` = 类目筛选 + 列表/地图切换
  - List 模式:`TaskCard` 含类目 emoji、价格、起止 (`displayablePlace`)、URGENT/匹配率/MY TASK 三种 Pill、deadline (`M月d号 E HH:mm` 中文格式)、方向、底部"Quick accept"按钮(仅 matched 任务)
  - Map 模式:Google Map,绘制通勤段 polyline (`MoviAccent` 半透),起止 marker,任务 marker (snippet 显示匹配率)。无 Maps Key 显示 EmptyState。
  - Quick accept 弹窗显示标题、价格、匹配理由、≤2 条 WARNING/BLOCKING 合规提示。
- **TaskDetailScreen** + **TaskDetailViewModel**:
  - 头卡 (类目 emoji + 标题 + 价格 + 大照片) → Description → Logistics (pickup/dropoff/direction/deadline) → Requester (rating + TrustBadge + 实名标识) → Route match (requester 看到 `countMatchingCarriers`,carrier 看到自己的 `myMatch.reason`) → Escrow & handoff → Customs & compliance (≤3 条 alert)
  - "Accept & hold payment" 按钮先弹 Customs 确认对话框 → 调 `vm.accept` → 跳 TaskProgress
  - 进入页面时如果当前 uid ≠ requester,记一条 `VIEW` 行为(每个 taskId 仅记一次,用 `recordedViewForTaskId` 防重复)。

#### Post 模块 (`ui/post/`)
- **PostFormState** 4 步: 0 类目+标题+描述+图片;1 上下车地址;2 方向 + 截止时间 + URGENT;3 价格 + 申报值 + 海关勾选。
- **stepValid** 校验:
  - Step 0: title 长度 5..80 (trim 后)、description ≤500、category 非空
  - Step 1: 两个地址 trim 后非空
  - Step 2: 方向 + deadline 必须 > now + 2h
  - Step 3: 价格 ≥ 5 且 customsConfirmed 勾选
- 图片选完立刻 `uploadItemPhoto`。`hasSelectedPhoto && !hasUploadedPhoto` 期间禁止 submit。
- `submit()` 之前在 Step 4 把 `complianceAlerts` 跑一遍:有 BLOCKING → 弹"Task blocked"对话框,只能"Go back and edit";有 WARNING → 弹"Review compliance notices",可"I understand, post task"。
- **PostTaskScreen** ([PostTaskScreen.kt](../app/src/main/java/com/group2/movi/ui/post/PostTaskScreen.kt)):
  - Top progress bar (4 段)
  - DateTime picker 用原生 `DatePickerDialog + TimePickerDialog`
  - Summary 卡片 + Compliance preview 卡片
  - 海关声明文案: "I confirm this item is not a prohibited good (no firearms, fresh meat, live animals, counterfeit goods, prescription medication without docs, or cash over HKD 20,000 / RMB 20,000) and complies with customs rules."

#### Tasks 模块 (`ui/tasks/`)
- **MyTasksViewModel**: 监听 auth uid 变化 (`distinctUntilChanged`),组合 requester/carrier 任务流 + 全部 carriers,用 `countMatchingCarriers` 算每条 requester 任务的匹配 carrier 数。**在数量上升时**调 `MoviLocalNotifier.showMatchReady`,首次启动靠 `lastMatchCounts` 记忆避免误报。
- **MyTasksScreen**: 两个 tab "As requester / As carrier",Card 中显示标题+类目+价格,Pill 显示状态(OPEN→黄、ACCEPTED/PICKED_UP→蓝、DELIVERED/CONFIRMED→青、CANCELLED→灰、DISPUTED→红);requester 端额外显示 "N carriers with 75%+ route match"。
- **TaskProgressViewModel**: 暴露 `markPickedUp`、`markDelivered`、`cancelTask`,`run("label", block)` 统一 acting/error/success 处理,`friendlyError` 翻译事务异常。
- **TaskProgressScreen**: 进度条 5 步 (Posted/Accepted/Picked up/Delivered/Confirmed) — `StatusStepper`;详情卡片;Escrow 卡片(carrier 能看到 PIN+QR,requester 提示"Ask the carrier...");按角色 + 状态显示按钮(Mark picked up / Mark delivered / Confirm receipt / Leave carrier review / Review requester / Cancel task);Open chat 入口贯穿。
- **ChatViewModel**: `messages` `stateIn(WhileSubscribed(5000))`;`composer` 包含 draft / attachmentUri / attachmentLabel ("Item photo" 或 "Invoice") / sending。`send()` 处理上传图 + 发消息;失败信息含上述统一文案。
- **ChatScreen**: TopAppBar、`LazyColumn` 自动滚到底部;`MessageBubble` 区分 mine/other 用色;输入区下方 `AttachmentPreview` 选 label、移除附件;送出按钮 + 选图按钮。
- **DeliveryConfirmViewModel**: 单页同时支持"Requester 确认收货 + 评价"和"任意一方仅评价"。`canReviewTask(task, uid)` 顶层 internal 函数:必须是双方之一,且状态 `DELIVERED|CONFIRMED`。
  - submit 流程: 若 requester 在 DELIVERED 阶段,先 `confirmReceipt(taskId, code)` 释放托管;然后写 review (除非已写过)。失败文案区分 `friendlyConfirmError` 与 `friendlyReviewError`,以及"Delivery confirmed, but review failed to submit. Please try again."。
  - `raiseDispute()` 一键调 `raiseDispute` repository。
- **DeliveryConfirmScreen**: TopBar 标题随场景变化("Confirm delivery" / "Review carrier" / "Review requester");PIN/QR 输入框;5 颗星评分 (`Icons.Filled.Star` / `Outlined.StarBorder`);300 字以内评论;主按钮文案随场景变化;底部"Something's wrong - raise a dispute"。

#### Profile 模块 (`ui/profile/`)
- **ProfileViewModel** ([ProfileViewModel.kt](../app/src/main/java/com/group2/movi/ui/profile/ProfileViewModel.kt)):
  - 5 个 StateFlow: `user`、`myCarrierTasks`、`reviews`、`editProfileState`,以及计算助手 `earnings()`、`computedStats()`。
  - 顶层 internal 函数 (含测试):
    - `countsTowardsEarnings(task)` — 仅 `CONFIRMED`
    - `earningTimestampMillis(task)` — 优先 `escrowReleasedAt`,缺则 `deliveredAt`
    - `earningAmount(task)` — `finalPrice ?: offeredPrice`
    - `calculateEarnings(list, nowMillis)` — 返回 `Triple<week, month, all>`,WEEK_MS=7d、MONTH_MS=30d
- **ProfileScreen**: 头像/姓名/邮箱/星级/TrustBadgeDisplay → 三 StatCard (Tasks done / Earnings / Rating) → 5 行入口(实名验证、通勤排程、收益、评价、登出)。
- **EditProfileScreen**: 头像点击换图;姓名输入(≥2 非空)Save;按钮也支持"Verify real name"跳转。
- **ScheduleScreen**: 添加/删除一条 `CommuteEntry`。
  - 添加对话框:Workdays / Weekend 快捷开关 + 单日切换 (`toggleSpecificDay`、`togglePresetDays` — 见 `ProfileRulesTest`),方向下拉 (HK_TO_SZ / SZ_TO_HK),Origin / Destination 用 `PlacePickerField`(支持 Maps 粘贴回退)。两端坐标都给出后才能"Add"。
  - 列表 Card 显示 `scheduleDaySummary()` (例:"Weekdays")、方向、from/to (用 `displayablePlace`)。
- **EarningsScreen**: 三 EarningsCard (week/month/all),"Completed tasks" `LazyColumn`(只列 CONFIRMED),格式化 `d MMM, HH:mm`。
- **ReviewsScreen**: 列出收到的评价,5 颗星 + 评论。
- **RealNameVerifyViewModel + Screen**: 卡片说明 + 已验证状态(显示"ending {last4}");姓名 ≥2;ID 校验 `looksLikeIdCard`(中国大陆 17 位+1 位数字/X 或 6..18 位 A-Z0-9 通用);调 `VerificationRepository.verifyRealName`,失败给友好提示("Verification service is not configured yet." 等)。

---

## 12. 关键业务规则

### 12.1 任务状态机
```
        post                         accept                pickup
   _______________      __________________________      ________________
  |               |    |                          |    |                |
  |    OPEN       | -> |   ACCEPTED + escrow HELD | -> |  PICKED_UP    |
  |_______________|    |__________________________|    |________________|
        |  cancel              |                              |
        v  (only OPEN)         |                              |  deliver
        CANCELLED              |                              v
                               |                       ________________
                               |                      |  DELIVERED     |
                               |                      |________________|
                               |                              |
                               |              confirmReceipt(PIN/QR)
                               v                              v
                               +----------> DISPUTED   ________________
                                  raiseDispute        |  CONFIRMED     |
                                                      |  + RELEASED    |
                                                      |________________|
```
- accept、pickup、deliver、confirm 都用 Firestore Transaction 强制状态校验,见 `TaskRepository`。
- confirm 同时给 carrier 发奖励:`totalEarnings += amount`、`tasksCompleted += 1`、刷新信任分。

### 12.2 Escrow 流程
- accept 时冻结: `finalPrice = offeredPrice`、`escrowHoldAmount = offeredPrice`、`escrowStatus = HELD`。
- 同时生成 `deliveryPin` (6 位数字) + `deliveryQrToken = "MOVI-<taskIdLast6>-<pin>"`。
- 释放条件: `status==DELIVERED && escrowStatus==HELD` 且 requester 提供有效 PIN 或 QR token (任一相符)。
- 释放成功 → `RELEASED + escrowReleasedAt = now()`。
- 取消任务(仅 OPEN)直接 `escrowHeld=false + NOT_HELD`。
- 异议: 简单地把 `escrowStatus=DISPUTED` 标记,需要后端介入(MVP 范围未自动)。

### 12.3 路线匹配
- 阈值 `HIGH_ROUTE_MATCH_PERCENT = 75`,以 km 偏差作为输入。
- 偏差曲线:0–3 km=100;3–5 线性到 90;5–8 到 75;8–12 到 60;12–20 到 35;≥20=0。
- 评估的是 pickup、dropoff 两个点到通勤线段最短距离的均值,**不再使用** legacy 的 `port` 与 `departureTime` 字段(测试 `legacy commute without corridor does not produce route overlap` 验证此行为)。
- 反方向直接淘汰。
- Enhanced match: route 0.65 + category 0.20 + price 0.15。category/price 在样本量 < 3 时给 0.5 中性分。

### 12.4 偏好画像更新
- 触发点:Home/TaskDetail 进入(VIEW)、accept(ACCEPT)、confirm 时 carrier 自动得 COMPLETE 一条。
- 90 天滑动窗口,200 条最近事件。
- topCategories 取 ACCEPT/COMPLETE 频次 top 2。

### 12.5 信任分与徽章
公式见 [§8.4](#84-trustkt--信任分与徽章)。规则更新场景:
- 邮箱完成验证 → `AuthRepository.reloadUser()` 重算。
- 实名完成验证 → `VerificationRepository.verifyRealName` 重算。
- 完成一笔订单 → `TaskRepository.confirmReceipt` 内重算 carrier。
- 收到一条评价 → `ReviewRepository.postReview` 内重算 reviewee。
- Cloud Function 端 (`verifyRealName`) 同样含 trust 计算,保持双端一致。

### 12.6 合规检查
见 [§8.5](#85-compliancekt--海关合规检查)。
- 命中 BLOCKING 时只返回这一条。
- Post 流程会在 submit 前展示对话框并按 severity 分流。
- TaskDetail / Quick accept 弹窗都会展示前 2-3 条提示。

### 12.7 通勤日折叠规则 (`ProfileRulesTest`)
- 选 Workdays preset → 全 5 天;再次点击 → 清掉这 5 天。
- 任意单日勾选都会经过 `normalizeDaysOfWeek` 排序。

---

## 13. Cloud Functions (`functions/`)

`functions/index.js` 用 Firebase Functions v2,Node 20,依赖 `firebase-admin ^13` + `firebase-functions ^6`。`functions/package.json` 暴露 `serve`(emulators) 与 `deploy` 脚本。

### 13.1 `verifyRealName` — `onCall`
- 鉴权:`request.auth.uid` 必须存在。
- 参数:`{ realName, idCardNumber }`,简单格式校验(姓名 ≥2,ID 命中 `\d{17}[\dX]` 或 `[A-Z0-9]{6,18}`)。
- 配置:必须设置 `ALIYUN_APPCODE` 环境变量,否则 `failed-precondition`。
- 调用阿里云市场 `idcardcert.market.alicloudapi.com/idcard?idCard=&name=`,鉴权 `Authorization: APPCODE <code>`。
- `status === "01"` 才视为通过,否则 `permission-denied` + 提供商 message。
- 在 Firestore 事务里写 `users/{uid}.realNameVerification`(realName / sha256(idCardNumber) / last4 / serverTimestamp / `verificationProvider="aliyun"`),并重算 `trustScore + trustBadge`。
- 返回 `{ realName, idCardNumberHash, idCardLast4, verificationProvider }` 给客户端。

### 13.2 `sendTaskStatusNotification` — `onDocumentUpdated("tasks/{taskId}")`
- 仅在 `before.status !== after.status` 时触发。
- 状态映射:
  | nextStatus | targetUserId | title | body |
  |------------|--------------|-------|------|
  | ACCEPTED | requester | "Task accepted" | "{carrier} accepted \"{title}\"." |
  | PICKED_UP | requester | "Item picked up" | "{carrier} picked up \"{title}\"." |
  | DELIVERED | requester | "Item delivered" | "\"{title}\" is marked delivered. Please confirm receipt." |
  | CONFIRMED | carrier | "Task completed" | "\"{title}\" was confirmed and payment has been released." |
- 读取 `users/{targetUserId}.fcmToken`,缺失则 log skip 不发。
- `messaging.send` 同时附 `data.type=TASK_STATUS_CHANGE`、`taskId`、`status`、`userRole`。客户端 `MoviFirebaseMessagingService` 据此分通道。

### 13.3 工具函数
- `looksLikeIdentityDocument`,`sha256`(node:crypto)
- `calculateTrustScore + trustBadgeFor` — 与 Kotlin `Trust.kt` **数值完全一致**,需要双侧同步修改。

---

## 14. 测试 (`app/src/test`)

13 个测试文件。运行 `./gradlew app:testDebugUnitTest` 触发。

| 测试 | 覆盖 |
|------|------|
| [`config/MapsConfigTest.kt`](../app/src/test/java/com/group2/movi/config/MapsConfigTest.kt) | 占位字符串视为 null;真实 key 会 trim 保留 |
| [`data/repository/TaskRepositoryRulesTest.kt`](../app/src/test/java/com/group2/movi/data/repository/TaskRepositoryRulesTest.kt) | `canConfirmReceipt` 仅在 `DELIVERED + HELD` 返回 true |
| [`domain/model/ComplianceCheckerTest.kt`](../app/src/test/java/com/group2/movi/domain/model/ComplianceCheckerTest.kt) | "gun case" 命中 BLOCKING;Medicine + 1600 HKD 触发 DOCUMENTATION_REQUIRED + VALUE_WARNING |
| [`domain/model/TaskMatchingCorridorTest.kt`](../app/src/test/java/com/group2/movi/domain/model/TaskMatchingCorridorTest.kt) | 12 条用例:`pointToSegmentKm` 端点/投影、corridor 完整性、偏差/百分比曲线、findBestMatch 高/低分、反方向淘汰、legacy 数据无法匹配 |
| [`domain/model/TrustRulesTest.kt`](../app/src/test/java/com/group2/movi/domain/model/TrustRulesTest.kt) | 完美用户 100/PLATINUM;新用户 40/BRONZE 无实名 |
| [`service/NotificationPermissionRulesTest.kt`](../app/src/test/java/com/group2/movi/service/NotificationPermissionRulesTest.kt) | <Tiramisu(33) 自动放行;≥33 必须 granted |
| [`testutil/MainDispatcherRule.kt`](../app/src/test/java/com/group2/movi/testutil/MainDispatcherRule.kt) | JUnit `TestWatcher`,默认 `UnconfinedTestDispatcher` |
| [`ui/auth/AuthViewModelTest.kt`](../app/src/test/java/com/group2/movi/ui/auth/AuthViewModelTest.kt) | 密码重置 success → Notice 状态;失败的 "network request failed" → 友好 Error |
| [`ui/home/DisplayablePlaceTest.kt`](../app/src/test/java/com/group2/movi/ui/home/DisplayablePlaceTest.kt) | 10 条:跳过 Plus Code、保留可读段、把 "Nan Shan Qu ..." 缩成 "Nanshan"、blank fallback、30 字符截断、generic region pair |
| [`ui/home/HomeDiscoverFeedTest.kt`](../app/src/test/java/com/group2/movi/ui/home/HomeDiscoverFeedTest.kt) | 4 条:matched→unmatched→own 顺序;低重叠仍可见;无路线时按市场顺序;偏好提分对 matched 重排 |
| [`ui/post/PostTaskViewModelTest.kt`](../app/src/test/java/com/group2/movi/ui/post/PostTaskViewModelTest.kt) | step 0 trim;step 1 拒空白;photo 必须上传完才能 submit |
| [`ui/profile/ProfileRulesTest.kt`](../app/src/test/java/com/group2/movi/ui/profile/ProfileRulesTest.kt) | 仅 CONFIRMED 计入收益;normalize/summarize 周日子;preset 折叠;earnings 按 `escrowReleasedAt` 优先 |
| [`ui/profile/ProfileViewModelTest.kt`](../app/src/test/java/com/group2/movi/ui/profile/ProfileViewModelTest.kt) | 改名失败保持页面 + 错误;成功后清错;头像上传失败友好提示 |
| [`ui/tasks/DeliveryConfirmRulesTest.kt`](../app/src/test/java/com/group2/movi/ui/tasks/DeliveryConfirmRulesTest.kt) | 仅当事人能评价;DELIVERED/CONFIRMED 之前都不允许 |

> 没有 androidTest 仪器测试,但 build.gradle.kts 已经声明依赖,留扩展空间。

---

## 15. CI / GitHub Actions

[.github/workflows/android.yml](../.github/workflows/android.yml) — `Android Verify`。

触发:`push` 到 `main`/`master`,所有 `pull_request`。

步骤:
1. checkout v4
2. JDK 17 (temurin)
3. `android-actions/setup-android@v3`
4. `gradle/actions/setup-gradle@v4`
5. **生成 placeholder 配置**: `local.properties`(`MAPS_API_KEY=DISABLED`) + `app/google-services.json`(占位 project_id `movi-ci`)
6. `chmod +x ./gradlew && ./gradlew app:compileDebugKotlin app:testDebugUnitTest app:lintDebug app:build`

CI 与本地完全用同一套 wrapper 命令,避免漂移。

---

## 16. 失败提示语统一表

> 这些字符串散落在多个 ViewModel,统一到一处便于 demo 演示与 UI 一致性 review。

### Auth
- `"Please enter your email and password."` — Login 空字段
- `"Enter your full name."` / `"Please enter a valid email address."` / `"Password must be at least 6 characters."` / `"Passwords do not match."` — Register
- `"Wrong password. Try again."` / `"No account found with that email."` / `"This email is already registered."` / `"Network error. Check your connection."` — `friendlyError`
- `"Password reset email sent. Check your inbox."` — Notice (非 Error)

### Task accept (Home & TaskDetail)
- `"This task was just accepted by another carrier."`
- `"You can't accept your own task."`
- `"Network error. Please check your connection and try again."`
- `"Failed to accept task. Please try again."`

### Task progress (TaskProgress)
- `"Task marked as picked up." / "Task marked as delivered." / "Task cancelled."`
- `"Task must be accepted before you can mark pickup." / "Task must be picked up before you can mark delivery." / "Only open tasks can be cancelled."`
- `"Failed to update task status. Please try again."`

### Chat
- `"Network error. Message was not sent."`
- `"Failed to send message. Please try again."`
- `"Please sign in first."`

### Delivery confirm
- `"Delivery was already confirmed." / "Task is not ready for confirmation." / "Invalid PIN or QR token."`
- `"Failed to confirm delivery."`
- `"You already reviewed this task."` / `"Failed to submit review."`
- `"Delivery confirmed, but review failed to submit. Please try again."`
- `"Delivery confirmed, payment released, and review submitted." / "Delivery confirmed and payment released." / "Review submitted." / "Review already submitted."`
- `"Dispute submitted." / "Failed to raise dispute. Please try again."`
- `"The other user is missing for this task." / "Task not found." / "Review is not available for this task yet."`

### Profile
- `"Failed to update profile. Please try again." / "Failed to upload photo. Please try again."`
- `"Network error. Please check your connection and try again."` (统一 fallback)
- `"Profile updated." / "Photo updated."` (info)

### Real-name
- `"Please sign in first." / "Enter your legal name." / "Enter a valid ID number."`
- `"Verification service is not configured yet." / "Verification failed. Please try again." / "Network error. Please try again."`
- `"Verification completed."`

### Post
- `"Please wait for the photo upload to finish."`
- `"The selected photo was not uploaded. Please try choosing the photo again."`
- `"Photo upload was blocked by Firebase Storage permissions." / "Photo upload failed because of a network problem." / "Photo upload failed. Please try selecting the image again."`

### Local notification
- `"A carrier now has strong route overlap for \"<title>\"." / "<N> carriers now have strong route overlap for \"<title>\"."` (匹配数从 0 上升时)

---

## 17. Sprint 计划与负责人

| 成员 | 模块 | Package |
|------|------|---------|
| 1 | Auth | `ui/auth/` |
| 2 | Home + Task detail | `ui/home/` |
| 3 | Post wizard | `ui/post/` |
| 4 | My tasks + progress + chat | `ui/tasks/` |
| 5 | Profile + schedule + earnings + reviews | `ui/profile/` |
| 6 | DI / Nav / FCM / data layer | `di/`、`ui/navigation/`、`service/`、`data/` |

| Sprint | Duration | 目标 |
|--------|----------|------|
| Sprint 0 | Day 1–2 | 跑通项目、配 Firebase、单机能开 |
| Sprint 1 | Week 1 | Auth + Home 实时任务流跑通 |
| Sprint 2 | Week 2 | Post end-to-end + Accept + 实时 Chat |
| Sprint 3 | Week 3 | Delivery confirm + Reviews + Schedule + Earnings |
| Sprint 4 | Week 4 | FCM + 合规提示 + UI 打磨 + Demo |

---

## 18. 常见问题与排错

| 现象 | 原因 / 解决 |
|------|------------|
| `SDK location not found` | Android Studio 没生成 `local.properties`,或 `sdk.dir` 错。复制 `local.properties.template` 后修正 |
| `google-services.json is missing` | 没把团队共享文件放到 `app/`,临时可用 README 的占位脚本 |
| Map view 灰屏或地图相关功能不能用 | `local.properties` 没加 `MAPS_API_KEY`(或还是 DISABLED)。粘贴 Maps 链接的回退仍可用 |
| Firebase Auth/Firestore/Storage 运行时 error | 检查所有人是不是都用了同一个 Firebase project_id;Firestore 安全规则是否允许签名用户读写所需集合;Storage 是否启用 |
| 看不到对方的任务/聊天 | 大概率是分别用了不同的 Firebase 项目,数据隔离;比对启动时 `MoviApplication` 打印的 `project_id` |
| Quick accept 弹窗一直 "Accepting..." | 检查事务是否抛 `IllegalStateException`,极可能是其他 carrier 抢先 (`"This task was just accepted by another carrier."`) |
| 通知收不到 | 1) `users/{uid}.fcmToken` 是否写入(`AuthViewModel.syncFcmToken`);2) Android 13+ 是否给了 POST_NOTIFICATIONS;3) `sendTaskStatusNotification` 部署到的 Firebase 项目和 app 是否一致 |
| `verifyRealName` 提示 "Verification service is not configured yet." | 后端缺 `ALIYUN_APPCODE` 环境变量。`firebase functions:config` / `setEnv` 配置后再 `npm run deploy` |
| Maps Autocomplete 一打开就闪退 | `Places.initializeWithNewPlacesApiEnabled` 没跑(`MapsConfig.apiKey == null`);确认 `MAPS_API_KEY` 不是占位 |
| 单测提示 `Dispatchers.Main` 失败 | 必须给 ViewModel 测试加 `@get:Rule val mainDispatcherRule = MainDispatcherRule()`(项目模板已在用) |

### 排错时常用命令
```bash
# 测试某个用例
./gradlew app:testDebugUnitTest --tests "com.group2.movi.ui.home.HomeDiscoverFeedTest"

# 查看具体 lint 报告
open app/build/reports/lint-results-debug.html

# 查 Cloud Functions 实时日志
cd functions && npx firebase functions:log

# 触发本地模拟器
cd functions && npm run serve
```

---

## 19. 后续可扩展点

> 都是 README/代码里反映出来的 MVP 边界,可作为下一阶段路线图。

- **真支付**: 当前 escrow 只是 Firestore 字段标记,接 Stripe / 港币第三方支付才算闭环。
- **Dispute 流程**: 仅 `DISPUTED + escrowStatus=DISPUTED`,需要客服后台或仲裁规则。
- **真实路线计算**: 现在 `pointToSegmentKm` 用直线段近似,可换 Google Directions API 做真实路网。
- **carrier 主动发布行程**: 现在只有 requester 视角的"匹配 carrier 数",可以反向给 carrier 发布行程订阅。
- **离线支持**: Firestore 默认有缓存但未显式调优,DataStore 已经引入但目前未使用。
- **Firestore 安全规则与 indexes**: 仓库未提供 `firestore.rules` / `firestore.indexes.json`;`functions/firebase.json` 仅声明 functions 源。生产前必须补齐:
  - `users/*` only owner write,自由读;
  - `tasks/*` open 状态可读;只能由 requester 创建/取消、carrier 接单等;
  - 复合索引: `tasks where status=OPEN orderBy createdAt desc`、`whereEqualTo("requesterId/carrierId", uid)` 等。
- **国际化**: 现在 deadline 用 `M月d号 E HH:mm` 中文,其余文案英文为主。可整理 `strings.xml` 多语言。
- **客服/争议聊天**: 与寄件人/承运人的聊天耦合,争议升级时可建独立通道。
- **图片审核与压缩**: `task_photos` 直接 putFile,生产场景要做尺寸压缩与内容审核。
- **行程导入**: 把 calendar / 通勤 App 的路径自动同步成 `commuteSchedule`。
- **匹配模型升级**: 现在加权固定 0.65/0.20/0.15,后续可线上 A/B 或服务端跑模型。
- **观测与埋点**: `Log.i/d/e` 已经覆盖关键路径,可对接 Firebase Analytics / Crashlytics。

---

### 一图速览(关键文件路径)
- 入口: [MainActivity.kt](../app/src/main/java/com/group2/movi/MainActivity.kt) → [MoviNavHost.kt](../app/src/main/java/com/group2/movi/ui/navigation/MoviNavHost.kt)
- DI: [FirebaseModule.kt](../app/src/main/java/com/group2/movi/di/FirebaseModule.kt)
- 状态机核心: [TaskRepository.kt](../app/src/main/java/com/group2/movi/data/repository/TaskRepository.kt)
- 路线匹配: [TaskMatching.kt](../app/src/main/java/com/group2/movi/domain/model/TaskMatching.kt)
- 信任分: [Trust.kt](../app/src/main/java/com/group2/movi/domain/model/Trust.kt)
- 合规: [Compliance.kt](../app/src/main/java/com/group2/movi/domain/model/Compliance.kt)
- 推送服务端: [functions/index.js](../functions/index.js)
- CI: [.github/workflows/android.yml](../.github/workflows/android.yml)

---

> 文档维护者:遇到行为变更(状态机、阈值、新文案、Firestore schema 变化)请同步更新本文相应章节,并优先在 PR 描述里链回本指南。
