# Agala Qoddam (عجلة قدام) — Stitch Asset & Procedural Infinite-Level Architecture

**Studio:** Egyphs Entertainment  
**Product:** Agala Qoddam (`com.egyphs.agala`)  
**Target Pipeline:** Google Stitch (Modular Isometric Assets) → Google AI Studio (Procedural Level Generator + BFS Solver + React/TS Engine) → Capacitor Android  
**Visual Style Lock:** Warm 35° Isometric Diorama / Crisp Comic-Ink Line-Art & Soft-Shaded Digital Painting (`veh_ambulance_ne.jpg` & `screen (1).png` Reference)

---

## 1. Visual Style Lock & Art Direction Bible

Every background plate and every transparent overlay sprite generated in **Stitch** must adhere strictly to the exact visual grammar of the reference ambulance (`veh_ambulance_ne.jpg`) and microbus (`screen (1).png`) so any sprite can be placed onto any road cell across hundreds of procedurally generated levels:

### 1.1 Exact Drawing & Lighting Signature
- **Camera Projection:** High-angle **35° Isometric / Trimetric Diorama view** (`tileWidth : tileHeight = 128 : 74` ratio).
  - **Axis A (`horizontal` / Main Avenue):** Runs diagonally from **Bottom-Left (SW) to Top-Right (NE)** (`-30°` screen tilt), leading directly into the glowing green **`H`** Hospital Exit Gate at the top-right edge of the grid.
  - **Axis B (`vertical` / Cross-Street):** Runs diagonally from **Top-Left (NW) to Bottom-Right (SE)** (`+30°` screen tilt).
- **Linework & Shading:** Crisp, clean dark-charcoal/black outer comic-ink contours (`1.5px–2px`) with smooth interior panel lines, warm cel-shaded digital painting, subtle specular glass highlights, and light tire/bumper weathering.
- **Shadow & Transparency Rules (Critical for Stitch):**
  - All movable vehicles and grid obstacles are generated isolated on a **pure solid black (`#000000`) or pure solid white (`#FFFFFF`) background** (matching `veh_ambulance_ne.jpg`) with **zero asphalt, zero street lines, and zero surrounding props**.
  - Do **not** bake long directional ground shadows into the PNG; instead, Google AI Studio renders a dynamic, soft isometric ground shadow (`rgba(20, 18, 15, 0.38)`, blurred ellipse rotated `±30°`) directly beneath each sprite's base footprint so shadows never clip adjacent vehicles or double-stack.
- **Contemporary 2026 Egypt Setting Only:** Strictly modern Egyptian vehicles (2015–2026 models)—no vintage/classic cars.

---

## 2. The "Hidden Isometric Grid" & Procedural Scalability Architecture

To scale from 15 static levels to **100+ (or infinite) progressive levels** using a compact library of reusable Stitch assets:

### 2.1 How the Hidden Grid Guarantees Solvable Visual Alignment
1. **Clean, Unobstructed Asphalt Arena:** Every Stitch background scene renders an **empty, open asphalt intersection** with **no painted grid lines** (or ultra-faint asphalt seams) and **no vehicles on the road**. All buildings, sidewalks, kiosks, street signs, and trees stay strictly outside the central **Hidden `6×6` Isometric Diamond Arena** (`768 × 444 px` diamond centered at `(x: 540, y: 920)` on a `1080 × 1920` canvas).
2. **Mathematical Grid Projection (`isometricMath.ts`):** Google AI Studio overlays an invisible `6×6` logical matrix (`row ∈ [0..5]`, `col ∈ [0..5]`) onto that exact asphalt diamond. Because the diamond is completely clear of sidewalk obstacles, **any valid `(row, col)` placement computed by the level generator is 100% visually valid on every background scene**.
3. **Exit Gate Lock:** On **all 6 background scenes**, the Hospital Exit Gate (`H`) is positioned at the exact same normalized screen coordinate corresponding to `(row: 2, col: 5.5)` (top-right edge of Row 2), guaranteeing that solving `row = 2` always drives the Ambulance straight through the open gate!

### 2.2 Three Archetypes of Grid Entities (Movable vs. Immovable Obstacles)
To create deep, strategic Rush-Hour style puzzles where the player can only move specific vehicles while others act as rigid or conditional roadblocks:

| Entity Class | Visual Examples | Player Control | Puzzle Role |
|---|---|---|---|
| **1. Hero Vehicle (`emergency`)** | Modern Egyptian Ambulance (`len: 2`, Axis A) | **Movable** (along Row 2) | Must reach `col = 4` (Hospital Gate) to win. |
| **2. Movable Traffic (`movable_h` / `movable_v`)** | Microbuses (`len: 3`), White/B&W Taxis (`len: 2`), Hatchbacks (`len: 2`), SUVs (`len: 2`), Delivery Trucks (`len: 3`) | **Movable** (1D slide along assigned row or column) | Player slides these forward/backward to open corridors. |
| **3. Static Roadblocks (`static_blocker`)** | Concrete Jersey Barriers (`len: 1` or `2`), Roadwork Cones + Trench (`len: 1`), Parked Police/Tow Barrier (`len: 2`), Broken-Down Heavy Truck with hazard triangles (`len: 2` or `3`) | **Immovable (`locked = true`)** | **Cannot be moved by the player.** Acts as permanent geometric walls inside the `6×6` grid that force multi-step detours! |
| **4. Conditional Obstacles (`conditional_blocker`)** | Street *Foul* Cart (`len: 2`), Stalled Tuk-Tuk (`len: 2`) | **Locked until triggered** | Immovable until a specific adjacent `triggerCell` is cleared, then slides `1–2` cells. |

---

## 3. Master Stitch Prompts — 6 Reusable Background Arenas (`9:16` Portrait)

> **Important Stitch Prompt Rule:** Every background below leaves the central diagonal asphalt intersection **100% clear and open** (at least 6×6 car-lengths wide) with the glowing green **`H`** Hospital Gate at the exact **top-right center** of the road so all 6 backgrounds are 100% interchangeable templates for the procedural level generator.

### Scene 1: Hospital District Avenue (Levels 1–20 — Easy / Onboarding)
**Filename:** `bg_01_hospital_avenue.png` (`1080×1920`, `9:16`)  
**Stitch Prompt:**
> High-angle 35-degree isometric diorama mobile game background illustration in crisp dark comic-ink outlines and warm golden-hour digital cel-painted style, depicting a wide contemporary 2026 Cairo street outside a modern hospital. A wide, open, clean modern asphalt intersection runs diagonally from bottom-left to top-right with a wide cross-street from top-left to bottom-right. The entire central asphalt intersection is completely empty and open with zero cars and zero painted grid lines so game sprites can be placed freely. At the top-right end of the main diagonal road stands a modern wrought-iron hospital entrance gate topped with a glowing bright green circular 'H' hospital sign and glowing green arrow pointing into the gate. Along the far outer sidewalks are contemporary 5-story Cairo brick-and-plaster apartment buildings with wrought-iron balconies, split AC outdoor units, satellite dishes, a colorful corner koshk snack stand, plastic ahwa café chairs, and modern blue-and-white Arabic street signs. Warm late-afternoon sunlight from the top-left casts soft diagonal shadows toward the bottom-right. Mobile portrait 9:16 composition, top 16% sky/roofline margin and bottom 22% warm sandstone pavement margin kept clear for UI controls.

### Scene 2: Downtown Metro Station Square (Levels 21–40 — Medium)
**Filename:** `bg_02_metro_square.png` (`1080×1920`, `9:16`)  
**Stitch Prompt:**
> High-angle 35-degree isometric diorama mobile game background illustration in the exact same crisp comic-ink outline and warm golden-hour digital-painted style, showing a wide contemporary 2026 downtown Cairo street plaza next to a Cairo Metro station. A wide, clean, completely empty asphalt road intersection runs diagonally from bottom-left to top-right, leading directly into a modern hospital entrance gate with a glowing bright green 'H' sign at the top-right edge of the road. Along the outer top-left sidewalk sits a modern Cairo Metro stairway entrance with a red-and-blue 'M' metro sign, concrete sidewalk bollards, a modern newsstand kiosk, contemporary Egyptian storefronts with clean Arabic signs, and apartment facades with split AC units. The central asphalt road surface is 100% clear and empty of vehicles. Warm top-left golden sunlight, 9:16 portrait framing with clear top and bottom UI safe margins.

### Scene 3: Nile Corniche Riverside Boulevard (Levels 41–60 — Medium-Hard)
**Filename:** `bg_03_nile_corniche.png` (`1080×1920`, `9:16`)  
**Stitch Prompt:**
> High-angle 35-degree isometric diorama mobile game background illustration in crisp comic-ink outline and warm golden-hour digital-painted style, depicting a wide contemporary 2026 Cairo Nile Corniche riverside avenue. A wide, open, completely empty modern asphalt avenue runs diagonally from bottom-left to top-right, ending at a modern hospital gate with a glowing green 'H' sign at the top-right edge of the road. Along the outer top-left sidewalk runs a stone riverside promenade railing with palm trees, modern streetlamps, and a glimpse of the sparkling Nile River; along the outer bottom-right sidewalk are modern glass-and-stone Cairo buildings, a juice stand, and yellow-and-black painted curbs. The central asphalt intersection is completely empty of cars. Warm top-left golden sunlight, 9:16 mobile portrait framing with clear top and bottom UI margins.

### Scene 4: Busy Shaabi Market Street (Levels 61–80 — Hard)
**Filename:** `bg_04_market_street.png` (`1080×1920`, `9:16`)  
**Stitch Prompt:**
> High-angle 35-degree isometric diorama mobile game background illustration in crisp comic-ink outline and warm golden-hour digital-painted style, depicting a wide contemporary 2026 Egyptian neighborhood market street. A wide, unobstructed, empty modern asphalt street runs diagonally from bottom-left to top-right, leading directly to a hospital entrance gate with a glowing green 'H' sign at the top-right edge of the road. Kept strictly along the outer sidewalks are colorful shop awnings, wooden crates of fruit and vegetables, modern bakery and pharmacy storefronts with Arabic signage, plastic café tables, and apartment balconies above with split AC units. The central asphalt roadway is 100% clear and empty of vehicles. Warm top-left golden sunlight, 9:16 portrait composition with clear top and bottom UI safe zones.

### Scene 5: Heliopolis / Nasr City Flyover Avenue (Levels 81–100 — Expert)
**Filename:** `bg_05_flyover_avenue.png` (`1080×1920`, `9:16`)  
**Stitch Prompt:**
> High-angle 35-degree isometric diorama mobile game background illustration in crisp comic-ink outline and warm golden-hour digital-painted style, depicting a wide contemporary 2026 Heliopolis / Nasr City Cairo avenue beside a modern concrete flyover bridge pillar on the outer corner. A wide, clean, completely empty asphalt intersection runs diagonally from bottom-left to top-right, ending at a hospital emergency gate with a glowing green 'H' sign at the top-right edge of the road. Outer sidewalks feature palm planters, modern Egyptian apartment buildings, a modern coffee kiosk, traffic signal poles, and white-and-black painted curbs. The central asphalt intersection is 100% clear of vehicles. Warm top-left golden sunlight, 9:16 portrait composition with clear top and bottom UI safe zones.

### Scene 6: Night / Sunset Rush-Hour Boulevard (Levels 101+ — Master)
**Filename:** `bg_06_sunset_boulevard.png` (`1080×1920`, `9:16`)  
**Stitch Prompt:**
> High-angle 35-degree isometric diorama mobile game background illustration in crisp comic-ink outline and warm twilight-sunset digital-painted style, depicting a wide contemporary 2026 Cairo boulevard at dusk with warm glowing streetlamps and illuminated shopfronts. A wide, clean, completely empty asphalt intersection runs diagonally from bottom-left to top-right, leading to a glowing bright green 'H' hospital gate at the top-right edge of the road. Outer sidewalks feature contemporary Egyptian apartment blocks with warm lit windows, split AC units, a brightly lit corner koshk, and modern street signs. The central asphalt intersection is completely empty of vehicles so sprites can be overlaid. 9:16 portrait framing with clear top and bottom UI safe zones.

---

## 4. Master Stitch Prompts — Overlay Sprites (Vehicles + Immovable Obstacles)

> **Stitch Sprite Standard:** Every sprite matches `veh_ambulance_ne.jpg`: crisp dark comic-ink contour lines, clean cel-shaded vector-like digital painting, **pure solid black (`#000000`) or pure solid white (`#FFFFFF`) background with zero drop shadow and zero asphalt**, centered with uniform padding, locked to exact `NE` (Axis A) or `SE` (Axis B) isometric angles.

### 4.1 Movable Vehicles (`movable` & `emergency`)
1. **`veh_ambulance_ne.png` (`256×256`, `emergency`, `len: 2`, Axis A / NE):** *(Already generated in `veh_ambulance_ne.jpg` — strip background cleanly using outer flood-fill).*
2. **`veh_microbus_hiace_ne.png` (`384×384`, `movable_h`, `len: 3`, Axis A / NE):**
   > Isolated single vehicle game sprite on a pure solid white (#FFFFFF) background with no ground shadow and no road texture, high-angle 35-degree isometric view facing diagonally top-right (North-East), matching crisp dark comic-ink outlines and warm cel-shaded digital painting style. Contemporary 2026 Egyptian white Toyota HiAce passenger microbus with turquoise-teal Cairo stripes, decorative folk decals on the rear window, small Arabic route text 'القاهرة', modern Egyptian license plate, and a metal roof rack carrying rolled carpets and strapped luggage. Centered with clean padding.
3. **`veh_microbus_orange_se.png` (`384×384`, `movable_v`, `len: 3`, Axis B / SE):**
   > Isolated single vehicle game sprite on a pure solid white (#FFFFFF) background with no ground shadow and no road texture, high-angle 35-degree isometric view facing diagonally bottom-right (South-East), matching crisp dark comic-ink outlines and warm cel-shaded digital painting style. Contemporary 2026 Egyptian white Toyota HiAce passenger microbus with bright orange-and-gold stripes, tinted sliding windows, and a metal roof rack with a spare tire and tied box. Centered with clean padding.
4. **`veh_white_taxi_ne.png` (`256×256`, `movable_h`, `len: 2`, Axis A / NE):**
   > Isolated single vehicle game sprite on a pure solid white (#FFFFFF) background with no ground shadow and no road texture, high-angle 35-degree isometric view facing diagonally top-right (North-East), matching crisp dark comic-ink outlines and warm cel-shaded digital painting style. Contemporary 2026 Egyptian White Cairo Taxi sedan (modern Hyundai Verna / Nissan Sunny style), white body with black-and-white checkered side stripe, yellow 'TAXI' roof sign, and modern Egyptian license plate. Centered with clean padding.
5. **`veh_bw_taxi_se.png` (`256×256`, `movable_v`, `len: 2`, Axis B / SE):**
   > Isolated single vehicle game sprite on a pure solid white (#FFFFFF) background with no ground shadow and no road texture, high-angle 35-degree isometric view facing diagonally bottom-right (South-East), matching crisp dark comic-ink outlines and warm cel-shaded digital painting style. Contemporary 2026 Egyptian two-tone black-and-white city taxi sedan (black lower body, white roof and upper doors), yellow taxi roof light, small roof luggage rack, and modern Egyptian license plate. Centered with clean padding.
6. **`veh_hatchback_blue_ne.png` (`256×256`, `movable_h`, `len: 2`, Axis A / NE):**
   > Isolated single vehicle game sprite on a pure solid white (#FFFFFF) background with no ground shadow and no road texture, high-angle 35-degree isometric view facing diagonally top-right (North-East), matching crisp dark comic-ink outlines and warm cel-shaded digital painting style. Contemporary 2026 metallic sky-blue 4-door compact passenger hatchback car driven in Cairo, alloy wheels, tinted rear glass, and modern Egyptian license plate. Centered with clean padding.
7. **`veh_suv_silver_se.png` (`256×256`, `movable_v`, `len: 2`, Axis B / SE):**
   > Isolated single vehicle game sprite on a pure solid white (#FFFFFF) background with no ground shadow and no road texture, high-angle 35-degree isometric view facing diagonally bottom-right (South-East), matching crisp dark comic-ink outlines and warm cel-shaded digital painting style. Contemporary 2026 silver-grey urban crossover SUV seen in Cairo, roof rails, LED headlights, and modern Egyptian license plate. Centered with clean padding.
8. **`veh_delivery_truck_se.png` (`384×384`, `movable_v`, `len: 3`, Axis B / SE):**
   > Isolated single vehicle game sprite on a pure solid white (#FFFFFF) background with no ground shadow and no road texture, high-angle 35-degree isometric view facing diagonally bottom-right (South-East), matching crisp dark comic-ink outlines and warm cel-shaded digital painting style. Contemporary 2026 white-and-yellow Egyptian light commercial box truck (Isuzu / Chevrolet style) with colorful Arabic grocery graphics on the cargo box and modern Egyptian commercial license plate. Centered with clean padding.

### 4.2 Immovable Grid Obstacles (`static_blocker` — Player Cannot Move)
9. **`obs_barrier_single.png` (`128×128`, `static_blocker`, `len: 1`, `1×1` cell):**
   > Isolated single street obstacle game sprite on a pure solid white (#FFFFFF) background with no ground shadow and no road texture, high-angle 35-degree isometric view, matching crisp dark comic-ink outlines and warm cel-shaded digital painting style. A heavy red-and-white striped concrete Jersey traffic barrier block paired with two orange-and-white reflective roadwork traffic cones and a small yellow flashing caution beacon on top. Centered with clean padding.
10. **`obs_roadwork_trench_ne.png` (`256×256`, `static_blocker`, `len: 2`, Axis A / NE):**
    > Isolated single street obstacle game sprite on a pure solid white (#FFFFFF) background with no ground shadow and no road texture, high-angle 35-degree isometric view aligned diagonally top-right (North-East), matching crisp dark comic-ink outlines and warm cel-shaded digital painting style. A compact municipal street utility repair zone fenced by orange-and-white metal safety barricades, an open utility manhole cover, yellow caution tape, and stacked orange traffic cones. Centered with clean padding.
11. **`obs_broken_truck_se.png` (`384×384`, `static_blocker`, `len: 3`, Axis B / SE):**
    > Isolated single vehicle obstacle game sprite on a pure solid white (#FFFFFF) background with no ground shadow and no road texture, high-angle 35-degree isometric view facing diagonally bottom-right (South-East), matching crisp dark comic-ink outlines and warm cel-shaded digital painting style. A stalled contemporary Egyptian heavy flatbed utility truck with its hood slightly popped open, a small wisp of white radiator steam, a red reflective emergency warning triangle placed beside its bumper, and wheel chocks under the tires indicating it cannot be moved. Centered with clean padding.
12. **`obs_police_checkpoint_se.png` (`256×256`, `static_blocker`, `len: 2`, Axis B / SE):**
    > Isolated single street obstacle game sprite on a pure solid white (#FFFFFF) background with no ground shadow and no road texture, high-angle 35-degree isometric view aligned diagonally bottom-right (South-East), matching crisp dark comic-ink outlines and warm cel-shaded digital painting style. A modern Egyptian traffic police metal security barricade gate painted blue-and-white with reflective yellow stripes and traffic cones blocking a 2-cell lane. Centered with clean padding.

### 4.3 Conditional Obstacles (`conditional_blocker` — Unlocks When Adjacent Trigger Cell Clears)
13. **`obs_foul_cart_se.png` (`256×256`, `conditional_blocker`, `len: 2`, Axis B / SE):**
    > Isolated single street-cart game sprite on a pure solid white (#FFFFFF) background with no ground shadow and no road texture, high-angle 35-degree isometric view facing diagonally bottom-right (South-East), matching crisp dark comic-ink outlines and warm cel-shaded digital painting style. A contemporary Egyptian wooden and hammered-brass street Foul (fava bean) pushcart with spoked wheels, a steaming copper pot (idra), pickled-lemon jars, and a cheerful vendor standing by the handle. Centered with clean padding.
14. **`obs_tuktuk_ne.png` (`256×256`, `conditional_blocker`, `len: 2`, Axis A / NE):**
    > Isolated single vehicle game sprite on a pure solid white (#FFFFFF) background with no ground shadow and no road texture, high-angle 35-degree isometric view facing diagonally top-right (North-East), matching crisp dark comic-ink outlines and warm cel-shaded digital painting style. Contemporary 2026 Egyptian black-and-yellow 3-wheeled Tuk-Tuk auto-rickshaw with colorful decorative trim and mudflaps. Centered with clean padding.

---

## 5. Procedural Infinite-Level Generator & Difficulty Scaling Engine

Instead of hand-coding only 15 static JSON files, **Google AI Studio** implements a **Deterministic Reverse-Walk Level Generator (`LevelGenerator.ts`)** paired with the **BFS Shortest-Path Solver (`BfsSolver.ts`)**. Because every level is generated from a seeded PRNG (`seed = levelNumber`), Level `42` is identical for every player worldwide, mathematically 100% solvable, and infinitely scalable!

### 5.1 Reverse-Walk Procedural Generation Algorithm (`src/engine/LevelGenerator.ts`)
1. **Select Region Theme:** Map `levelNumber` to one of the 6 Stitch backgrounds (`regionIndex = Math.floor((levelNumber - 1) / 20) % 6`).
2. **Place Hero Ambulance:** Place `veh_ambulance_ne` (`len: 2`) on `row = 2` at `col = 0` (or `col = 1` on Easy levels), targeting `exitGate` at `(row: 2, col: 4)`.
3. **Place Immovable Obstacles (`static_blocker`):**
   - Pick `staticCount` based on the difficulty tier (`0` to `4` cells), strictly **never** placing a `static_blocker` on `row = 2` (so the Ambulance's exit lane is never permanently bricked) and ensuring every movable vehicle still has at least 1 valid slide degree of freedom.
4. **Populate Movable Vehicles (`movable_h`, `movable_v`) & Conditional Blockers (`conditional_blocker`):**
   - Iteratively place `len: 2` and `len: 3` vehicles onto unoccupied cells along valid axes (`Axis A` for horizontal, `Axis B` for vertical), ensuring at least 2 vertical vehicles intersect `row = 2` to block the Ambulance.
5. **Run BFS Solver Verification (`solveBoard(board)`):**
   - Compute exact shortest solution path `solutionMoves[]`.
   - Reject and re-roll seed if:
     - `solutionMoves` is `null` (unsolvable), OR
     - `solutionMoves.length < minParMovesForTier` (too trivial), OR
     - `solutionMoves.length > maxParMovesForTier` (too punishing for that level band).
   - Set `parMoves = solutionMoves.length` and store `solutionMoves` in memory to power the **3-Tier Hint System** instantaneously!

### 5.2 100+ Level Progression & Difficulty Curve Table
| Level Band | Region Background | Movable Vehicles | Immovable Obstacles (`static_blocker`) | Conditional Obstacles | Target `parMoves` | Difficulty Tier |
|---|---|---|---|---|---|---|
| **Levels 1–10** | `bg_01_hospital_avenue` | 3–5 (`len 2`) | **0–1** (`obs_barrier_single` on corner) | 0 | **3–5 moves** | **Easy** (Onboarding & basic 2-step unblocking) |
| **Levels 11–20** | `bg_01_hospital_avenue` | 5–6 (`len 2–3`) | **1–2** (`obs_barrier_single`) | 0–1 (`obs_tuktuk_ne`) | **5–7 moves** | **Easy+** (Introducing 3-cell HiAce microbuses) |
| **Levels 21–40** | `bg_02_metro_square` | 6–7 (`len 2–3`) | **2** (`obs_roadwork_trench_ne`) | 1 (`obs_foul_cart_se`) | **7–10 moves** | **Medium** (Multi-lane dependencies + Foul Cart) |
| **Levels 41–60** | `bg_03_nile_corniche` | 7–8 (`len 2–3`) | **2–3** (`obs_police_checkpoint_se`) | 1 | **10–13 moves** | **Medium-Hard** (Backward ambulance maneuvering) |
| **Levels 61–80** | `bg_04_market_street` | 8–9 (`len 2–3`) | **3** (`obs_broken_truck_se`) | 1–2 (`Foul` + `Tuk-Tuk`) | **13–16 moves** | **Hard** (Tight 6×6 market bottlenecks) |
| **Levels 81–100+** | `bg_05_flyover_avenue` & `bg_06_sunset_boulevard` | 9–11 (`len 2–3`) | **3–4** (Mixed roadblocks) | 2 | **16–22+ moves** | **Expert / Master** (Deep multi-chain Rush Hour grids) |

---

## 6. AI Studio Implementation Specification (Copy-Paste Agent Prompt)

Paste this master prompt into **Google AI Studio** once your Stitch backgrounds and cleaned transparent sprites are placed in `public/assets/`:

```text
Build the complete playable Android-ready React + TypeScript game "Agala Qoddam (عجلة قدام)" using our 6 isometric Egyptian street backgrounds (`public/assets/backgrounds/bg_01_*.png` to `bg_06_*.png`) and transparent isometric vehicle/obstacle sprites (`public/assets/sprites/*.png`).

### 1. Hidden 6x6 Isometric Grid & Visual Composition
- Lock the viewport into a centered portrait mobile container (`max-width: 480px`, `aspect-ratio: 9 / 16`) wrapped in `env(safe-area-inset-top/bottom)`.
- Project a hidden 6x6 isometric grid (`row: 0..5`, `col: 0..5`) onto the clear central asphalt intersection of each background so `row = 2, col = 5` aligns directly with the glowing green 'H' Hospital Exit Gate at the top-right of the road.
- Render a dynamic, soft CSS/Canvas isometric drop shadow (`rgba(20,18,15,0.35)`) beneath every sprite, and sort sprite z-index dynamically on every frame using Painter's Algorithm: `zIndex = 20 + Math.round(vehicle.row + vehicle.col)`.

### 2. Movable Vehicles vs. Immovable Obstacles
- Support four entity behaviors:
  1. `emergency` (`veh_ambulance_ne`, len 2): Slides along `row = 2`; reaching `col = 4` triggers Level Complete.
  2. `movable_h` (len 2–3) & `movable_v` (len 2–3): Player drags smoothly along their 1D axis (`col` for horizontal NE/SW, `row` for vertical NW/SE), snapping cleanly to valid integer grid cells on release.
  3. `static_blocker` (`obs_barrier_single`, `obs_roadwork_trench_ne`, `obs_broken_truck_se`, `obs_police_checkpoint_se`): **Completely immovable** permanent roadblocks on the grid. Attempting to touch/drag them plays a subtle shake (`±3px`) and displays a small lock/barrier icon so the player immediately understands they must route around them.
  4. `conditional_blocker` (`obs_foul_cart_se`, `obs_tuktuk_ne`): Immovable until its designated adjacent `triggerCell` becomes empty, at which point it unlocks with a chime and becomes movable.

### 3. Seeded Procedural Level Generator + BFS Solver (100+ Levels)
- Implement `LevelGenerator.ts` + `BfsSolver.ts` so every level (`Level 1` through `Level 150+`) is generated deterministically from `seed = levelNumber`, verified 100% solvable by BFS, and calibrated to the progressive difficulty curve (Easy 3–5 moves → Medium 7–10 moves → Hard 13–16 moves → Expert 16–22+ moves, increasing movable vehicles and `static_blocker` obstacles).
- Include a 1-click **Sprite Background Cleaner** dev utility (outer-border flood-fill white removal) so white-backed Stitch PNGs can be converted and saved as clean transparent assets.
- Wire free unlimited **Undo** (up to 100 moves), **Restart**, 3-tier BFS-powered **Hints**, 3-star scoring (`<= parMoves`), Arabic RTL UI (`تلميح`, `تراجع`, `إعادة`, `ابدأ اللعب`), local JSON persistence, and `AdManager.ts` with Google Test Ad Unit IDs (`ca-app-pub-3940256099942544/5224354917`).
```
