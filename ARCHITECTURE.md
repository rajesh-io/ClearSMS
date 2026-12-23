# ClearSMS Architecture

## 1. High-Level Layering

ClearSMS follows **Clean Architecture + MVVM + Repository Pattern** with unidirectional data flow (UDF):

```
UI Layer (Jetpack Compose + Material 3)
  └── ViewModels (@HiltViewModel, StateFlow<UiState>)
        └── Domain Layer (Models, Repository Interfaces, Modular Intelligence Engine)
              └── Data Layer (Room DB, DataStore, Telephony ContentResolver, SmsManager, Crypto, SAF Backup)
```

## 2. Technology Stack & Deviations

| Concern | Technology | Notes |
|---|---|---|
| Language | Kotlin 2.0.21 | Compose compiler plugin enabled |
| UI | Jetpack Compose BOM 2024.10.01 + Material 3 | Dynamic color on Android 12+ |
| Min / Target SDK | API 26 / API 35 | Android 8.0+ |
| DI | Hilt 2.52 (`ksp`) | Integrated with WorkManager via `HiltWorkerFactory` |
| Persistence | Room 2.6.1 (`ksp`) | Indexed tables for fast queries on large inboxes |
| Preferences | DataStore Preferences 1.1.1 | Reactive `Flow` preferences |
| Background Work | WorkManager 2.9.1 | Incremental SMS sync + reminder notifications |
| Crypto | `javax.crypto` AES-256-GCM + `PBKDF2WithHmacSHA256` | Zero external crypto dependencies; Android Keystore ready |
| Build Tool | AGP 8.5.2 + Gradle 8.8 | Uses system-installed Gradle 8.8 for reproducible offline-friendly builds |

### Documented Deviations
- **No ML Kit / Remote LLM**: Deterministic, explainable Indian SMS heuristics (DLT sender codes, regex patterns, keyword scoring, multi-format date parsing) outperform heavy ML models on latency, APK size, privacy, and false-positive explainability. The `ClassificationEngine` interface is fully modular so a TFLite/MediaPipe model can be plugged in later without touching data or UI layers.
- **No `INTERNET` Permission**: Explicitly omitted from `AndroidManifest.xml` in v1.0 to enforce zero network exfiltration at the OS level. Optional online translation or live PNR web links are delegated cleanly to external apps via Android `Intent.ACTION_VIEW` when the user taps them.

## 3. Database Schema (Room v1)

- `messages`: Full SMS record (`id`, `platformId`, `threadId`, `address`, `senderHeader`, `body`, `timestamp`, `isIncoming`, `isRead`, `isStarred`, `isArchived`, `isSpam`, `category`, `confidence`, `classificationReason`, `extractedOtp`, `deliveryStatus`). Indexed on `threadId`, `timestamp`, `category`, `address`, `isSpam`, `isStarred`, `isArchived`.
- `conversations`: Aggregated thread metadata for instant inbox scrolling (`threadId`, `address`, `displayName`, `lastMessageBody`, `lastMessageTimestamp`, `lastCategory`, `unreadCount`, `isPinned`, `isArchived`, `isSpam`, `isBlocked`, `messageCount`).
- `reminders`: Suggested, confirmed, completed, and dismissed reminders (`id`, `sourceMessageId`, `title`, `description`, `dueAt`, `category`, `recurrence`, `status`, `isAutoDetected`, `dedupKey`). Unique/indexed `dedupKey` prevents duplicates.
- `travel_bookings`: Extracted travel & booking entities (`id`, `sourceMessageId`, `type`, `referenceNumber`, `provider`, `title`, `origin`, `destination`, `travelDate`, `rawSnippet`, `officialUrl`).
- `transaction_records`: Local-only parsed SMS transaction estimates for the optional Offline Passbook (`id`, `sourceMessageId`, `type`, `amount`, `currency`, `merchant`, `accountLast4`, `timestamp`, `sender`, `isUserCorrected`).
- `blocked_senders`: Local blocklist (`address`, `reason`, `blockedAt`, `reportCount`).
- `category_overrides`: Local learning table mapping normalized sender keys to user-chosen `SmsCategory`.
- `search_history`: Recent search queries for instant suggestions.

## 4. Default SMS Handler & Android Permissions

To comply with Android's SMS role requirements (API 26–35):
- `SmsDeliverReceiver` with `BROADCAST_SMS` for `SMS_DELIVER`.
- `MmsWapPushReceiver` with `BROADCAST_WAP_PUSH` for `WAP_PUSH_DELIVER`.
- `HeadlessSmsSendService` with `SEND_RESPOND_VIA_MESSAGE` for `RESPOND_VIA_MESSAGE`.
- `MainActivity` intent filters for `ACTION_SENDTO` (`sms:`, `smsto:`, `mms:`, `mmsto:`).
- `SmsRoleHelper` uses `RoleManager.ROLE_SMS` on Android 10+ (API 29+) and `Telephony.Sms.Intents.ACTION_CHANGE_DEFAULT` on API 26–28.

## 5. Offline Passbook Isolation

The optional Offline Passbook is completely decoupled from banking APIs and gated behind a DataStore boolean (`offlinePassbookEnabled`). It reads only locally parsed `transaction_records` derived from SMS messages and marks all values as editable estimates.
