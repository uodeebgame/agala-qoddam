package com.egyphs.agalaqoddam.engine

import kotlin.random.Random

object LevelGenerator {

    val DISTRICTS: List<DistrictInfo> = listOf(
        DistrictInfo(0, "tahrir", "ميدان التحرير", "المستوى ١ – ٢٠", "img_bg_metro", 0xFF0D9488, "قلب القاهرة • نقطة الانطلاق"),
        DistrictInfo(1, "corniche", "كورنيش النيل", "المستوى ٢١ – ٤٠", "img_bg_corniche", 0xFF0284C7, "كوبري قصر النيل والممشى"),
        DistrictInfo(2, "downtown", "وسط البلد", "المستوى ٤١ – ٦٠", "img_bg_market", 0xFFD97706, "ميدان طلعت حرب والعتبة"),
        DistrictInfo(3, "remaya", "ميدان الرماية والأهرام", "المستوى ٦١ – ٨٠", "img_bg_flyover", 0xFFEA580C, "طريق الأهرامات والمحور"),
        DistrictInfo(4, "zamalek", "الزمالك", "المستوى ٨١ – ١٠٠", "img_bg_hospital", 0xFF7C3AED, "جزيرة الزمالك وكوبري ١٥ مايو"),
        DistrictInfo(5, "alexandria", "الإسكندرية - محطة الرمل", "المستوى ١٠١ – ١٢٠+", "img_bg_sunset", 0xFFDB2777, "كورنيش البحر وترام الرمل")
    )

    const val CAMPAIGN_TOTAL_LEVELS = 120
    const val LEVELS_PER_DISTRICT = 20

    fun districtForIndex(index: Int): DistrictInfo =
        DISTRICTS.getOrElse(index) { DISTRICTS.first() }

    private val winJokesAr = listOf(
        "سواق الميكروباص بيحلف إنه كان واقف دقيقتين بس يجيب طعمية.",
        "عم عبده بتاع الفول بيقولك: الشارع هو اللي اتبنى حوالين العربية!",
        "التاكسي الأبيض فتح إشارة يمين ولف شمال، بس عديت زي البطل!",
        "أول ما الطريق اتفتح، ٣ عربيات وراك ضربوا كلاكس قبل ما تتحرك!",
        "التوك توك عدى من خرم إبرة، والإسعاف وصلت في المعاد!",
        "عربية التوصيل كانت بتدور على العنوان من غير خريطة!",
        "فكّيت الزحمة أسرع من أمين شرطة في ساعة الذروة!",
        "الميكروباص نزل آخر راكب، والطريق بقى سالك ع الآخر!"
    )

    private val levelTitlesAr = listOf(
        "طريق سالك",
        "آخر راكب",
        "زحمة الصبح",
        "عربية الفول",
        "تقاطع ضيق",
        "ساعة الذروة",
        "ركنة مزدوجة",
        "إشارة مقفولة",
        "تحويلة مفاجئة",
        "مطب وسط البلد"
    )

    private val horizontalSpritesLen2 = listOf(
        "spr_veh_white_taxi_ne",
        "spr_veh_hatchback_blue_ne"
    )

    private val verticalSpritesLen2 = listOf(
        "spr_veh_bw_taxi_se",
        "spr_veh_suv_silver_se"
    )

    private val verticalSpritesLen3 = listOf(
        "spr_veh_microbus_se",
        "spr_veh_microbus_ne",
        "spr_veh_delivery_truck_se"
    )

    private val staticSpritesLen1 = listOf(
        "spr_obs_road_barrier_ne",
        "spr_obs_utility_pit"
    )

    private val staticSpritesLen2 = listOf(
        "spr_obs_police_barrier_se",
        "spr_obs_road_barrier_ne"
    )

    private val levelCache = LinkedHashMap<Int, LaneLevel>(128)

    @Synchronized
    fun getLevel(levelNumber: Int): LaneLevel {
        val safeNum = levelNumber.coerceAtLeast(1)
        levelCache[safeNum]?.let { return it }
        val built = buildLevel(safeNum)
        levelCache[safeNum] = built
        return built
    }

    private fun buildLevel(levelNumber: Int): LaneLevel {
        val districtIdx = ((levelNumber - 1) / LEVELS_PER_DISTRICT) % DISTRICTS.size
        val joke = winJokesAr[(levelNumber - 1) % winJokesAr.size]
        val title = levelTitlesAr[(levelNumber - 1) % levelTitlesAr.size]

        // Curated onboarding arc for Levels 1-4 so first-time UX is crystal clear
        val curatedEntities: List<VehicleEntity>? = when (levelNumber) {
            1 -> listOf(
                VehicleEntity("amb", VehicleKind.EMERGENCY, VehicleAxis.HORIZONTAL, 2, 2, 0, spriteKey = "spr_veh_ambulance_ne"),
                VehicleEntity("v1", VehicleKind.MOVABLE_V, VehicleAxis.VERTICAL, 2, 1, 2, spriteKey = "spr_veh_bw_taxi_se"),
                VehicleEntity("h1", VehicleKind.MOVABLE_H, VehicleAxis.HORIZONTAL, 2, 3, 2, spriteKey = "spr_veh_white_taxi_ne"),
                VehicleEntity("b1", VehicleKind.STATIC_BLOCKER, VehicleAxis.HORIZONTAL, 1, 0, 2, spriteKey = "spr_obs_road_barrier_ne")
            )
            2 -> listOf(
                VehicleEntity("amb", VehicleKind.EMERGENCY, VehicleAxis.HORIZONTAL, 2, 2, 0, spriteKey = "spr_veh_ambulance_ne"),
                VehicleEntity("v1", VehicleKind.MOVABLE_V, VehicleAxis.VERTICAL, 2, 2, 3, spriteKey = "spr_veh_suv_silver_se"),
                VehicleEntity("v2", VehicleKind.MOVABLE_V, VehicleAxis.VERTICAL, 2, 0, 3, spriteKey = "spr_veh_bw_taxi_se"),
                VehicleEntity("h1", VehicleKind.MOVABLE_H, VehicleAxis.HORIZONTAL, 2, 1, 1, spriteKey = "spr_veh_hatchback_blue_ne"),
                VehicleEntity("h2", VehicleKind.MOVABLE_H, VehicleAxis.HORIZONTAL, 2, 4, 2, spriteKey = "spr_veh_white_taxi_ne")
            )
            3 -> listOf(
                VehicleEntity("amb", VehicleKind.EMERGENCY, VehicleAxis.HORIZONTAL, 2, 2, 0, spriteKey = "spr_veh_ambulance_ne"),
                VehicleEntity("v1", VehicleKind.MOVABLE_V, VehicleAxis.VERTICAL, 3, 0, 2, spriteKey = "spr_veh_microbus_se"),
                VehicleEntity("h1", VehicleKind.MOVABLE_H, VehicleAxis.HORIZONTAL, 2, 3, 1, spriteKey = "spr_veh_hatchback_blue_ne"),
                VehicleEntity("v2", VehicleKind.MOVABLE_V, VehicleAxis.VERTICAL, 2, 1, 4, spriteKey = "spr_veh_bw_taxi_se"),
                VehicleEntity("h2", VehicleKind.MOVABLE_H, VehicleAxis.HORIZONTAL, 2, 0, 3, spriteKey = "spr_veh_white_taxi_ne"),
                VehicleEntity("b1", VehicleKind.STATIC_BLOCKER, VehicleAxis.HORIZONTAL, 1, 5, 5, spriteKey = "spr_obs_road_barrier_ne")
            )
            4 -> listOf(
                VehicleEntity("amb", VehicleKind.EMERGENCY, VehicleAxis.HORIZONTAL, 2, 2, 0, spriteKey = "spr_veh_ambulance_ne"),
                VehicleEntity("v1", VehicleKind.MOVABLE_V, VehicleAxis.VERTICAL, 2, 1, 2, spriteKey = "spr_veh_bw_taxi_se"),
                VehicleEntity("h2", VehicleKind.MOVABLE_H, VehicleAxis.HORIZONTAL, 2, 0, 1, spriteKey = "spr_veh_white_taxi_ne"),
                VehicleEntity(
                    id = "c1",
                    kind = VehicleKind.CONDITIONAL_BLOCKER,
                    axis = VehicleAxis.VERTICAL,
                    length = 2,
                    row = 1,
                    col = 4,
                    unlockTriggerCell = GridCell(3, 4),
                    spriteKey = "spr_obs_foul_cart_se"
                ),
                VehicleEntity("h1", VehicleKind.MOVABLE_H, VehicleAxis.HORIZONTAL, 2, 3, 3, spriteKey = "spr_veh_hatchback_blue_ne"),
                VehicleEntity("b1", VehicleKind.STATIC_BLOCKER, VehicleAxis.HORIZONTAL, 1, 0, 5, spriteKey = "spr_obs_utility_pit")
            )
            else -> null
        }

        if (curatedEntities != null) {
            val solution = BfsSolver.solve(curatedEntities) ?: emptyList()
            return LaneLevel(
                levelNumber = levelNumber,
                districtIndex = districtIdx,
                titleAr = title,
                entities = curatedEntities,
                parMoves = solution.size.coerceAtLeast(3),
                solutionMoves = solution,
                winJokeAr = joke,
                isTutorialSlide = levelNumber == 1,
                isTutorialConditional = levelNumber == 4
            )
        }

        // Fixed campaign curve: deterministic recipe per level, par verified offline.
        CampaignCurve.recipeFor(levelNumber)?.let { recipe ->
            val cand = generateCandidateBoard(
                rng = Random(recipe.seed),
                targetMovables = recipe.movables,
                targetStatics = recipe.statics,
                targetConditionals = recipe.conditionals,
                startAmbCol = recipe.ambStartCol
            )
            if (BoardEngine.hasValidBoundsAndNoOverlap(cand)) {
                val solution = BfsSolver.solve(cand, maxStates = 120_000)
                if (solution != null && solution.size == recipe.par) {
                    return LaneLevel(
                        levelNumber = levelNumber,
                        districtIndex = districtIdx,
                        titleAr = title,
                        entities = cand,
                        parMoves = solution.size,
                        solutionMoves = solution,
                        winJokeAr = joke
                    )
                }
            }
        }

        val (minPar, maxPar, targetMovables, targetStatics, targetConditionals) = difficultySpec(levelNumber)
        val rng = Random(levelNumber * 977_313L + 42_019L)

        var bestCandidate: Pair<List<VehicleEntity>, List<OptimalMove>>? = null
        var bestScoreDiff = Int.MAX_VALUE

        for (attempt in 0 until 75) {
            val candidate = generateCandidateBoard(
                rng = rng,
                targetMovables = targetMovables,
                targetStatics = targetStatics,
                targetConditionals = targetConditionals,
                startAmbCol = if (levelNumber <= 12 && rng.nextFloat() < 0.35f) 1 else 0
            )
            if (!BoardEngine.hasValidBoundsAndNoOverlap(candidate)) continue
            val solution = BfsSolver.solve(candidate, maxStates = 14_000) ?: continue
            val len = solution.size
            if (len in minPar..maxPar) {
                return LaneLevel(
                    levelNumber = levelNumber,
                    districtIndex = districtIdx,
                    titleAr = title,
                    entities = candidate,
                    parMoves = len,
                    solutionMoves = solution,
                    winJokeAr = joke
                )
            }
            if (len >= 3) {
                val dist = if (len < minPar) minPar - len else len - maxPar
                if (dist < bestScoreDiff) {
                    bestScoreDiff = dist
                    bestCandidate = candidate to solution
                }
            }
        }

        val fallback = bestCandidate ?: createGuaranteedFallback(levelNumber)
        return LaneLevel(
            levelNumber = levelNumber,
            districtIndex = districtIdx,
            titleAr = title,
            entities = fallback.first,
            parMoves = fallback.second.size.coerceAtLeast(3),
            solutionMoves = fallback.second,
            winJokeAr = joke
        )
    }

    private data class DifficultyBand(
        val minPar: Int,
        val maxPar: Int,
        val movableCount: Int,
        val staticCount: Int,
        val conditionalCount: Int
    )

    private fun difficultySpec(levelNumber: Int): DifficultyBand {
        return when {
            levelNumber <= 10 -> DifficultyBand(3, 5, movableCount = 5, staticCount = 1, conditionalCount = if (levelNumber >= 8) 1 else 0)
            levelNumber <= 20 -> DifficultyBand(5, 7, movableCount = 6, staticCount = 1, conditionalCount = 1)
            levelNumber <= 40 -> DifficultyBand(7, 10, movableCount = 7, staticCount = 2, conditionalCount = 1)
            levelNumber <= 60 -> DifficultyBand(9, 13, movableCount = 8, staticCount = 2, conditionalCount = 1)
            levelNumber <= 80 -> DifficultyBand(11, 16, movableCount = 9, staticCount = 3, conditionalCount = 2)
            else -> DifficultyBand(13, 22, movableCount = 10, staticCount = 3, conditionalCount = 2)
        }
    }

    private fun generateCandidateBoard(
        rng: Random,
        targetMovables: Int,
        targetStatics: Int,
        targetConditionals: Int,
        startAmbCol: Int
    ): List<VehicleEntity> {
        val grid = Array(6) { BooleanArray(6) }
        val entities = ArrayList<VehicleEntity>()

        fun canPlace(row: Int, col: Int, axis: VehicleAxis, len: Int): Boolean {
            for (i in 0 until len) {
                val r = if (axis == VehicleAxis.VERTICAL) row + i else row
                val c = if (axis == VehicleAxis.HORIZONTAL) col + i else col
                if (r !in 0..5 || c !in 0..5) return false
                if (grid[r][c]) return false
            }
            return true
        }

        fun place(entity: VehicleEntity) {
            entities.add(entity)
            for (cell in BoardEngine.occupiedCells(entity)) {
                grid[cell.row][cell.col] = true
            }
        }

        // 1. Place Hero Ambulance on row 2
        place(
            VehicleEntity(
                id = "amb",
                kind = VehicleKind.EMERGENCY,
                axis = VehicleAxis.HORIZONTAL,
                length = 2,
                row = 2,
                col = startAmbCol,
                spriteKey = "spr_veh_ambulance_ne"
            )
        )

        // 2. Ensure at least 1-2 vertical vehicles block row 2 in front of ambulance
        val blockerCols = ((startAmbCol + 2)..5).toList().shuffled(rng).take(2)
        var vIdx = 1
        for (bCol in blockerCols) {
            val len = if (rng.nextFloat() < 0.35f) 3 else 2
            val possibleRows = (0..(6 - len)).filter { r -> 2 in r until (r + len) }
            val chosenRow = possibleRows.shuffled(rng).firstOrNull { r -> canPlace(r, bCol, VehicleAxis.VERTICAL, len) }
            if (chosenRow != null) {
                val sprite = if (len == 3) {
                    verticalSpritesLen3[rng.nextInt(verticalSpritesLen3.size)]
                } else {
                    verticalSpritesLen2[rng.nextInt(verticalSpritesLen2.size)]
                }
                place(
                    VehicleEntity(
                        id = "v${vIdx++}",
                        kind = VehicleKind.MOVABLE_V,
                        axis = VehicleAxis.VERTICAL,
                        length = len,
                        row = chosenRow,
                        col = bCol,
                        spriteKey = sprite
                    )
                )
            }
        }

        // 3. Place static blockers strictly off row 2 (ambulance lane)
        var sIdx = 1
        var sTries = 0
        while (sIdx <= targetStatics && sTries < 30) {
            sTries++
            val len = if (rng.nextFloat() < 0.65f) 1 else 2
            val axis = if (len == 1 || rng.nextBoolean()) VehicleAxis.HORIZONTAL else VehicleAxis.VERTICAL
            val r = rng.nextInt(6)
            val c = rng.nextInt(6)
            if (r == 2 || (axis == VehicleAxis.VERTICAL && 2 in r until (r + len))) continue
            // Keep edge corners preferred for static blockers so central flow stays lively
            if (r in 1..4 && c in 1..4 && rng.nextFloat() < 0.7f) continue
            if (canPlace(r, c, axis, len)) {
                val sprite = when {
                    len == 1 -> staticSpritesLen1[rng.nextInt(staticSpritesLen1.size)]
                    axis == VehicleAxis.VERTICAL -> "spr_obs_police_barrier_se"
                    else -> staticSpritesLen2[rng.nextInt(staticSpritesLen2.size)]
                }
                place(
                    VehicleEntity(
                        id = "b${sIdx++}",
                        kind = VehicleKind.STATIC_BLOCKER,
                        axis = axis,
                        length = len,
                        row = r,
                        col = c,
                        spriteKey = sprite
                    )
                )
            }
        }

        // 4. Place conditional blockers (Foul Cart / Tuk-Tuk) with valid non-static adjacent trigger cells
        val staticCells = entities
            .filter { it.kind == VehicleKind.STATIC_BLOCKER }
            .flatMapTo(HashSet()) { BoardEngine.occupiedCells(it) }

        var cIdx = 1
        var cTries = 0
        while (cIdx <= targetConditionals && cTries < 35) {
            cTries++
            val useFoulCart = (cIdx % 2 == 1)
            val axis = if (useFoulCart) VehicleAxis.VERTICAL else VehicleAxis.HORIZONTAL
            val r = rng.nextInt(if (axis == VehicleAxis.VERTICAL) 5 else 6)
            val c = rng.nextInt(if (axis == VehicleAxis.HORIZONTAL) 5 else 6)
            if (!useFoulCart && r == 2) continue // keep row 2 clean for ambulance + vertical blockers
            if (!canPlace(r, c, axis, 2)) continue

            val triggerCandidates = buildList {
                if (axis == VehicleAxis.VERTICAL) {
                    if (r + 2 <= 5) add(GridCell(r + 2, c))
                    if (r - 1 >= 0) add(GridCell(r - 1, c))
                } else {
                    if (c + 2 <= 5) add(GridCell(r, c + 2))
                    if (c - 1 >= 0) add(GridCell(r, c - 1))
                }
            }.filter { it !in staticCells }
            val trigger = triggerCandidates.firstOrNull() ?: continue
            place(
                VehicleEntity(
                    id = "c${cIdx++}",
                    kind = VehicleKind.CONDITIONAL_BLOCKER,
                    axis = axis,
                    length = 2,
                    row = r,
                    col = c,
                    unlockTriggerCell = trigger,
                    spriteKey = if (useFoulCart) "spr_obs_foul_cart_se" else "spr_obs_tuktuk_ne"
                )
            )
        }

        // 5. Fill remaining movable vehicles
        var hIdx = 1
        var tries = 0
        while (entities.count { it.kind == VehicleKind.MOVABLE_H || it.kind == VehicleKind.MOVABLE_V } < targetMovables && tries < 60) {
            tries++
            val axis = if (rng.nextBoolean()) VehicleAxis.HORIZONTAL else VehicleAxis.VERTICAL
            val len = if (axis == VehicleAxis.VERTICAL && rng.nextFloat() < 0.3f) 3 else 2
            val r = rng.nextInt(if (axis == VehicleAxis.VERTICAL) 7 - len else 6)
            val c = rng.nextInt(if (axis == VehicleAxis.HORIZONTAL) 7 - len else 6)
            if (axis == VehicleAxis.HORIZONTAL && r == 2) continue // never block ambulance on its own row with a horizontal car
            if (!canPlace(r, c, axis, len)) continue

            if (axis == VehicleAxis.HORIZONTAL) {
                place(
                    VehicleEntity(
                        id = "h${hIdx++}",
                        kind = VehicleKind.MOVABLE_H,
                        axis = VehicleAxis.HORIZONTAL,
                        length = len,
                        row = r,
                        col = c,
                        spriteKey = horizontalSpritesLen2[rng.nextInt(horizontalSpritesLen2.size)]
                    )
                )
            } else {
                val sprite = if (len == 3) {
                    verticalSpritesLen3[rng.nextInt(verticalSpritesLen3.size)]
                } else {
                    verticalSpritesLen2[rng.nextInt(verticalSpritesLen2.size)]
                }
                place(
                    VehicleEntity(
                        id = "v${vIdx++}",
                        kind = VehicleKind.MOVABLE_V,
                        axis = VehicleAxis.VERTICAL,
                        length = len,
                        row = r,
                        col = c,
                        spriteKey = sprite
                    )
                )
            }
        }
        return entities
    }

    private fun createGuaranteedFallback(levelNumber: Int): Pair<List<VehicleEntity>, List<OptimalMove>> {
        val variant = levelNumber % 3
        val entities = when (variant) {
            0 -> listOf(
                VehicleEntity("amb", VehicleKind.EMERGENCY, VehicleAxis.HORIZONTAL, 2, 2, 0, spriteKey = "spr_veh_ambulance_ne"),
                VehicleEntity("v1", VehicleKind.MOVABLE_V, VehicleAxis.VERTICAL, 2, 2, 2, spriteKey = "spr_veh_bw_taxi_se"),
                VehicleEntity("v2", VehicleKind.MOVABLE_V, VehicleAxis.VERTICAL, 3, 0, 4, spriteKey = "spr_veh_delivery_truck_se"),
                VehicleEntity("h1", VehicleKind.MOVABLE_H, VehicleAxis.HORIZONTAL, 2, 4, 1, spriteKey = "spr_veh_white_taxi_ne"),
                VehicleEntity("h2", VehicleKind.MOVABLE_H, VehicleAxis.HORIZONTAL, 2, 3, 3, spriteKey = "spr_veh_hatchback_blue_ne"),
                VehicleEntity("b1", VehicleKind.STATIC_BLOCKER, VehicleAxis.HORIZONTAL, 1, 0, 0, spriteKey = "spr_obs_road_barrier_ne")
            )
            1 -> listOf(
                VehicleEntity("amb", VehicleKind.EMERGENCY, VehicleAxis.HORIZONTAL, 2, 2, 0, spriteKey = "spr_veh_ambulance_ne"),
                VehicleEntity("v1", VehicleKind.MOVABLE_V, VehicleAxis.VERTICAL, 2, 1, 2, spriteKey = "spr_veh_suv_silver_se"),
                VehicleEntity("c1", VehicleKind.CONDITIONAL_BLOCKER, VehicleAxis.VERTICAL, 2, 1, 4, unlockTriggerCell = GridCell(3, 4), spriteKey = "spr_obs_foul_cart_se"),
                VehicleEntity("h1", VehicleKind.MOVABLE_H, VehicleAxis.HORIZONTAL, 2, 3, 3, spriteKey = "spr_veh_hatchback_blue_ne"),
                VehicleEntity("h2", VehicleKind.MOVABLE_H, VehicleAxis.HORIZONTAL, 2, 0, 2, spriteKey = "spr_veh_white_taxi_ne"),
                VehicleEntity("b1", VehicleKind.STATIC_BLOCKER, VehicleAxis.HORIZONTAL, 1, 5, 4, spriteKey = "spr_obs_utility_pit")
            )
            else -> listOf(
                VehicleEntity("amb", VehicleKind.EMERGENCY, VehicleAxis.HORIZONTAL, 2, 2, 0, spriteKey = "spr_veh_ambulance_ne"),
                VehicleEntity("v1", VehicleKind.MOVABLE_V, VehicleAxis.VERTICAL, 3, 0, 2, spriteKey = "spr_veh_microbus_se"),
                VehicleEntity("v2", VehicleKind.MOVABLE_V, VehicleAxis.VERTICAL, 2, 2, 3, spriteKey = "spr_veh_bw_taxi_se"),
                VehicleEntity("h1", VehicleKind.MOVABLE_H, VehicleAxis.HORIZONTAL, 2, 3, 1, spriteKey = "spr_veh_white_taxi_ne"),
                VehicleEntity("h2", VehicleKind.MOVABLE_H, VehicleAxis.HORIZONTAL, 2, 4, 2, spriteKey = "spr_veh_hatchback_blue_ne"),
                VehicleEntity("v3", VehicleKind.MOVABLE_V, VehicleAxis.VERTICAL, 2, 1, 5, spriteKey = "spr_veh_suv_silver_se")
            )
        }
        val sol = BfsSolver.solve(entities) ?: emptyList()
        return entities to sol
    }
}
