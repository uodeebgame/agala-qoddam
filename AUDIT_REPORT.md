# Agala Qoddam — Google Play Publisher Audit Report

**Project:** `agala-qoddam` (cloned from https://github.com/uodeebgame/agala-qoddam.git)
**Clone location:** `E:\GAMES-2026\egyphs-studio\agala-qoddam-clone`
**Audited against:** `@google-play-console-publisher/SKILL.md` (all 10 phases)
**Audit date:** Thu Dec 03 2026
**Verdict:** NOT production-ready — significant gaps must be closed before first production release

---

## 1. Executive Summary

Agala Qoddam (عجلة قدام) is a well-crafted, Arabic-first offline traffic-puzzle game built with Kotlin/Jetpack Compose (Capacitor-style Android module). It has strong core gameplay (120+ solver-verified levels, 6 Egyptian districts, 3-star scoring, hints, undo, IAP remove-ads) and a solid UI foundation.

However, against the SKILL.md production-readiness bar (SDK 36, namespace `com.egyphs.<appname>`, AD_ID permission, dynamic versionCode, minify enabled, live AdMob IDs, privacy policy, store graphics/screenshots, Firebase/Crashlytics, CI/CD OIDC, store listing metadata, Data Safety/App Content declarations), the project is **not yet ready for production**. Multiple mandatory fields are missing or misconfigured, and the Google Play Publishing API will reject the first production release until they are fixed.

**Key numbers:**
- `compileSdk`/`targetSdk` = 36 ✅ (mandatory OK)
- `minSdk` = 24 ✅
- `namespace` = `com.example` ❌ (must be `com.egyphs.agalaqoddam`)
- `applicationId` = `com.mohammadallam.agalaqoddam` (inconsistent with namespace)
- `versionCode` = 1 (static) ❌ (must be dynamic/incrementing)
- `isMinifyEnabled` = false ❌
- `IS_PRODUCTION` = false (test AdMob IDs) ❌
- AD_ID permission ❌ missing
- Privacy policy URL ❌ missing
- Store screenshots/feature graphic ❌ missing
- `play.track` = "internal" ✅ (safe CI default)

---

## 2. Full Audit by SKILL.md Phase

### Phase 1 — Google Cloud Console Setup (API & Service Account)
**Status: Not started (project-level, out of repo scope)**

No GCP project, service account (`play-ci-publisher`), or Workload Identity Federation is configured in the repo. This is expected to be set up manually by the developer per SKILL.md Phase 1.

### Phase 2 — Play Console Bootstrap & API Authorization
**Status: Not started**

No app record exists in Play Console. No signed `.aab` has been built/uploaded. First production release must be manual in Play Console UI (API cannot create it).

### Phase 3 — Firebase Linking
**Status: Not implemented**

- No `google-services.json` in `android/app/`
- Firebase BOM is declared (`firebase-bom 35.1.0`, `firebase-analytics`) but `google-services` plugin is present yet no config file
- Crashlytics, Analytics, App Distribution not linked
- No SHA fingerprints registered

### Phase 4 — AdMob Linking
**Status: Partially implemented (test IDs only)**

- `AndroidManifest.xml` declares `com.google.android.gms.ads.APPLICATION_ID` = `ca-app-pub-3940256099942544~3347511713` (official TEST app ID) ❌
- `AdConfig.kt` uses all test ad unit IDs (rewarded, banner, interstitial) ❌
- `IS_PRODUCTION = false` — must flip to `true` with live IDs before production
- No `app-ads.txt` hosted on a developer website ❌
- No AdMob ↔ Firebase ↔ GA4 linking

### Phase 5 — Audit & Scorecard (Pre-Flight)

| Check | SKILL.md Requirement | Agala Qoddam Status |
|-------|---------------------|---------------------|
| targetSdk / compileSdk | = 36 | ✅ 36 / 36 |
| namespace | `com.egyphs.<appname>`, matches Play package | ❌ `com.example` |
| applicationId | matches Play Console package | ⚠️ `com.mohammadallam.agalaqoddam` (inconsistent w/ namespace) |
| Signed AAB | `app-release.aab` exists | ❌ None built yet |
| Privacy policy URL | Publicly accessible | ❌ None declared |
| App icon | 512×512, ≤1 MB | ⚠️ Adaptive mipmap icons present; no 512×512 store icon in `play/` |
| Feature graphic | 1024×500, ≤15 MB | ❌ Missing from `play/listings/en-US/graphics/` |
| Phone screenshots | 2–8, in-app, 16:9/9:16, 320–3840 px, ≤8 MB | ❌ Missing entirely |
| AD_ID permission | Declared in manifest (API 33+) | ❌ Missing |
| versionCode | Dynamic/incrementing | ❌ Static `1` |
| minifyEnabled | true (release) | ❌ `false` |

### Phase 6 — Ad Placement & Monetization Strategy
**Status: Partially implemented**

Rewarded ads:
- ✅ Rewarded preload with cache TTL (4h), network check, UMP consent flow
- ✅ Rewarded used for extra tactical undos + move hints (user-initiated)
- ❌ No explicit impression cap (3–5/session) or 60s cooldown enforcement
- ❌ No `AD_FAILED_TO_LOAD` bounded retry backoff shown

Interstitial ads:
- ❌ `AUTO_INTERSTITIALS_ENABLED = false` — interstitial preloaded but **never shown**
- ❌ No level-complete interstitial trigger (90–120s cooldown, skip first session)
- ❌ No instant reload on `AD_CLOSED` / `AD_FAILED_TO_LOAD`

IAP layer:
- ✅ `IapManager.kt` with BillingClient, `agala_open_road_remove_ads` SKU, purchase/restore/acknowledge
- ✅ VIP entitlement persisted via DataStore (`SaveManager`)
- ✅ Settings modal shows VIP purchase + restore
- ⚠️ Only one product (Remove Ads); SKILL.md recommends Bonus Scan Pack, Premium AI Scan, Pro Subscription

Graceful degradation:
- ✅ Network check disables ad buttons when offline (`OFFLINE_OR_NO_FILL` state, "عايز نت" hint)
- ⚠️ No explicit "Ad Unavailable Offline" labeling on rewarded buttons

### Phase 7 — Build Config & Code Audit
**Status: Needs fixes**

`app/build.gradle.kts`:
- `compileSdk` = 36 ✅
- `targetSdk` = 36 ✅
- `minSdk` = 24 ✅
- `namespace` = `com.example` ❌ (SKILL.md: `com.egyphs.<appname>`)
- `applicationId` = `com.mohammadallam.agalaqoddam` ⚠️ (should match namespace convention)
- `versionCode` = 1 (static) ❌ (SKILL.md: derive from CI `BUILD_NUMBER` / always increasing)
- `versionName` = "1.0"
- `isMinifyEnabled` = false ❌ (SKILL.md: true + shrinkResources)
- `isShrinkResources` not set ❌
- `signingConfigs.release` uses env vars (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_ALIAS=upload`, `KEY_PASSWORD`) ✅ CI-compatible
- `play { track.set("internal"); defaultToAppBundles.set(true) }` ✅ safe default

`AndroidManifest.xml`:
- `uses-permission INTERNET`, `ACCESS_NETWORK_STATE`, `VIBRATE` ✅
- AdServices permissions removed via `tools:node="remove"` (defensive) ✅
- `AD_ID` permission ❌ MISSING (required API 33+)
- `com.google.android.gms.ads.DELAY_APP_MEASUREMENT_INIT=true` ✅
- `google_analytics_adid_collection_enabled=false` ✅
- `supportsRtl=true` ✅
- `screenOrientation="portrait"` ✅
- No `uses-feature` for touchscreen (fine for phone game)
- No `android:usesCleartextTraffic` (default true on API<23, but minSdk=24 so default false) ✅

Code quality observations:
- Compose UI with RTL layout (`LayoutDirection.Rtl`) for Arabic, board pinned LTR — thoughtful ✅
- `enableEdgeToEdge()` used ✅
- Safe drawing / window insets handling ✅
- ProGuard rules file exists (`proguard-rules.pro`) but minify disabled so unused ⚠️
- Robolectric + JUnit tests configured ✅

### Phase 8 — Store Listings & Metadata
**Status: Partially implemented (text present, graphics missing)**

`app/src/main/play/` directory exists with:
- `listings/en-US/title.txt` — "Agala Qoddam: Traffic Escape" (28 chars ✅ ≤30)
- `listings/en-US/short-description.txt` — 77 chars ⚠️ (SKILL.md recommends ≤75; hard limit 80)
- `listings/en-US/full-description.txt` — ~300 chars ✅ (≤4000)
- `listings/ar/title.txt` — "عجلة قدام: لغز فتح الطريق" ✅
- `listings/ar/short-description.txt` — Arabic ✅
- `listings/ar/full-description.txt` — Arabic ✅
- `release-notes/en-US/default.txt` — ~130 chars ⚠️ (SKILL.md: max 500 chars; OK)
- `release-notes/ar/default.txt` — Arabic ✅

MISSING (no graphics directory/files):
- `listings/en-US/graphics/icon/` (512×512 ≤1 MB) ❌
- `listings/en-US/graphics/feature-graphic/` (1024×500 ≤15 MB) ❌
- `listings/en-US/graphics/phone-screenshots/` (2–8 in-app) ❌
- Same for `ar` locale (falls back to en-US, acceptable initially)

No privacy policy URL declared anywhere.

### Phase 9 — CI/CD, Signing & Automated Releases
**Status: Partially implemented**

`.github/workflows/deploy-play.yml`:
- Triggers on `v*` tags ✅
- JDK 17 (Temurin) ✅
- Runs `gradle :app:testDebugUnitTest` ✅
- Decodes `KEYSTORE_BASE64` and `PLAY_SERVICE_ACCOUNT_JSON` ✅
- Validates `KEY_ALIAS=upload` ✅
- Builds `bundleRelease` and calls `publishReleaseBundle` ✅
- Publishes to `internal` track ✅ (safe default per SKILL.md)

Gaps:
- Uses **JSON service account key** (Option B fallback) instead of recommended **OIDC Workload Identity Federation** (Option A)
- `concurrency` lock not set (risk of conflicting `edits` transactions)
- No `promoteRelease` step (internal → production promotion not automated)
- `versionCode` static in build.gradle.kts (CI uses `github.run_number` only via BUILD_NUMBER env but build.gradle.kts hardcodes `versionCode = 1` — the env var is NOT wired into versionCode!) ❌ CRITICAL
- No `edits.validate` dry-run in PRs
- No keystore committed (correct — must be created locally)

### Phase 10 — Release & Post-Release
**Status: Not started**

No Play Console production release exists. No Crashlytics monitoring. No AdMob revenue tracking. No `catalog.json` for "More Games" feed.

---

## 3. Gaps & Inconsistencies (Consolidated)

### Critical (block production release)

| # | Gap | File | Why it blocks |
|---|-----|------|---------------|
| C1 | `namespace = "com.example"` | `app/build.gradle.kts:13` | SKILL.md mandates `com.egyphs.<appname>`. Mismatch with `applicationId`. |
| C2 | `versionCode = 1` static | `app/build.gradle.kts:20` | Play rejects duplicate/lower versionCodes. CI env `BUILD_NUMBER` not wired in. |
| C3 | `AD_ID` permission missing | `AndroidManifest.xml` | Required for API 33+ apps using Advertising ID. Play Console must declare "Yes" or rollouts targeting Android 13+ are blocked. |
| C4 | Test AdMob IDs (`IS_PRODUCTION=false`) | `AdConfig.kt:8`, `AndroidManifest.xml:49` | Test IDs must be replaced with live AdMob App ID + ad unit IDs before production. Invalid traffic risk if test IDs ship. |
| C5 | No signed AAB / no keystore | — | Bundle must be signed; use API/GPP to upload to a draft/testing release when app access permits. |
| C6 | No privacy policy URL | — | Google Play policy requirement. Data Safety/App Content declarations (UI-only) cannot be completed without it. |
| C7 | No store screenshots / feature graphic / icon in `play/` | `app/src/main/play/` | Play Console submission requires 2–8 in-app screenshots + feature graphic + icon. |

### High (should fix before production)

| # | Gap | File | Impact |
|---|-----|------|--------|
| H1 | `isMinifyEnabled = false` | `app/build.gradle.kts:47` | Larger AAB, no code shrinking/obfuscation. |
| H2 | `isShrinkResources` not set | `app/build.gradle.kts` | Unused resources not removed. |
| H3 | Short description 77 chars (>75 recommended) | `play/listings/en-US/short-description.txt:1` | Risk of being flagged; trim to ≤75 for margin. |
| H4 | Interstitial never shown (`AUTO_INTERSTITIALS_ENABLED=false`) | `AdConfig.kt:15` | Secondary yield not monetized. |
| H5 | No interstitial cooldown / level-complete trigger | `AdManager.kt`, `GameViewModel.kt` | SKILL.md: interstitial only after major workflow, 90–120s cooldown. |
| H6 | No app-open ads (Tier C) | — | Optional; defer until UX stable. |
| H7 | No `google-services.json` / Firebase not linked | — | Crashlytics, Analytics, Play revenue sharing missing. |
| H8 | CI uses JSON key not OIDC | `deploy-play.yml` | Less secure; SKILL.md recommends OIDC. |
| H9 | No `concurrency` lock on publish job | `deploy-play.yml` | Risk of conflicting Play API `edits`. |
| H10 | No `promoteRelease` automation | `deploy-play.yml` | Manual promotion internal→production. |

### Medium (polish)

| # | Gap | File | Impact |
|---|-----|------|--------|
| M1 | Only one IAP product (Remove Ads) | `IapManager.kt` | SKILL.md recommends Bonus Scan Pack, Premium AI Scan, Pro Subscription. |
| M2 | No impression cap / cooldown on rewarded ads | `AdConfig.kt`, `AdManager.kt` | SKILL.md: cap 3–5/session, 60s cooldown. |
| M3 | No Arabic locale graphics (falls back to en-US) | `play/listings/ar/` | Acceptable initially; add localized screenshots later. |
| M4 | No `catalog.json` for "More Games" feed | — | SKILL.md Phase 10. |

### Inconsistencies

- `namespace` (`com.example`) ≠ `applicationId` (`com.mohammadallam.agalaqoddam`) ≠ SKILL.md standard (`com.egyphs.agalaqoddam`)
- Play short description is 77 chars (over the 75-char best practice, under the 80 hard limit)
- `metadata.json` name is Arabic "عجلة قدام" but Play title is English "Agala Qoddam: Traffic Escape" — acceptable (brand + descriptor) but ensure consistency across store listing and in-app `app_name` string ("عجلة قدام")

---

## 4. Chances for Improvement

### Monetization
1. Flip `IS_PRODUCTION=true` and wire live AdMob App ID + rewarded/interstitial unit IDs (separate test vs live by build flavor).
2. Implement interstitial trigger on level complete with 90–120s cooldown, skip first session, instant reload on close/fail.
3. Add rewarded-ad impression cap (3–5/session) + 60s cooldown + bounded retry backoff.
4. Add second IAP tier (e.g., "Hint Pack" consumable) and/or Pro subscription per SKILL.md table.
5. Add `app-ads.txt` to developer website and link AdMob to Play + Firebase.

### UX/UI
1. Add localized Arabic screenshots (in-app captures) once graphics exist.
2. Add "Ad Unavailable Offline" label on rewarded buttons when offline.
3. Consider app-open ads only after UX stability (Tier C).
4. Ensure D-pad/TV-safe navigation is not needed (portrait phone game) — current layout is phone-focused.

### Performance
1. Enable `isMinifyEnabled=true` and `isShrinkResources=true`; review `proguard-rules.pro`.
2. Keep `compileSdk`/`targetSdk` at 36 (already compliant).
3. The GameplayScreen uses zero-allocation drag preview and cached roadbed geometry — good practice, keep.

### CI/CD
1. Migrate from JSON key to OIDC Workload Identity Federation (SKILL.md Phase 1 Option A).
2. Add `concurrency` lock to publish job.
3. Wire `BUILD_NUMBER` env into `versionCode` dynamically.
4. Add `./gradlew publishRelease --dry-run` (`edits.validate`) in PRs.
5. Add `promoteRelease` step for internal→production promotion.

### Policy / Store
1. Create privacy policy page and host publicly; add URL to Play Console + manifest.
2. Complete Data Safety and App Content declarations in Play Console (UI-only, API cannot do this).
3. Complete IARC content rating.
4. Add Advertising ID declaration ("Yes") in Play Console.
5. Add feature graphic (1024×500) and 2–8 in-app screenshots to `play/listings/en-US/graphics/`.

---

## 5. Publish Readiness Assessment

**Overall: NOT READY for production release.**

Blockers that must be resolved before the first manual production release (SKILL.md Phase 2):
1. Build a signed `.aab` (requires `upload-keystore.jks` created locally).
2. Fix `namespace` → `com.egyphs.agalaqoddam` (or match applicationId exactly).
3. Make `versionCode` dynamic/incrementing.
4. Add `AD_ID` permission to manifest.
5. Replace test AdMob IDs with live IDs; set `IS_PRODUCTION=true`.
6. Add privacy policy URL.
7. Add app icon (512×512), feature graphic (1024×500), and 2–8 in-app screenshots to `play/`.
8. Create Play Console app record + enroll Play App Signing + manual first production release (UI-only).
9. Invite service account to Play Console (least privilege).
10. Complete Data Safety / App Content / IARC / Advertising ID declarations in Play Console UI.

After bootstrap (app no longer in draft), CI/CD can automate subsequent releases to `internal` and promote to `production`.

---

## 6. Production Fix Plan (Step-by-Step)

Per the agent protocol, each step declares: file path, exact change, what/why.

### Step 1: Fix namespace & applicationId
- **File:** `app/build.gradle.kts`
- **Change:** `namespace = "com.example"` → `namespace = "com.egyphs.agalaqoddam"`; `applicationId = "com.mohammadallam.agalaqoddam"` → `applicationId = "com.egyphs.agalaqoddam"`
- **Why:** SKILL.md mandates `com.egyphs.<appname>` namespace matching Play Console package.

### Step 2: Make versionCode dynamic
- **File:** `app/build.gradle.kts`
- **Change:** `versionCode = 1` → `versionCode = System.getenv("BUILD_NUMBER")?.toIntOrNull() ?: 1`
- **Why:** Play rejects duplicate/lower versionCodes. CI must always upload increasing codes.

### Step 3: Enable minify + shrink resources
- **File:** `app/build.gradle.kts`
- **Change:** `isMinifyEnabled = false` → `isMinifyEnabled = true`; add `isShrinkResources = true` in release buildType
- **Why:** Smaller AAB, code obfuscation, unused resource removal.

### Step 4: Add AD_ID permission
- **File:** `app/src/main/AndroidManifest.xml`
- **Change:** Add `<uses-permission android:name="com.google.android.gms.permission.AD_ID" />` after existing permissions
- **Why:** Required for API 33+ (targetSdk 36) apps using Advertising ID. Play Console Advertising ID declaration must also be set to "Yes".

### Step 5: Switch to live AdMob IDs
- **File:** `app/src/main/java/com/example/ads/AdConfig.kt`
- **Change:** `IS_PRODUCTION = false` → `true`; replace `ADMOB_APP_ID`, `REWARDED_AD_UNIT_ID`, `BANNER_AD_UNIT_ID`, `INTERSTITIAL_AD_UNIT_ID` with live IDs
- **File:** `AndroidManifest.xml`
- **Change:** `APPLICATION_ID` meta-data value → live AdMob App ID
- **Why:** Test IDs must not ship to production (invalid traffic risk).

### Step 6: Add privacy policy URL
- **File:** Host a privacy policy page (developer website)
- **File:** Add URL to Play Console store listing + reference in manifest/metadata
- **Why:** Google Play policy requirement; required for Data Safety/App Content declarations.

### Step 7: Add store graphics
- **Files:** `app/src/main/play/listings/en-US/graphics/icon/`, `feature-graphic/`, `phone-screenshots/`
- **Change:** Add 512×512 icon (≤1 MB), 1024×500 feature graphic (≤15 MB), 2–8 in-app screenshots (16:9/9:16, 320–3840 px, ≤8 MB each)
- **Why:** Play Console requires these for submission. Screenshots must be in-app experience, not marketing art.

### Step 8: Trim short description
- **File:** `app/src/main/play/listings/en-US/short-description.txt`
- **Change:** Reduce from 77 chars to ≤75 chars
- **Why:** SKILL.md best practice (≤75 to leave margin under 80 hard limit).

### Step 9: Create Play Console app record (manual, UI-only)
- **Action:** Create app in Play Console, default language `en-US`, add `ar` as additional language, enroll in Play App Signing
- **Why:** API cannot create app records or first production release.

### Step 10: Build signed AAB & manual first production release
- **Action:** Generate `upload-keystore.jks` locally (`keytool`), run `./gradlew bundleRelease`, upload to Play Console → Production → Create release → Submit for review
- **Why:** App-record creation and some policy declarations require Console UI; bundle upload and draft/testing releases are supported through API/GPP.

### Step 11: Invite service account + complete declarations
- **Action:** Invite `play-ci-publisher@<PROJECT>.iam.gserviceaccount.com` to Play Console with app-level permissions (Manage store presence, Release to production); complete Data Safety, App Content, IARC, Advertising ID declarations in Play Console UI
- **Why:** API-only permissions and declarations that cannot be set via API.

### Step 12: Harden CI/CD
- **File:** `.github/workflows/deploy-play.yml`
- **Changes:** Add `concurrency` lock; wire `versionCode` from `BUILD_NUMBER`; add `publishRelease --dry-run` in PRs; add `promoteRelease` step; migrate JSON key → OIDC (Phase 1 Option A)
- **Why:** Prevent edit conflicts, ensure versionCode increments, catch listing errors pre-release.

### Step 13: Firebase + AdMob linking
- **Action:** Add `google-services.json`; link Firebase to Play Console; link AdMob to Firebase + GA4; host `app-ads.txt`
- **Why:** Crashlytics, Analytics, revenue sharing, impression-level ad revenue.

### Step 14: Monetization upgrades (post-launch)
- Implement interstitial cooldown/trigger; add impression cap on rewarded; add second IAP tier; add `app-ads.txt`

---

## 7. Immediate Next Recommended Actions

1. **Create `upload-keystore.jks` locally** and back it up securely (never commit).
2. **Apply Steps 1–7** (code/config fixes) in this repo.
3. **Create Play Console app record** and complete store listing + graphics.
4. **Upload the signed AAB** through Android Publisher API/GPP to draft/testing; keep review and production submission behind explicit confirmation.
5. **Invite the CI service account** and wait for propagation (15–60 min, up to 24h).
6. **Then** enable automated CI releases to `internal` and promote to production.

---

*Report generated from full repository analysis of `agala-qoddam` clone at `E:\GAMES-2026\egyphs-studio\agala-qoddam-clone`, audited against `@google-play-console-publisher/SKILL.md` Phases 1–10.*
