# OpenGuard Family — Open-Source, Privacy-First Parental Control

**OpenGuard Family** is a 100% open-source, transparent Android Parental Control suite built so parents, families, and security researchers can audit every permission, network call, and rule in plain sight.

---

## Core Transparency Principles

1. **Zero Stealth:** Always displays a visible launcher icon and a persistent foreground notification when active on a child device.
2. **Child Transparency Audit Log:** Children/teens can open the app anytime to inspect active rules, granted permissions, and recent sync events.
3. **No Covert Surveillance:** Explicitly excludes hidden camera/mic recording, silent screen capture, SMS/call-log/social chat scraping, and keylogging.
4. **100% Free & Verifiable Builds:** Built with Kotlin + Jetpack Compose + Material 3, compiled automatically on GitHub Actions from public source commits.

---

## Architecture

```text
open-parental-control/
├── .github/workflows/android-ci.yml   # Free GitHub Actions cloud build + tests
├── PRIVACY_AND_THREAT_MODEL.md        # Plain-English permission & security audit doc
├── core/domain/                       # Pure-Kotlin domain models, PBKDF2 PIN security,
│                                      # rule engine, DNS blocklist filter & JUnit tests
└── app/                               # Android app (Parent Dashboard & Child Companion)
```

### Features Included in Phase 1 Foundation
- **Role Selection Onboarding:** Switch/setup as **Parent Dashboard** or **Child Companion** (single APK for easy two-device lab testing).
- **Cryptographic Parent PIN & Pairing Codes (`PinSecurity`):** Salted PBKDF2-HMAC-SHA256 PIN hashing + time-limited 6-digit pairing tokens stored via `EncryptedSharedPreferences` (Android Keystore).
- **Parent Dashboard UI:** Multi-child overview, Instant Pause/Lock toggle, Daily App Limits, Bedtime/Study Schedules, Always-Allowed Whitelist, New-App Approval Lock queue, Safe DNS filter toggle, SOS & Low-Battery Alert feed, and Data Privacy Controls.
- **Child Companion UI:** Permanent visible rule status banner, One-Tap Emergency SOS Panic Button, Child Transparency Audit Log, local `UsageStatsManager` screen-time reader, and `SupervisionForegroundService`.
- **Rule & DNS Filtering Engine (`RuleEvaluator`, `DnsBlocklistFilter`):** Tested with automated JUnit4 unit tests.

---

## How to Build the APK Without Installing Android Studio (100% Free)

You do **not** need Android Studio or the 20 GB Android SDK on your PC:

1. Create a **public** repository on GitHub (public repos receive unlimited free GitHub Actions minutes).
2. Inside this folder (`open-parental-control/`), push the code:
   ```bash
   git init
   git add .
   git commit -m "Initial OpenGuard Family Phase 1"
   git branch -M main
   git remote add origin https://github.com/<your-username>/<your-repo>.git
   git push -u origin main
   ```
3. Open your GitHub repository → **Actions** tab → click the latest **OpenGuard Family Android CI** run.
4. Once tests, lint, and `assembleDebug` pass, scroll to **Artifacts** and download **`OpenGuardFamily-debug-apk`** to install on your phones!

---

## License

[MIT License](LICENSE)
