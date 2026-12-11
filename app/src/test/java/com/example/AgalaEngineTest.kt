package com.egyphs.agalaqoddam

import com.egyphs.agalaqoddam.ads.AdConfig
import com.egyphs.agalaqoddam.ads.AdManager
import com.egyphs.agalaqoddam.audio.SoundEngine
import com.egyphs.agalaqoddam.engine.ArabicNumerals
import com.egyphs.agalaqoddam.engine.BfsSolver
import com.egyphs.agalaqoddam.engine.BoardEngine
import com.egyphs.agalaqoddam.engine.GridCell
import com.egyphs.agalaqoddam.engine.LevelGenerator
import com.egyphs.agalaqoddam.engine.StreetCalibration
import com.egyphs.agalaqoddam.engine.VehicleAxis
import com.egyphs.agalaqoddam.engine.VehicleEntity
import com.egyphs.agalaqoddam.engine.VehicleKind
import com.egyphs.agalaqoddam.ui.GameViewModel
import com.egyphs.agalaqoddam.ui.ResourceMapper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.imageio.ImageIO

class AgalaEngineTest {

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
        val (afterSlide, moved) = BoardEngine.applyMove(entities, "h1", 1)
        assertTrue(moved)
        val unlockedCart = afterSlide.first { it.id == "c1" }
        assertTrue("Foul cart unlocks once (3,4) is vacated", BoardEngine.isUnlocked(unlockedCart, afterSlide))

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

        assertFalse(adManager.isCacheExpired(now - 10_000L))
        assertTrue(adManager.isCacheExpired(now - AdConfig.AD_CACHE_TTL_MS))
        assertFalse("Automatic post-round video ads must be disabled", AdConfig.AUTO_INTERSTITIALS_ENABLED)

        adManager.setMockAdStatesForTesting(
            interstitialLoaded = true,
            interstitialLoadedAtMs = now,
            lastInterstitialAtMs = 0L
        )
        assertFalse("Public canShowInterstitial always returns false", adManager.canShowInterstitial(levelNumber = 5, isFirstSessionCompleted = true))
        assertFalse("Policy skips on first session", adManager.evaluateInterstitialPolicy(levelNumber = 5, isFirstSessionCompleted = false))
        assertFalse("Policy skips on Levels 1-3", adManager.evaluateInterstitialPolicy(levelNumber = 3, isFirstSessionCompleted = true))
        assertTrue("Policy allows Level 4+ after first session", adManager.evaluateInterstitialPolicy(levelNumber = 4, isFirstSessionCompleted = true))

        adManager.setMockAdStatesForTesting(
            interstitialLoaded = true,
            interstitialLoadedAtMs = now,
            lastInterstitialAtMs = now - 45_000L
        )
        assertFalse("Policy blocks inside 90s cooldown", adManager.evaluateInterstitialPolicy(levelNumber = 5, isFirstSessionCompleted = true))

        now += 50_000L
        assertTrue("Policy allows after 90s cooldown", adManager.evaluateInterstitialPolicy(levelNumber = 5, isFirstSessionCompleted = true))

        adManager.setAdFreeUser(true)
        assertFalse("Never show interstitial to ad-free users", adManager.evaluateInterstitialPolicy(levelNumber = 5, isFirstSessionCompleted = true))
    }

    @Test
    fun `all 14 cleaned sprite pngs have transparent corners, opaque centers, and matching aspect ratios`() {
        val drawableDir = listOf(
            File("src/main/res/drawable"),
            File("app/src/main/res/drawable")
        ).first { it.exists() }

        val spriteFiles = listOf(
            "spr_obs_foul_cart_se.png",
            "spr_obs_police_barrier_se.png",
            "spr_obs_road_barrier_ne.png",
            "spr_obs_tuktuk_ne.png",
            "spr_obs_utility_pit.png",
            "spr_obs_utility_truck_se.png",
            "spr_veh_ambulance_ne.png",
            "spr_veh_bw_taxi_se.png",
            "spr_veh_delivery_truck_se.png",
            "spr_veh_hatchback_blue_ne.png",
            "spr_veh_microbus_ne.png",
            "spr_veh_microbus_se.png",
            "spr_veh_suv_silver_se.png",
            "spr_veh_white_taxi_ne.png"
        )

        for (name in spriteFiles) {
            val file = File(drawableDir, name)
            assertTrue("Sprite $name must exist at ${file.absolutePath}", file.exists())
            val img = ImageIO.read(file)
            assertNotNull(img)
            val w = img.width
            val h = img.height
            assertEquals("Top-left corner of $name must be transparent", 0, (img.getRGB(0, 0) ushr 24) and 0xFF)
            assertEquals("Top-right corner of $name must be transparent", 0, (img.getRGB(w - 1, 0) ushr 24) and 0xFF)
            assertEquals("Bottom-left corner of $name must be transparent", 0, (img.getRGB(0, h - 1) ushr 24) and 0xFF)
            assertEquals("Bottom-right corner of $name must be transparent", 0, (img.getRGB(w - 1, h - 1) ushr 24) and 0xFF)
            val centerAlpha = (img.getRGB(w / 2, h / 2) ushr 24) and 0xFF
            assertTrue("Center of $name must remain opaque", centerAlpha > 200)

            val key = name.removeSuffix(".png")
            val mappedRatio = ResourceMapper.spriteHeightOverWidth(key)
            val actualRatio = h.toFloat() / w.toFloat()
            assertEquals("Aspect ratio mismatch for $key", actualRatio, mappedRatio, 0.01f)
        }
    }

    @Test
    fun `vehicle widths stay inside isometric tile bounds with clear asphalt margins`() {
        for (len in 1..3) {
            val tileSpan = (len + 1) / 2f
            val widthMult = ResourceMapper.vehicleWidthMultiplier(len)
            assertTrue("Length $len vehicle ($widthMult) must stay <= 82% of isometric tile span ($tileSpan)", widthMult <= tileSpan * 0.82f)
            assertTrue("Length $len vehicle ($widthMult) must stay >= 70% of isometric tile span ($tileSpan)", widthMult >= tileSpan * 0.70f)
        }
    }

    @Test
    fun `sound engine wav encoder produces valid RIFF WAVE header and payload`() {
        val samples = shortArrayOf(0, 12000, -12000, 3000)
        val wav = SoundEngine.encodeWav16BitMono(samples, 44_100)
        assertEquals(44 + samples.size * 2, wav.size)
        assertEquals("RIFF", String(wav, 0, 4, Charsets.US_ASCII))
        assertEquals("WAVE", String(wav, 8, 4, Charsets.US_ASCII))
        assertEquals("fmt ", String(wav, 12, 4, Charsets.US_ASCII))
        assertEquals("data", String(wav, 36, 4, Charsets.US_ASCII))

        val rawDir = listOf(
            File("src/main/res/raw"),
            File("app/src/main/res/raw")
        ).first { it.exists() }
        val expectedBgmFiles = listOf(
            "bgm_tahrir.mp3",
            "bgm_corniche.mp3",
            "bgm_downtown.mp3",
            "bgm_remaya.mp3",
            "bgm_zamalek.mp3",
            "bgm_alexandria.mp3",
            "bgm_traffic_ambience.mp3"
        )
        for (bgmName in expectedBgmFiles) {
            val bgmFile = File(rawDir, bgmName)
            assertTrue("Background audio MP3 $bgmName must exist", bgmFile.exists() && bgmFile.length() > 1_000_000L)
        }
    }

    @Test
    fun `all six real egyptian places are ordered and levels 21 to 40 have valid triggers and fast solutions`() {
        val expectedNames = listOf(
            "ميدان التحرير",
            "كورنيش النيل",
            "وسط البلد",
            "ميدان الرماية والأهرام",
            "الزمالك",
            "الإسكندرية - محطة الرمل"
        )
        assertEquals(expectedNames, LevelGenerator.DISTRICTS.map { it.nameAr })

        val cornicheDistrict = LevelGenerator.districtForIndex(1)
        assertEquals("كورنيش النيل", cornicheDistrict.nameAr)
        for (lvlNum in 21..40) {
            val level = LevelGenerator.getLevel(lvlNum)
            assertEquals(1, level.districtIndex)
            assertTrue("Level $lvlNum bounds check", BoardEngine.hasValidBoundsAndNoOverlap(level.entities, level.gridSize))
            val staticCells = level.entities
                .filter { it.kind == VehicleKind.STATIC_BLOCKER }
                .flatMap { BoardEngine.occupiedCells(it) }
                .toSet()
            for (entity in level.entities) {
                val trigger = entity.unlockTriggerCell
                if (entity.kind == VehicleKind.CONDITIONAL_BLOCKER && trigger != null) {
                    assertFalse(
                        "Level $lvlNum trigger cell $trigger must not lie on a static blocker",
                        trigger in staticCells
                    )
                }
            }
            val solved = BfsSolver.solve(level.entities, level.gridSize)
            assertNotNull("Level $lvlNum must be solvable", solved)
        }
    }

    @Test
    fun `board engine guards out-of-bounds coordinates and detects adjacent blockers`() {
        val entities = listOf(
            VehicleEntity("amb", VehicleKind.EMERGENCY, VehicleAxis.HORIZONTAL, 2, 2, 0, spriteKey = "spr_veh_ambulance_ne"),
            VehicleEntity("v1", VehicleKind.MOVABLE_V, VehicleAxis.VERTICAL, 2, 1, 2, spriteKey = "spr_veh_white_taxi_ne"),
            VehicleEntity("oob", VehicleKind.MOVABLE_H, VehicleAxis.HORIZONTAL, 2, 9, 9, spriteKey = "spr_veh_bw_taxi_se")
        )
        assertFalse(BoardEngine.hasValidBoundsAndNoOverlap(entities))

        val validBoard = entities.dropLast(1)
        val range = BoardEngine.legalRange("amb", validBoard)
        assertEquals(0..0, range)
        val blockerRight = BoardEngine.adjacentBlockerAt("amb", range.last, +1, validBoard)
        assertEquals("v1", blockerRight?.id)
        val blockerLeft = BoardEngine.adjacentBlockerAt("amb", range.first, -1, validBoard)
        assertEquals(null, blockerLeft)

        val clampedSnap = com.egyphs.agalaqoddam.engine.BoardSnapshot(
            positions = mapOf("amb" to GridCell(-3, 99)),
            conditionalMovedIds = emptySet(),
            moveCount = 1
        )
        val restored = BoardEngine.restoreSnapshot(validBoard, clampedSnap)
        val restoredAmb = restored.first { it.id == "amb" }
        assertTrue(restoredAmb.row in 0..5)
        assertTrue(restoredAmb.col in 0..4)
    }

    @Test
    fun `egyptian collision voices include all six comedic street phrases and enforce cooldown`() {
        val expected = listOf(
            "متحاسب يا أسطى!",
            "خد بالك وانت راجع ياعمّنا!",
            "على مهلك، الدنيا زحمة خلقة!",
            "إيه يا عم، شايفني شفاف ولا إيه؟!",
            "استنى أما السكة تفتح يا كابتن!",
            "واحدة واحدة، انت هتطير ولا إيه!"
        )
        assertEquals(expected.size, GameViewModel.EGYPTIAN_COLLISION_VOICES.size)
        for (phrase in expected) {
            assertTrue("Missing phrase: $phrase", phrase in GameViewModel.EGYPTIAN_COLLISION_VOICES)
        }

        assertEquals(2_200L, SoundEngine.VOICE_COOLDOWN_MS)
        assertTrue(SoundEngine.canTriggerVoice(lastPlayedAtMs = 0L, nowMs = 1_000L))
        assertFalse(SoundEngine.canTriggerVoice(lastPlayedAtMs = 10_000L, nowMs = 11_500L))
        assertTrue(SoundEngine.canTriggerVoice(lastPlayedAtMs = 10_000L, nowMs = 12_200L))

        val rawDir = listOf(
            File("src/main/res/raw"),
            File("app/src/main/res/raw")
        ).first { it.exists() }
        for (i in 1..6) {
            val voiceFile = File(rawDir, "voice_collision_$i.mp3")
            assertTrue("Voice MP3 voice_collision_$i.mp3 must exist", voiceFile.exists())
            assertTrue("Voice MP3 voice_collision_$i.mp3 must not be empty", voiceFile.length() > 20_000L)
        }

        val rng = kotlin.random.Random(42)
        var prev: Int? = null
        val seen = mutableSetOf<Int>()
        repeat(200) {
            val next = GameViewModel.pickNextCollisionVoiceIndex(prev, count = 6, random = rng)
            assertTrue("Index out of bounds: $next", next in 0 until 6)
            if (prev != null) {
                assertFalse("Same voice clip ($next) must never repeat twice in a row", next == prev)
            }
            seen.add(next)
            prev = next
        }
        assertEquals("Random non-repeating picker should reach all 6 voices", 6, seen.size)
    }

    @Test
    fun `lane save data defaults and supports per-channel audio mix preferences`() {
        val defaults = com.egyphs.agalaqoddam.storage.LaneSaveData()
        assertTrue(defaults.musicEnabled)
        assertTrue(defaults.ambienceEnabled)
        assertTrue(defaults.sfxEnabled)
        assertTrue(defaults.voicesEnabled)
        assertEquals(0.78f, defaults.musicVolume, 0.001f)
        assertEquals(0.42f, defaults.ambienceVolume, 0.001f)
        assertEquals(0.90f, defaults.sfxVolume, 0.001f)
        assertEquals(1.00f, defaults.voicesVolume, 0.001f)

        val custom = defaults.copy(
            ambienceEnabled = false,
            musicVolume = 0.65f,
            ambienceVolume = 0.25f,
            sfxVolume = 0.80f,
            voicesVolume = 0.92f
        )
        assertFalse(custom.ambienceEnabled)
        assertEquals(0.65f, custom.musicVolume, 0.001f)
        assertEquals(0.25f, custom.ambienceVolume, 0.001f)
        assertEquals(0.80f, custom.sfxVolume, 0.001f)
        assertEquals(0.92f, custom.voicesVolume, 0.001f)
    }

    @Test
    fun `sound engine computes balanced relative gains across map, gameplay, and voice ducking`() {
        val mapMix = SoundEngine.computeMixLevels(
            musicEnabled = true,
            ambienceEnabled = true,
            sfxEnabled = true,
            voicesEnabled = true,
            musicVolume = 0.78f,
            ambienceVolume = 0.42f,
            sfxVolume = 0.90f,
            voicesVolume = 1.0f,
            inGameplay = false,
            isVoiceDucking = false,
            isCelebrationOrModalDuck = false,
            isSystemDucked = false
        )
        val gameplayMix = SoundEngine.computeMixLevels(
            musicEnabled = true,
            ambienceEnabled = true,
            sfxEnabled = true,
            voicesEnabled = true,
            musicVolume = 0.78f,
            ambienceVolume = 0.42f,
            sfxVolume = 0.90f,
            voicesVolume = 1.0f,
            inGameplay = true,
            isVoiceDucking = false,
            isCelebrationOrModalDuck = false,
            isSystemDucked = false
        )
        val voiceDuckMix = SoundEngine.computeMixLevels(
            musicEnabled = true,
            ambienceEnabled = true,
            sfxEnabled = true,
            voicesEnabled = true,
            musicVolume = 0.78f,
            ambienceVolume = 0.42f,
            sfxVolume = 0.90f,
            voicesVolume = 1.0f,
            inGameplay = true,
            isVoiceDucking = true,
            isCelebrationOrModalDuck = false,
            isSystemDucked = false
        )

        // Music leads traffic ambience; voices & SFX stay clearly audible above both beds
        assertTrue(gameplayMix.musicGain > gameplayMix.ambienceGain)
        assertTrue(gameplayMix.sfxGain > gameplayMix.musicGain)
        assertTrue(gameplayMix.voiceGain > gameplayMix.musicGain)
        // Ambience is richer in gameplay than on map
        assertTrue(gameplayMix.ambienceGain > mapMix.ambienceGain)
        // Voice playback ducks both music and street ambience cleanly
        assertTrue(voiceDuckMix.musicGain < gameplayMix.musicGain * 0.4f)
        assertTrue(voiceDuckMix.ambienceGain < gameplayMix.ambienceGain * 0.3f)
        assertEquals(gameplayMix.voiceGain, voiceDuckMix.voiceGain, 0.001f)
    }

    @Test
    fun `all six region music themes synthesize distinct non-empty loops with smooth edge tapers`() {
        val themes = com.egyphs.agalaqoddam.audio.RegionMusicTheme.entries
        assertEquals(6, themes.size)
        assertEquals(com.egyphs.agalaqoddam.audio.RegionMusicTheme.TAHRIR, com.egyphs.agalaqoddam.audio.RegionMusicTheme.forIndex(0))
        assertEquals(com.egyphs.agalaqoddam.audio.RegionMusicTheme.ALEXANDRIA, com.egyphs.agalaqoddam.audio.RegionMusicTheme.forIndex(5))
        assertEquals(com.egyphs.agalaqoddam.audio.RegionMusicTheme.TAHRIR, com.egyphs.agalaqoddam.audio.RegionMusicTheme.forIndex(6))
        assertEquals(com.egyphs.agalaqoddam.audio.RegionMusicTheme.ALEXANDRIA, com.egyphs.agalaqoddam.audio.RegionMusicTheme.forIndex(-1))

        val hashes = mutableSetOf<Int>()
        for (theme in themes) {
            val pcm = SoundEngine.synthRegionThemeLoop(theme, sampleRate = 22_050)
            assertTrue("Theme ${theme.id} PCM should be > 2 seconds", pcm.size > 44_100)
            assertEquals("Start sample should taper from 0 for click-free looping", 0, pcm.first().toInt())
            assertTrue("End sample should taper cleanly near 0", kotlin.math.abs(pcm.last().toInt()) <= 250)
            assertTrue("Waveform must contain audible energy", pcm.any { kotlin.math.abs(it.toInt()) > 500 })
            hashes.add(pcm.contentHashCode())
        }
        assertEquals("Each of the 6 regions must have a distinct musical theme", 6, hashes.size)
    }

    @Test
    fun `ambulance clear path and collision boundary cell detect open and blocked lanes`() {
        val blockedBoard = listOf(
            VehicleEntity("amb", VehicleKind.EMERGENCY, VehicleAxis.HORIZONTAL, 2, 2, 1, spriteKey = "spr_veh_ambulance_ne"),
            VehicleEntity("v1", VehicleKind.MOVABLE_V, VehicleAxis.VERTICAL, 2, 1, 3, spriteKey = "spr_veh_white_taxi_ne")
        )
        assertFalse(BoardEngine.isAmbulancePathClear(blockedBoard))
        assertEquals(GridCell(2, 3), BoardEngine.collisionBoundaryCell("amb", coord = 1, directionSign = +1, entities = blockedBoard))

        val (clearedBoard, moved) = BoardEngine.applyMove(blockedBoard, "v1", targetCoord = 3)
        assertTrue(moved)
        assertTrue(BoardEngine.isAmbulancePathClear(clearedBoard))
    }

    @Test
    fun `cairo and tajawal font resources include full multi-weight Arabic files`() {
        val fontDir = listOf(
            File("src/main/res/font"),
            File("app/src/main/res/font")
        ).first { it.exists() }
        val expectedFonts = listOf(
            "cairo.ttf",
            "cairo_semibold.ttf",
            "cairo_bold.ttf",
            "cairo_extrabold.ttf",
            "cairo_black.ttf",
            "tajawal.ttf",
            "tajawal_medium.ttf",
            "tajawal_bold.ttf"
        )
        for (name in expectedFonts) {
            val f = File(fontDir, name)
            assertTrue("Font file $name must exist", f.exists())
            assertTrue("Font file $name must be full Arabic+Latin (>45KB), was ${f.length()}", f.length() > 45_000L)
        }
    }

    @Test
    fun `street calibration profiles match all six districts and generate stationary non-blocking round props`() {
        assertEquals(LevelGenerator.DISTRICTS.size, StreetCalibration.PROFILES.size)
        for (i in LevelGenerator.DISTRICTS.indices) {
            val district = LevelGenerator.DISTRICTS[i]
            val profile = StreetCalibration.profileForDistrict(i)
            assertEquals(district.index, profile.districtIndex)
            assertEquals(district.bgKey, profile.bgKey)
            assertEquals(district.nameAr, profile.nameAr)
            assertTrue("Profile ${profile.bgKey} needs >= 5 ambient anchor slots", profile.ambientSlots.size >= 5)

            for (roundSeed in 1..4) {
                val props = StreetCalibration.generateRoundAmbientProps(
                    districtIndex = i,
                    levelNumber = i * 20 + 1,
                    roundSeed = roundSeed
                )
                assertTrue("Expected 4..6 stationary props for district $i", props.size in 4..6)
                for (prop in props) {
                    assertFalse("Ambient prop ${prop.id} must strictly remain immovable", prop.isMovable)
                    assertTrue(
                        "Prop ${prop.id} at (${prop.row},${prop.col}) must be outside puzzle stage & exit corridor",
                        StreetCalibration.isSlotClearOfPuzzleAndExit(prop.row, prop.col, prop.axis, prop.length)
                    )
                    assertTrue(prop.perspectiveScale in 0.6f..1.0f)
                    if (prop.axis == VehicleAxis.HORIZONTAL) {
                        assertTrue("Horizontal prop ${prop.spriteKey} must use _ne asset", prop.spriteKey.endsWith("_ne"))
                    } else {
                        assertTrue("Vertical prop ${prop.spriteKey} must use _se asset", prop.spriteKey.endsWith("_se"))
                    }
                }
            }

            val roundA = StreetCalibration.generateRoundAmbientProps(districtIndex = i, levelNumber = 5, roundSeed = 1)
            val roundB = StreetCalibration.generateRoundAmbientProps(districtIndex = i, levelNumber = 5, roundSeed = 2)
            assertFalse(
                "Consecutive rounds should randomize stationary ambient layout in district $i",
                roundA.map { it.slotId to it.spriteKey } == roundB.map { it.slotId to it.spriteKey }
            )
        }
    }

    @Test
    fun `two stage splash screen starts on studio stage and studio logo asset exists`() {
        val defaultState = com.egyphs.agalaqoddam.ui.GameUiState()
        assertEquals(com.egyphs.agalaqoddam.ui.AppScreen.SPLASH_STUDIO, defaultState.currentScreen)
        assertEquals(
            listOf(
                com.egyphs.agalaqoddam.ui.AppScreen.SPLASH_STUDIO,
                com.egyphs.agalaqoddam.ui.AppScreen.SPLASH_GAME,
                com.egyphs.agalaqoddam.ui.AppScreen.REGION_MAP,
                com.egyphs.agalaqoddam.ui.AppScreen.GAMEPLAY
            ),
            com.egyphs.agalaqoddam.ui.AppScreen.entries
        )

        val drawableDir = listOf(
            File("src/main/res/drawable"),
            File("app/src/main/res/drawable")
        ).first { it.exists() }
        val studioLogo = File(drawableDir, "img_egyphs_studio_logo.png")
        assertTrue("Studio logo asset must exist", studioLogo.exists() && studioLogo.length() > 10_000L)
        val studioImg = ImageIO.read(studioLogo)
        assertNotNull(studioImg)
        assertEquals(0, (studioImg.getRGB(0, 0) ushr 24) and 0xFF)
    }

    @Test
    fun `launcher icons and foreground logo are cleanly masked with teal background and no webp conflicts`() {
        val resDir = listOf(
            File("src/main/res"),
            File("app/src/main/res")
        ).first { it.exists() }

        val fgImg = ImageIO.read(File(resDir, "drawable/img_app_logo_fg.png"))
        assertNotNull(fgImg)
        val fgCorners = listOf(
            fgImg.getRGB(0, 0),
            fgImg.getRGB(fgImg.width - 1, 0),
            fgImg.getRGB(0, fgImg.height - 1),
            fgImg.getRGB(fgImg.width - 1, fgImg.height - 1),
            fgImg.getRGB(fgImg.width / 2, fgImg.height - 1)
        )
        for (px in fgCorners) {
            val r = (px shr 16) and 0xFF
            val g = (px shr 8) and 0xFF
            val b = px and 0xFF
            assertTrue("Foreground edge pixel ($r,$g,$b) must match brand teal #108D87", r in 10..24 && g in 135..148 && b in 128..142)
        }

        val densities = listOf("mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi")
        for (density in densities) {
            val dir = File(resDir, "mipmap-$density")
            assertTrue("mipmap-$density must exist", dir.exists())
            assertFalse("No conflicting ic_launcher.webp in mipmap-$density", File(dir, "ic_launcher.webp").exists())
            assertFalse("No conflicting ic_launcher_round.webp in mipmap-$density", File(dir, "ic_launcher_round.webp").exists())
            assertTrue("ic_launcher.png must exist in mipmap-$density", File(dir, "ic_launcher.png").exists())
            assertTrue("ic_launcher_round.png must exist in mipmap-$density", File(dir, "ic_launcher_round.png").exists())
        }

        val roundIcon = ImageIO.read(File(resDir, "mipmap-xxxhdpi/ic_launcher_round.png"))
        assertNotNull(roundIcon)
        assertEquals("Round launcher corner must be transparent", 0, (roundIcon.getRGB(0, 0) ushr 24) and 0xFF)
        assertEquals("Round launcher bottom-right must be transparent", 0, (roundIcon.getRGB(roundIcon.width - 1, roundIcon.height - 1) ushr 24) and 0xFF)
        assertTrue("Round launcher center must be opaque", ((roundIcon.getRGB(roundIcon.width / 2, roundIcon.height / 2) ushr 24) and 0xFF) > 200)
    }

    @Test
    fun `play billing sku, responsive width tiers, and zero user-facing ad wording hold`() {
        assertEquals("agala_open_road_remove_ads", com.egyphs.agalaqoddam.billing.IapManager.SKU_OPEN_ROAD_VIP)
        val iapDefaults = com.egyphs.agalaqoddam.billing.IapUiState()
        assertEquals("agala_open_road_remove_ads", iapDefaults.productId)
        assertFalse(iapDefaults.isOwned)

        assertEquals(com.egyphs.agalaqoddam.ui.WindowWidthTier.COMPACT, com.egyphs.agalaqoddam.ui.widthTierFor(androidx.compose.ui.unit.Dp(320f)))
        assertEquals(com.egyphs.agalaqoddam.ui.WindowWidthTier.MEDIUM, com.egyphs.agalaqoddam.ui.widthTierFor(androidx.compose.ui.unit.Dp(390f)))
        assertEquals(com.egyphs.agalaqoddam.ui.WindowWidthTier.EXPANDED, com.egyphs.agalaqoddam.ui.widthTierFor(androidx.compose.ui.unit.Dp(600f)))

        val mainDir = listOf(File("src/main"), File("app/src/main")).first { it.exists() }
        val stringsText = File(mainDir, "res/values/strings.xml").readText()
        assertFalse("strings.xml must not contain user-facing ad copy", stringsText.contains("إعلان"))

        val uiFiles = File(mainDir, "java/com/example/ui").listFiles { f -> f.extension == "kt" }?.toList().orEmpty()
        assertTrue(uiFiles.isNotEmpty())
        for (file in uiFiles) {
            val codeWithoutComments = file.readLines()
                .filterNot { it.trimStart().startsWith("//") || it.trimStart().startsWith("*") }
                .joinToString("\n")
            assertFalse("${file.name} must not expose user-facing ad text", codeWithoutComments.contains("إعلان"))
        }
    }
}
