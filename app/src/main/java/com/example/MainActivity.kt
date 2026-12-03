package com.example

import android.media.AudioManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.example.engine.LevelGenerator
import com.example.ui.AppScreen
import com.example.ui.GameViewModel
import com.example.ui.GameplayScreen
import com.example.ui.LevelResultModal
import com.example.ui.LevelSelectSheet
import com.example.ui.PauseModal
import com.example.ui.RegionMapScreen
import com.example.ui.SettingsModal
import com.example.ui.TwoStageSplashScreen
import com.example.ui.UndoChoiceDialog
import com.example.ui.theme.AgalaQoddamTheme

class MainActivity : ComponentActivity() {

    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        volumeControlStream = AudioManager.STREAM_MUSIC
        viewModel.adManager.initialize(this)

        setContent {
            AgalaQoddamTheme {
                // App UI runs RTL for Arabic primary; puzzle board internally pins LTR coordinates
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    val state by viewModel.uiState.collectAsState()
                    val isRewardedLoaded by viewModel.adManager.isRewardedAdLoaded.collectAsState()
                    val isAdFree by viewModel.adManager.isAdFreeUser.collectAsState()
                    val iapState by viewModel.iapManager.uiState.collectAsState()

                    AnimatedContent(
                        targetState = state.currentScreen,
                        transitionSpec = {
                            (fadeIn(tween(260)) + scaleIn(initialScale = 0.97f, animationSpec = tween(260))) togetherWith
                                fadeOut(tween(180))
                        },
                        label = "screen_transition"
                    ) { screen ->
                        when (screen) {
                            AppScreen.SPLASH_STUDIO, AppScreen.SPLASH_GAME -> {
                                TwoStageSplashScreen(
                                    stage = screen,
                                    onTapAdvance = { viewModel.advanceSplashOnTap() }
                                )
                            }

                            AppScreen.REGION_MAP -> {
                                RegionMapScreen(
                                    state = state,
                                    onPlayNow = { viewModel.startOrResumeCampaign() },
                                    onOpenDistrict = { idx -> viewModel.openDistrictLevelSheet(idx) },
                                    onOpenSettings = { viewModel.openSettings(fromPause = false) }
                                )
                            }

                            AppScreen.GAMEPLAY -> {
                                GameplayScreen(
                                    state = state,
                                    adManager = viewModel.adManager,
                                    soundEngine = viewModel.soundEngine,
                                    onDragCommit = { id, coord -> viewModel.onDragCommit(id, coord) },
                                    onBlockedTap = { entity -> viewModel.onBlockedOrLockedInteraction(entity) },
                                    onDragCollision = { id, cell -> viewModel.onDragCollision(id, cell) },
                                    onUndoClick = { viewModel.onUndoClick() },
                                    onResetClick = { viewModel.onResetLevel() },
                                    onRetryLoad = { viewModel.retryLoadLevel() },
                                    onBackToMap = { viewModel.backToRegionMap() },
                                    onHintAuthorized = { fromAd -> viewModel.onHintAuthorized(fromAd) },
                                    onPauseClick = { viewModel.setPauseModalVisible(true) }
                                )
                            }
                        }
                    }

                    state.levelSelectDistrictIndex?.let { districtIdx ->
                        LevelSelectSheet(
                            district = LevelGenerator.districtForIndex(districtIdx),
                            saveData = state.saveData,
                            onSelectLevel = { levelNum -> viewModel.openLevel(levelNum) },
                            onDismiss = { viewModel.closeLevelSelectSheet() }
                        )
                    }

                    if (state.showPauseModal) {
                        PauseModal(
                            onResume = { viewModel.setPauseModalVisible(false) },
                            onRestart = { viewModel.onResetLevel() },
                            onOpenLevelSelect = {
                                viewModel.setPauseModalVisible(false)
                                viewModel.openDistrictLevelSheet(state.activeLevel.districtIndex)
                            },
                            onOpenSettings = { viewModel.openSettings(fromPause = true) },
                            onBackToMap = { viewModel.backToRegionMap() }
                        )
                    }

                    if (state.showSettingsModal) {
                        SettingsModal(
                            saveData = state.saveData,
                            adManager = viewModel.adManager,
                            iapState = iapState,
                            onToggleMusic = { viewModel.toggleMusic(it) },
                            onToggleAmbience = { viewModel.toggleAmbience(it) },
                            onToggleSfx = { viewModel.toggleSfx(it) },
                            onToggleVoices = { viewModel.toggleVoices(it) },
                            onMusicVolumeChange = { viewModel.setMusicVolume(it) },
                            onAmbienceVolumeChange = { viewModel.setAmbienceVolume(it) },
                            onSfxVolumeChange = { viewModel.setSfxVolume(it) },
                            onVoicesVolumeChange = { viewModel.setVoicesVolume(it) },
                            onToggleHaptics = { viewModel.toggleHaptics(it) },
                            onPurchaseVip = { viewModel.purchaseVipRemoveAds(this@MainActivity) },
                            onRestorePurchases = { viewModel.restorePurchases() },
                            onDismiss = { viewModel.closeSettings() }
                        )
                    }

                    if (state.showUndoChoiceDialog) {
                        UndoChoiceDialog(
                            isAdLoaded = isRewardedLoaded,
                            isAdFree = isAdFree,
                            onWatchAdForTacticalUndos = {
                                viewModel.adManager.showRewardedAd(
                                    activity = this@MainActivity,
                                    onRewardEarned = { viewModel.grantExtraTacticalUndosFromReward() }
                                )
                            },
                            onFreePositionRewind = { viewModel.performFreePositionRewind() },
                            onDismiss = { viewModel.dismissUndoChoiceDialog() }
                        )
                    }

                    if (state.isLevelCompleted) {
                        LevelResultModal(
                            state = state,
                            adManager = viewModel.adManager,
                            soundEngine = viewModel.soundEngine,
                            onTwoMoveRewindEarned = { viewModel.applyVictoryTwoMoveRewind() },
                            onReplayLevel = { viewModel.onResetLevel() },
                            onNextLevel = { viewModel.goToNextLevel() },
                            onBackToMap = { viewModel.backToRegionMap() }
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.soundEngine.onAppResumed()
        viewModel.iapManager.restorePurchases(userInitiated = false)
    }

    override fun onPause() {
        viewModel.soundEngine.onAppPaused()
        super.onPause()
    }
}
