# Movi — Cross-Border P2P Delivery (Android)

**Group 2** · Huang Zhan · Lee Victor · Liu Yunfeng · Lyu Zhongyan · Wang Wanlin · Wang Yubo

Movi matches cross-border commuters between Hong Kong and Shenzhen with people who need small items delivered. Carriers earn pocket money on trips they were already making; requesters get same-day, low-cost micro-delivery.

---

## 🏗️ What's in this repo

A complete Android Studio project skeleton built with:

- **Kotlin + Jetpack Compose** — modern declarative UI
- **MVVM + Clean Architecture** — separated `ui/` → `domain/` → `data/`
- **Hilt** — dependency injection
- **Firebase** — Auth, Firestore, Storage, Cloud Messaging (FCM)
- **Google Maps Compose** — map UI
- **Coil** — image loading

All four repositories (Auth, User, Task, Chat, Review) are wired up to real Firestore calls. Every screen listed in the planning document is implemented as a real composable screen with a ViewModel.

## 📱 Screens implemented

| Module | Screens |
|--------|---------|
| **Auth** | Splash, Login, Register, Email Verify |
| **Home** | Task feed with category filters, Task Detail with Accept flow |
| **Post** | 4-step wizard (category/desc → locations → port+timing → price+review) |
| **My Tasks** | Tasks as Requester / As Carrier tabs |
| **Task Progress** | Status stepper (POSTED → ACCEPTED → PICKED UP → DELIVERED → CONFIRMED) |
| **Chat** | Real-time Firestore chat, message bubbles |
| **Delivery Confirm** | Confirm receipt + 5-star rating + dispute |
| **Profile** | Profile header, stat cards, menu rows |
| **Edit Profile** | Name + profile photo upload |
| **Schedule** | Add/delete commute schedule entries |
| **Earnings** | Weekly / monthly / all-time + completed tasks list |
| **Reviews** | List of reviews received |

---

## 🚀 Getting started

### 1. Install Android Studio
Use **Android Studio Ladybug (2024.2)** or newer.

### 2. Open the project
`File → Open…` and pick the `Movi/` folder. Gradle will sync automatically — first sync takes a few minutes.

### 3. Set up Firebase
1. Go to <https://console.firebase.google.com/> and create a new project called **Movi**.
2. Add an Android app with package name `com.group2.movi`.
3. Download `google-services.json` and drop it into `app/` (it's gitignored for security).
4. In the Firebase console, enable:
   - **Authentication → Email/Password** sign-in method
   - **Firestore Database** (start in test mode during development)
   - **Storage** (start in test mode during development)
   - **Cloud Messaging** (auto-enabled)

### 4. Set up the Google Maps API key
1. Go to <https://console.cloud.google.com/>, enable **Maps SDK for Android**, create an API key.
2. Copy `local.properties.template` → `local.properties` and paste the key.

### 5. Run
Plug in an Android 8+ device (or start an emulator), hit the green **Run** button in Android Studio.

---

## 🗃️ Firestore schema

```
users/{uid}
  displayName, email, profilePhotoUrl, role[], isVerified,
  rating, totalReviews, totalEarnings, tasksCompleted,
  fcmToken, commuteSchedule[], createdAt

tasks/{taskId}
  requesterId, requesterName, requesterRating,
  carrierId?, carrierName?,
  status (OPEN | ACCEPTED | PICKED_UP | DELIVERED | CONFIRMED | CANCELLED | DISPUTED),
  category (FOOD | PARCEL | DOCUMENT | MEDICINE | OTHER),
  title, description, itemPhotoUrl?,
  pickupLocation (GeoPoint), pickupAddress,
  dropoffLocation (GeoPoint), dropoffAddress,
  crossingPort (FUTIAN | LO_WU | HUANGGANG | LOK_MA_CHAU | HEUNG_YUEN_WAI),
  direction (HK_TO_SZ | SZ_TO_HK),
  requiredBefore (Timestamp),
  offeredPrice, finalPrice?,
  escrowHeld, customsDeclaration, isUrgent,
  createdAt, acceptedAt?, pickedUpAt?, deliveredAt?

  tasks/{taskId}/messages/{msgId}
    senderId, senderName, text, sentAt, isRead

reviews/{reviewId}
  taskId, reviewerId, reviewerName, revieweeId, rating, comment, createdAt
```

---

## 🧑‍💻 Module ownership (6 team members)

| Member | Module | Package |
|--------|--------|---------|
| 1 | Auth | `ui/auth/` |
| 2 | Home feed + Task detail | `ui/home/` |
| 3 | Post task wizard | `ui/post/` |
| 4 | My tasks + progress + chat | `ui/tasks/` |
| 5 | Profile + schedule + earnings + reviews | `ui/profile/` |
| 6 | Plumbing: DI, nav, FCM, data layer | `di/`, `ui/navigation/`, `service/`, `data/` |

Each module is self-contained. Multiple members can work in parallel without merge conflicts as long as they stay within their own package.

---

## 📋 Sprint plan

| Sprint | Duration | Goal |
|--------|----------|------|
| Sprint 0 | Day 1–2 | Open project, sync gradle, set up Firebase, run on one device |
| Sprint 1 | Week 1 | Auth flow fully working, Home feed shows live tasks from Firestore |
| Sprint 2 | Week 2 | Post task end-to-end, accept flow, real-time chat |
| Sprint 3 | Week 3 | Delivery confirmation + reviews, schedule management, earnings |
| Sprint 4 | Week 4 | FCM push notifications, compliance alerts, UI polish, demo prep |

---

## ⚠️ Important notes

- **Payments/escrow are stubbed.** The `escrowHeld` field exists but there is no Stripe SDK call yet. Wire this up once your team settles on a payment provider (Stripe, Alipay, WeChat Pay).
- **Smart matching is a simple Firestore query.** The planning doc describes a scored Cloud Function — that's a Sprint 3/4 upgrade.
- **Customs compliance** is currently a checkbox acknowledgement. For the demo, call this out as a deliberate MVP simplification.

Good luck! 🚀
