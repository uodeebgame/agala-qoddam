package com.egyphs.agalaqoddam.engine

import kotlin.random.Random

enum class AmbientZone {
    OUTER_LANE_TOP,
    OUTER_LANE_BOTTOM,
    OUTER_LANE_LEFT,
    NEAR_CROSSWALK,
    CURB_SHOULDER
}

data class AmbientAnchorSlot(
    val slotId: String,
    val zone: AmbientZone,
    val row: Float,
    val col: Float,
    val axis: VehicleAxis,
    val maxLength: Int,
    val perspectiveScale: Float,
    val alpha: Float,
    val allowedSpriteKeys: List<String>
)

data class StreetBackgroundProfile(
    val districtIndex: Int,
    val bgKey: String,
    val nameAr: String,
    val stageVerticalBias: Float,
    val roadAsphaltTopHex: Long,
    val roadAsphaltBottomHex: Long,
    val sidewalkApronHex: Long,
    val markingColorHex: Long,
    val curbPrimaryHex: Long,
    val curbSecondaryHex: Long,
    val hasTopCrosswalk: Boolean,
    val hasBottomCrosswalk: Boolean,
    val hasFeederCrosswalk: Boolean,
    val hasExitCrosswalk: Boolean,
    val ambientSlots: List<AmbientAnchorSlot>
)

data class AmbientStreetPlacement(
    val id: String,
    val slotId: String,
    val zone: AmbientZone,
    val row: Float,
    val col: Float,
    val axis: VehicleAxis,
    val length: Int,
    val spriteKey: String,
    val perspectiveScale: Float,
    val alpha: Float,
    val isMovable: Boolean = false
)

object StreetCalibration {

    private val horizontalLen2 = listOf(
        "spr_veh_white_taxi_ne",
        "spr_veh_hatchback_blue_ne"
    )

    private val horizontalLen1 = listOf(
        "spr_obs_tuktuk_ne",
        "spr_obs_road_barrier_ne"
    )

    private val verticalLen2 = listOf(
        "spr_veh_bw_taxi_se",
        "spr_veh_suv_silver_se",
        "spr_obs_utility_truck_se"
    )

    private val verticalLen1 = listOf(
        "spr_obs_foul_cart_se",
        "spr_obs_police_barrier_se"
    )

    private val verticalLen3 = listOf(
        "spr_veh_microbus_se",
        "spr_veh_delivery_truck_se"
    )

    private val horizontalLen3 = listOf(
        "spr_veh_microbus_ne"
    )

    /**
     * Calibrated street geometry, asphalt palette, curb markings, crosswalk anchors,
     * and outer non-blocking lane slots for all 6 Egyptian regions.
     *
     * Every slot strictly satisfies:
     * - Outside playable 6x6 board bounds [0..5, 0..5]
     * - Clear of the Ambulance exit boulevard (row in [1.4, 3.6] && col >= 5.5)
     * - Sprite heading aligned to lane vector (_ne -> HORIZONTAL, _se -> VERTICAL)
     */
    val PROFILES: List<StreetBackgroundProfile> = listOf(
        // 0: ميدان التحرير (img_bg_metro) — 4-way metro plaza with dark charcoal asphalt & crisp white crosswalks
        StreetBackgroundProfile(
            districtIndex = 0,
            bgKey = "img_bg_metro",
            nameAr = "ميدان التحرير",
            stageVerticalBias = 0.24f,
            roadAsphaltTopHex = 0xFF3F4247,
            roadAsphaltBottomHex = 0xFF2D3035,
            sidewalkApronHex = 0xFFD9CDBA,
            markingColorHex = 0xFFF7F5EF,
            curbPrimaryHex = 0xFF2A2D32,
            curbSecondaryHex = 0xFFF2ECE1,
            hasTopCrosswalk = true,
            hasBottomCrosswalk = true,
            hasFeederCrosswalk = true,
            hasExitCrosswalk = true,
            ambientSlots = listOf(
                AmbientAnchorSlot("tahrir_top_lane_1", AmbientZone.OUTER_LANE_TOP, -1.35f, 0.35f, VehicleAxis.HORIZONTAL, 2, 0.74f, 0.88f, horizontalLen2),
                AmbientAnchorSlot("tahrir_top_cw_barrier", AmbientZone.NEAR_CROSSWALK, -1.20f, 3.65f, VehicleAxis.HORIZONTAL, 1, 0.74f, 0.90f, horizontalLen1),
                AmbientAnchorSlot("tahrir_left_lane_1", AmbientZone.OUTER_LANE_LEFT, 0.20f, -1.45f, VehicleAxis.VERTICAL, 2, 0.78f, 0.88f, verticalLen2),
                AmbientAnchorSlot("tahrir_left_shoulder", AmbientZone.CURB_SHOULDER, 4.10f, -1.35f, VehicleAxis.VERTICAL, 1, 0.80f, 0.90f, verticalLen1),
                AmbientAnchorSlot("tahrir_bot_lane_1", AmbientZone.OUTER_LANE_BOTTOM, 6.95f, 0.45f, VehicleAxis.HORIZONTAL, 2, 0.84f, 0.90f, horizontalLen2),
                AmbientAnchorSlot("tahrir_bot_cw_2", AmbientZone.NEAR_CROSSWALK, 6.95f, 3.70f, VehicleAxis.HORIZONTAL, 1, 0.84f, 0.90f, horizontalLen1),
                AmbientAnchorSlot("tahrir_ne_shoulder", AmbientZone.CURB_SHOULDER, 4.55f, 6.95f, VehicleAxis.VERTICAL, 1, 0.80f, 0.88f, verticalLen1)
            )
        ),
        // 1: كورنيش النيل (img_bg_corniche) — Sunlit Nile boulevard with yellow/black curbs
        StreetBackgroundProfile(
            districtIndex = 1,
            bgKey = "img_bg_corniche",
            nameAr = "كورنيش النيل",
            stageVerticalBias = 0.22f,
            roadAsphaltTopHex = 0xFF6B6F72,
            roadAsphaltBottomHex = 0xFF54585B,
            sidewalkApronHex = 0xFFE5D2B5,
            markingColorHex = 0xFFFBF9F3,
            curbPrimaryHex = 0xFF22252A,
            curbSecondaryHex = 0xFFF59E0B,
            hasTopCrosswalk = true,
            hasBottomCrosswalk = true,
            hasFeederCrosswalk = true,
            hasExitCrosswalk = true,
            ambientSlots = listOf(
                AmbientAnchorSlot("corniche_top_lane_w", AmbientZone.OUTER_LANE_TOP, -1.38f, 0.30f, VehicleAxis.HORIZONTAL, 3, 0.72f, 0.88f, horizontalLen3 + horizontalLen2),
                AmbientAnchorSlot("corniche_top_cw", AmbientZone.NEAR_CROSSWALK, -1.25f, 3.85f, VehicleAxis.HORIZONTAL, 1, 0.72f, 0.88f, horizontalLen1),
                AmbientAnchorSlot("corniche_nile_left", AmbientZone.OUTER_LANE_LEFT, 0.15f, -1.45f, VehicleAxis.VERTICAL, 3, 0.76f, 0.88f, verticalLen3 + verticalLen2),
                AmbientAnchorSlot("corniche_left_kiosk", AmbientZone.CURB_SHOULDER, 4.15f, -1.32f, VehicleAxis.VERTICAL, 1, 0.80f, 0.90f, verticalLen1),
                AmbientAnchorSlot("corniche_bot_lane_e", AmbientZone.OUTER_LANE_BOTTOM, 6.95f, 0.55f, VehicleAxis.HORIZONTAL, 2, 0.84f, 0.90f, horizontalLen2),
                AmbientAnchorSlot("corniche_bot_taxi", AmbientZone.OUTER_LANE_BOTTOM, 6.95f, 3.55f, VehicleAxis.HORIZONTAL, 2, 0.84f, 0.88f, horizontalLen2),
                AmbientAnchorSlot("corniche_east_shoulder", AmbientZone.CURB_SHOULDER, 4.60f, 6.95f, VehicleAxis.VERTICAL, 1, 0.80f, 0.88f, verticalLen1)
            )
        ),
        // 2: وسط البلد (img_bg_market) — Historic downtown market crossroads with warm dusty stone & asphalt
        StreetBackgroundProfile(
            districtIndex = 2,
            bgKey = "img_bg_market",
            nameAr = "وسط البلد",
            stageVerticalBias = 0.25f,
            roadAsphaltTopHex = 0xFF56514C,
            roadAsphaltBottomHex = 0xFF3F3B37,
            sidewalkApronHex = 0xFFD9C7AE,
            markingColorHex = 0xFFF7F2E7,
            curbPrimaryHex = 0xFF322E2A,
            curbSecondaryHex = 0xFFEAE1D2,
            hasTopCrosswalk = true,
            hasBottomCrosswalk = true,
            hasFeederCrosswalk = true,
            hasExitCrosswalk = true,
            ambientSlots = listOf(
                AmbientAnchorSlot("downtown_top_market", AmbientZone.OUTER_LANE_TOP, -1.32f, 0.30f, VehicleAxis.HORIZONTAL, 2, 0.74f, 0.88f, horizontalLen2),
                AmbientAnchorSlot("downtown_top_cart", AmbientZone.CURB_SHOULDER, -1.22f, 3.80f, VehicleAxis.HORIZONTAL, 1, 0.74f, 0.90f, horizontalLen1),
                AmbientAnchorSlot("downtown_left_cafe", AmbientZone.OUTER_LANE_LEFT, 0.25f, -1.42f, VehicleAxis.VERTICAL, 2, 0.78f, 0.88f, verticalLen2),
                AmbientAnchorSlot("downtown_left_foul", AmbientZone.CURB_SHOULDER, 4.20f, -1.30f, VehicleAxis.VERTICAL, 1, 0.82f, 0.92f, verticalLen1),
                AmbientAnchorSlot("downtown_bot_lane", AmbientZone.OUTER_LANE_BOTTOM, 6.95f, 0.50f, VehicleAxis.HORIZONTAL, 2, 0.84f, 0.90f, horizontalLen2),
                AmbientAnchorSlot("downtown_bot_cw", AmbientZone.NEAR_CROSSWALK, 6.95f, 3.65f, VehicleAxis.HORIZONTAL, 1, 0.84f, 0.90f, horizontalLen1),
                AmbientAnchorSlot("downtown_east_curb", AmbientZone.CURB_SHOULDER, 4.55f, 6.90f, VehicleAxis.VERTICAL, 1, 0.80f, 0.88f, verticalLen1)
            )
        ),
        // 3: ميدان الرماية والأهرام (img_bg_flyover) — Major flyover highway interchange with black/white Cairo curbs
        StreetBackgroundProfile(
            districtIndex = 3,
            bgKey = "img_bg_flyover",
            nameAr = "ميدان الرماية والأهرام",
            stageVerticalBias = 0.24f,
            roadAsphaltTopHex = 0xFF5D5955,
            roadAsphaltBottomHex = 0xFF43403D,
            sidewalkApronHex = 0xFFD9CBB7,
            markingColorHex = 0xFFFBF8F0,
            curbPrimaryHex = 0xFF1F2227,
            curbSecondaryHex = 0xFFF8F8F5,
            hasTopCrosswalk = true,
            hasBottomCrosswalk = true,
            hasFeederCrosswalk = true,
            hasExitCrosswalk = true,
            ambientSlots = listOf(
                AmbientAnchorSlot("remaya_top_bus", AmbientZone.OUTER_LANE_TOP, -1.36f, 0.25f, VehicleAxis.HORIZONTAL, 3, 0.73f, 0.88f, horizontalLen3 + horizontalLen2),
                AmbientAnchorSlot("remaya_top_cone", AmbientZone.NEAR_CROSSWALK, -1.24f, 3.85f, VehicleAxis.HORIZONTAL, 1, 0.73f, 0.90f, horizontalLen1),
                AmbientAnchorSlot("remaya_left_truck", AmbientZone.OUTER_LANE_LEFT, 0.15f, -1.48f, VehicleAxis.VERTICAL, 3, 0.77f, 0.88f, verticalLen3 + verticalLen2),
                AmbientAnchorSlot("remaya_left_police", AmbientZone.NEAR_CROSSWALK, 4.15f, -1.35f, VehicleAxis.VERTICAL, 1, 0.80f, 0.90f, verticalLen1),
                AmbientAnchorSlot("remaya_bot_lane", AmbientZone.OUTER_LANE_BOTTOM, 6.95f, 0.50f, VehicleAxis.HORIZONTAL, 2, 0.84f, 0.90f, horizontalLen2),
                AmbientAnchorSlot("remaya_bot_taxi", AmbientZone.OUTER_LANE_BOTTOM, 6.95f, 3.60f, VehicleAxis.HORIZONTAL, 2, 0.84f, 0.88f, horizontalLen2),
                AmbientAnchorSlot("remaya_east_cw", AmbientZone.CURB_SHOULDER, 4.65f, 6.95f, VehicleAxis.VERTICAL, 1, 0.80f, 0.88f, verticalLen1)
            )
        ),
        // 4: الزمالك (img_bg_hospital) — Sunlit island avenue with clean bright concrete curbs & boulevard dashes
        StreetBackgroundProfile(
            districtIndex = 4,
            bgKey = "img_bg_hospital",
            nameAr = "الزمالك",
            stageVerticalBias = 0.23f,
            roadAsphaltTopHex = 0xFF72767A,
            roadAsphaltBottomHex = 0xFF5A5E63,
            sidewalkApronHex = 0xFFE6DEC9,
            markingColorHex = 0xFFFFFFFF,
            curbPrimaryHex = 0xFF474C52,
            curbSecondaryHex = 0xFFF3EFE6,
            hasTopCrosswalk = true,
            hasBottomCrosswalk = true,
            hasFeederCrosswalk = true,
            hasExitCrosswalk = true,
            ambientSlots = listOf(
                AmbientAnchorSlot("zamalek_top_lane", AmbientZone.OUTER_LANE_TOP, -1.35f, 0.35f, VehicleAxis.HORIZONTAL, 2, 0.74f, 0.88f, horizontalLen2),
                AmbientAnchorSlot("zamalek_top_barrier", AmbientZone.NEAR_CROSSWALK, -1.22f, 3.70f, VehicleAxis.HORIZONTAL, 1, 0.74f, 0.88f, horizontalLen1),
                AmbientAnchorSlot("zamalek_left_lane", AmbientZone.OUTER_LANE_LEFT, 0.20f, -1.44f, VehicleAxis.VERTICAL, 2, 0.78f, 0.88f, verticalLen2),
                AmbientAnchorSlot("zamalek_left_curb", AmbientZone.CURB_SHOULDER, 4.10f, -1.32f, VehicleAxis.VERTICAL, 1, 0.80f, 0.90f, verticalLen1),
                AmbientAnchorSlot("zamalek_bot_lane", AmbientZone.OUTER_LANE_BOTTOM, 6.95f, 0.45f, VehicleAxis.HORIZONTAL, 2, 0.84f, 0.90f, horizontalLen2),
                AmbientAnchorSlot("zamalek_bot_suv", AmbientZone.OUTER_LANE_BOTTOM, 6.95f, 3.55f, VehicleAxis.HORIZONTAL, 2, 0.84f, 0.88f, horizontalLen2),
                AmbientAnchorSlot("zamalek_east_shoulder", AmbientZone.CURB_SHOULDER, 4.60f, 6.90f, VehicleAxis.VERTICAL, 1, 0.80f, 0.88f, verticalLen1)
            )
        ),
        // 5: الإسكندرية - محطة الرمل (img_bg_sunset) — Golden sunset coastal junction with warm amber markings
        StreetBackgroundProfile(
            districtIndex = 5,
            bgKey = "img_bg_sunset",
            nameAr = "الإسكندرية - محطة الرمل",
            stageVerticalBias = 0.24f,
            roadAsphaltTopHex = 0xFF63574F,
            roadAsphaltBottomHex = 0xFF473E38,
            sidewalkApronHex = 0xFFE3C9A3,
            markingColorHex = 0xFFFDEBC8,
            curbPrimaryHex = 0xFF232225,
            curbSecondaryHex = 0xFFFBE6C2,
            hasTopCrosswalk = true,
            hasBottomCrosswalk = true,
            hasFeederCrosswalk = true,
            hasExitCrosswalk = true,
            ambientSlots = listOf(
                AmbientAnchorSlot("alex_top_lane", AmbientZone.OUTER_LANE_TOP, -1.35f, 0.30f, VehicleAxis.HORIZONTAL, 3, 0.73f, 0.88f, horizontalLen3 + horizontalLen2),
                AmbientAnchorSlot("alex_top_cw", AmbientZone.NEAR_CROSSWALK, -1.24f, 3.80f, VehicleAxis.HORIZONTAL, 1, 0.73f, 0.90f, horizontalLen1),
                AmbientAnchorSlot("alex_left_lane", AmbientZone.OUTER_LANE_LEFT, 0.20f, -1.45f, VehicleAxis.VERTICAL, 2, 0.78f, 0.88f, verticalLen2),
                AmbientAnchorSlot("alex_left_curb", AmbientZone.CURB_SHOULDER, 4.15f, -1.32f, VehicleAxis.VERTICAL, 1, 0.80f, 0.90f, verticalLen1),
                AmbientAnchorSlot("alex_bot_lane", AmbientZone.OUTER_LANE_BOTTOM, 6.95f, 0.50f, VehicleAxis.HORIZONTAL, 2, 0.84f, 0.90f, horizontalLen2),
                AmbientAnchorSlot("alex_bot_cw", AmbientZone.NEAR_CROSSWALK, 6.95f, 3.70f, VehicleAxis.HORIZONTAL, 1, 0.84f, 0.90f, horizontalLen1),
                AmbientAnchorSlot("alex_east_curb", AmbientZone.CURB_SHOULDER, 4.60f, 6.95f, VehicleAxis.VERTICAL, 1, 0.80f, 0.88f, verticalLen1)
            )
        )
    )

    fun profileForDistrict(districtIndex: Int): StreetBackgroundProfile {
        val safeIdx = ((districtIndex % PROFILES.size) + PROFILES.size) % PROFILES.size
        return PROFILES[safeIdx]
    }

    fun isSlotClearOfPuzzleAndExit(row: Float, col: Float, axis: VehicleAxis, length: Int, gridSize: Int = BoardEngine.DEFAULT_GRID_SIZE): Boolean {
        val len = length.coerceAtLeast(1)
        for (i in 0 until len) {
            val r = if (axis == VehicleAxis.VERTICAL) row + i else row
            val c = if (axis == VehicleAxis.HORIZONTAL) col + i else col
            // Must stay strictly outside [0, gridSize) x [0, gridSize)
            if (r > -0.6f && r < gridSize - 0.4f && c > -0.6f && c < gridSize - 0.4f) {
                return false
            }
            // Must never obstruct the Ambulance exit corridor
            if (r in 1.35f..3.65f && c >= gridSize - 0.5f) {
                return false
            }
        }
        return true
    }

    /**
     * Generates a round-specific, randomized set of 100% static street vehicles & obstacles
     * anchored strictly to the background's outer lane, shoulder, and near-crosswalk slots.
     */
    fun generateRoundAmbientProps(
        districtIndex: Int,
        levelNumber: Int,
        roundSeed: Int
    ): List<AmbientStreetPlacement> {
        val profile = profileForDistrict(districtIndex)
        val rng = Random((levelNumber.toLong() * 7919L) xor (roundSeed.toLong() * 104729L) xor districtIndex.toLong())
        val slots = profile.ambientSlots.shuffled(rng)
        // Pick 5 or 6 props per round so street density feels varied each round without crowding HUD
        val targetCount = (5 + rng.nextInt(2)).coerceAtMost(slots.size)
        val chosen = slots.take(targetCount)

        return chosen.mapNotNull { slot ->
            val spriteKey = slot.allowedSpriteKeys[rng.nextInt(slot.allowedSpriteKeys.size)]
            val inferredLen = when (spriteKey) {
                "spr_veh_microbus_se", "spr_veh_microbus_ne", "spr_veh_delivery_truck_se" -> 3
                "spr_veh_white_taxi_ne", "spr_veh_hatchback_blue_ne", "spr_veh_bw_taxi_se",
                "spr_veh_suv_silver_se", "spr_obs_utility_truck_se" -> 2
                else -> 1
            }.coerceAtMost(slot.maxLength)

            // Small deterministic jitter along the lane axis only (never crossing into puzzle lanes)
            val laneJitter = (rng.nextFloat() - 0.5f) * 0.22f
            val finalRow = if (slot.axis == VehicleAxis.VERTICAL) slot.row + laneJitter else slot.row
            val finalCol = if (slot.axis == VehicleAxis.HORIZONTAL) slot.col + laneJitter else slot.col

            if (!isSlotClearOfPuzzleAndExit(finalRow, finalCol, slot.axis, inferredLen)) {
                return@mapNotNull null
            }

            AmbientStreetPlacement(
                id = "static_${slot.slotId}_$roundSeed",
                slotId = slot.slotId,
                zone = slot.zone,
                row = finalRow,
                col = finalCol,
                axis = slot.axis,
                length = inferredLen,
                spriteKey = spriteKey,
                perspectiveScale = slot.perspectiveScale,
                alpha = slot.alpha,
                isMovable = false
            )
        }
    }
}
