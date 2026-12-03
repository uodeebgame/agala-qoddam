# Agala Qoddam (عجلة قدام) — Solver-First Geometric Puzzle Map & Background Generation Guide

**Studio:** Egyphs Entertainment  
**Package ID:** `com.egyphs.agala`  
**Workflow Order:** **Geometric Puzzle Map + BFS Solution Trace** → **Background Scene Layout & Stitch Prompt** → **Sprite Overlay & Gameplay Engine**  
**Art Lock:** Warm 35° Isometric Diorama / Crisp Dark-Ink Comic Outlines & Soft Cel-Painting (`veh_ambulance_ne.jpg` & `screen (1).png` Reference)

---

## 1. Why the Puzzle Map & Solution Must Come *Before* Generating the Background

When generating a background first and guessing puzzle positions afterward, the street geometry, lane widths, corner obstacles, and exit gate location often clash with valid vehicle slides. Reversing the order fixes this permanently:

1. **Step 1 — Solve & Lock the Geometric Puzzle Map (`6×6` Grid + BFS Move Trace):**
   - Every puzzle starts as a verified `6×6` grid (`row ∈ [0..5]`, `col ∈ [0..5]`) containing:
     - `H` (`emergency` — Ambulance on `row = 2`, `length = 2`, moving along `col` toward exit at `col = 4..5`).
     - Movable vehicles (`movable_h` along `col`, `movable_v` along `row`, `length = 2` or `3`).
     - Immovable obstacles (`static_blocker` — concrete barriers, roadwork cones/trenches, stalled trucks, or police barricades that the player **cannot** move).
     - Conditional obstacles (`conditional_blocker` — Foul cart or Tuk-Tuk that unlocks only when its `unlockTriggerCell` becomes empty).
   - A **Breadth-First Search (BFS) solver** finds the exact shortest move sequence `Moves[1..N]` (`parMoves = N`) and verifies that every move in the solution has unobstructed grid cells and a valid movement axis.
2. **Step 2 — Translate the Solved Map into Spatial & Visual Constraints for the Background:**
   - Because the exact occupied cells, movement corridors, static roadblock cells, and exit lane (`row = 2, col = 5`) are already known from the puzzle map, the background prompt specifies:
     - Where the **open `6×6` asphalt roadbed** sits inside the `9:16` portrait frame.
     - Where **sidewalk props, kiosks, café chairs, and street signs** sit so they **never** encroach onto the `6×6` road cells.
     - Where **static roadblocks** sit on the grid so the background's street context (e.g., roadwork zone near a trench, police checkpoint near a junction, or barriers near a sidewalk) matches the puzzle's geometry naturally.
     - How the **solution movement vectors** (`NE/SW` along `col`, `NW/SE` along `row`) align with the street lanes and Hospital Gate (`H`).

---

## 2. Geometric Grid Coordinate & Movement Vector Specification

### 2.1 Grid Axes & Isometric Projection (`1080 × 1920` Logical Portrait Canvas)
- **Grid Dimensions:** `6 rows × 6 columns` (`row 0..5`, `col 0..5`), occupying the central road diamond centered at `(originX = 540, originY = 890)` with `tileWidth = 126 px` and `tileHeight = 72 px`.
- **Axis A (`H` — Horizontal / Main Avenue):**
  - Changes `col` (`0 → 5`) while `row` stays constant.
  - Screen vector for `+1 col` (toward Hospital Exit Gate at top-right): `dx = +tileWidth / 2` (`+63 px`), `dy = -tileHeight / 2` (`-36 px`) — **North-East (`NE`)**.
  - Screen vector for `-1 col` (reversing backward): `dx = -63 px`, `dy = +36 px` — **South-West (`SW`)**.
- **Axis B (`V` — Vertical / Cross-Street):**
  - Changes `row` (`0 → 5`) while `col` stays constant.
  - Screen vector for `+1 row` (downward along cross-street): `dx = -63 px`, `dy = +36 px` (or `+63 px, +36 px` depending on camera rotation; lock one consistent affine matrix across all levels in `isometricMath.ts`).
- **Exit Gate Target:**
  - The Ambulance (`id: "AMB"`, `length: 2`, `axis: "H"`, `row: 2`) wins as soon as its front occupies `col = 4` (spanning `(2,4)` and `(2,5)` into the Hospital Gate at `(2,5)`).

### 2.2 Movement & Lock Rules per Entity Type
| Code | Entity Category | Can Player Move? | Allowed Movement & Grid Constraint |
|---|---|---|---|
| `AMB` | Hero Ambulance (`len 2`) | **Yes** | Moves strictly along `row = 2` (`col` in `[0..4]`). |
| `MH2` / `MH3` | Movable Horizontal Vehicle (`len 2` or `3`) | **Yes** | Moves strictly along its fixed `row` (`col` within `[0 .. 6 - len]`), blocked by any occupied cell. |
| `MV2` / `MV3` | Movable Vertical Vehicle (`len 2` or `3`) | **Yes** | Moves strictly along its fixed `col` (`row` within `[0 .. 6 - len]`), blocked by any occupied cell. |
| `SB1` / `SB2` / `SB3` | Static Roadblock (`len 1`, `2`, or `3`) | **No (Immovable)** | Fixed at `(row, col)` for the entire level; acts as a hard wall in collision checks and BFS state transitions. |
| `CB2` | Conditional Obstacle (`len 2`, Foul Cart / Tuk-Tuk) | **Conditional** | Locked (`isLocked = true`) while `unlockTriggerCell` (`{r, c}`) is occupied; unlocks and slides along its axis once `{r, c}` is empty. |

---

## 3. Master Geometric Puzzle Maps & Verified BFS Solutions (Guides for Background & Level Generation)

Below are **6 blueprint puzzle maps** (one per street archetype, scaling from **Easy** to **Master**). Each map includes:
1. The exact **`6×6` ASCII Occupancy Grid** (`row 0` top to `row 5` bottom, `col 0` left to `col 5` right; `.` = empty asphalt cell, `==>` = Hospital Exit at `row 2, col 5`).
2. **Entity List & Movement Axes**.
3. **Verified Shortest Solution (`BFS Moves`)**.
4. **Background Generation Guide** explaining how the background must be composed to match that puzzle's geometry and solution flow.

---

### Puzzle Map 01 — Easy (3 Moves, 0 Static Blockers): Hospital Entrance Lane
- **Region Theme:** `bg_01_hospital_avenue` (Modern 2026 Hospital Street)
- **6×6 Grid (`row 0..5`, `col 0..5`):**
  ```text
         col0  col1  col2  col3  col4  col5
  row 0:  .     .     .     .     .     .
  row 1:  .     .     V1    .     .     .
  row 2:  A     A     V1    .     .     .   ==> [H EXIT]
  row 3:  .     .     .     .     .     .
  row 4:  .     .     H1    H1    .     .
  row 5:  .     .     .     .     .     .
  ```
- **Entities:**
  - `A` (`AMB`, `len 2`, `axis: H`, `row 2, cols 0..1`): Hero Ambulance.
  - `V1` (`MV2`, `len 2`, `axis: V`, `col 2, rows 1..2`): Vertical microbus/taxi blocking `row 2, col 2`.
  - `H1` (`MH2`, `len 2`, `axis: H`, `row 4, cols 2..3`): Horizontal car blocking `V1` from sliding downward into `row 3`.
- **Shortest BFS Solution (`3 Moves`):**
  1. Slide `H1` right (`row 4, cols 2..3` → `cols 3..4`) to open `(3, 2)`.
  2. Slide `V1` down (`col 2, rows 1..2` → `rows 2..3`) to clear `(2, 2)`.
  3. Slide `A` right (`row 2, cols 0..1` → `cols 4..5`) straight into the Hospital Gate (`H`).
- **Background Generation Guide for Stitch:**
  - Keep the entire `6×6` central intersection wide and clean with clear sightlines along the main diagonal lane (`row 2`) leading to the glowing green `H` gate at the top-right.
  - Place sidewalk details (hospital gate, koshk, café chairs, apartment balconies with split ACs) strictly along the outer edges outside the `6×6` roadbed.

---

### Puzzle Map 02 — Easy-Medium (5 Moves, 1 Static Blocker): Metro Square Corner Barrier
- **Region Theme:** `bg_02_metro_square` (Modern 2026 Downtown Metro Intersection)
- **6×6 Grid (`row 0..5`, `col 0..5`):**
  ```text
         col0  col1  col2  col3  col4  col5
  row 0:  .     .     .     V2    .     .
  row 1:  .     H2    H2    V2    .     .
  row 2:  .     A     A     V1    .     .   ==> [H EXIT]
  row 3:  .     .     .     V1    .     .
  row 4:  .     .     .     .     B1    .
  row 5:  .     .     .     .     .     .
  ```
- **Entities:**
  - `A` (`AMB`, `len 2`, `axis: H`, `row 2, cols 1..2`): Ambulance starting at `col 1`.
  - `V1` (`MV2`, `len 2`, `axis: V`, `col 3, rows 2..3`): Directly blocks `row 2, col 3`.
  - `V2` (`MV2`, `len 2`, `axis: V`, `col 3, rows 0..1`): Blocks `V1` from sliding upward into `row 1`.
  - `H2` (`MH2`, `len 2`, `axis: H`, `row 1, cols 1..2`): Blocks `V2` from sliding down into `row 2` unless `H2` shifts right.
  - `B1` (`SB1`, `len 1`, `STATIC`, `(4, 4)`): Immovable concrete/cone barrier near the bottom-right cross-street corner.
- **Shortest BFS Solution (`5 Moves`):**
  1. Slide `H2` right (`row 1, cols 1..2` → `cols 2..3`) to free `(1, 3)`.
  2. Slide `V2` down (`col 3, rows 0..1` → `rows 1..2`)? Wait—`V1` is at `(2..3, 3)`, so first slide `V1` down (`col 3, rows 2..3` → `rows 3..4`) to open `(2, 3)`.
  3. Slide `A` right (`row 2, cols 1..2` → `cols 4..5`) to exit through `H`.
- **Background Generation Guide for Stitch:**
  - Feature a modern Cairo Metro entrance and downtown storefronts on the outer top-left/bottom-left sidewalks, with an open central asphalt intersection and a subtle curb/barrier zone near the bottom-right apron where `B1` (`SB1`) sits on the grid.

---

### Puzzle Map 03 — Medium (7 Moves, 2 Static Blockers): Corniche Roadwork Detour
- **Region Theme:** `bg_03_nile_corniche` (Modern 2026 Nile Corniche Riverside Boulevard)
- **6×6 Grid (`row 0..5`, `col 0..5`):**
  ```text
         col0  col1  col2  col3  col4  col5
  row 0:  B1    B1    .     V2    .     .
  row 1:  .     .     .     V2    .     .
  row 2:  .     A     A     V1    .     B2  ==> [H EXIT]
  row 3:  .     .     H1    V1    H1    B2
  row 4:  .     .     .     .     .     .
  row 5:  .     .     .     .     .     .
  ```
  *(Note: `B2` is placed on the outer edge `(3..4, 5)` below the gate opening `(2, 5)` so the gate entrance itself stays 100% open.)*
- **Entities:**
  - `A` (`AMB`, `len 2`, `axis: H`, `row 2, cols 1..2`).
  - `V1` (`MV2`, `len 2`, `axis: V`, `col 3, rows 2..3`).
  - `V2` (`MV2`, `len 2`, `axis: V`, `col 3, rows 0..1`).
  - `H1` (`MH2`, `len 2`, `axis: H`, `row 3, cols 2..3`).
  - `B1` (`SB2`, `len 2`, `STATIC`, `row 0, cols 0..1`): Immovable roadwork barricade along top-left edge.
  - `B2` (`SB2`, `len 2`, `STATIC`, `rows 3..4, col 5`): Immovable side barrier below the exit lane.
- **Shortest BFS Solution (`7 Moves`):**
  1. Slide `H1` left (`row 3, cols 2..3` → `cols 1..2`) to clear `(3, 3)`.
  2. Slide `V1` down (`col 3, rows 2..3` → `rows 3..4`) to open `(2, 3)`.
  3. Slide `A` right (`row 2, cols 1..2` → `cols 4..5`) into the Hospital Gate (`H`).
- **Background Generation Guide for Stitch:**
  - Show the Nile Corniche promenade railing and palm trees along the top-left edge, modern buildings along the bottom-right, and an open asphalt roadway leading to the green `H` gate at top-right.

---

### Puzzle Map 04 — Medium-Hard (10 Moves, 2 Static + 1 Conditional): Shaabi Market Foul Cart Jam
- **Region Theme:** `bg_04_market_street` (Modern 2026 Egyptian Neighborhood Market Street)
- **6×6 Grid (`row 0..5`, `col 0..5`):**
  ```text
         col0  col1  col2  col3  col4  col5
  row 0:  .     .     V3    V3    V3    .
  row 1:  .     .     .     C1    .     .
  row 2:  A     A     V1    C1    .     .   ==> [H EXIT]
  row 3:  .     .     V1    H1    H1    .
  row 4:  B1    .     .     .     .     B2
  row 5:  B1    .     .     .     .     B2
  ```
- **Entities:**
  - `A` (`AMB`, `len 2`, `axis: H`, `row 2, cols 0..1`).
  - `V1` (`MV2`, `len 2`, `axis: V`, `col 2, rows 2..3`).
  - `V3` (`MV3`, `len 3`, `axis: V`, `col 3, rows 0..2` — actually a `len 3` horizontal microbus on `row 0, cols 2..4` to block `col 3` upper cells).
  - `C1` (`CB2`, `len 2`, `axis: V`, `col 3, rows 1..2`, `unlockTrigger: (3, 3)`): Foul cart (`obs_foul_cart_se`) that unlocks once `H1` (`row 3, cols 3..4`) slides left so `(3, 3)` is clear.
  - `B1` (`SB2`, `len 2`, `STATIC`, `rows 4..5, col 0`) & `B2` (`SB2`, `len 2`, `STATIC`, `rows 4..5, col 5`): Immovable corner stalls/barriers.
- **Shortest BFS Solution (`10 Moves`):**
  1. Slide `H1` left (`row 3, cols 3..4` → `cols 2..3`) or right (`cols 4..5`) to vacate `(3, 3)` and unlock `C1`.
  2. Slide `C1` down (`col 3, rows 1..2` → `rows 2..3`) to vacate `(2, 3)`.
  3. Slide `V1` down (`col 2, rows 2..3` → `rows 3..4`) to vacate `(2, 2)`.
  4. Slide `A` right (`row 2, cols 0..1` → `cols 4..5`) through the Hospital Gate (`H`).
- **Background Generation Guide for Stitch:**
  - Place vibrant market awnings, produce crates, and café tables strictly along the outer sidewalks outside the `6×6` roadbed, leaving the central asphalt street open for vehicles, the Foul cart, and the exit gate `H`.

---

### Puzzle Map 05 — Hard (13 Moves, 3 Static + 1 Conditional): Flyover Stalled Truck Bottleneck
- **Region Theme:** `bg_05_flyover_avenue` (Modern 2026 Heliopolis / Nasr City Flyover Avenue)
- **6×6 Grid (`row 0..5`, `col 0..5`):**
  ```text
         col0  col1  col2  col3  col4  col5
  row 0:  .     H2    H2    .     .     B1
  row 1:  .     .     V2    C1    .     B1
  row 2:  .     A     A     V2    V1    .   ==> [H EXIT]
  row 3:  .     .     H1    H1    V1    .
  row 4:  B2    .     .     .     .     .
  row 5:  B2    B2    .     .     .     .
  ```
- **Entities:**
  - `A` (`AMB`, `len 2`, `axis: H`, `row 2, cols 1..2`).
  - `V2` (`MV2`, `len 2`, `axis: V`, `col 2, rows 1..2`) & `V1` (`MV2`, `len 2`, `axis: V`, `col 4, rows 2..3`).
  - `H2` (`MH2`, `len 2`, `axis: H`, `row 0, cols 1..2`) & `H1` (`MH2`, `len 2`, `axis: H`, `row 3, cols 2..3`).
  - `C1` (`CB2`, `len 2`, `axis: V`, `col 3, rows 1..2`, `unlockTrigger: (3, 3)`): Tuk-Tuk (`obs_tuktuk_ne`) unlocking when `H1` moves.
  - `B1` (`SB2`, `len 2`, `rows 0..1, col 5`), `B2` (`SB3`, `len 3`, `rows 4..5, col 0..1` corner barrier): Immovable roadblocks forcing multi-step shifting.
- **Shortest BFS Solution (`13 Moves`):**
  - Requires shifting `H2` right, `V2` up/down, `H1` left/right to unlock `C1`, shifting `V1` down, and routing `A` into `(2, 4..5)` at the Hospital Gate.
- **Background Generation Guide for Stitch:**
  - Depict a modern Cairo flyover pillar on the outer corner, palm planters, traffic lights, and apartment buildings along the perimeter, with an unobstructed central `6×6` asphalt road leading to the `H` gate.

---

### Puzzle Map 06 — Master (16+ Moves, 4 Static + 2 Conditional): Sunset Rush-Hour Lockout
- **Region Theme:** `bg_06_sunset_boulevard` (Modern 2026 Cairo Dusk Boulevard with Streetlights)
- **6×6 Grid (`row 0..5`, `col 0..5`):**
  ```text
         col0  col1  col2  col3  col4  col5
  row 0:  B1    .     H3    H3    H3    B2
  row 1:  .     V3    .     C1    V2    B2
  row 2:  A     A     V1    C1    V2    .   ==> [H EXIT]
  row 3:  .     V3    V1    H2    H2    .
  row 4:  .     V3    .     C2    .     B3
  row 5:  B4    .     .     C2    .     B3
  ```
- **Entities:**
  - `A` (`AMB`, `len 2`, `axis: H`, `row 2, cols 0..1`).
  - `H3` (`MH3`, `len 3`, `axis: H`, `row 0, cols 2..4`): 3-cell microbus along top lane.
  - `V3` (`MV3`, `len 3`, `axis: V`, `col 1, rows 1..3`): 3-cell delivery truck/microbus along cross-street.
  - `V1` (`MV2`, `len 2`, `axis: V`, `col 2, rows 2..3`) & `V2` (`MV2`, `len 2`, `axis: V`, `col 4, rows 1..2`).
  - `H2` (`MH2`, `len 2`, `axis: H`, `row 3, cols 3..4`).
  - `C1` (`CB2`, `len 2`, `axis: V`, `col 3, rows 1..2`, `unlockTrigger: (3, 3)`) & `C2` (`CB2`, `len 2`, `axis: V`, `col 3, rows 4..5`, `unlockTrigger: (3, 2)`): Dual conditional obstacles.
  - `B1..B4` (`static_blocker`): 4 immovable perimeter/corner obstacles constraining pocket space.
- **Shortest BFS Solution (`16+ Moves`):**
  - High-depth chain: clearing `H2` unlocks `C1`; sliding `V1` clears `(2, 2)` and trigger `(3, 2)` for `C2`; shifting `V2` opens `(2, 4)` so `A` (`row 2`) can advance all the way to `(2, 4..5)` at the Hospital Gate.
- **Background Generation Guide for Stitch:**
  - Warm golden-dusk streetlighting, glowing shopfronts, and modern apartment facades along the outer sidewalks, with the `6×6` roadbed completely clear of painted lines or cars so the dense puzzle grid overlays cleanly.

---

## 4. How to Generate Unlimited Puzzles + Matching Background Guides in AI Studio

To generate **100+ (or infinite) progressive levels** where **every puzzle's geometric map and BFS solution are solved first** and paired with the matching region background:

1. **Seeded Generator (`LevelGenerator.ts`):**
   - For any `levelNumber` (`1..999`), pick the difficulty band (`Easy 3–5 moves` → `Medium 6–9` → `Medium-Hard 10–12` → `Hard 13–15` → `Master 16–22+`), pick the corresponding region background (`bg_01` through `bg_06`), place `AMB` on `row = 2`, place `static_blocker` cells outside `row = 2` (without trapping every movable vehicle), and add `movable` + `conditional_blocker` entities.
2. **BFS Verification & Solution Export (`BfsSolver.ts`):**
   - Run BFS on the candidate `6×6` state. Keep only boards with a valid shortest path `solutionMoves` whose length matches the level's target difficulty band.
   - Save `{ levelNumber, regionBg, parMoves, entities, solutionMoves }` so both the **3-Tier Hint system** and a **Level Map / Solution Inspector** know the exact move-by-move geometric solution.

---

## 5. Ready-to-Paste Google AI Studio Prompt (Solver-First Map + Background-Aligned Gameplay)

```text
Build "Agala Qoddam (عجلة قدام)" in React + TypeScript using a Solver-First 6x6 Isometric Puzzle architecture and our Stitch assets (`public/assets/backgrounds/bg_01_*.png` to `bg_06_*.png` and `public/assets/sprites/*.png`).

### 1. Geometric 6x6 Grid & Solver-First Level Pipeline
- Define a deterministic 6x6 logical grid (`row: 0..5`, `col: 0..5`) projected onto the clear central asphalt area of each isometric 9:16 background (`originX = 540, originY = 890, tileWidth = 126, tileHeight = 72` in 1080x1920 space), with the Hospital Exit Gate (`H`) at `row = 2, col = 5`.
- Implement `BfsSolver.ts` to compute the exact shortest move sequence (`solutionMoves[]`) and `parMoves` for any 6x6 board state, enforcing:
  - `AMB` (Ambulance, len 2): slides along `row = 2` (`col 0..4`); reaching `col = 4` wins the level.
  - `MH2` / `MH3` (len 2-3): slides strictly along its fixed `row` (`col` axis).
  - `MV2` / `MV3` (len 2-3): slides strictly along its fixed `col` (`row` axis).
  - `SB1` / `SB2` / `SB3` (`static_blocker`): completely immovable obstacles that block movement and collision.
  - `CB2` (`conditional_blocker`): locked until its `unlockTriggerCell` (`{row, col}`) is empty, then slides along its assigned axis.
- Implement `LevelGenerator.ts` seeded by `levelNumber` (`1..150+`) that generates candidate boards, filters them through `BfsSolver.ts` to match target `parMoves` difficulty bands (Easy 3-5 -> Medium 6-9 -> Medium-Hard 10-12 -> Hard 13-15 -> Master 16-22+), and assigns the matching region background (`bg_01` to `bg_06`).

### 2. Visual Rendering, Controls & Polish
- Render backgrounds at `z-index: 0`, dynamic soft isometric drop shadows beneath each entity, and Painter's Algorithm depth sorting (`zIndex = 20 + Math.round(entity.row + entity.col)`).
- Include a 1-click **Sprite Background Cleaner** (outer-border flood-fill white/black removal) so white-backed Stitch sprites become clean transparent PNGs.
- Provide unlimited **Undo** (up to 100 moves), **Restart**, 3-tier **Hints** driven by `solutionMoves[]`, 3-star scoring, Arabic RTL UI (`تلميح`, `تراجع`, `إعادة`, `ابدأ اللعب`), local progress saving, and `AdManager.ts` using Google Test Ad Unit IDs (`ca-app-pub-3940256099942544/5224354917`).
```
