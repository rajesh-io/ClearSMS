# ClearSMS — Next-Generation Offline-First SMS Organizer for Android

ClearSMS is a privacy-first, offline-only native Android SMS organizer inspired by the core utility of Microsoft's SMS Organizer, built from scratch with **Kotlin**, **Jetpack Compose**, **Material 3**, **Clean Architecture**, **Hilt**, **Room**, **DataStore**, and **WorkManager**.

## Key Principles

- **Offline-First & Zero Network Permission**: `android.permission.INTERNET` is intentionally omitted in v1.0. Every core feature operates entirely on-device—even in airplane mode.
- **Zero Banking / Account Aggregation**: Strictly excludes all bank APIs, account linking, credential inputs, or cloud financial aggregation. Includes an optional, switchable **Offline Passbook** module that parses local transaction SMS as editable estimates.
- **Zero Ads & Zero Tracking**: No analytics SDKs, no ad SDKs, no remote logging. OTP contents are never logged or exported to telemetry.
- **Modular On-Device Intelligence**: Deterministic, explainable Indian SMS classification rules for DLT headers, OTPs, transactions, spam, travel/PNR bookings, and smart reminders—with confidence scoring and local user-correction learning.

## Primary Features

1. **Intelligent SMS Inbox**: Automatic categorization into *Personal*, *Transactions*, *Promotions*, *OTP & Auth*, *Important Notifications*, *Travel & Bookings*, and *Other*. Manual re-categorization learns sender overrides locally.
2. **Dedicated OTP Vault**: Prominent OTP extraction, one-tap copy, configurable auto-expiry visibility, and isolation from ordinary conversations.
3. **Smart Reminders**: Automatic detection of electricity bills, credit card dues, appointments, train/flight/bus/hotel bookings, deliveries, and renewals. Generates *suggested* reminders for user confirmation, supports custom & recurring reminders, and schedules local notifications via WorkManager.
4. **Travel & Booking Intelligence**: Local parsing of Indian Railways PNR numbers, flight bookings, bus tickets, hotels, movies, and deliveries. Optional calendar entry creation and explicit browser handoff (never simulates live status offline).
5. **Spam Detection & Sender Blocking**: Local suspicious/phishing/promotional rule scoring, local blocked-sender database, spam folder, report/unblock/restore flows without auto-deleting messages.
6. **Fast Local Search**: Search by content, sender, phone number, OTP, booking reference, category, and date range with recent searches and match highlighting.
7. **Full Message Management**: Conversations, reply/forward/copy/share, starring, archiving, unread tracking, bulk operations, and confirmation dialogs for destructive actions.
8. **Encrypted Local Backup & Restore**: Storage Access Framework (SAF) export/import with optional **AES-256-GCM** passphrase encryption (`PBKDF2WithHmacSHA256`), checksum validation, progress updates, and duplicate prevention.
9. **Privacy Dashboard & Biometric Lock**: Live permission & on-device audit screen plus optional `BiometricPrompt` app lock.
10. **Multi-Language Support**: English, Hindi (`hi`), Odia (`or`), Kannada (`kn`), Telugu (`te`), and Tamil (`ta`). Original SMS content is always preserved.

## Build Instructions

### Prerequisites
- JDK 17 or 21
- Android SDK Platform 35 & Build-Tools 35.0.0
- Gradle 8.8+ (configured via system `gradle` or Android Studio)

### Build & Test Commands
```bash
# Run JVM unit tests (intelligence engines, parsers, crypto, repository)
gradle testDebugUnitTest

# Assemble debug APK
gradle assembleDebug

# APK output location
# app/build/outputs/apk/debug/app-debug.apk
```

See [ARCHITECTURE.md](ARCHITECTURE.md), [PRIVACY.md](PRIVACY.md), and [DEVELOPMENT_STATUS.md](DEVELOPMENT_STATUS.md) for detailed technical documentation.
