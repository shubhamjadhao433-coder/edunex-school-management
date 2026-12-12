<div align="center">

# EduNexOne

**Multi-School & College Management SaaS Platform**

*One Platform. Every Campus. Everything Managed.*

[![Android](https://img.shields.io/badge/Android-Kotlin%20%2B%20Jetpack%20Compose-3DDC84?logo=android&logoColor=white)](#-android-application)
[![Web](https://img.shields.io/badge/Web-React%2019%20%2B%20TypeScript%20%2B%20Vite-61DAFB?logo=react&logoColor=black)](#-web-portal)
[![Firebase](https://img.shields.io/badge/Backend-Firebase%20Auth%20%26%20Firestore-FFCA28?logo=firebase&logoColor=black)](#-architecture--security)
[![Bilingual](https://img.shields.io/badge/i18n-English%20%26%20Hindi-blue)](#)

[Overview](#-overview) • [Features](#-core-features) • [Roles](#-role-based-access-control) • [Architecture](#-architecture--security) • [Setup](#-getting-started) • [Testing](#-testing) • [Deployment](#-deployment)

</div>

---

## 📌 Overview

**EduNexOne** is a bilingual (English & Hindi), multi-tenant **School & College Management SaaS** built for Indian educational institutions. It pairs a native **Android** application (Kotlin, Jetpack Compose, Material 3) with a responsive **Web** portal (React, TypeScript, Vite), unified on **Firebase Authentication** (Google Sign-In) and **Cloud Firestore** with zero-trust, tenant-isolated security rules.

---

## ✨ Core Features

### 🏛️ Institution Onboarding, Approval Gate & Multi-Tenancy
- Dedicated **School** and **College** registration workflows (`SCHOOL` / `COLLEGE`) with recognition/accreditation metadata.
- Transactional duplicate-registration prevention via `/institution_registrations` (registration number & official email locks).
- 6-state Super Admin verification workflow: `PENDING` → `UNDER_REVIEW` / `MORE_INFO_REQUIRED` / `APPROVED` / `REJECTED` / `SUSPENDED`, with editable resubmission for `MORE_INFO_REQUIRED` and `REJECTED` applications.
- Strict **pre-approval gate** locking student admissions, teacher/staff onboarding, and Generated ID issuance until `APPROVED`.

### 🪪 Automatic Generated IDs & Secure Account Activation
- Transactional, institution-scoped member IDs:
  - Students: `EDU-<INSTITUTION_CODE>-STU-0001`
  - Teachers: `EDU-<INSTITUTION_CODE>-TCH-0001`
- One-time 8-character activation codes verified via **SHA-256 hashes** (`id_claims` + `account_invites`; zero plaintext passwords stored).
- Google Sign-In claim & activation tab (`/login`), code reissue, activate/deactivate account controls, and CSV credential export.

### 🎓 School & College Academic Management
- **Schools**: Academic years, classes, sections, subjects, enrollments, transfers, and duplicate-safe batch promotions.
- **Colleges**: Dedicated `COLLEGE_ADMIN` workspace with **Departments**, **Course Programs**, and **Semesters**.
- **People & Profiles**: Full 9-tab student profiles, guardian linking with verification status, restricted medical notes, HR staff directory, and QR ID/receipt verification passes.

### 📚 Portals, Finance & Real-Time Operations
- **Attendance**: Daily/session batch student attendance, teacher attendance register, and CSV attendance reports.
- **Fees & Receipts**: Fee structures, student invoice generation, **Firestore transaction-protected** partial/full payments (`runTransaction`), parent payment reference submission, and printable/QR official receipts.
- **Homework & Assignments**: Create assignments, student submission/resubmission, teacher grading & feedback, and parent tracking.
- **Examinations & Report Cards**: Schedule exams, enter marks with automatic percentage and grade calculation (`A+`–`F`), and view report cards.
- **Timetable & Academic Calendar**: Day-wise class schedules and campus event tracking (`HOLIDAY`, `EXAM`, `EVENT`, `MEETING`).
- **Campus Messaging & Notifications**: Verified member-scoped teacher–parent–admin messaging, notification preferences, local alerts, and Android FCM token registration (`users/{uid}/fcm_tokens`) with deep-link navigation.

---

## 👥 Role-Based Access Control

| Role | Scope & Primary Responsibilities |
|---|---|
| `SUPER_ADMIN` | Platform governance, institution verification queue, SaaS plans, support tickets & immutable audit logs |
| `SCHOOL_OWNER` | Full campus ownership, settings, staff approvals, academics, finance & analytics |
| `SCHOOL_ADMIN` | Daily school operations, admissions, Generated IDs, attendance, academics & communications |
| `COLLEGE_ADMIN` | College administration, departments, course programs, semesters, faculty & campus portals |
| `PRINCIPAL` | Academic leadership, student/teacher oversight, medical notes & campus approvals |
| `TEACHER` | Class attendance, homework grading, exam marks, timetable & parent messaging |
| `ACCOUNTANT` | Fee structures, invoicing, payment verification, transactional receipts & HR directory |
| `PARENT` | Verified children's attendance, fee invoices/receipts, homework, exam results & teacher messaging |
| `STUDENT` | Digital QR ID card, personal attendance, fee ledger, homework submission, exam results & timetable |

---

## 🗂️ Repository Structure

```text
.
├── app/                         # Native Android App (Kotlin + Jetpack Compose + Material 3)
│   ├── build.gradle.kts         # Gradle build config (applicationId: com.aistudio.edunexone.kvrxmp)
│   ├── google-services.json     # Android Firebase project configuration
│   └── src/
│       ├── main/java/com/example/
│       │   ├── data/            # Domain models, validators, DataStore prefs, Firestore repositories
│       │   ├── localization/    # Bilingual English / Hindi strings
│       │   ├── notifications/   # EduNexFirebaseMessagingService & LocalNotificationHelper
│       │   └── ui/              # Jetpack Compose screens, M3 theme & EduNexViewModel
│       └── test/                # JUnit & Robolectric test suites
├── web/                         # Web Portal (React 19 + TypeScript 5.8 + Vite 6)
│   ├── .env.example             # Web Firebase environment variable template
│   ├── package.json             # Scripts: dev, build, test, test:firestore
│   ├── vercel.json              # Web SPA rewrites & security headers
│   └── src/
│       ├── components/          # LayoutShell & responsive navigation drawer
│       ├── i18n/                # English / Hindi localization
│       ├── lib/                 # Firebase client setup & QR matrix encoder/verifier
│       ├── pages/               # Landing, Login/Claim, Onboarding, Super Admin & Dashboard Portals
│       ├── services/            # Firestore data layer (edunexService.ts, phase4bService.ts)
│       └── types/               # TypeScript models, analytics & Phase 4B validators
├── firebase.json                # Firestore rules target & emulator configuration (port 8085)
├── firestore.rules              # Zero-trust multi-tenant Firestore Security Rules
├── firestore.test.js            # Automated Firestore security rules tests
├── settings.gradle.kts          # Root Gradle project ("EduNexOne")
└── vercel.json                  # Root Vercel deployment config targeting web/dist
```

---

## 🛡️ Architecture & Security

- **Authentication**: Google Sign-In only (Android Jetpack `CredentialManager` + Firebase Auth; Web Firebase Auth popup/redirect). No dummy login or plaintext password storage.
- **Multi-Tenant Isolation**: Every school/college document and subcollection is scoped by `schoolId`, `schoolOwnerId`, `accessibleUids`, and verified membership roles in `firestore.rules`.
- **Financial Integrity**: Fee payments execute inside Firestore `runTransaction` to compute verified remaining balances atomically and create immutable `fee_payments` records.
- **Compliance**: DPDP Act 2023 consent capture during institution onboarding and member registration.

---

## 🚀 Getting Started

### Prerequisites
- **Android**: JDK 11+, Android SDK (`compileSdk 36`, `minSdk 24`), Gradle
- **Web**: Node.js 18+ and `npm`
- **Firebase**: Firebase project with Google Sign-In enabled and Cloud Firestore configured

### 📱 Android Application

1. Verify `app/google-services.json` and `app/src/main/res/values/firebase_applet_config.xml` match your Firebase project and named Firestore database.
2. Build the debug APK:
   ```bash
   gradle :app:assembleDebug
   ```
3. Run Android unit tests:
   ```bash
   gradle :app:testDebugUnitTest --tests "com.example.ExampleUnitTest"
   ```

### 🌐 Web Portal

1. Create `web/.env.local` from `web/.env.example` and add your Firebase Web App credentials:
   ```env
   VITE_FIREBASE_API_KEY=your_firebase_web_api_key
   VITE_FIREBASE_AUTH_DOMAIN=gen-lang-client-0899325634.firebaseapp.com
   VITE_FIREBASE_PROJECT_ID=gen-lang-client-0899325634
   VITE_FIREBASE_STORAGE_BUCKET=gen-lang-client-0899325634.firebasestorage.app
   VITE_FIREBASE_MESSAGING_SENDER_ID=837629440169
   VITE_FIREBASE_APP_ID=your_firebase_web_app_id
   VITE_FIRESTORE_DATABASE_ID=ai-studio-android-edunexon-33c144d8-19c7-41fb-b8df-7165bb9426dc
   ```
2. Install dependencies and start the development server:
   ```bash
   npm --prefix web install
   npm --prefix web run dev
   ```
3. Production typecheck & bundle build:
   ```bash
   npm --prefix web run build
   ```

---

## 🧪 Testing

| Target | Command | Scope |
|---|---|---|
| **Android Unit Tests** | `gradle :app:testDebugUnitTest --tests "com.example.ExampleUnitTest"` | Domain models, fee math, RBAC, Phase 3/4B validators, CSV export |
| **Web Unit & UI Tests** | `npm --prefix web test` | Vitest + React Testing Library integration & helper tests |
| **Firestore Rules Tests** | `FIRESTORE_EMULATOR_HOST=127.0.0.1:8085 node --test firestore.test.js` | Multi-tenant isolation, RBAC, immutable receipts & Phase 4B rules |
| **Web Emulator Tests** | `npm --prefix web run test:firestore` | Web client rules integration against Firestore emulator |

---

## ☁️ Deployment

1. **Deploy Firestore Security Rules**:
   ```bash
   firebase deploy --only firestore:rules
   ```
2. **Deploy Web App on Vercel**:
   - Connect the repository in Vercel (root `vercel.json` installs dependencies and builds `web/dist` automatically).
   - Add all `VITE_FIREBASE_*` keys from `web/.env.example` in **Vercel Project Settings → Environment Variables**.
   - Add your Vercel domain(s) to **Firebase Console → Authentication → Settings → Authorized domains** for Google Sign-In.
