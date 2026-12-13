package com.egyphs.agalaqoddam.ui

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.egyphs.agalaqoddam.ads.AdManager
import com.egyphs.agalaqoddam.ads.RewardButtonState
import com.egyphs.agalaqoddam.audio.SoundEngine
import com.egyphs.agalaqoddam.billing.IapManager
import com.egyphs.agalaqoddam.engine.AmbientStreetPlacement
import com.egyphs.agalaqoddam.engine.BfsSolver
import com.egyphs.agalaqoddam.engine.BoardEngine
import com.egyphs.agalaqoddam.engine.BoardSnapshot
import com.egyphs.agalaqoddam.engine.GridCell
import com.egyphs.agalaqoddam.engine.LaneLevel
import com.egyphs.agalaqoddam.engine.LevelGenerator
import com.egyphs.agalaqoddam.engine.OptimalMove
import com.egyphs.agalaqoddam.engine.StreetCalibration
import com.egyphs.agalaqoddam.engine.VehicleAxis
import com.egyphs.agalaqoddam.engine.VehicleEntity
import com.egyphs.agalaqoddam.engine.VehicleKind
import com.egyphs.agalaqoddam.storage.ActiveLevelSnapshot
import com.egyphs.agalaqoddam.storage.LaneSaveData
import com.egyphs.agalaqoddam.storage.SaveManager
import com.egyphs.agalaqoddam.telemetry.FirebaseTelemetryLogger
import com.egyphs.agalaqoddam.telemetry.TelemetryLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.min
import kotlin.random.Random

enum class AppScreen {
    SPLASH_STUDIO,
    SPLASH_GAME,
    REGION_MAP,
    GAMEPLAY
}

sealed interface HintUiState {
    data object None : HintUiState
    data class Tier1Vehicle(val entityId: String) : HintUiState
    data class Tier2Arrow(val move: OptimalMove) : HintUiState
    data object Tier3Applied : HintUiState
}

data class GameUiState(
    val currentScreen: AppScreen = AppScreen.SPLASH_STUDIO,
    val levelSelectDistrictIndex: Int? = null,
    val activeLevel: LaneLevel = LevelGenerator.getLevel(1),
    val entities: List<VehicleEntity> = LevelGenerator.getLevel(1).entities,
    val ambientStreetProps: List<AmbientStreetPlacement> = StreetCalibration.generateRoundAmbientProps(0, 1, 1),
    val lastMovedEntityId: String? = null,
    val boardSessionVersion: Int = 0,
    val isLevelLoading: Boolean = false,
    val levelLoadError: String? = null,
    val pendingOpenLevelNumber: Int? = null,
    val moveCount: Int = 0,
    val effectiveMoves: Int = 0,
    val freeTacticalUndosRemaining: Int = 3,
    val undoStack: List<BoardSnapshot> = emptyList(),
    val hintState: HintUiState = HintUiState.None,
    val isSolvingHint: Boolean = false,
    val usedTier3AutoSolve: Boolean = false,
    val shakenEntityId: String? = null,
    val blockedImpactCell: GridCell? = null,
    val lastMovePositiveId: String? = null,
    val isAmbulancePathClear: Boolean = false,
    val pulsedTriggerCell: GridCell? = null,
    val collisionCalloutText: String? = null,
    val collisionCalloutVersion: Int = 0,
    val isDeadlockedZeroMoves: Boolean = false,
    val isOscillationDeadlock: Boolean = false,
    val showTutorialSlide: Boolean = false,
    val showTutorialConditional: Boolean = false,
    val isCelebratingWin: Boolean = false,
    val isLevelCompleted: Boolean = false,
    val interstitialPending: Boolean = false,
    val earnedStars: Int = 0,
    val appliedTwoMoveRewind: Boolean = false,
    val showPauseModal: Boolean = false,
    val showSettingsModal: Boolean = false,
    val returnToPauseAfterSettings: Boolean = false,
    val showUndoChoiceDialog: Boolean = false,
    val saveData: LaneSaveData = LaneSaveData()
) {
    val canOfferTwoMoveRewind: Boolean
        get() = isLevelCompleted &&
            !usedTier3AutoSolve &&
            !appliedTwoMoveRewind &&
            moveCount in (activeLevel.parMoves + 1)..(activeLevel.parMoves + 2)
}

class GameViewModel(
    application: Application,
    private val saveManager: SaveManager = SaveManager(application),
    private val telemetry: TelemetryLogger = FirebaseTelemetryLogger(application)
) : AndroidViewModel(application) {

    constructor(application: Application) : this(
        application = application,
        saveManager = SaveManager(application),
        telemetry = FirebaseTelemetryLogger(application)
    )

    val soundEngine = SoundEngine(application)
    val adManager = AdManager(soundEngine = soundEngine)
    val iapManager = IapManager(application) { owned ->
        onIapEntitlementUpdated(owned)
    }

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private val recentHashes = ArrayList<String>(12)
    private var levelOpenedAtMs: Long = System.currentTimeMillis()
    private var loggedFirstActionForLevel: Boolean = false

    private var splashSequenceJob: Job? = null
    private var openLevelJob: Job? = null
    private var winCelebrationJob: Job? = null
    private var calloutDismissJob: Job? = null
    private var audioPrefsPersistJob: Job? = null
    private var lastNavTriggerAtMs: Long = 0L
    private var lastVoiceIndex: Int? = null
    private var lastCollisionAtMs: Long = 0L
    private var lastReactionAtMs: Long = 0L

    // The brand line «عجلة قدام يا اسطي»: a signature heard at a few deliberate moments,
    // plus a small share of the wrong-move reactions so the pool does not repeat itself.
    private var lastBrandClipIndex: Int? = null
    private var lastBrandAtMs: Long = 0L
    private var brandPlaysThisLevel: Int = 0
    private var brandPlaysThisSession: Int = 0
    private var brandPlayedOnAppOpen: Boolean = false
    private val announcedDistrictsThisSession = mutableSetOf<Int>()
    private var roundSeedCounter: Int = 1

    init {
        startSplashSequence()
        viewModelScope.launch {
            val loaded = saveManager.load()
            val mapDistrictIdx = ((loaded.highestUnlockedLevel - 1) / LevelGenerator.LEVELS_PER_DISTRICT)
                .coerceIn(0, LevelGenerator.DISTRICTS.lastIndex)
            soundEngine.setActiveRegion(mapDistrictIdx)
            soundEngine.setInGameplay(false)
            syncSoundPreferences(loaded)
            adManager.setAdFreeUser(loaded.isAdFreeUser)
            iapManager.initialize(loaded.isAdFreeUser)
            _uiState.update { it.copy(saveData = loaded) }
        }
    }

    private fun startSplashSequence() {
        playBrandOnAppOpen()
        // No timing here on purpose. This runs from init(), i.e. before the first frame is
        // drawn, so a cold start slower than the hold time used to swallow the studio stage
        // entirely and jump straight to the game splash. The hold clock starts in
        // onSplashStageShown(), when the stage is actually on screen.
        splashSequenceJob?.cancel()
    }

    /**
     * Starts the hold timer for a splash stage that is now composed and visible.
     * Called from TwoStageSplashScreen so the delay is real screen time, not start-up time.
     */
    fun onSplashStageShown(stage: AppScreen) {
        if (_uiState.value.currentScreen != stage) return
        splashSequenceJob?.cancel()
        splashSequenceJob = viewModelScope.launch {
            delay(
                if (stage == AppScreen.SPLASH_STUDIO) SPLASH_STUDIO_HOLD_MS
                else SPLASH_GAME_HOLD_MS
            )
            val next = if (stage == AppScreen.SPLASH_STUDIO) AppScreen.SPLASH_GAME else AppScreen.REGION_MAP
            _uiState.update { state ->
                if (state.currentScreen == stage) state.copy(currentScreen = next) else state
            }
        }
    }

    fun advanceSplashOnTap() {
        when (_uiState.value.currentScreen) {
            AppScreen.SPLASH_STUDIO -> {
                splashSequenceJob?.cancel()
                _uiState.update { it.copy(currentScreen = AppScreen.SPLASH_GAME) }
                splashSequenceJob = viewModelScope.launch {
                    delay(SPLASH_GAME_HOLD_MS)
                    _uiState.update { state ->
                        if (state.currentScreen == AppScreen.SPLASH_GAME) {
                            state.copy(currentScreen = AppScreen.REGION_MAP)
                        } else state
                    }
                }
            }

            AppScreen.SPLASH_GAME -> {
                splashSequenceJob?.cancel()
                _uiState.update { it.copy(currentScreen = AppScreen.REGION_MAP) }
            }

            else -> Unit
        }
    }

    private fun syncSoundPreferences(save: LaneSaveData) {
        soundEngine.updatePreferences(
            music = save.musicEnabled,
            sfx = save.sfxEnabled,
            voices = save.voicesEnabled,
            ambience = save.ambienceEnabled,
            musicVol = save.musicVolume,
            ambienceVol = save.ambienceVolume,
            sfxVol = save.sfxVolume,
            voicesVol = save.voicesVolume
        )
    }

    private fun allowNavigationAction(minIntervalMs: Long = 320L): Boolean {
        val now = System.currentTimeMillis()
        if (now - lastNavTriggerAtMs < minIntervalMs) return false
        lastNavTriggerAtMs = now
        return true
    }

    fun startOrResumeCampaign() {
        if (!allowNavigationAction()) return
        soundEngine.playTapSelect()
        val save = _uiState.value.saveData
        val snap = save.activeLevelSnapshot
        if (snap != null && snap.levelNumber in 1..(LevelGenerator.CAMPAIGN_TOTAL_LEVELS + 60)) {
            openLevelInternal(snap.levelNumber, restoreSnapshot = snap)
        } else {
            openLevelInternal(save.highestUnlockedLevel.coerceAtLeast(1))
        }
    }

    fun openDistrictLevelSheet(districtIndex: Int) {
        if (!allowNavigationAction(250L)) return
        soundEngine.playTapSelect()
        val safeIdx = districtIndex.coerceIn(0, LevelGenerator.DISTRICTS.lastIndex)
        soundEngine.setActiveRegion(safeIdx)
        announceDistrictOnce(safeIdx)
        _uiState.update { it.copy(levelSelectDistrictIndex = safeIdx) }
    }

    fun closeLevelSelectSheet() {
        _uiState.update { it.copy(levelSelectDistrictIndex = null) }
    }

    fun openLevel(levelNumber: Int, restoreSnapshot: ActiveLevelSnapshot? = null) {
        if (!allowNavigationAction()) return
        soundEngine.playTapSelect()
        openLevelInternal(levelNumber, restoreSnapshot)
    }

    fun retryLoadLevel() {
        val retryNum = _uiState.value.pendingOpenLevelNumber
            ?: _uiState.value.activeLevel.levelNumber
        openLevelInternal(retryNum, restoreSnapshot = null)
    }

    private fun openLevelInternal(levelNumber: Int, restoreSnapshot: ActiveLevelSnapshot? = null) {
        val safeLevelNumber = levelNumber.coerceIn(1, LevelGenerator.CAMPAIGN_TOTAL_LEVELS + 60)
        splashSequenceJob?.cancel()
        winCelebrationJob?.cancel()
        openLevelJob?.cancel()

        _uiState.update {
            it.copy(
                currentScreen = AppScreen.GAMEPLAY,
                levelSelectDistrictIndex = null,
                showPauseModal = false,
                showSettingsModal = false,
                showUndoChoiceDialog = false,
                isCelebratingWin = false,
                isLevelCompleted = false,
                isLevelLoading = true,
                levelLoadError = null,
                pendingOpenLevelNumber = safeLevelNumber
            )
        }

        openLevelJob = viewModelScope.launch {
            try {
                val level = withContext(Dispatchers.Default) {
                    LevelGenerator.getLevel(safeLevelNumber)
                }

                var initialEntities = level.entities
                var moves = 0
                var freeUndos = 3
                var usedTier3 = false

                if (restoreSnapshot != null && restoreSnapshot.levelNumber == safeLevelNumber) {
                    val candidateRestored = level.entities.map { entity ->
                        val savedPos = restoreSnapshot.positions[entity.id]
                            ?: GridCell(entity.row, entity.col)
                        val len = entity.length.coerceIn(1, level.gridSize.coerceAtLeast(1))
                        val maxRow = if (entity.axis == VehicleAxis.VERTICAL) (level.gridSize - len).coerceAtLeast(0) else (level.gridSize - 1).coerceAtLeast(0)
                        val maxCol = if (entity.axis == VehicleAxis.HORIZONTAL) (level.gridSize - len).coerceAtLeast(0) else (level.gridSize - 1).coerceAtLeast(0)
                        val safeRow = savedPos.row.coerceIn(0, maxRow)
                        val safeCol = savedPos.col.coerceIn(0, maxCol)
                        val moved = entity.kind == VehicleKind.CONDITIONAL_BLOCKER &&
                            entity.id in restoreSnapshot.conditionalMovedIds &&
                            (safeRow != entity.initialRow || safeCol != entity.initialCol)
                        entity.copy(row = safeRow, col = safeCol, hasMoved = moved)
                    }
                    if (BoardEngine.hasValidBoundsAndNoOverlap(candidateRestored, level.gridSize)) {
                        initialEntities = candidateRestored
                        moves = restoreSnapshot.moveCount.coerceAtLeast(0)
                        freeUndos = restoreSnapshot.freeTacticalUndosRemaining.coerceIn(0, 99)
                        usedTier3 = restoreSnapshot.usedTier3AutoSolve
                    }
                }

                if (!BoardEngine.hasValidBoundsAndNoOverlap(initialEntities, level.gridSize)) {
                    throw IllegalStateException("بيانات المستوى غير مكتملة")
                }

                recentHashes.clear()
                recentHashes.add(BoardEngine.boardHash(initialEntities))
                levelOpenedAtMs = System.currentTimeMillis()
                loggedFirstActionForLevel = false
                calloutDismissJob?.cancel()
                brandPlaysThisLevel = 0
                soundEngine.setModalDucked(false)
                soundEngine.setInGameplay(true)
                soundEngine.setActiveRegion(level.districtIndex)
                announceDistrictOnce(level.districtIndex)

                val nextRoundSeed = ++roundSeedCounter
                val roundAmbientProps = StreetCalibration.generateRoundAmbientProps(
                    districtIndex = level.districtIndex,
                    levelNumber = safeLevelNumber,
                    roundSeed = nextRoundSeed
                )

                _uiState.update { state ->
                    state.copy(
                        currentScreen = AppScreen.GAMEPLAY,
                        levelSelectDistrictIndex = null,
                        activeLevel = level,
                        entities = initialEntities,
                        ambientStreetProps = roundAmbientProps,
                        lastMovedEntityId = null,
                        boardSessionVersion = state.boardSessionVersion + 1,
                        isLevelLoading = false,
                        levelLoadError = null,
                        pendingOpenLevelNumber = null,
                        moveCount = moves,
                        effectiveMoves = moves,
                        freeTacticalUndosRemaining = freeUndos,
                        undoStack = emptyList(),
                        hintState = HintUiState.None,
                        isSolvingHint = false,
                        usedTier3AutoSolve = usedTier3,
                        shakenEntityId = null,
                        blockedImpactCell = null,
                        lastMovePositiveId = null,
                        isAmbulancePathClear = BoardEngine.isAmbulancePathClear(initialEntities, level.gridSize),
                        pulsedTriggerCell = null,
                        collisionCalloutText = null,
                        isDeadlockedZeroMoves = !BoardEngine.hasAnyLegalMove(initialEntities, level.gridSize),
                        isOscillationDeadlock = false,
                        showTutorialSlide = level.isTutorialSlide && moves == 0,
                        showTutorialConditional = level.isTutorialConditional && moves == 0,
                        isCelebratingWin = false,
                        isLevelCompleted = false,
                        earnedStars = 0,
                        appliedTwoMoveRewind = false,
                        showPauseModal = false,
                        showUndoChoiceDialog = false
                    )
                }
                telemetry.logLevelStart(safeLevelNumber)
                persistActiveSnapshot()
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(
                        isLevelLoading = false,
                        levelLoadError = "حصل عطل مفاجئ في شارع المستوى ${com.egyphs.agalaqoddam.engine.ArabicNumerals.format(safeLevelNumber)}. جرّب تاني!",
                        pendingOpenLevelNumber = safeLevelNumber
                    )
                }
            }
        }
    }

    fun backToRegionMap() {
        if (!allowNavigationAction(250L)) return
        splashSequenceJob?.cancel()
        winCelebrationJob?.cancel()
        openLevelJob?.cancel()
        calloutDismissJob?.cancel()
        soundEngine.playTapSelect()
        val mapDistrictIdx = ((_uiState.value.saveData.highestUnlockedLevel - 1) / LevelGenerator.LEVELS_PER_DISTRICT)
            .coerceIn(0, LevelGenerator.DISTRICTS.lastIndex)
        soundEngine.setModalDucked(false)
        soundEngine.setInGameplay(false)
        soundEngine.setActiveRegion(mapDistrictIdx)
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.REGION_MAP,
                showPauseModal = false,
                showSettingsModal = false,
                showUndoChoiceDialog = false,
                returnToPauseAfterSettings = false,
                isCelebratingWin = false,
                isLevelCompleted = false,
                isLevelLoading = false,
                levelLoadError = null,
                collisionCalloutText = null,
                levelSelectDistrictIndex = null
            )
        }
    }

    fun onBlockedOrLockedInteraction(entity: VehicleEntity) {
        triggerCollisionFeedback(
            entityId = entity.id,
            triggerCell = if (entity.kind == VehicleKind.CONDITIONAL_BLOCKER) entity.unlockTriggerCell else null,
            impactCell = GridCell(entity.row, entity.col),
            bypassCooldown = true
        )
    }

    fun onDragCollision(entityId: String, impactCell: GridCell? = null) {
        triggerCollisionFeedback(
            entityId = entityId,
            triggerCell = null,
            impactCell = impactCell,
            bypassCooldown = false
        )
    }

    private fun triggerCollisionFeedback(
        entityId: String,
        triggerCell: GridCell?,
        impactCell: GridCell?,
        bypassCooldown: Boolean
    ) {
        val now = System.currentTimeMillis()
        if (!bypassCooldown && (now - lastCollisionAtMs) < 650L) return
        lastCollisionAtMs = now

        soundEngine.playBlockedThud()
        triggerHaptic(light = false)

        val showNewReaction = bypassCooldown || SoundEngine.canTriggerVoice(lastReactionAtMs, now)
        var nextReactionText: String? = null
        if (showNewReaction) {
            lastReactionAtMs = now
            if (shouldUseBrandLine(now) && playBrandLine(BRAND_MIN_GAP_MS, countAgainstLevel = true)) {
                nextReactionText = BRAND_LINE
            } else {
                val clipIndex = pickNextCollisionVoiceIndex(lastVoiceIndex, EGYPTIAN_COLLISION_VOICES.size)
                lastVoiceIndex = clipIndex
                val phrase = EGYPTIAN_COLLISION_VOICES[clipIndex]
                soundEngine.playCollisionVoice(clipIndex, phrase, ignoreCooldown = true)
                nextReactionText = phrase
            }
        }

        val nextVersion = if (nextReactionText != null) {
            _uiState.value.collisionCalloutVersion + 1
        } else {
            _uiState.value.collisionCalloutVersion
        }

        _uiState.update {
            it.copy(
                shakenEntityId = entityId,
                blockedImpactCell = impactCell ?: it.blockedImpactCell,
                pulsedTriggerCell = triggerCell ?: it.pulsedTriggerCell,
                collisionCalloutText = nextReactionText ?: it.collisionCalloutText,
                collisionCalloutVersion = nextVersion
            )
        }

        if (nextReactionText != null) {
            calloutDismissJob?.cancel()
            calloutDismissJob = viewModelScope.launch {
                delay(2_200L)
                _uiState.update { state ->
                    if (state.collisionCalloutVersion == nextVersion) {
                        state.copy(collisionCalloutText = null)
                    } else state
                }
            }
        }

        viewModelScope.launch {
            delay(440L)
            _uiState.update { state ->
                if (state.shakenEntityId == entityId) {
                    state.copy(shakenEntityId = null, blockedImpactCell = null, pulsedTriggerCell = null)
                } else state
            }
        }
    }

    /**
     * A brand line is a signature, so it only takes a share of the wrong-move reactions:
     * at most a couple per level, with a long gap between two of them, and never once
     * the session budget is spent.
     */
    private fun shouldUseBrandLine(now: Long): Boolean {
        if (brandPlaysThisLevel >= BRAND_MAX_PER_LEVEL) return false
        if (brandPlaysThisSession >= BRAND_MAX_PER_SESSION) return false
        if (lastBrandAtMs > 0L && (now - lastBrandAtMs) < BRAND_MIN_GAP_MS) return false
        return Random.nextInt(100) < BRAND_COLLISION_SHARE_PERCENT
    }

    /** One line when the game opens, once per process, after the splash has settled. */
    private fun playBrandOnAppOpen() {
        if (brandPlayedOnAppOpen) return
        viewModelScope.launch {
            delay(BRAND_APP_OPEN_DELAY_MS)
            if (playBrandLine(BRAND_SIGNATURE_GAP_MS, countAgainstLevel = false)) {
                brandPlayedOnAppOpen = true
            }
        }
    }

    /** One line the first time a district is entered in this session. */
    private fun announceDistrictOnce(districtIndex: Int) {
        val safe = districtIndex.coerceIn(0, LevelGenerator.DISTRICTS.lastIndex)
        if (safe in announcedDistrictsThisSession) return
        if (playBrandLine(BRAND_SIGNATURE_GAP_MS, countAgainstLevel = false)) {
            announcedDistrictsThisSession.add(safe)
        }
    }

    private fun playBrandLine(minGapMs: Long, countAgainstLevel: Boolean): Boolean {
        val now = System.currentTimeMillis()
        if (brandPlaysThisSession >= BRAND_MAX_PER_SESSION) return false
        if (lastBrandAtMs > 0L && (now - lastBrandAtMs) < minGapMs) return false
        val clipIndex = pickNextBrandClipIndex(lastBrandClipIndex)
        if (!soundEngine.playBrandVoice(clipIndex)) return false
        lastBrandClipIndex = clipIndex
        lastBrandAtMs = now
        brandPlaysThisSession += 1
        if (countAgainstLevel) brandPlaysThisLevel += 1
        return true
    }

    fun onDragCommit(entityId: String, targetCoord: Int) {
        val state = _uiState.value
        if (state.isLevelCompleted || state.isCelebratingWin || state.isLevelLoading || state.levelLoadError != null) {
            return
        }
        val beforeEntities = state.entities
        val targetEntity = beforeEntities.firstOrNull { it.id == entityId } ?: return
        if (!BoardEngine.isUnlocked(targetEntity, beforeEntities)) {
            onBlockedOrLockedInteraction(targetEntity)
            return
        }

        val snapshotBefore = BoardEngine.snapshotOf(beforeEntities, state.moveCount)
        val (afterEntities, moved) = BoardEngine.applyMove(
            beforeEntities,
            entityId,
            targetCoord,
            state.activeLevel.gridSize
        )
        if (!moved) return
        if (!BoardEngine.hasValidBoundsAndNoOverlap(afterEntities, state.activeLevel.gridSize)) return

        // Detect newly unlocked conditional blocker to ring chime
        val newlyUnlocked = afterEntities.any { after ->
            after.kind == VehicleKind.CONDITIONAL_BLOCKER &&
                BoardEngine.isUnlocked(after, afterEntities) &&
                beforeEntities.firstOrNull { it.id == after.id }
                    ?.let { !BoardEngine.isUnlocked(it, beforeEntities) } == true
        }
        if (newlyUnlocked) {
            soundEngine.playUnlockChime()
        }

        if (!loggedFirstActionForLevel) {
            loggedFirstActionForLevel = true
            val sec = ((System.currentTimeMillis() - levelOpenedAtMs) / 1000L).toInt().coerceAtLeast(0)
            telemetry.logFirstActionSuccess(state.activeLevel.levelNumber, sec)
        }

        val newMoves = state.moveCount + 1
        val newStack = (state.undoStack + snapshotBefore).takeLast(100)
        val hash = BoardEngine.boardHash(afterEntities)
        recentHashes.add(hash)
        if (recentHashes.size > 8) recentHashes.removeAt(0)

        val oscillation = isTwoStateOscillation(recentHashes)
        val solved = BoardEngine.isSolved(afterEntities)
        val zeroMovesLeft = !solved && !BoardEngine.hasAnyLegalMove(afterEntities, state.activeLevel.gridSize)

        val stars = if (solved) computeStars(newMoves, state.activeLevel.parMoves, state.usedTier3AutoSolve) else 0
        if (solved) {
            soundEngine.playWinStinger()
            triggerHaptic(light = false)
            telemetry.logLevelComplete(
                state.activeLevel.levelNumber,
                newMoves,
                state.activeLevel.parMoves,
                stars
            )
        } else {
            triggerHaptic(light = true)
        }

        val tutorialConditionalDone = !state.showTutorialConditional ||
            newlyUnlocked ||
            targetEntity.kind == VehicleKind.CONDITIONAL_BLOCKER

        val pathClear = solved || BoardEngine.isAmbulancePathClear(afterEntities, state.activeLevel.gridSize)

        _uiState.update {
            it.copy(
                entities = afterEntities,
                lastMovedEntityId = entityId,
                lastMovePositiveId = entityId,
                isAmbulancePathClear = pathClear,
                blockedImpactCell = null,
                moveCount = newMoves,
                effectiveMoves = newMoves,
                undoStack = newStack,
                hintState = HintUiState.None,
                isDeadlockedZeroMoves = zeroMovesLeft,
                isOscillationDeadlock = oscillation,
                showTutorialSlide = false,
                showTutorialConditional = if (tutorialConditionalDone) false else it.showTutorialConditional,
                isCelebratingWin = solved,
                isLevelCompleted = false,
                earnedStars = stars
            )
        }

        if (!solved) {
            viewModelScope.launch {
                delay(380L)
                _uiState.update { cur ->
                    if (cur.lastMovePositiveId == entityId) cur.copy(lastMovePositiveId = null) else cur
                }
            }
        }

        if (solved) {
            recordVictory(state.activeLevel.levelNumber, newMoves, stars)
            winCelebrationJob?.cancel()
            val levelNum = state.activeLevel.levelNumber
            val isFirstSession = state.saveData.isFirstSessionCompleted
            val canShowInterstitial = adManager.canShowInterstitial(levelNum, isFirstSession)
            winCelebrationJob = viewModelScope.launch {
                delay(1_300L)
                _uiState.update { current ->
                    if (current.isCelebratingWin) {
                        if (canShowInterstitial) {
                            current.copy(isCelebratingWin = false, interstitialPending = true)
                        } else {
                            current.copy(isCelebratingWin = false, isLevelCompleted = true)
                        }
                    } else current
                }
            }
        } else {
            persistActiveSnapshot()
        }
    }

    fun onUndoClick() {
        val state = _uiState.value
        if (state.undoStack.isEmpty() || state.isLevelCompleted || state.isCelebratingWin || state.isLevelLoading) return
        if (state.freeTacticalUndosRemaining > 0) {
            performTacticalUndo()
        } else {
            _uiState.update { it.copy(showUndoChoiceDialog = true) }
        }
    }

    fun performTacticalUndo() {
        val state = _uiState.value
        val snap = state.undoStack.lastOrNull() ?: return
        val restored = BoardEngine.restoreSnapshot(state.entities, snap, state.activeLevel.gridSize)
        if (!BoardEngine.hasValidBoundsAndNoOverlap(restored, state.activeLevel.gridSize)) return
        val newMoves = (state.moveCount - 1).coerceAtLeast(0)
        val remainingTactical = (state.freeTacticalUndosRemaining - 1).coerceAtLeast(0)
        applyRestoredState(restored, state.undoStack.dropLast(1), newMoves, remainingTactical, isTactical = true)
    }

    fun performFreePositionRewind() {
        val state = _uiState.value
        val snap = state.undoStack.lastOrNull() ?: return
        val restored = BoardEngine.restoreSnapshot(state.entities, snap, state.activeLevel.gridSize)
        if (!BoardEngine.hasValidBoundsAndNoOverlap(restored, state.activeLevel.gridSize)) return
        applyRestoredState(
            restored = restored,
            newStack = state.undoStack.dropLast(1),
            newMoves = state.moveCount,
            remainingTactical = state.freeTacticalUndosRemaining,
            isTactical = false
        )
    }

    fun grantExtraTacticalUndosFromReward() {
        telemetry.logAdRewardEarned("extra_undos")
        _uiState.update {
            it.copy(
                freeTacticalUndosRemaining = it.freeTacticalUndosRemaining + 3,
                showUndoChoiceDialog = false
            )
        }
        performTacticalUndo()
    }

    fun dismissUndoChoiceDialog() {
        _uiState.update { it.copy(showUndoChoiceDialog = false) }
    }

    private fun applyRestoredState(
        restored: List<VehicleEntity>,
        newStack: List<BoardSnapshot>,
        newMoves: Int,
        remainingTactical: Int,
        isTactical: Boolean
    ) {
        soundEngine.playUndoSwoosh()
        triggerHaptic(light = true)
        recentHashes.clear()
        recentHashes.add(BoardEngine.boardHash(restored))
        telemetry.logUndoUsed(_uiState.value.activeLevel.levelNumber, newMoves, isTactical)

        _uiState.update {
            it.copy(
                entities = restored,
                lastMovedEntityId = null,
                lastMovePositiveId = null,
                blockedImpactCell = null,
                isAmbulancePathClear = BoardEngine.isAmbulancePathClear(restored, it.activeLevel.gridSize),
                undoStack = newStack,
                moveCount = newMoves,
                effectiveMoves = newMoves,
                freeTacticalUndosRemaining = remainingTactical,
                hintState = HintUiState.None,
                isDeadlockedZeroMoves = !BoardEngine.hasAnyLegalMove(restored, it.activeLevel.gridSize),
                isOscillationDeadlock = false,
                showUndoChoiceDialog = false
            )
        }
        persistActiveSnapshot()
    }

    fun onResetLevel() {
        if (!allowNavigationAction(250L)) return
        soundEngine.playUndoSwoosh()
        openLevelInternal(_uiState.value.activeLevel.levelNumber)
    }

    fun isFreeDailyHintAvailable(): Boolean {
        val save = _uiState.value.saveData
        val today = saveManager.todayDateKey()
        return save.isAdFreeUser || save.dailyFreeHintDate != today || save.dailyFreeHintsUsed < 1
    }

    fun onHintAuthorized(fromRewardedAd: Boolean) {
        val state = _uiState.value
        if (state.isLevelCompleted || state.isCelebratingWin || state.isLevelLoading || state.isSolvingHint) return

        val capturedEntities = state.entities
        val capturedLevelNum = state.activeLevel.levelNumber
        val capturedGridSize = state.activeLevel.gridSize
        val capturedHintState = state.hintState
        val capturedIsAdFree = state.saveData.isAdFreeUser

        _uiState.update { it.copy(isSolvingHint = true) }

        viewModelScope.launch {
            val optimal = withContext(Dispatchers.Default) {
                BfsSolver.nextOptimalMove(capturedEntities, capturedGridSize)
            }
            if (optimal == null) {
                _uiState.update { it.copy(isSolvingHint = false) }
                return@launch
            }

            soundEngine.playHintSparkle()
            if (fromRewardedAd) {
                telemetry.logAdRewardEarned("move_hint")
            } else if (capturedHintState == HintUiState.None && !capturedIsAdFree) {
                val today = saveManager.todayDateKey()
                val updated = saveManager.update { current ->
                    val usedToday = if (current.dailyFreeHintDate == today) current.dailyFreeHintsUsed else 0
                    current.copy(
                        dailyFreeHintDate = today,
                        dailyFreeHintsUsed = usedToday + 1
                    )
                }
                _uiState.update { it.copy(saveData = updated) }
            }

            when (capturedHintState) {
                HintUiState.None, HintUiState.Tier3Applied -> {
                    telemetry.logHintRequested(capturedLevelNum, tier = 1, source = if (fromRewardedAd) "ad" else "free")
                    _uiState.update { it.copy(isSolvingHint = false, hintState = HintUiState.Tier1Vehicle(optimal.entityId)) }
                }
                is HintUiState.Tier1Vehicle -> {
                    telemetry.logHintRequested(capturedLevelNum, tier = 2, source = if (fromRewardedAd) "ad" else "free")
                    _uiState.update { it.copy(isSolvingHint = false, hintState = HintUiState.Tier2Arrow(optimal)) }
                }
                is HintUiState.Tier2Arrow -> {
                    _uiState.update {
                        it.copy(
                            isSolvingHint = false,
                            usedTier3AutoSolve = true,
                            hintState = HintUiState.Tier3Applied
                        )
                    }
                    val targetEntity = _uiState.value.entities.firstOrNull { it.id == optimal.entityId }
                    if (targetEntity != null) {
                        val coord = if (targetEntity.axis == VehicleAxis.HORIZONTAL) {
                            optimal.targetCol
                        } else {
                            optimal.targetRow
                        }
                        onDragCommit(optimal.entityId, coord)
                    }
                    telemetry.logHintRequested(capturedLevelNum, tier = 3, source = if (fromRewardedAd) "ad" else "free")
                }
            }
        }
    }

    fun applyVictoryTwoMoveRewind() {
        val state = _uiState.value
        if (!state.canOfferTwoMoveRewind) return
        telemetry.logAdRewardEarned("star_retry")
        val par = state.activeLevel.parMoves
        val improvedMoves = (state.moveCount - 2).coerceAtLeast(par)
        val upgradedStars = computeStars(improvedMoves, par, usedTier3 = false)

        _uiState.update {
            it.copy(
                effectiveMoves = improvedMoves,
                earnedStars = upgradedStars,
                appliedTwoMoveRewind = true
            )
        }
        recordVictory(state.activeLevel.levelNumber, improvedMoves, upgradedStars)
    }

    fun goToNextLevel() {
        if (!allowNavigationAction(350L)) return
        val state = _uiState.value
        val candidateNext = state.activeLevel.levelNumber + 1
        val highestUnlocked = state.saveData.highestUnlockedLevel
        // Never open a level the player has not unlocked yet.
        if (candidateNext > highestUnlocked) {
            backToRegionMap()
            return
        }
        val nextNum = candidateNext.coerceAtMost(LevelGenerator.CAMPAIGN_TOTAL_LEVELS + 60)
        soundEngine.playTapSelect()
        openLevelInternal(nextNum)
    }

    fun setPauseModalVisible(visible: Boolean) {
        soundEngine.playTapSelect()
        soundEngine.setModalDucked(visible)
        _uiState.update { it.copy(showPauseModal = visible) }
    }

    fun openSettings(fromPause: Boolean = false) {
        if (!allowNavigationAction(200L)) return
        soundEngine.playTapSelect()
        soundEngine.setModalDucked(true)
        _uiState.update {
            it.copy(
                showPauseModal = false,
                showSettingsModal = true,
                returnToPauseAfterSettings = fromPause
            )
        }
    }

    fun closeSettings() {
        soundEngine.playTapSelect()
        val reopenPause = _uiState.value.returnToPauseAfterSettings && _uiState.value.currentScreen == AppScreen.GAMEPLAY
        soundEngine.setModalDucked(reopenPause)
        _uiState.update { state ->
            state.copy(
                showSettingsModal = false,
                showPauseModal = state.returnToPauseAfterSettings && state.currentScreen == AppScreen.GAMEPLAY,
                returnToPauseAfterSettings = false
            )
        }
    }

    fun toggleMusic(enabled: Boolean) {
        updateAudioSave { it.copy(musicEnabled = enabled) }
        soundEngine.playTapSelect()
    }

    fun toggleAmbience(enabled: Boolean) {
        updateAudioSave { it.copy(ambienceEnabled = enabled) }
        soundEngine.playTapSelect()
    }

    fun toggleSfx(enabled: Boolean) {
        updateAudioSave { it.copy(sfxEnabled = enabled) }
        if (enabled) soundEngine.playTapSelect()
    }

    fun toggleVoices(enabled: Boolean) {
        updateAudioSave { it.copy(voicesEnabled = enabled) }
        soundEngine.playTapSelect()
    }

    fun setMusicVolume(volume: Float) {
        updateAudioSave(debounced = true) { it.copy(musicVolume = volume.coerceIn(0f, 1f)) }
    }

    fun setAmbienceVolume(volume: Float) {
        updateAudioSave(debounced = true) { it.copy(ambienceVolume = volume.coerceIn(0f, 1f)) }
    }

    fun setSfxVolume(volume: Float) {
        updateAudioSave(debounced = true) { it.copy(sfxVolume = volume.coerceIn(0f, 1f)) }
    }

    fun setVoicesVolume(volume: Float) {
        updateAudioSave(debounced = true) { it.copy(voicesVolume = volume.coerceIn(0f, 1f)) }
    }

    private fun updateAudioSave(
        debounced: Boolean = false,
        transform: (LaneSaveData) -> LaneSaveData
    ) {
        val nextSave = transform(_uiState.value.saveData)
        syncSoundPreferences(nextSave)
        _uiState.update { it.copy(saveData = nextSave) }

        audioPrefsPersistJob?.cancel()
        audioPrefsPersistJob = viewModelScope.launch {
            if (debounced) delay(160L)
            val persisted = saveManager.update { current ->
                current.copy(
                    musicEnabled = nextSave.musicEnabled,
                    ambienceEnabled = nextSave.ambienceEnabled,
                    sfxEnabled = nextSave.sfxEnabled,
                    voicesEnabled = nextSave.voicesEnabled,
                    musicVolume = nextSave.musicVolume,
                    ambienceVolume = nextSave.ambienceVolume,
                    sfxVolume = nextSave.sfxVolume,
                    voicesVolume = nextSave.voicesVolume
                )
            }
            _uiState.update { it.copy(saveData = persisted) }
        }
    }

    fun toggleHaptics(enabled: Boolean) {
        soundEngine.playTapSelect()
        viewModelScope.launch {
            val updated = saveManager.update { it.copy(hapticsEnabled = enabled) }
            _uiState.update { it.copy(saveData = updated) }
        }
    }

    fun purchaseVipRemoveAds(activity: Activity?) {
        soundEngine.playTapSelect()
        if (activity == null) return
        iapManager.launchPurchase(activity)
    }

    fun restorePurchases() {
        soundEngine.playTapSelect()
        iapManager.restorePurchases(userInitiated = true)
    }

    /** Trigger interstitial after level completion if policy allows (cooldown, first-session skip, etc.). */
    fun showInterstitialIfAllowed(
        activity: Activity,
        levelNumber: Int,
        isFirstSessionCompleted: Boolean,
        onComplete: () -> Unit
    ) {
        adManager.maybeShowInterstitial(activity, levelNumber, isFirstSessionCompleted, onComplete)
    }

    /** Called when interstitial flow finishes; clears pending flag and opens the result modal. */
    fun completeLevelAfterInterstitial() {
        _uiState.update { it.copy(interstitialPending = false, isLevelCompleted = true) }
    }

    private fun onIapEntitlementUpdated(adFree: Boolean) {
        adManager.setAdFreeUser(adFree)
        viewModelScope.launch {
            val updated = saveManager.update { it.copy(isAdFreeUser = adFree) }
            _uiState.update { it.copy(saveData = updated) }
        }
    }

    private fun recordVictory(levelNumber: Int, movesTaken: Int, stars: Int) {
        viewModelScope.launch {
            val updated = saveManager.update { current ->
                val newStarsMap = current.starsByLevel.toMutableMap()
                newStarsMap[levelNumber] = maxOf(newStarsMap[levelNumber] ?: 0, stars)

                val newBestMap = current.bestMovesByLevel.toMutableMap()
                val prevBest = newBestMap[levelNumber]
                newBestMap[levelNumber] = if (prevBest == null || prevBest <= 0) {
                    movesTaken
                } else {
                    min(prevBest, movesTaken)
                }

                current.copy(
                    highestUnlockedLevel = maxOf(current.highestUnlockedLevel, levelNumber + 1),
                    starsByLevel = newStarsMap,
                    bestMovesByLevel = newBestMap,
                    activeLevelSnapshot = null,
                    isFirstSessionCompleted = true
                )
            }
            _uiState.update { it.copy(saveData = updated) }
        }
    }

    private fun persistActiveSnapshot() {
        val state = _uiState.value
        val snap = ActiveLevelSnapshot(
            levelNumber = state.activeLevel.levelNumber,
            positions = state.entities.associate { it.id to GridCell(it.row, it.col) },
            conditionalMovedIds = state.entities
                .filter { it.kind == VehicleKind.CONDITIONAL_BLOCKER && it.hasMoved }
                .map { it.id }
                .toSet(),
            moveCount = state.moveCount,
            freeTacticalUndosRemaining = state.freeTacticalUndosRemaining,
            usedTier3AutoSolve = state.usedTier3AutoSolve
        )
        viewModelScope.launch {
            val updated = saveManager.update { it.copy(activeLevelSnapshot = snap) }
            _uiState.update { it.copy(saveData = updated) }
        }
    }

    private fun triggerHaptic(light: Boolean) {
        if (!_uiState.value.saveData.hapticsEnabled) return
        try {
            val ctx = getApplication<Application>()
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val mgr = ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                mgr?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(
                    VibrationEffect.createOneShot(
                        if (light) 18L else 42L,
                        if (light) 70 else 150
                    )
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(if (light) 18L else 42L)
            }
        } catch (_: Throwable) {
        }
    }

    override fun onCleared() {
        splashSequenceJob?.cancel()
        winCelebrationJob?.cancel()
        openLevelJob?.cancel()
        calloutDismissJob?.cancel()
        audioPrefsPersistJob?.cancel()
        iapManager.release()
        soundEngine.release()
        super.onCleared()
    }

    companion object {
        val EGYPTIAN_COLLISION_VOICES = listOf(
            "متحاسب يا أسطى!",
            "خد بالك وانت راجع ياعمّنا!",
            "على مهلك، الدنيا زحمة خلقة!",
            "إيه يا عم، شايفني شفاف ولا إيه؟!",
            "استنى أما السكة تفتح يا كابتن!",
            "واحدة واحدة، انت هتطير ولا إيه!"
        )

        /** The brand line, as it is spoken and as it reads in the on-screen callout. */
        const val BRAND_LINE = "عجلة قدام يا اسطي!"

        /** Number of bundled reads of the brand line: voice_agala_1 to 4 in assets/voices. */
        const val BRAND_CLIP_COUNT = 4

        private const val BRAND_MAX_PER_LEVEL = 2
        private const val BRAND_MAX_PER_SESSION = 10
        private const val BRAND_MIN_GAP_MS = 12_000L
        private const val BRAND_SIGNATURE_GAP_MS = 4_000L
        private const val BRAND_COLLISION_SHARE_PERCENT = 25
        private const val BRAND_APP_OPEN_DELAY_MS = 600L

        /**
         * How long each splash stage stays on screen, counted from the stage's first frame.
         * The studio logo fades in over 380 ms, so 1_300 ms gives it about a second at full
         * opacity before the game splash replaces it.
         */
        private const val SPLASH_STUDIO_HOLD_MS = 1_300L
        private const val SPLASH_GAME_HOLD_MS = 1_250L

        /**
         * Picks a random voice clip index in [0, count) while strictly avoiding repeating [lastIndex]
         * twice in a row whenever [count] > 1.
         */
        fun pickNextCollisionVoiceIndex(
            lastIndex: Int?,
            count: Int = EGYPTIAN_COLLISION_VOICES.size,
            random: Random = Random.Default
        ): Int {
            if (count <= 1) return 0
            if (lastIndex == null || lastIndex !in 0 until count) {
                return random.nextInt(count)
            }
            val pick = random.nextInt(count - 1)
            return if (pick >= lastIndex) pick + 1 else pick
        }

        /** Same no-immediate-repeat rotation as the collision clips, over the brand reads. */
        fun pickNextBrandClipIndex(lastIndex: Int?, random: Random = Random.Default): Int =
            pickNextCollisionVoiceIndex(lastIndex, BRAND_CLIP_COUNT, random)

        fun computeStars(effectiveMoves: Int, parMoves: Int, usedTier3: Boolean): Int {
            if (usedTier3) return 1
            return when {
                effectiveMoves <= parMoves -> 3
                effectiveMoves <= parMoves + 2 -> 2
                else -> 1
            }
        }

        fun isTwoStateOscillation(hashes: List<String>): Boolean {
            if (hashes.size < 6) return false
            val n = hashes.size
            val a = hashes[n - 1]
            val b = hashes[n - 2]
            return a != b &&
                hashes[n - 3] == a &&
                hashes[n - 4] == b &&
                hashes[n - 5] == a &&
                hashes[n - 6] == b
        }
    }
}
