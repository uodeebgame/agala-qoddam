# Agala Qoddam (عجلة قدام) — Stitch Asset Generation & AI Studio Gameplay Blueprint

**Studio:** Egyphs Entertainment  
**Product:** Agala Qoddam (`com.egyphs.agala`)  
**Target Tools:** Google Stitch (Asset Generation) → Google AI Studio (React + Vite + TypeScript Gameplay Engine) → Capacitor Android  
**Visual Style Lock:** Warm Illustrated Isometric Diorama / Stylized 2.5D Comic Line-Art & Soft-Shaded Digital Painting  

---

## 1. Visual Style Lock & Art Direction Bible (Derived from Reference Assets)

To ensure every background scene and every transparent vehicle sprite generated in **Stitch** snaps together seamlessly inside **Google AI Studio**, all prompts strictly enforce the exact visual grammar established in the reference mockups (`screen.png` and `screen (1).png`):

### 1.1 Exact Drawing Style Signature
- **Perspective & Camera Angle:** High-angle **30°–35° Isometric / Trimetric Diorama view** looking down diagonally at a contemporary Egyptian neighborhood street grid. The primary street runs diagonally from **Bottom-Left (SW) to Top-Right (NE)**, intersected by a perpendicular cross-street running **Top-Left (NW) to Bottom-Right (SE)**.
- **Linework & Rendering:** Crisp, dark-charcoal/ink outer contour lines (`1.5px–2px` clean comic/illustrative ink outlines) paired with **soft, warm digital gouache/cel-painted shading**, subtle weathered surface textures (light dust on tires, minor bumper scuffs, sun-warmed asphalt), and zero photorealistic noise.
- **Lighting & Ground Shadows:** Warm late-afternoon golden-hour sunlight coming from the **Top-Left**, casting **soft, diffused, semi-transparent charcoal-brown ambient occlusion and directional drop shadows** diagonally toward the **Bottom-Right** (`45°` offset) beneath every vehicle and street prop.
- **Contemporary Egypt Setting (Strictly Modern 2020s—Zero Historical/Vintage Cars):**
  - *Architecture:* Modern Cairo/Alexandria residential apartment blocks (4–6 stories) with wrought-iron balconies, split AC outdoor units, satellite dishes, laundry lines, ground-floor corner kiosks (*Koshk*), plastic café chairs (*Ahwa*), blue-and-white street signs, and modern asphalt road markings.
  - *Vehicles:* Strictly current Egyptian street vehicles (2015–2026 models)—**never** vintage 1960s VW buses or classic cars. Includes modern white Toyota HiAce microbuses with turquoise/green Cairo stripes and roof racks, modern white/black Cairo taxis (Hyundai Verna / Nissan Sunny / BYD) with yellow taxi roof signs, modern Mercedes/Fiat Ducato Egyptian ambulances, modern passenger hatchbacks/sedans, modern 3-wheel Bajaj-style Tuk-Tuks, and wooden/brass street *Foul* carts.

---

## 2. Coordinate System, Grid Geometry & Overlay Alignment Rules

To make Stitch-generated transparent PNG sprites fit directly over the background scene in Google AI Studio without manual distortion or floating artifacts:

### 2.1 Isometric Grid Math (6×6 Board)
- **Canvas Aspect Ratio:** `9:16` Portrait (`1080 × 1920 px` logical stage; game board occupies the central `1080 × 1160 px` safe zone between the top HUD header and bottom control dock).
- **Grid Dimensions:** `6 rows × 6 columns` (`36` cells) projected onto the street asphalt in isometric perspective:
  - **Axis A (Lane Direction — SW to NE, `angle: -30°` screen tilt):** Vehicles on this axis face either **NE (toward Hospital Gate at Top-Right)** or **SW (toward Bottom-Left)**.
  - **Axis B (Cross-Street Direction — NW to SE, `angle: +30°` screen tilt):** Vehicles on this axis face either **SE (Bottom-Right)** or **NW (Top-Left)**.
- **Tile & Sprite Proportions:**
  - `1×1` Grid Cell Footprint = `128 × 74 px` isometric diamond.
  - **2-Cell Vehicle (`length: 2`):** Rendered on a `256 × 256 px` transparent PNG canvas, centered on its isometric ground shadow, facing exact **NE (`-30°`)** or **SE (`+30°`)**.
  - **3-Cell Vehicle (`length: 3`):** Rendered on a `384 × 384 px` transparent PNG canvas, centered on its isometric ground shadow, facing exact **NE (`-30°`)** or **SE (`+30°`)**.

### 2.2 Alpha Transparency & Shadow Blending Rules for Stitch
1. Every vehicle prompt specifies an **isolated subject on a pure solid white (`#FFFFFF`) background with a soft contact shadow underneath**, ready for 1-click background removal / alpha-channel extraction (`background: transparent`) while preserving the soft contact shadow (`rgba(30, 25, 20, 0.35)`).
2. **No Baked-In Street Lines:** Vehicle sprites must **not** include asphalt, crosswalk stripes, or curbs beneath their tires—only the vehicle body, roof cargo, and soft contact shadow.
3. **Direction Locking:** Every sprite is generated in the exact isometric heading required by its movement axis (`NE` for Axis A vehicles, `SE` for Axis B vehicles) so sprites never need runtime CSS `scaleX(-1)` flipping (which would break asymmetric details like steering wheels, sliding doors, and shadow angles).

---

## 3. Master Stitch Prompts — Background Scenes (5 Regions / 15 Levels)

> **Usage Note:** Generate each background scene **empty of movable vehicles** (only parked sidewalk props, buildings, road grid lines, and the glowing Hospital Exit Gate) so Google AI Studio can render and animate the transparent vehicle sprites dynamically on top.

### Scene 1: Hospital Entrance Street (Levels 1–3 — Tutorial & Core)
**Asset Filename:** `bg_region1_hospital_street.png` (`9:16` Portrait, `1080×1920`)  
**Stitch Prompt:**
> High-angle 35-degree isometric diorama game background illustration in a warm, crisp comic-ink outline and soft digital-painted style, depicting a contemporary 2026 Cairo neighborhood street outside a modern hospital entrance. A wide two-lane modern asphalt street runs diagonally from bottom-left to top-right, intersected by a narrower cross-street from top-left to bottom-right. Faint, clean painted white grid guidelines (6x6 isometric grid tiles) are subtly marked on the sunlit asphalt. At the top-right end of the main diagonal avenue stands a modern hospital wrought-iron entrance gate topped with a glowing bright green circular 'H' hospital sign and a glowing green directional arrow sign pointing into the gate. Along the left and right sidewalks are contemporary 5-story Cairo brick-and-plaster apartment buildings with wrought-iron balconies, modern split air-conditioner units, satellite dishes, colorful ground-floor corner kiosks (koshk) with snack racks, plastic ahwa café chairs, and modern blue-and-white Arabic street signs. The road surface itself is completely clear and empty of cars so movable vehicles can be placed on top. Warm late-afternoon golden-hour sunlight from the top-left casts soft diagonal shadows toward the bottom-right. Clean editorial game art, mobile portrait 9:16 framing, top 15% sky/roofline margin and bottom 22% warm sandstone pavement margin clear for UI HUD.

### Scene 2: Ramses / Downtown Metro Square Intersection (Levels 4–6)
**Asset Filename:** `bg_region2_metro_square.png` (`9:16` Portrait, `1080×1920`)  
**Stitch Prompt:**
> High-angle 35-degree isometric diorama game background illustration in the exact same crisp comic-ink outline and warm golden-hour digital-painted style, showing a busy contemporary 2026 downtown Cairo street intersection near a Cairo Metro station entrance. A wide diagonal asphalt road runs from bottom-left to top-right with subtle painted 6x6 isometric grid markings on the road surface, leading to a glowing green 'H' hospital emergency lane gate at the top-right corner. On the top-left sidewalk sits a modern Cairo Metro station stairway entrance with a red-and-blue 'M' metro sign, concrete bollards, a modern metal newsstand kiosk, contemporary Egyptian storefronts with illuminated Arabic shop signs, street lamps, and modern apartment facades with split AC units and balconies. The asphalt roadway is completely empty of vehicles. Warm golden sunlight from the top-left casts soft diagonal shadows toward the bottom-right, mobile portrait 9:16 composition with clear top and bottom UI safe zones.

### Scene 3: Nile Corniche & Bridge Ramp (Levels 7–9)
**Asset Filename:** `bg_region3_nile_corniche.png` (`9:16` Portrait, `1080×1920`)  
**Stitch Prompt:**
> High-angle 35-degree isometric diorama game background illustration in crisp comic-ink outline and warm golden-hour digital-painted style, depicting a contemporary 2026 Cairo Nile Corniche riverside avenue. A diagonal multi-lane modern asphalt boulevard runs from bottom-left to top-right with subtle 6x6 isometric grid markings on the pavement, ending at a glowing green 'H' hospital access gate at the top-right. Along the top-left edge runs a stone riverside promenade railing overlooking the Nile River with palm trees and modern streetlamps; along the bottom-right sidewalk are contemporary glass-and-stone Cairo buildings, a modern juice stand, and yellow-and-black painted street curbs. The entire asphalt road grid is completely empty of cars. Warm late-afternoon sunlight from the top-left casts soft shadows toward the bottom-right, 9:16 portrait mobile game framing.

### Scene 4: Busy Shaabi Market Street (Levels 10–12)
**Asset Filename:** `bg_region4_market_street.png` (`9:16` Portrait, `1080×1920`)  
**Stitch Prompt:**
> High-angle 35-degree isometric diorama game background illustration in crisp comic-ink outline and warm golden-hour digital-painted style, depicting a vibrant contemporary 2026 Egyptian neighborhood market street (Souq). A diagonal paved asphalt street runs from bottom-left to top-right with subtle painted 6x6 isometric grid markings, leading to a glowing green 'H' hospital gate at the top-right. Both sidewalks are lined with colorful fabric awnings, wooden crates of fresh fruit and vegetables, modern bakery and pharmacy storefronts with clean Arabic signage, plastic café tables, and modern apartment balconies above with split AC units and satellite dishes. The central asphalt roadway is completely empty of vehicles so sprites can be overlaid. Warm top-left golden sunlight casting soft bottom-right shadows, 9:16 mobile portrait framing.

### Scene 5: Heliopolis / Nasr City Flyover Junction (Levels 13–15)
**Asset Filename:** `bg_region5_flyover_junction.png` (`9:16` Portrait, `1080×1920`)  
**Stitch Prompt:**
> High-angle 35-degree isometric diorama game background illustration in crisp comic-ink outline and warm golden-hour digital-painted style, depicting a contemporary 2026 Heliopolis / Nasr City Cairo avenue beneath a modern concrete flyover bridge pillar. A wide diagonal asphalt intersection runs from bottom-left to top-right with subtle 6x6 isometric grid lines painted on the asphalt, leading directly into a glowing green 'H' hospital emergency entrance at the top-right. Sidewalks feature modern palm planters, contemporary Egyptian apartment blocks, a modern coffee kiosk, traffic light poles, and white-and-black painted curbs. The asphalt road grid is completely clear of vehicles. Warm golden sunlight from top-left casting soft shadows to bottom-right, 9:16 mobile portrait composition.

---

## 4. Master Stitch Prompts — Transparent Overlay Vehicles & Obstacles

> **Technical Prompting Standard:** Every asset below matches `screen (1).png`: crisp dark comic-ink contour outlines, warm cel-shaded digital painting, authentic 2026 Egyptian vehicle models, isolated on a clean `#FFFFFF` background with a soft diffused bottom-right ground shadow, **zero asphalt/ground texture**, and exact isometric orientation (`NE` or `SE`).

### 4.1 Hero Vehicle: Modern Egyptian Ambulance (`emergency`, Length: 2)
- **Asset Filename:** `veh_ambulance_ne.png` (`256×256`, `axis: horizontal / NE`, `length: 2`)
- **Stitch Prompt:**
  > Single isolated vehicle game sprite on a pure solid white (#FFFFFF) background, high-angle 35-degree isometric view facing diagonally top-right (North-East), matching crisp comic-ink outlines and warm cel-shaded digital painting style. A modern contemporary Egyptian emergency ambulance van (Mercedes Sprinter / Fiat Ducato style), glossy white body with bright red reflective emergency stripes, green medical crescent/cross emblem on the side, clear Arabic text 'إسعاف' on the side panel, glowing blue-and-red LED roof lightbar, and modern Egyptian license plate. Soft diffused grey-brown drop shadow directly beneath the tires toward the bottom-right. No road, no asphalt, no background scenery, centered with clean padding.

### 4.2 Microbus — Cairo White & Turquoise HiAce (`horizontal`, Length: 3)
- **Asset Filename:** `veh_microbus_ne.png` (`384×384`, `axis: horizontal / NE`, `length: 3`)
- **Stitch Prompt:**
  > Single isolated vehicle game sprite on a pure solid white (#FFFFFF) background, high-angle 35-degree isometric view facing diagonally top-right (North-East), matching crisp comic-ink outlines and warm cel-shaded digital painting style. A contemporary modern Egyptian white Toyota HiAce passenger microbus with turquoise-teal Cairo Governorate side stripes, decorative colorful folk stickers on the rear window, small Arabic route text 'القاهرة' on the side, modern Egyptian white-and-orange license plate, and a metal roof rack carrying tied rolled carpets and luggage bags. Soft diffused drop shadow directly under the wheels toward the bottom-right. No road or ground texture, isolated centered sprite.

### 4.3 Microbus — Giza / Greater Cairo White & Orange Stripe (`vertical`, Length: 3)
- **Asset Filename:** `veh_microbus_se.png` (`384×384`, `axis: vertical / SE`, `length: 3`)
- **Stitch Prompt:**
  > Single isolated vehicle game sprite on a pure solid white (#FFFFFF) background, high-angle 35-degree isometric view facing diagonally bottom-right (South-East), matching crisp comic-ink outlines and warm cel-shaded digital painting style. A contemporary modern Egyptian white Toyota HiAce microbus with vibrant orange-and-gold side stripes, tinted sliding passenger windows, small Arabic calligraphy decal on the rear glass, and a metal roof rack with a spare tire and strapped parcel. Soft diffused contact shadow directly under the tires toward the bottom-right. Pure white background, no road surface.

### 4.4 White Cairo Taxi — Modern Sedan (`horizontal`, Length: 2)
- **Asset Filename:** `veh_white_taxi_ne.png` (`256×256`, `axis: horizontal / NE`, `length: 2`)
- **Stitch Prompt:**
  > Single isolated vehicle game sprite on a pure solid white (#FFFFFF) background, high-angle 35-degree isometric view facing diagonally top-right (North-East), matching crisp comic-ink outlines and warm cel-shaded digital painting style. A contemporary modern Egyptian White Cairo Taxi sedan (modern Hyundai Verna / Nissan Sunny style), clean white body with black-and-white checkered side stripe decal, glowing yellow 'TAXI' roof sign, modern Egyptian license plate, and subtle street dust on the tires. Soft diffused contact shadow directly under the car toward the bottom-right. Pure white background, no asphalt.

### 4.5 Black-and-White Classic-Livery Modern Taxi (`vertical`, Length: 2)
- **Asset Filename:** `veh_bw_taxi_se.png` (`256×256`, `axis: vertical / SE`, `length: 2`)
- **Stitch Prompt:**
  > Single isolated vehicle game sprite on a pure solid white (#FFFFFF) background, high-angle 35-degree isometric view facing diagonally bottom-right (South-East), matching crisp comic-ink outlines and warm cel-shaded digital painting style. A contemporary Egyptian two-tone black-and-white city taxi sedan (modern compact sedan with black lower body, white upper cabin and doors), yellow roof taxi light, metal roof luggage rack, and modern Egyptian license plate. Soft diffused drop shadow directly underneath toward the bottom-right. Pure white background, no road.

### 4.6 Private Compact Hatchback — Axis A (`horizontal`, Length: 2)
- **Asset Filename:** `veh_hatchback_blue_ne.png` (`256×256`, `axis: horizontal / NE`, `length: 2`)
- **Stitch Prompt:**
  > Single isolated vehicle game sprite on a pure solid white (#FFFFFF) background, high-angle 35-degree isometric view facing diagonally top-right (North-East), matching crisp comic-ink outlines and warm cel-shaded digital painting style. A modern contemporary metallic sky-blue 4-door compact passenger hatchback car (2024 model style) commonly driven in Cairo, clean alloy wheels, tinted rear windows, and modern Egyptian blue-and-white private license plate. Soft diffused drop shadow directly under the wheels toward the bottom-right. Pure white background, no ground texture.

### 4.7 Private SUV / Crossover — Axis B (`vertical`, Length: 2)
- **Asset Filename:** `veh_suv_silver_se.png` (`256×256`, `axis: vertical / SE`, `length: 2`)
- **Stitch Prompt:**
  > Single isolated vehicle game sprite on a pure solid white (#FFFFFF) background, high-angle 35-degree isometric view facing diagonally bottom-right (South-East), matching crisp comic-ink outlines and warm cel-shaded digital painting style. A modern contemporary silver-beige urban crossover SUV (2025 model style) seen on Egyptian streets, roof rails, modern LED headlights, and Egyptian private license plate. Soft diffused contact shadow directly under the wheels toward the bottom-right. Pure white background, no road.

### 4.8 Delivery Box Truck — Axis B (`vertical`, Length: 3)
- **Asset Filename:** `veh_delivery_truck_se.png` (`384×384`, `axis: vertical / SE`, `length: 3`)
- **Stitch Prompt:**
  > Single isolated vehicle game sprite on a pure solid white (#FFFFFF) background, high-angle 35-degree isometric view facing diagonally bottom-right (South-East), matching crisp comic-ink outlines and warm cel-shaded digital painting style. A modern contemporary white-and-yellow Egyptian commercial light delivery box truck (Isuzu / Chevrolet N-Series style) with colorful Arabic grocery/beverage branding graphics on the cargo box, side mirrors, and Egyptian commercial red-band license plate. Soft diffused contact shadow directly under the tires toward the bottom-right. Pure white background, no road.

### 4.9 Conditional Obstacle 1: Egyptian Street Foul Cart (`fixed`, Length: 2)
- **Asset Filename:** `obs_foul_cart_se.png` (`256×256`, `axis: vertical / SE`, `length: 2`)
- **Stitch Prompt:**
  > Single isolated street-cart game sprite on a pure solid white (#FFFFFF) background, high-angle 35-degree isometric view facing diagonally bottom-right (South-East), matching crisp comic-ink outlines and warm cel-shaded digital painting style. A traditional-meets-modern Egyptian wooden and brass street Foul (fava bean) pushcart with large spoked wooden wheels, a gleaming hammered copper/brass pot (idra) emitting a gentle wisp of white steam, small bowls, pickled-lemon jars, and a cheerful Egyptian vendor standing right beside the cart handle wearing a casual galabiya and cap. Soft diffused drop shadow directly underneath toward the bottom-right. Pure white background, no asphalt.

### 4.10 Conditional Obstacle 2: Modern Egyptian Tuk-Tuk (`fixed` / `horizontal`, Length: 2)
- **Asset Filename:** `obs_tuktuk_ne.png` (`256×256`, `axis: horizontal / NE`, `length: 2`)
- **Stitch Prompt:**
  > Single isolated vehicle game sprite on a pure solid white (#FFFFFF) background, high-angle 35-degree isometric view facing diagonally top-right (North-East), matching crisp comic-ink outlines and warm cel-shaded digital painting style. A contemporary 2026 Egyptian three-wheeled auto-rickshaw Tuk-Tuk with a glossy black-and-yellow canopy body, colorful decorative LED trim, mudflaps with playful geometric patterns, and front handlebar steering. Soft diffused contact shadow directly beneath the three wheels toward the bottom-right. Pure white background, no road.

---

## 5. Scene Components, Gameplay Mechanics & Movement Physics Guide

This section serves as the direct implementation specification for **Google AI Studio** (`React + TypeScript`) to assemble the layered scene and enforce puzzle rules.

### 5.1 Layered Rendering Architecture (Z-Index Stack)
1. **Layer 0 (`z-index: 0`):** Static isometric background PNG (`bg_regionX_*.png`), locked to `aspect-ratio: 9 / 16` inside a centered `max-width: 480px` container.
2. **Layer 1 (`z-index: 10`):** Interactive Isometric Grid Overlay (`6×6` invisible touch hitboxes projected via `gridToScreen(row, col)` affine transform) + subtle highlight pulse on valid target cells during drag or Tier-1/Tier-2 hints.
3. **Layer 2 (`z-index: 20 + row + col` — Painter's Algorithm Depth Sorting):**
   - **CRITICAL ISOMETRIC RULE:** Dynamically compute `zIndex = 20 + Math.round(vehicle.row + vehicle.col)` on every frame! Because the camera looks from South-West/South toward North-East, vehicles with higher `(row + col)` values sit closer to the foreground and must naturally overlap vehicles behind them without clipping roofs or shadows.
4. **Layer 3 (`z-index: 100`):** Hospital Exit Gate beacon glow + celebratory confetti/horn burst on victory.
5. **Layer 4 (`z-index: 200`):** Safe-area HUD (`Level`, `Moves`, `Restart`, `Hint`, `Undo` — all `≥ 48×48 dp` with `≥ 8 dp` spacing).

### 5.2 Affine Coordinate Projection (Grid ↔ Screen Pixels)
Use the following calibrated isometric projection constants inside `src/engine/isometricMath.ts` so every transparent PNG sprite aligns pixel-for-pixel with the painted grid lines in `bg_regionX`:

```typescript
export interface IsoConfig {
  originX: number;    // Top corner (row=0, col=0) X in normalized 1080px space (e.g., 540)
  originY: number;    // Top corner (row=0, col=0) Y in normalized 1920px space (e.g., 610)
  tileWidth: number;  // Horizontal span of 1 isometric diamond (e.g., 128)
  tileHeight: number; // Vertical span of 1 isometric diamond (e.g., 74)
}

/** Converts logical (row, col) grid anchor to screen center (x, y) */
export function gridToScreen(row: number, col: number, cfg: IsoConfig) {
  const x = cfg.originX + (col - row) * (cfg.tileWidth / 2);
  const y = cfg.originY + (col + row) * (cfg.tileHeight / 2);
  return { x, y };
}

/** Projects touch drag delta (dx, dy) onto the vehicle's constrained 1D axis */
export function projectDragToAxis(
  dx: number,
  dy: number,
  axis: 'horizontal' | 'vertical',
  cfg: IsoConfig
): number {
  // 'horizontal' = NE/SW lane (col changes); 'vertical' = NW/SE cross-street (row changes)
  const unitVec =
    axis === 'horizontal'
      ? { ux: cfg.tileWidth / 2, uy: cfg.tileHeight / 2 }   // +col direction (SE) or adjust to match painted lane
      : { ux: -cfg.tileWidth / 2, uy: cfg.tileHeight / 2 }; // +row direction (SW)
  const lenSq = unitVec.ux * unitVec.ux + unitVec.uy * unitVec.uy;
  return (dx * unitVec.ux + dy * unitVec.uy) / lenSq; // Returns fractional grid cell delta
}
```
*(Note for AI Studio Agent: Align `axis: 'horizontal'` with the main diagonal avenue leading to the Hospital Gate at `(row: 2, col: 5)` so the Ambulance travels smoothly along `row = 2` from `col = 0` to `col = 4` into the gate!)*

### 5.3 Vehicle Movement Restrictions & State Rules
| Vehicle Type (`kind`) | Allowed Axis | Length | Movement Rule & Restrictions |
|---|---|---|---|
| `emergency` (Ambulance) | Main Avenue (`row = 2`, `col` varies) | `2` cells | Slides forward/backward along `row = 2` across empty cells. Reaching `col = 4` (occupying cols `4, 5`) triggers **Level Complete**. |
| `horizontal` (Microbus / White Taxi / Hatchback) | Parallel to Main Avenue (`col` varies, `row` fixed) | `2` or `3` cells | Constrained strictly to its assigned `row`. Cannot cross occupied cells or exit `[0..5]` grid bounds. |
| `vertical` (B&W Taxi / Orange Microbus / SUV / Box Truck) | Perpendicular Cross-Street (`row` varies, `col` fixed) | `2` or `3` cells | Constrained strictly to its assigned `col`. Blocks `row = 2` until slid upward (`row` decreases) or downward (`row` increases) into free cells. |
| `fixed` (Foul Cart / Stalled Tuk-Tuk) | Assigned `axis` (`horizontal` or `vertical`) | `2` cells | **Locked** (`isLocked = true`) while its `unlockTriggerCell` is occupied by another vehicle. Displays a small golden padlock/cone badge. Once `unlockTriggerCell` becomes empty, automatically unlocks with a bell chime and can slide `1–2` cells. |

---

## 6. Campaign Map & 15-Level Progression Blueprint

The campaign flows across **5 Egyptian Districts (Regions)**, each using one of the 5 Stitch background scenes and escalating systematically in move depth (`parMoves`) and mechanic combinations:

### 6.1 World Map Structure (`RegionMapScreen`)
- Vertical illustrated route map connecting 5 stops:
  1. **Stop 1: Hospital Entrance Street** (`Levels 1–3`) — *Core Sliding & Move Order*
  2. **Stop 2: Ramses Metro Square** (`Levels 4–6`) — *Introducing the Foul Cart (`fixed`)*
  3. **Stop 3: Nile Corniche Boulevard** (`Levels 7–9`) — *3-Cell Heavy Vehicles & Multi-Chain Unblocking*
  4. **Stop 4: Busy Shaabi Market** (`Levels 10–12`) — *Dual Conditional Obstacles (`Foul Cart` + `Tuk-Tuk`)*
  5. **Stop 5: Heliopolis Flyover Junction** (`Levels 13–15`) — *Master Rush-Hour Puzzles*

### 6.2 Level-by-Level Difficulty & Data Matrix
| Level | Region Scene | Grid | `parMoves` | Difficulty | Active Vehicles & Key Mechanic |
|---|---|---|---|---|---|
| **Lvl 01** | `bg_region1_hospital_street` | `6×6` | **3** | ★☆☆☆☆ (Tutorial 1) | `veh_ambulance_ne` (`row 2, col 0`), `veh_microbus_se` (`row 1, col 2`), `veh_white_taxi_ne` (`row 4, col 2`). Slide taxi right, slide microbus down, drive ambulance to gate. |
| **Lvl 02** | `bg_region1_hospital_street` | `6×6` | **4** | ★☆☆☆☆ (Tutorial 2) | Teaches **dependency order**: `veh_bw_taxi_se` (`row 0, col 3`) blocks `veh_microbus_ne` (`row 3, col 1`), which blocks `veh_suv_silver_se` (`row 1, col 3`) in front of the ambulance. |
| **Lvl 03** | `bg_region1_hospital_street` | `6×6` | **5** | ★★☆☆☆ | Tighter 5-vehicle pocket around the hospital gate; requires reversing a horizontal hatchback (`veh_hatchback_blue_ne`) to create clearance. |
| **Lvl 04** | `bg_region2_metro_square` | `6×6` | **5** | ★★☆☆☆ (Mechanic Intro) | Introduces `obs_foul_cart_se` (`fixed`) blocking `row 2, col 3`; player must move `veh_hatchback_blue_ne` off `unlockTriggerCell (3, 4)` first. |
| **Lvl 05** | `bg_region2_metro_square` | `6×6` | **6** | ★★☆☆☆ | Combines Metro Square rush with `obs_foul_cart_se` and two 3-cell microbuses (`veh_microbus_ne`, `veh_microbus_se`). |
| **Lvl 06** | `bg_region2_metro_square` | `6×6` | **7** | ★★★☆☆ | Requires clearing the ambulance backward (`col 1 → col 0`) temporarily so a vertical delivery truck (`veh_delivery_truck_se`) can pass. |
| **Lvl 07** | `bg_region3_nile_corniche` | `6×6` | **8** | ★★★☆☆ | Heavy 3-cell corridor: two 3-cell vertical trucks (`veh_delivery_truck_se`, `veh_microbus_se`) and two 3-cell horizontal microbuses interlocking. |
| **Lvl 08** | `bg_region3_nile_corniche` | `6×6` | **9** | ★★★☆☆ | Introduces `obs_tuktuk_ne` (`fixed`) parked along the Corniche lane; requires a 3-move sequence to free its trigger cell. |
| **Lvl 09** | `bg_region3_nile_corniche` | `6×6` | **10** | ★★★☆☆ | Region 3 Boss: 8 vehicles on the 6×6 grid; rewards 3 stars for solving in `≤ 10` moves without hints. |
| **Lvl 10** | `bg_region4_market_street` | `6×6` | **10** | ★★★★☆ | Dual obstacles: both `obs_foul_cart_se` and `obs_tuktuk_ne` present; unlocking the Tuk-Tuk frees the lane to unlock the Foul Cart. |
| **Lvl 11** | `bg_region4_market_street` | `6×6` | **11** | ★★★★☆ | Narrow market bottleneck where 4 vertical 2-cell taxis (`veh_bw_taxi_se`, `veh_suv_silver_se`) must alternate shifts like a sliding gear. |
| **Lvl 12** | `bg_region4_market_street` | `6×6` | **12** | ★★★★☆ | Region 4 Boss: High-density market jam requiring disciplined Undo planning. |
| **Lvl 13** | `bg_region5_flyover_junction` | `6×6` | **12** | ★★★★★ | Flyover junction featuring 9 vehicles (`len 2` and `len 3` mix) with zero wasted edge cells. |
| **Lvl 14** | `bg_region5_flyover_junction` | `6×6` | **13** | ★★★★★ | Multi-stage cascade where the Ambulance must advance to `col 2`, wait while rear traffic shifts, then complete the run to `col 4`. |
| **Lvl 15** | `bg_region5_flyover_junction` | `6×6` | **14** | ★★★★★ (Finale) | Grand Finale puzzle combining all vehicle archetypes, dual `fixed` obstacles, and a 14-move optimal BFS solution. |

---

## 7. Ready-to-Paste Google AI Studio Agent Prompt (Full Gameplay Implementation)

Copy and paste the prompt below directly into **Google AI Studio** after uploading the Stitch PNG assets into `public/assets/`:

```text
Build the complete playable Android-ready React + TypeScript game "Agala Qoddam (عجلة قدام)" using the Stitch-generated isometric background scenes in `public/assets/backgrounds/` and transparent isometric vehicle sprites in `public/assets/vehicles/`.

### 1. Visual & Isometric Rendering Requirements
- Lock the viewport into a centered portrait mobile container (`max-width: 480px`, `aspect-ratio: 9 / 16`) wrapped in safe-area insets (`env(safe-area-inset-top/bottom)`).
- Render the selected region background (`bg_region1_hospital_street.png` through `bg_region5_flyover_junction.png`) at `z-index: 0`.
- Render all vehicles from the active `LaneLevel` JSON as transparent PNG `<img>` / `<canvas>` layers positioned via `gridToScreen(row, col)` isometric affine projection so every vehicle's wheels and soft drop shadow sit accurately inside its painted 6x6 road cells.
- Enforce Painter's Algorithm depth sorting on every render frame: `zIndex = 20 + Math.round(vehicle.row + vehicle.col)` so foreground vehicles naturally overlap background vehicles without visual clipping.

### 2. Core Puzzle Physics & Touch Controls
- Constrain each vehicle strictly to its 1D axis:
  - `emergency` (Ambulance) & `horizontal` vehicles move only along `col` (NE/SW diagonal street).
  - `vertical` vehicles move only along `row` (NW/SE diagonal cross-street).
  - `fixed` vehicles (`obs_foul_cart_se`, `obs_tuktuk_ne`) remain locked with a subtle lock badge until their `unlockTriggerCell` is empty; once empty, play a chime and allow sliding.
- Clamp pointer/touch drag distances to legal unoccupied cells and grid bounds `[0..5]`. On pointer release, snap smoothly (`120ms` ease-out) to the nearest integer cell and increment `moves` only if position changed.
- When `veh_ambulance_ne` reaches `exitGate` (`row: 2, col: 4`), trigger a victory celebration, award 1–3 stars (`<= parMoves` for 3 stars), play a short comedic horn chime, and open the Level Complete modal.

### 3. Build-Time BFS Solver, Free Undo & Hints
- Implement `BfsSolver.ts` to compute the exact shortest path from any live board state.
- Provide an unlimited free **Undo** stack (up to 100 states) and a **Restart** button (`>= 48x48 dp` touch targets with `>= 12 dp` spacing).
- Implement a 3-tier **Hint** system powered by `BfsSolver.ts`:
  - Tier 1: Pulse-highlight the optimal vehicle to move next.
  - Tier 2: Render an animated directional arrow over the target cell.
  - Tier 3: Automatically animate the optimal move.
- Include the full 15-level campaign across the 5 regions (`Levels 1–15`), Arabic RTL UI labels (`تلميح`, `تراجع`, `إعادة`, `ابدأ اللعب`) paired with spatial grid coordinates, local JSON progress saving, and `AdManager.ts` stubs with Google Test Ad Unit IDs (`ca-app-pub-3940256099942544/5224354917`).
```
