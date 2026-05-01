# Movi System Architecture

```mermaid
flowchart TB
    %% Styling classes - larger font
    classDef frontend fill:#2563eb,stroke:#1e40af,stroke-width:3px,color:#fff,font-size:16px
    classDef backend fill:#3b82f6,stroke:#2563eb,stroke-width:3px,color:#fff,font-size:16px
    classDef database fill:#dbeafe,stroke:#3b82f6,stroke-width:3px,color:#1e40af,font-size:16px
    classDef thirdparty fill:#f8fafc,stroke:#64748b,stroke-width:2px,color:#334155,font-size:14px

    %% Frontend Layer - Compact
    subgraph L1["📱 Frontend Layer"]
        A[Android Mobile App<br/>Kotlin + Jetpack Compose<br/>Hilt DI + Material 3]:::frontend
        A1[Auth]:::frontend
        A2[Home]:::frontend
        A3[Post]:::frontend
        A4[Tasks]:::frontend
        A5[Profile]:::frontend
    end

    %% Backend Layer - Compact
    subgraph L2["⚙️ Backend Layer"]
        B[Firebase Auth + Cloud Functions]:::backend
        B1[verifyRealName]:::backend
        B2[sendNotify]:::backend
        B3[trustScore]:::backend
        B4[Firestore Rules]:::backend
    end

    %% Data Layer - Compact
    subgraph L3["💾 Data Layer"]
        C1[(Firestore users/tasks/chats)]:::database
        C2[(Storage photos/files)]:::database
    end

    %% Third Party - Compact
    subgraph L4["🔌 Third-Party Services"]
        D1[Google Maps]:::thirdparty
        D2[Aliyun Verify]:::thirdparty
        D3[FCM Push]:::thirdparty
    end

    %% Connections - simplified
    A -->|SDK| B
    A -->|SDK| D1
    B -->|Node.js| B1
    B -->|Node.js| B2
    B -->|Node.js| B3
    B -->|Rules| B4
    B1 -->|HTTPS| D2
    B2 -->|API| D3
    B4 -->|CRUD| C1
    B -->|Upload| C2
```

---

## System Diagram (ASCII Style with Blue Theme)

```
╔═══════════════════════════════════════════════════════════════════════════════╗
║                        Movi System Architecture                               ║
╚═══════════════════════════════════════════════════════════════════════════════╝

┌─────────────────────────────────────────────────────────────────────────────┐
│▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓│
│▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓ Frontend Layer ▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓│
│▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓│
│                                                                             │
│   ┌──────────────┐           ┌──────────────┐                              │
│   │              │           │              │                              │
│   │ Android App  │           │Admin Dashboard│                             │
│   │              │           │  (Future)     │                              │
│   │Kotlin/Compose│           │              │                              │
│   │              │           │              │                              │
│   └──────┬───────┘           └──────┬───────┘                              │
│          │                          │                                      │
└──────────┼──────────────────────────┼──────────────────────────────────────┘
           │                          │
           │  Firebase SDK            │ HTTP/REST
           ▼                          ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓│
│▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓ Backend Service Layer ▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓│
│▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓│
│                                                                             │
│   ┌─────────────────────────────────────────────────────────────────┐      │
│   │                   Firebase Cloud Functions                       │      │
│   │  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐        │      │
│   │  │verifyRealName│  │sendTaskStatus│  │TrustScoreCalc│        │      │
│   │  │ • Aliyun API │  │ • FCM Push   │  │ • Badge Update│        │      │
│   │  └──────────────┘  └──────────────┘  └──────────────┘        │      │
│   └─────────────────────────────────────────────────────────────────┘      │
│                                                                             │
│   ┌─────────────────────────────────────────────────────────────────┐      │
│   │                     Firebase Authentication                      │      │
│   │              SignUp ◄─► SignIn ◄─► EmailVerify ◄─► AuthState    │      │
│   └─────────────────────────────────────────────────────────────────┘      │
│                                                                             │
│   ┌─────────────────────────────────────────────────────────────────┐      │
│   │                      Firestore Security Rules                    │      │
│   └─────────────────────────────────────────────────────────────────┘      │
│                                                                             │
└─────────────────────────────────────────────────────────────────────────────┘
                                      │
                                      ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓│
│▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓ Data Storage Layer ▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓│
│▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓│
│                                                                             │
│        ╭──────────────╮                 ╭──────────────╮                   │
│       ╱                ╲               ╱                ╲                  │
│      │   Cloud Firestore │             │ Firebase Storage │                 │
│      │                  │             │                  │                 │
│      │  • users         │             │  • avatars       │                 │
│      │  • tasks         │             │  • item photos   │                 │
│      │  • chats         │             │  • attachments   │                 │
│      │  • reviews       │             │                  │                 │
│       ╲                ╱               ╲                ╱                  │
│        ╰──────────────╯                 ╰──────────────╯                   │
│                                                                             │
└─────────────────────────────────────────────────────────────────────────────┘
                                      │
                                      │ HTTPS API
                                      ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓│
│▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓ Third-Party Services Layer ▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓│
│▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓│
│                                                                             │
│   ┌──────────────┐  ┌──────────────┐  ┌──────────────┐                  │
│   │              │  │              │  │              │                  │
│   │ Google Maps  │  │ Aliyun Verify│  │     FCM      │                  │
│   │              │  │              │  │              │                  │
│   │ • Places API │  │ • Real-Name  │  │ • Push       │                  │
│   │ • Geocoding  │  │ • ID Check   │  │   Notify     │                  │
│   │              │  │              │  │              │                  │
│   └──────────────┘  └──────────────┘  └──────────────┘                  │
│                                                                             │
└─────────────────────────────────────────────────────────────────────────────┘
```

---

## Tech Stack

| Layer | Technology |
|-------|------------|
| Frontend | Kotlin + Jetpack Compose |
| Backend | Firebase Cloud Functions (Node.js) |
| Auth | Firebase Auth |
| Database | Cloud Firestore |
| Storage | Firebase Storage |
| Push | Firebase Cloud Messaging |
| Maps | Google Places API |
| Verify | Aliyun ID Verification |

---

## Core Modules

```
┌─────────┐ ┌─────────┐ ┌─────────┐ ┌─────────┐ ┌─────────┐
│  Auth   │ │  Home   │ │  Post   │ │  Tasks  │ │ Profile │
├─────────┤ ├─────────┤ ├─────────┤ ├─────────┤ ├─────────┤
│• SignUp │ │• Browse │ │• Create │ │• Track  │ │• Edit   │
│• SignIn │ │• Accept │ │• Price  │ │• Chat   │ │• Verify │
│• Verify │ │• Match  │ │• Photo  │ │• Confirm│ │• Trust  │
└─────────┘ └─────────┘ └─────────┘ └─────────┘ └─────────┘
```

---

## Task Status Flow

```
  OPEN ──► ACCEPTED ──► PICKED_UP ──► DELIVERED ──► CONFIRMED
    │         │            │            │            │
    └─────────┴────────────┴────────────┴────────────┘
                        │
              Firebase Function Trigger
                        │
                        ▼
              FCM Push Notification
```

---

*Generated: 2026-05-01*
