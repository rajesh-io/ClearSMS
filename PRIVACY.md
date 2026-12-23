# ClearSMS Privacy & Security Policy

ClearSMS is built around a strict **Privacy by Design** architecture.

## 1. Zero Network Data Transmission
- `android.permission.INTERNET` is **not declared** in `AndroidManifest.xml`.
- The OS enforces that ClearSMS cannot transmit SMS content, OTPs, financial messages, reminders, or metadata over the network.
- No analytics, crash-reporting, or advertising SDKs are included.

## 2. Permissions Used & Why

| Permission | Purpose | Stays On-Device? |
|---|---|---|
| `READ_SMS` | Import existing SMS threads for local categorization and search | Yes |
| `RECEIVE_SMS` | Categorize incoming SMS in real time and extract OTPs/reminders | Yes |
| `SEND_SMS` | Send replies and forwarded messages when acting as default SMS handler | Carrier SMS only |
| `RECEIVE_MMS` / `RECEIVE_WAP_PUSH` | Required by Android to hold the Default SMS Role | Yes |
| `READ_CONTACTS` | Optional display of contact names for known phone numbers | Yes |
| `POST_NOTIFICATIONS` | Local notifications for incoming SMS, OTPs, and confirmed reminders (API 33+) | Yes |
| `USE_BIOMETRIC` | Optional local biometric app lock | Yes |

## 3. Sensitive Data Protections
- **OTP Vault**: OTP codes are never logged, never uploaded, and their visibility expires automatically after the user-configured duration.
- **No Online Banking**: Zero banking APIs, zero bank credentials, zero account linking. Optional Offline Passbook parses SMS strictly locally.
- **Encrypted Backups**: Backups exported via Android Storage Access Framework (SAF) support optional **AES-256-GCM** encryption using a key derived from the user's passphrase via `PBKDF2WithHmacSHA256` (120,000 iterations, random 16-byte salt, random 12-byte IV).
- **Android Auto-Backup**: `android:allowBackup="false"` is set to prevent silent cloud uploading of local SMS databases or OTPs.
- **User Control**: Every permission and active privacy control is audited live in the in-app **Privacy Dashboard**.
