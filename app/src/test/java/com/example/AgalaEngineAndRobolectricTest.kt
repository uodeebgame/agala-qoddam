package com.egyphs.agalaqoddam

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.egyphs.agalaqoddam.ads.AdConfig
import com.egyphs.agalaqoddam.ads.AdManager
import com.egyphs.agalaqoddam.engine.ArabicNumerals
import com.egyphs.agalaqoddam.engine.BfsSolver
import com.egyphs.agalaqoddam.engine.BoardEngine
import com.egyphs.agalaqoddam.engine.GridCell
import com.egyphs.agalaqoddam.engine.LevelGenerator
import com.egyphs.agalaqoddam.engine.VehicleAxis
import com.egyphs.agalaqoddam.engine.VehicleEntity
import com.egyphs.agalaqoddam.engine.VehicleKind
import com.egyphs.agalaqoddam.storage.ActiveLevelSnapshot
import com.egyphs.agalaqoddam.storage.LaneSaveData
import com.egyphs.agalaqoddam.storage.SaveManager
import com.egyphs.agalaqoddam.ui.GameViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AgalaEngineAndRobolectricTest {

    @Test
    fun `arabic numerals formats western digits cleanly`() {
        assertEquals("١٢٠", ArabicNumerals.format(120))
        assertEquals("الحركات: ٣ / ٤", ArabicNumerals.formatText("الحركات: 3 / 4"))
    }

    @Test
    fun `all 120 campaign levels are deterministic and solver-verified`() {
        for (lvlNum in 1..120) {
            val first = LevelGenerator.getLevel(lvlNum)
            val second = LevelGenerator.getLevel(lvlNum)
            assertEquals("Level $lvlNum parMoves should be deterministic", first.parMoves, second.parMoves)
            assertTrue("Level $lvlNum must have valid non-overlapping bounds", BoardEngine.hasValidBoundsAndNoOverlap(first.entities))
            assertTrue("Level $lvlNum must have >= 3 solution moves", first.solutionMoves.size >= 3)
            val reVerified = BfsSolver.solve(first.entities)
            assertNotNull("Level $lvlNum must be solvable", reVerified)
        }
    }

    @Test
    fun `conditional blocker unlocks and dynamically re-locks on undo`() {
        val level4 = LevelGenerator.getLevel(4)
        val entities = level4.entities
        val foulCart = entities.first { it.id == "c1" }
        assertFalse("Foul cart starts locked when trigger cell (3,4) is occupied", BoardEngine.isUnlocked(foulCart, entities))

        val snapBefore = BoardEngine.snapshotOf(entities, moveCount = 0)
        // Slide h1 (row 3, col 3..4) left to col 1..2 so (3,4) becomes empty
        val (afterSlide, moved) = BoardEngine.applyMove(entities, "h1", 1)
        assertTrue(moved)
        val unlockedCart = afterSlide.first { it.id == "c1" }
        assertTrue("Foul cart unlocks once (3,4) is vacated", BoardEngine.isUnlocked(unlockedCart, afterSlide))

        // Undo before moving c1 -> h1 snaps back onto (3,4), dynamically re-locking c1
        val restored = BoardEngine.restoreSnapshot(afterSlide, snapBefore)
        val reLockedCart = restored.first { it.id == "c1" }
        assertFalse("Foul cart dynamically re-locks when Undo re-occupies trigger cell", BoardEngine.isUnlocked(reLockedCart, restored))
    }

    @Test
    fun `zero move deadlock detection triggers when no vehicle can slide`() {
        val lockedBoard = listOf(
            VehicleEntity("amb", VehicleKind.EMERGENCY, VehicleAxis.HORIZONTAL, 2, 2, 0, spriteKey = "spr_veh_ambulance_ne"),
            VehicleEntity("b1", VehicleKind.STATIC_BLOCKER, VehicleAxis.HORIZONTAL, 1, 2, 2, spriteKey = "spr_obs_road_barrier_ne"),
            VehicleEntity("c1", VehicleKind.CONDITIONAL_BLOCKER, VehicleAxis.VERTICAL, 2, 0, 0, unlockTriggerCell = GridCell(2, 0), spriteKey = "spr_obs_foul_cart_se")
        )
        assertFalse(BoardEngine.hasAnyLegalMove(lockedBoard))
    }

    @Test
    fun `victory star rating and two move rewind upgrade logic`() {
        assertEquals(3, GameViewModel.computeStars(effectiveMoves = 4, parMoves = 4, usedTier3 = false))
        assertEquals(2, GameViewModel.computeStars(effectiveMoves = 6, parMoves = 4, usedTier3 = false))
        assertEquals(1, GameViewModel.computeStars(effectiveMoves = 7, parMoves = 4, usedTier3 = false))
        assertEquals(1, GameViewModel.computeStars(effectiveMoves = 4, parMoves = 4, usedTier3 = true))
    }

    @Test
    fun `ad manager enforces 4h cache TTL, disables automatic interstitials, and evaluates policy`() {
        var now = 1_000_000L
        val adManager = AdManager(clockMs = { now })

        // Cache TTL test
        assertFalse(adManager.isCacheExpired(now - 10_000L))
        assertTrue(adManager.isCacheExpired(now - AdConfig.AD_CACHE_TTL_MS))
        assertFalse("Automatic post-round video ads must be disabled", AdConfig.AUTO_INTERSTITIALS_ENABLED)

        // Interstitial rules: skipped on Levels 1-3 and first session
        adManager.setMockAdStatesForTesting(
            interstitialLoaded = true,
            interstitialLoadedAtMs = now,
            lastInterstitialAtMs = 0L
        )
        assertFalse("Public canShowInterstitial always returns false", adManager.canShowInterstitial(levelNumber = 5, isFirstSessionCompleted = true))
        assertFalse("Skip on first session", adManager.evaluateInterstitialPolicy(levelNumber = 5, isFirstSessionCompleted = false))
        assertFalse("Skip on Levels 1-3", adManager.evaluateInterstitialPolicy(levelNumber = 3, isFirstSessionCompleted = true))
        assertTrue("Allow on Level 4+ after first session", adManager.evaluateInterstitialPolicy(levelNumber = 4, isFirstSessionCompleted = true))

        // Cooldown enforcement
        adManager.setMockAdStatesForTesting(
            interstitialLoaded = true,
            interstitialLoadedAtMs = now,
            lastInterstitialAtMs = now - 45_000L
        )
        assertFalse("Blocked inside 90s cooldown", adManager.evaluateInterstitialPolicy(levelNumber = 5, isFirstSessionCompleted = true))

        now += 50_000L // total 95s elapsed
        assertTrue("Allowed after 90s cooldown", adManager.evaluateInterstitialPolicy(levelNumber = 5, isFirstSessionCompleted = true))

        // Ad-free bypass
        adManager.setAdFreeUser(true)
        assertFalse("Never show interstitial to ad-free users", adManager.evaluateInterstitialPolicy(levelNumber = 5, isFirstSessionCompleted = true))
    }

    @Test
    fun `save manager encodes and decodes LaneSaveData with active snapshot cleanly`() {
        val original = LaneSaveData(
            schemaVersion = 1,
            highestUnlockedLevel = 7,
            bestMovesByLevel = mapOf(1 to 3, 2 to 4),
            starsByLevel = mapOf(1 to 3, 2 to 3),
            activeLevelSnapshot = ActiveLevelSnapshot(
                levelNumber = 4,
                positions = mapOf("amb" to GridCell(2, 1)),
                conditionalMovedIds = setOf("c1"),
                moveCount = 2,
                freeTacticalUndosRemaining = 2,
                usedTier3AutoSolve = false
            ),
            dailyFreeHintDate = "2026-12-01",
            dailyFreeHintsUsed = 1,
            isAdFreeUser = true,
            isFirstSessionCompleted = true,
            musicEnabled = false,
            sfxEnabled = true,
            hapticsEnabled = false
        )
        val json = SaveManager.encode(original)
        val decoded = SaveManager.decode(json)
        assertEquals(original, decoded)
    }

    @Test
    fun `all 14 cleaned vehicle and obstacle sprites have transparent corners and opaque centers`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val spriteIds = listOf(
            R.drawable.spr_obs_foul_cart_se,
            R.drawable.spr_obs_police_barrier_se,
            R.drawable.spr_obs_road_barrier_ne,
            R.drawable.spr_obs_tuktuk_ne,
            R.drawable.spr_obs_utility_pit,
            R.drawable.spr_obs_utility_truck_se,
            R.drawable.spr_veh_ambulance_ne,
            R.drawable.spr_veh_bw_taxi_se,
            R.drawable.spr_veh_delivery_truck_se,
            R.drawable.spr_veh_hatchback_blue_ne,
            R.drawable.spr_veh_microbus_ne,
            R.drawable.spr_veh_microbus_se,
            R.drawable.spr_veh_suv_silver_se,
            R.drawable.spr_veh_white_taxi_ne
        )
        val opts = BitmapFactory.Options().apply { inScaled = false }
        for (resId in spriteIds) {
            val bmp = BitmapFactory.decodeResource(context.resources, resId, opts)
            assertNotNull("Drawable $resId must decode cleanly", bmp)
            val w = bmp.width
            val h = bmp.height
            assertEquals("Top-left corner of $resId must be transparent", 0, Color.alpha(bmp.getPixel(0, 0)))
            assertEquals("Top-right corner of $resId must be transparent", 0, Color.alpha(bmp.getPixel(w - 1, 0)))
            assertEquals("Bottom-left corner of $resId must be transparent", 0, Color.alpha(bmp.getPixel(0, h - 1)))
            assertEquals("Bottom-right corner of $resId must be transparent", 0, Color.alpha(bmp.getPixel(w - 1, h - 1)))
            assertTrue("Center of $resId must remain opaque", Color.alpha(bmp.getPixel(w / 2, h / 2)) > 200)
        }
    }
}
