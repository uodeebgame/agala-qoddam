# PSD — Product Strategy Document: Agala Qoddam (عجلة قدام)

**Studio:** Egyphs Entertainment  
**Product Name:** Agala Qoddam (*Wheel Ahead* / عجلة قدام)  
**Google Play Package ID:** `com.egyphs.agala`  
**Platform:** Android (API 24+ to API 35) via Google Play Store  
**Tech & Release Pipeline:** Google AI Studio (React 19 + Vite + TypeScript) → Capacitor 6+ (`@capacitor/android`) → Gradle Play Publisher (`com.github.triplet.play`) → GitHub Actions CI/CD  
**Primary Language:** Modern Standard Arabic (MSA) plain-language UI controls paired with light Egyptian street comedy signage/win quips, plus an i18n-ready structure for English (`en-US`)  
**Core Operational Rule:** 100% offline-first, local versioned JSON persistence, zero login wall, and zero runtime AI calls in v1.0  

---

## 1. Executive Summary & Product Vision

**Agala Qoddam** is a 2D/2.5D sliding-block traffic puzzle set in stylized, humorous Egyptian neighborhood streets. Players slide blocking microbuses, taxis, compact cars, and conditional street obstacles (such as a parked *Foul Cart*) along their lanes to clear an unobstructed path for an ambulance to reach the Hospital Exit Gate.

- **Portfolio Role:** High-frequency, short-session retention engine for Egyphs Entertainment—engineered for fast level production, tactile puzzle satisfaction, and 3-star replayability.
- **Player Fantasy:** *"The street is completely gridlocked, and I am the master traffic untangler who can clear the lane in record moves."*
- **Target Session Length:** **1–3 minutes** per level (3–5 levels per play session).

---

## 2. Target Audience & Value Proposition

### 2.1 Primary Audience
- **Core Demographic:** Mobile casual logic and spatial puzzle players (ages 14–50) who enjoy tactile grid games (`Rush Hour`, `Parking Jam`, `Unblock Me`) with a distinct local personality.
- **Key Differentiator:** Instead of generic anonymous parking lots, every region features relatable Egyptian street archetypes (microbuses, white taxis, tuk-tuks, foul carts) and humorous post-level driver commentary—while preserving strict, fair puzzle mechanics.

### 2.2 Time-to-First-Value (TTFV) Benchmarks
| Milestone | Target Window | Player Experience |
|---|---|---|
| **Cold Launch to Board** | **< 8 seconds** | Direct entry into Level 1 board; ambulance and exit gate highlighted immediately |
| **First Valid Vehicle Slide** | **< 15 seconds** | Player swipes the blocking microbus and sees the lane open |
| **Level 1 Completion** | **30–45 seconds** | Ambulance reaches the Hospital Gate with a witty celebration banner |

---

## 3. Content Safety & Google Play Policy Guardrails

To ensure full compliance with Google Play's safety, sensitive events, and behavioral policies:
1. **Purely Fictional Puzzle Context:** All levels take place on stylized abstract grids—never real-world maps, GPS coordinates, or live traffic feeds.
2. **No Emergency Training or Real Phone Numbers:** The game never displays real emergency hotline numbers (e.g., `123`) or real-world first-aid/driving instructions.
3. **Audio & Visual Restraint:** Do not use prolonged realistic emergency sirens or distressing accident imagery; keep visuals bright, cartoonish, and lighthearted.
4. **Respectful Humor:** Satire targets traffic jams, double-parked microbuses, and sandwich breaks—never patients or medical emergencies.

---

## 4. MVP Scope (v1.0 Validation Build)

### 4.1 In Scope (v1.0)
- **1 Complete Region (*Hospital District*):** **15 handcrafted, solver-verified levels** arranged in a linear progression map.
- **Progressive 5-Level Onboarding Arc:**
  - *Level 1:* Basic horizontal/vertical slide to clear the ambulance path.
  - *Level 2:* Move ordering (clearing a small car before a long microbus).
  - *Level 3:* Conditional `fixed` obstacle (*Foul Cart* / stalled *Tuk-Tuk*) requiring lateral space first.
  - *Level 4:* Full 6×6 grid planning with free Undo encouragement.
  - *Level 5:* Multi-step rush-hour combination.
- **Unlimited Free Undo & Instant Reset:** Zero-penalty undo stack (up to 100 moves) so players experiment freely without frustration.
- **3-Star Mastery System:**
  - ★ *Completion Star:* Ambulance reaches the exit gate.
  - ★★ *Efficiency Star:* Solved within `parMoves`.
  - ★★★ *Focus Star:* Solved without using a full move hint.
- **Build-Time BFS Level Validator:** Automated script ensuring 100% of shipped levels are mathematically solvable.

### 4.2 Out of Scope (v1.0)
- Open-world city navigation or live traffic data.
- Multiplayer racing or online leaderboards.
- Paid "super vehicles" or pay-to-win power-ups.
- Interstitial ads (strictly excluded from v1.0).

---

## 5. Monetization & AdMob Strategy (Tier B: Opt-In Rewarded)

**Agala Qoddam** keeps core puzzle solving 100% free and interruption-free while monetizing high-intent optimization moments:

1. **Opt-In Rewarded Ads (Two High-Value Placements):**
   - *In-Level Move Hint:* Players get **1 free daily hint**; additional hints display an explicit opt-in button: `"Watch Short Ad (+1 Move Hint)"`.
   - *Post-Level Efficiency Retry:* If a player finishes 1–2 moves over `parMoves`, the result screen offers an optional `"Watch Short Ad (Undo Last 2 Moves for 3 Stars)"` button.
2. **Non-Consumable IAP (`remove_ads_pack` via Google Play Billing):**
   - One-time purchase that removes all ads permanently and unlocks upcoming street districts.
   - Includes **Restore Purchases** in Settings and graceful `pending`/`offline` handling.
3. **Interstitial Policy Buffer:**
   - **Disabled in v1.0.** Evaluated for v1.1 only on natural breaks after Level 2+ with a mandatory ≥ 90-second cooldown, never during active dragging or after Level 1.

---

## 6. Store Listing & ASO Strategy

### 6.1 Primary Listing — Arabic (`ar`)
- **App Title (26 / 30 chars):** `عجلة قدام: لغز فتح الطريق`
- **Short Description (73 / 80 chars):** `حرّك العربيات وافتح طريق الإسعاف في ألغاز مرورية مصرية سريعة بدون نت.`
- **Target Search Keywords:** `لعبة زحمة سيارات`، `تحريك السيارات`، `فتح الطريق`، `لغز المرور`، `ألعاب ذكاء بدون نت`.

### 6.2 Secondary Listing — English (`en-US`)
- **App Title (28 / 30 chars):** `Agala Qoddam: Traffic Escape`
- **Short Description (77 / 80 chars):** `Slide cars, clear the lane, and guide the ambulance in quick offline puzzles.`
- **Target Search Keywords:** `traffic puzzle game`, `car escape puzzle`, `sliding block traffic`, `offline logic puzzle`.

### 6.3 Store Screenshot Storyboard (5 Frames)
1. **Hook Frame:** Stylized 6×6 Egyptian intersection showing the Ambulance blocked by a microbus and taxi, with the Hospital Gate clearly highlighted.
2. **Action Frame:** Finger swipe arrow sliding the microbus to open a clear lane.
3. **Mechanic Frame:** Introducing the *Foul Cart* obstacle with a clean visual unlock indicator.
4. **Mastery Frame:** 3-Star Level Complete modal with move counter (`4 / 4 Moves`) and a witty driver quote.
5. **Offline & Free Undo Frame:** Highlighting unlimited Undo and 100% offline playability.

---

## 7. Telemetry, KPIs & Decision Gates

### 7.1 Firebase Analytics Event Map (Zero PII)
| Event Name | Trigger | Parameters |
|---|---|---|
| `level_start` | Level board loads | `game_id: "lane"`, `level_id` (e.g., `"lvl_01"`) |
| `first_action_success` | First legal vehicle slide completed | `game_id: "lane"`, `level_id`, `seconds_elapsed` |
| `undo_used` | Player taps Undo button | `game_id: "lane"`, `level_id`, `move_count` |
| `hint_requested` | Player confirms move hint | `game_id: "lane"`, `level_id`, `hint_tier`, `source` (`free`\|`ad`) |
| `level_complete` | Ambulance reaches exit gate | `game_id: "lane"`, `level_id`, `moves_taken`, `par_moves`, `stars` |
| `ad_reward_earned` | Rewarded video completed | `game_id: "lane"`, `placement` (`move_hint`\|`star_retry`) |
| `purchase_completed` | `remove_ads_pack` verified | `game_id: "lane"`, `sku: "remove_ads_pack"` |

### 7.2 Stage-Gate Validation Criteria (20–30 Playtesters)
- **Comprehension Gate:** ≥ 85% of testers execute a valid vehicle slide within 15 seconds and clear Level 1 within 45 seconds without explanation.
- **Fairness & Flow Gate:** ≥ 70% complete Levels 1–3 without quitting.
- **Replayability Gate:** ≥ 35% replay at least one completed level to improve their star rating; D7 retention benchmark of 25%–30%.
- **Brand Identity Check:** Playtesters remember the Ambulance + Egyptian street comedy identity rather than viewing it as a generic parking clone.
- **Play Console Gate:** Complete Google Play's **12 testers × 14 continuous days** closed test, verify UMP consent startup flow, and validate Data Safety / `app-ads.txt`.
