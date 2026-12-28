# Poundy

Personal Android expense tracker built for Egypt (Arabic/English UI with RTL, EGP; internal name Masarifi) built with Kotlin, Jetpack Compose, Room, DataStore, BiometricPrompt, and Glance AppWidget.

## Features Included
- **Dashboard:** Total EGP balance, today's spend, quick actions (`Add`, `Transfer`, `Bills`, `More`, `Quick Cash Expense`), horizontal Accounts carousel + dashed `+` card, recent transactions.
- **Smart SMS & Notification Engine:**
  - `SmsReceiver` + `BankNotificationListener` (InstaPay, Telda, Klivvr, Egyptian banks & wallets).
  - OTP / promo blocker (`ignoreKeywords`).
  - Arabic & English debit/credit keyword detection.
  - Last 4 digits / sender alias / package name account linking.
  - 5-minute deduplication fingerprint (avoids double-recording SMS + notification).
  - 15-minute internal transfer auto-linking (excludes transfers from spending stats).
  - Instant confirmation notification with **Food** quick-tag and **Undo** action.
  - **Rules & Test** screen inside `More > Settings` to edit keywords and paste any message to test parsing.
- **Accounts:** Bank Account, Credit Card (Limit / Spent / Available bar), Mobile Wallet, Prepaid Card, Cash — preloaded with Egyptian banks/wallets.
- **Commitments:** Grouped **Money Going Out** (Subscriptions/Bills grid, Egyptian Installments grid, Gam3eya with share/months/turn/collected, Credit Card bill) and **Money Coming In** (Salary/Income, Bank Certificate).
- **Monthly Stats & Export:** Income/Expense/Net + category donut chart, CSV/HTML/PDF export, and encrypted JSON backup (schema 3, money stored as Long piasters).
- **Security & Theme:** System / Light / Dark theme switcher, fail-closed Fingerprint/Biometric lock, privacy mode, and no cloud backup of the database.
- **Home Screen Widget:** Glance widget showing total EGP balance and today's spend.

## Build the APK
- **Option 1 (Android Studio):** Open this folder in Android Studio, let Gradle sync, and click **Run** or **Build > Build APK(s)**.
- **Option 2 (No local SDK needed):** Push this folder to a GitHub repo; the included `.github/workflows/build-apk.yml` runs `testDebugUnitTest` and uploads `masarifi-debug-apk`.

## Samsung Setup After Installing
1. Open **More > Settings** and tap **Grant SMS & Notification Permissions**.
2. Tap **Open Notification Access Settings** and enable **Masarifi**.
   - On Android 13+/Samsung sideloaded APKs: if the toggle is greyed out, go to **App Info > Masarifi > ⋮ > Allow restricted settings** first.
3. Add **Masarifi Balance** widget from your home screen widgets menu.
