# ClearSMS Development Status

Last updated: 2026-12-23

## Completed Features
- [x] Phase 1: Environment inspection, architecture, privacy policy, and README documentation
- [x] Phase 2: Gradle project foundation (AGP 8.5.2, Gradle 8.8, Kotlin 2.0.21, Compose BOM 2024.10.01, Hilt 2.52, Room 2.6.1, DataStore 1.1.1, WorkManager 2.9.1)
- [x] Phase 3: Default SMS Role components (`SmsDeliverReceiver`, `MmsWapPushReceiver`, `SmsSentStatusReceiver`, `NotificationReplyReceiver`, `HeadlessSmsSendService`), `SmsRoleHelper`, `SmsContentReader`, `SmsSender`, `NotificationHelper`
- [x] Phase 4: Modular on-device intelligence engine (`SenderIdentifier`, `OtpDetector`, `TransactionParser`, `TravelBookingParser`, `SpamDetector`, `DateTimeParser`, `ReminderExtractor`, `RuleBasedClassificationEngine`) + Room persistence + Search with filters/highlighting/history
- [x] Phase 5: Reminders dashboard (suggested confirm/dismiss, custom, recurrence, WorkManager local alerts) & Travel dashboard (Indian Railways PNR, flight, bus, hotel, movie, delivery, calendar intent, explicit official URL handoff)
- [x] Phase 6: Local SAF Backup/Restore with optional AES-256-GCM encryption (`PBKDF2WithHmacSHA256`, SHA-256 checksum, dedup), Privacy Dashboard, Biometric App Lock, and optional switchable Offline Passbook (zero banking APIs)
- [x] Phase 7: Localization resources (`en`, `hi`, `or`, `kn`, `te`, `ta`), JVM unit test suite (`IntelligenceEngineTest`), Room schema export (`1.json`), and debug APK build

## Build Status
- **Status**: PASSING (`gradle testDebugUnitTest assembleDebug` — `BUILD SUCCESSFUL in 1m 13s`)
- **Debug APK**: `app/build/outputs/apk/debug/app-debug.apk` (19 MB)
- **Room Schema**: `app/schemas/com.clearsms.app.data.local.db.ClearSmsDatabase/1.json`

## Test Results
- `com.clearsms.app.IntelligenceEngineTest`: **8 passed, 0 failed, 0 errors, 0 skipped** (1.166s)
  - `senderIdentifier_parsesIndianDltHeaders`
  - `otpDetector_extractsValidOtpAndAvoidsFalsePositives`
  - `transactionParser_extractsDebitCreditRefundAndBillDue`
  - `travelParser_extractsIndianRailwaysFlightBusAndDelivery`
  - `spamDetector_flagsPhishingAndBlockedSenders`
  - `dateTimeAndReminderExtractor_handlesValidAndInvalidDates`
  - `classificationEngine_respectsUserOverrideAndFallsBackToOther`
  - `backupCryptoManager_encryptsAndDecryptsAndDetectsTampering`

## Known Warnings & Limitations
- 3 minor deprecation warnings for `Icons.*.EventNote` (can be switched to `Icons.AutoMirrored.*.EventNote` in a cleanup pass).
- On-device emulator/instrumented UI tests were not executed in this headless container (no Android emulator attached); unit tests and full APK assembly succeeded.
- `android.permission.INTERNET` is intentionally omitted in v1.0 for verifiable offline-only privacy.
- Release APK signing keystore is not configured in this environment, so only the debug APK was produced.

## Technical Decisions
- Added Google's Maven Central mirror (`https://maven-central.storage-download.googleapis.com/maven2/`) in `settings.gradle.kts` to avoid HTTP 429 rate limits from `repo.maven.apache.org`.
- All banking API integrations are excluded; the optional Offline Passbook parses local SMS strictly on-device as editable estimates.
