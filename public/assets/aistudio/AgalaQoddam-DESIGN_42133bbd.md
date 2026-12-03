# DESIGN — Game Design & Technical Architecture: Agala Qoddam (عجلة قدام)

**Studio:** Egyphs Entertainment  
**Title:** Agala Qoddam (*Wheel Ahead* / عجلة قدام)  
**Google Play Package ID:** `com.egyphs.agala`  
**Tech Stack:** Google AI Studio (React 19 + Vite + TypeScript) → Capacitor 6+ (`@capacitor/android`) → Gradle Play Publisher (`com.github.triplet.play`) → GitHub Actions CI/CD  
**Architecture Rule:** Pure TypeScript grid engine and Breadth-First Search (BFS) solver (`src/engine/`) completely decoupled from React touch rendering (`src/screens/`).

---

## 1. Visual Identity, Audio & Android UX/UI Standards

### 1.1 Android Layout, Viewport & Touch Rules
- **Portrait Lock & Board Aspect:** Lock `android:screenOrientation="portrait"` in `AndroidManifest.xml`. Render the 6×6 game board inside a centered responsive container (`max-width: 480px`) wrapped in `SafeAreaWrapper` (`env(safe-area-inset-top/bottom)`) so notches and gesture bars never interfere with bottom drag gestures.
- **Minimum Touch Targets & Control Spacing:**
  - Every grid cell must measure **≥ 48×48 dp** on a 360 dp wide phone screen (`(360 - 32 padding) / 6 ≈ 54.6 dp` per cell).
  - Bottom action buttons (**Undo**, **Reset**, **Hint**) must measure **≥ 48×48 dp** with at least **12 dp** separation so players never tap Reset when reaching for Undo.
- **Spatial Directionality in RTL:** While UI headers and modals mirror for `<html dir="rtl" lang="ar">`, the puzzle grid and directional hint arrows must maintain explicit spatial coordinates (`left`/`right`/`up`/`down`) so board geometry never flips unexpectedly.
- **Plain-Language Arabic Copy:** Use clear, everyday terms on buttons (`ابدأ اللعب`, `تراجع`, `إعادة`, `تلميح`, `الإعدادات`)—avoiding stiff technical words (`العتاد`, `تهيئة`). Keep comedic driver quips short and positioned outside the active 6×6 grid.
- **Android Hardware Back Button:** Intercept `@capacitor/app` `backButton` during gameplay to open the Pause/Level Select confirmation modal.

### 1.2 Design Tokens
```css
:root {
  --color-ink: #1E242B;       /* Asphalt outlines & primary text */
  --color-paper: #FAF6EE;     /* HUD cards & result modals */
  --color-primary: #0D9488;   /* Teal — primary navigation CTAs */
  --color-accent: #F59E0B;    /* Amber — hints & star highlights */
  --color-danger: #DC2626;    /* Muted red — Ambulance beacon & exit gate */
  --color-success: #16A34A;   /* Green — clear lane & par-move badge */
}
```

### 1.3 Audio Specification
- **SFX (10 lightweight clips):** Vehicle tap select, rubber tire slide, soft bumper thud (blocked cell), foul cart unlock bell, undo rewind swoosh, star chime (×3), ambulance horn tap (short comedic *beep-beep*, never a prolonged siren), level win fanfare.
- **Music:** 1 upbeat, non-intrusive acoustic/percussion loop with independent Music and SFX mute toggles.

---

## 2. Grid Rules & Vehicle Mechanics

### 2.1 Board Geometry & Movement Rules
- **Default Grid:** `6 rows × 6 cols` (with engine support for `5×6` or `6×7` in future regions).
- **Exit Gate:** Highlighted opening on the top or right perimeter aligned with the Ambulance's axis.
- **Vehicle Archetypes:**
  1. `emergency` (**Ambulance**, length 2): Slides along its designated lane; reaching `exitGate` triggers level victory.
  2. `horizontal` (**Microbus** length 3, **Compact Car** length 2): Slides left or right across contiguous empty cells in its row.
  3. `vertical` (**White Taxi** length 2, **Delivery Van** length 3): Slides up or down across contiguous empty cells in its column.
  4. `fixed` (**Foul Cart** or **Stalled Tuk-Tuk**, length 2): Immovable until its designated `unlockTriggerCell` is vacated by a blocking vehicle; once unlocked, it slides 1–2 cells along its axis with a clear visual indicator.

### 2.2 Decoupled TypeScript Data Schema
```typescript
export type VehicleKind = 'emergency' | 'horizontal' | 'vertical' | 'fixed';

export interface Vehicle {
  id: string;
  kind: VehicleKind;
  axis: 'horizontal' | 'vertical';
  length: 2 | 3;
  row: number; // 0-indexed top-left anchor
  col: number; // 0-indexed top-left anchor
  unlockTriggerCell?: { row: number; col: number };
  spriteKey: string;
}

export interface LaneLevel {
  id: string;
  regionId: string;
  levelNumber: number;
  titleAr: string;
  titleEn: string;
  gridSize: { rows: number; cols: number };
  exitGate: { row: number; col: number };
  vehicles: Vehicle[];
  parMoves: number;
  winJokeAr: string;
  winJokeEn: string;
}
```

---

## 3. Progressive 5-Level Tutorial Arc & Content Plan (MVP)

1. **Level 1 — Clear Lane (`parMoves: 3`):** Slide 1 horizontal Microbus left and 1 vertical White Taxi down to open the Ambulance's direct exit path.
2. **Level 2 — Last Passenger (`parMoves: 4`):** Teaches move dependency—the Microbus cannot clear the intersection until a Compact Car is moved first.
3. **Level 3 — The Foul Cart (`parMoves: 5`):** Introduces the `fixed` obstacle; vacating the marked side cell unlocks the Foul Cart so it can roll aside. *(Win quip: "The cart owner insists he wasn't blocking the street—the street was built around him.")*
4. **Level 4 — Tight Intersection (`parMoves: 7`):** Dense 6×6 arrangement encouraging players to use the free **Undo** button to test sequences.
5. **Level 5 — Rush Hour (`parMoves: 9`):** Combines multi-vehicle chains and a `fixed` obstacle as the graduation test for the tutorial arc.
6. **Levels 6–15 (Hospital District Expansion):** Gradually scales `parMoves` from 8 to 14 moves, verified by the build-time solver.

### 3.1 Touch Drag, Undo & Deadlock Assistance
- **Snap-to-Grid Physics:** As the player drags a vehicle, clamp movement strictly to legal unoccupied cells along its axis; on pointer release, snap cleanly to the nearest integer cell and increment `moveCount` only if the final cell differs from the start cell.
- **Illegal Move Feedback:** Attempting to drag a locked `fixed` vehicle triggers a 180 ms horizontal shake (`±4px`) and highlights its `unlockTriggerCell`.
- **Unlimited Free Undo:** In-memory history stack capped at **100 states** (`BoardSnapshot[]`).
- **Loop / Deadlock Nudge:** If the player cycles between the exact same two board hashes 3 consecutive times, subtly pulse the **Undo** button to prevent frustration.

### 3.2 Three-Tier Progressive Hint System
- **Tier 1 (Vehicle Highlight):** Pulses the outline of the specific vehicle that must move next (computed live from the current board state via BFS).
- **Tier 2 (Direction & Distance Arrow):** Renders an animated directional arrow showing the exact target cell for that vehicle.
- **Tier 3 (Auto-Execute Step):** Smoothly animates the optimal next move onto the board.

---

## 4. Build-Time BFS Solver & Technical Architecture

### 4.1 Automated Level Validator (`npm run validate:levels`)
Before Vite bundles the app, a Node/TypeScript CLI script validates every level JSON file in `src/levels/`:
1. **Bounds & Overlap Check:** Verifies every vehicle fits within `gridSize` with zero cell collisions.
2. **BFS Shortest-Path Solver:** Explores the state graph from initial vehicle coordinates to `exitGate` reachability.
3. **Calibration Guard:** Fails the build if any level is unsolvable or if `parMoves` is lower than the mathematically proven `shortestPathMoves`.

### 4.2 Project Directory Structure
```text
agala-qoddam/
├── src/
│   ├── engine/
│   │   ├── BoardEngine.ts           # Pure TS move validation, collision & snap math
│   │   ├── BfsSolver.ts             # Shortest-path solver for hints & build validation
│   │   ├── levels/hospital/*.json   # 15 validated level definitions
│   │   └── BoardEngine.test.ts      # Vitest unit tests
│   ├── scripts/
│   │   └── validateLevels.ts        # Build-time solver & parMoves auditor
│   ├── shared/
│   │   ├── ads/AdManager.ts         # UMP consent, preload, 4h cache, quota states
│   │   ├── billing/BillingService.ts# Google Play Billing (remove_ads_pack)
│   │   ├── storage/SaveManager.ts   # Versioned local JSON persistence
│   │   └── ui/SafeAreaWrapper.tsx   # WindowInsets + portrait 480px shell
│   └── screens/
│       ├── RegionMapScreen.tsx
│       ├── GameplayScreen.tsx
│       ├── LevelResultModal.tsx
│       └── SettingsModal.tsx
├── android/app/src/main/play/
│   ├── listings/ar/                 # title.txt, short-description.txt, full-description.txt
│   └── listings/en-US/
└── .github/workflows/deploy-play.yml
```

### 4.3 Versioned Save Schema (`SaveManager.ts`)
```typescript
export interface LaneSaveData {
  schemaVersion: 1;
  unlockedLevelIds: string[];
  bestMovesByLevel: Record<string, number>;
  starsByLevel: Record<string, number>;
  activeLevelSnapshot: {
    levelId: string;
    vehiclePositions: Record<string, { row: number; col: number }>;
    moveCount: number;
    hintsUsedCount: number;
  } | null;
  dailyFreeHintDate: string; // YYYY-MM-DD local device date
  dailyFreeHintsUsed: number;
  isAdFreeUser: boolean;
  settings: {
    musicEnabled: boolean;
    sfxEnabled: boolean;
    hapticsEnabled: boolean;
  };
}
```

### 4.4 `AdManager.ts` & UMP Consent Rules
- **Consent First:** Call `AdMob.requestConsentInfo()` (UMP) on cold start prior to loading any ad; provide `"Manage Privacy / Ad Preferences"` in `SettingsModal`.
- **Preloading & 4-Hour Expiration:** Preload Rewarded ads at boot and reload on close/error. Discard and refresh any cached ad whose `loadedAt` age exceeds **4 hours (14,400,000 ms)**.
- **Deterministic Button States:**
  - `free_available`: `"Free Hint (1 Left)"`
  - `ad_ready`: `"Watch Short Ad (+1 Move Hint)"`
  - `ad_loading`: `"Preparing Ad..."` (disabled)
  - `offline_or_nofill`: `"Extra Hint Requires Internet"` (non-blocking)
- **Test IDs Guard:** Keep `IS_PRODUCTION = false` using Google's official Rewarded test ID (`ca-app-pub-3940256099942544/5224354917`) until final production tag (`v*`).

### 4.5 Pre-Release QA Checklist
- [ ] Every grid cell and bottom control button measures ≥ 48×48 dp with ≥ 12 dp spacing between Undo, Reset, and Hint.
- [ ] `npm run validate:levels` passes with 100% solvable levels and calibrated `parMoves`.
- [ ] Airplane-mode playthrough and background/kill state restoration (`activeLevelSnapshot`) verified on physical Android hardware.
- [ ] Android hardware Back button opens Pause/Level Select confirmation modal.
- [ ] Zero console errors, zero exposed secrets, and `IS_PRODUCTION` verified prior to release tag (`v*`).
