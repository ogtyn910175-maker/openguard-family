# Privacy & Threat Model — OpenGuard Family

OpenGuard Family is designed around **verifiable trust**: every permission, storage path, and network interaction is documented below so anyone auditing the GitHub repository can verify what the app does and does not do.

---

## 1. Non-Negotiable Safety Boundaries

The following capabilities are **intentionally excluded** from this codebase:
- Hidden or disguised launcher icons
- Silent/background camera activation or ambient microphone recording
- Reading private SMS, WhatsApp/Instagram/social chats, or call logs
- Keystroke logging or silent background screen mirroring

---

## 2. Android Permissions Explained

| Permission | Why It Is Requested | Visible User Control |
|---|---|---|
| `PACKAGE_USAGE_STATS` *(Special Access)* | Reads daily per-app foreground duration on-device via `UsageStatsManager` for screen-time limits and reports. | User must explicitly enable it in Android System Settings (`Usage Access`). |
| `FOREGROUND_SERVICE` & `FOREGROUND_SERVICE_SPECIAL_USE` | Keeps active supervision rules and battery check running reliably. | Always shows a non-dismissible notification with a link to the Transparency Audit Log. |
| `POST_NOTIFICATIONS` | Displays the persistent supervision notification and rule/SOS alerts. | Standard Android 13+ runtime permission. |
| `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE` | Syncs family rule updates and usage summaries over local Wi-Fi or an optional user-configured cloud project. | Logged in the Child Transparency Audit Log. |

*(Optional permissions to be added in later phases: `ACCESS_FINE_LOCATION` for opt-in SOS/Geofence check-ins and `BIND_VPN_SERVICE` for local DNS-only domain filtering without HTTPS inspection.)*

---

## 3. Data Storage & Cryptography

- **Local Secrets (`EncryptedPrefsStore`):** Parent PINs are **never** stored in plaintext. `PinSecurity` hashes PINs using **PBKDF2WithHmacSHA256** (65,536 iterations, 16-byte `SecureRandom` salt) and compares hashes in constant time (`MessageDigest.isEqual`).
- **Keystore Wrapping:** Hashes, pairing state, and device role metadata are stored inside AndroidX `EncryptedSharedPreferences` (`AES256_SIV` keys + `AES256_GCM` values backed by Android Keystore).
- **Backup Disabled:** `android:allowBackup="false"` prevents unauthorized ADB backup extraction of local preferences.
- **Data Minimization:** Only app package usage totals, rule states, and explicit SOS alerts leave the device when sync is enabled — never message contents, passwords, or full URL browsing histories.
