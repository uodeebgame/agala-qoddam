package com.egyphs.agalaqoddam.ui

import androidx.activity.compose.LocalActivity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.egyphs.agalaqoddam.ads.AdManager
import com.egyphs.agalaqoddam.audio.SoundEngine
import com.egyphs.agalaqoddam.billing.IapUiState
import com.egyphs.agalaqoddam.engine.ArabicNumerals
import com.egyphs.agalaqoddam.storage.LaneSaveData
import com.egyphs.agalaqoddam.ui.theme.AgalaAccent
import com.egyphs.agalaqoddam.ui.theme.AgalaAccentDark
import com.egyphs.agalaqoddam.ui.theme.AgalaBevelNeutral
import com.egyphs.agalaqoddam.ui.theme.AgalaInk
import com.egyphs.agalaqoddam.ui.theme.AgalaMutedInk
import com.egyphs.agalaqoddam.ui.theme.AgalaPaper
import com.egyphs.agalaqoddam.ui.theme.AgalaPaperVariant
import com.egyphs.agalaqoddam.ui.theme.AgalaPrimary
import com.egyphs.agalaqoddam.ui.theme.AgalaPrimaryDark
import com.egyphs.agalaqoddam.ui.theme.AgalaSuccess
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LevelResultModal(
    state: GameUiState,
    adManager: AdManager,
    soundEngine: SoundEngine,
    onTwoMoveRewindEarned: () -> Unit,
    onReplayLevel: () -> Unit,
    onNextLevel: () -> Unit,
    onBackToMap: () -> Unit
) {
    val activity = LocalActivity.current
    val isAdLoaded by adManager.isRewardedAdLoaded.collectAsState()
    val isAdFree by adManager.isAdFreeUser.collectAsState()
    var isNavigating by remember(state.activeLevel.levelNumber, state.boardSessionVersion) {
        mutableStateOf(false)
    }

    val starScales = remember(state.activeLevel.levelNumber, state.boardSessionVersion) {
        List(3) { Animatable(0.35f) }
    }
    val starAlphas = remember(state.activeLevel.levelNumber, state.boardSessionVersion) {
        List(3) { Animatable(0.2f) }
    }
    LaunchedEffect(state.earnedStars, state.boardSessionVersion) {
        for (i in 0 until 3) {
            val isEarned = (i + 1) <= state.earnedStars
            if (isEarned) {
                delay(180L)
                soundEngine.playStarPop(i + 1)
                starAlphas[i].animateTo(1f, tween(160))
                starScales[i].animateTo(
                    1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            } else {
                starAlphas[i].snapTo(0.8f)
                starScales[i].animateTo(0.92f, tween(180))
            }
        }
    }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = AgalaPaper,
            border = BorderStroke(2.dp, AgalaInk.copy(alpha = 0.14f)),
            tonalElevation = 8.dp,
            shadowElevation = 14.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 460.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = AgalaSuccess.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, AgalaSuccess.copy(alpha = 0.35f))
                ) {
                    ResponsiveButtonLabel(
                        text = "عدّيت الزحمة بنجاح",
                        style = MaterialTheme.typography.labelMedium,
                        color = AgalaSuccess,
                        minFontSizeSp = 10.5f,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "السكة سالكة!",
                    style = MaterialTheme.typography.headlineSmall,
                    color = AgalaInk,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "المستوى ${ArabicNumerals.format(state.activeLevel.levelNumber)} — ${state.activeLevel.titleAr}",
                    style = MaterialTheme.typography.titleMedium,
                    color = AgalaMutedInk,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (s in 1..3) {
                        val isEarned = s <= state.earnedStars
                        val idx = s - 1
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(54.dp)
                                .graphicsLayer {
                                    scaleX = starScales[idx].value
                                    scaleY = starScales[idx].value
                                    alpha = starAlphas[idx].value
                                }
                        ) {
                            if (isEarned) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .background(
                                            Brush.radialGradient(
                                                colors = listOf(
                                                    AgalaAccent.copy(alpha = 0.42f),
                                                    Color.Transparent
                                                )
                                            ),
                                            shape = CircleShape
                                        )
                                )
                            }
                            Icon(
                                imageVector = if (isEarned) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                contentDescription = "نجمة ${ArabicNumerals.format(s)}",
                                tint = if (isEarned) AgalaAccent else Color(0xFFC5BEB0),
                                modifier = Modifier.size(if (s == 2) 48.dp else 42.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AgalaPaperVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ResponsiveButtonLabel(
                            text = "حركاتك: ${ArabicNumerals.format(state.effectiveMoves)} / الهدف: ${ArabicNumerals.format(state.activeLevel.parMoves)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = AgalaInk,
                            minFontSizeSp = 11.5f
                        )
                    }
                }

                if (state.canOfferTwoMoveRewind && (isAdLoaded || isAdFree)) {
                    Spacer(modifier = Modifier.height(12.dp))
                    TactileGameButton(
                        onClick = {
                            if (activity != null) {
                                adManager.showRewardedAd(
                                    activity = activity,
                                    onRewardEarned = onTwoMoveRewindEarned
                                )
                            } else if (isAdFree) {
                                onTwoMoveRewindEarned()
                            }
                        },
                        faceColor = AgalaAccent,
                        faceHighlightColor = Color(0xFFFBBF24),
                        bevelColor = AgalaAccentDark,
                        borderColor = Color.White.copy(alpha = 0.6f),
                        contentColor = AgalaInk,
                        cornerRadius = 15.dp,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("victory_rewind_button")
                    ) {
                        Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        ResponsiveButtonLabel(
                            text = if (isAdFree) "ترقية ٣ نجوم (رجوع حركتين)" else "لفّ لورا حركتين (٣★)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            minFontSizeSp = 10.5f
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Next Level CTA: completely unobstructed (zero automatic post-round video ads)
                // Hidden when the next level is not unlocked yet, so it can never jump a locked level.
                if (state.activeLevel.levelNumber + 1 <= state.saveData.highestUnlockedLevel) {
                    TactileGameButton(
                        onClick = {
                            if (isNavigating) return@TactileGameButton
                            isNavigating = true
                            onNextLevel()
                        },
                        enabled = !isNavigating,
                        faceColor = AgalaPrimary,
                        faceHighlightColor = Color(0xFF14B8A6),
                        bevelColor = AgalaPrimaryDark,
                        contentColor = Color.White,
                        cornerRadius = 16.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("next_level_button")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        ResponsiveButtonLabel(
                            text = "اللفة الجاية",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            minFontSizeSp = 12f
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TactileGameButton(
                        onClick = {
                            if (isNavigating) return@TactileGameButton
                            isNavigating = true
                            onReplayLevel()
                        },
                        enabled = !isNavigating,
                        faceColor = Color.White,
                        faceHighlightColor = Color.White,
                        bevelColor = AgalaBevelNeutral,
                        borderColor = AgalaInk.copy(alpha = 0.18f),
                        contentColor = AgalaInk,
                        cornerRadius = 15.dp,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(min = 124.dp)
                            .testTag("replay_level_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        ResponsiveButtonLabel(
                            text = "من الأول",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            minFontSizeSp = 10.5f
                        )
                    }
                    TactileGameButton(
                        onClick = {
                            if (isNavigating) return@TactileGameButton
                            isNavigating = true
                            onBackToMap()
                        },
                        enabled = !isNavigating,
                        faceColor = Color.White,
                        faceHighlightColor = Color.White,
                        bevelColor = AgalaBevelNeutral,
                        borderColor = AgalaInk.copy(alpha = 0.18f),
                        contentColor = AgalaInk,
                        cornerRadius = 15.dp,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(min = 124.dp)
                            .testTag("result_map_button")
                    ) {
                        Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        ResponsiveButtonLabel(
                            text = "خريطة البلد",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            minFontSizeSp = 10.5f
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                TactileGameButton(
                    onClick = { shareGame(activity) },
                    faceColor = Color.White,
                    faceHighlightColor = Color.White,
                    bevelColor = AgalaBevelNeutral,
                    borderColor = AgalaPrimary.copy(alpha = 0.45f),
                    contentColor = AgalaPrimaryDark,
                    cornerRadius = 15.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("result_share_button")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = "شارك اللعبة", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    ResponsiveButtonLabel(
                        text = "شارك اللعبة",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        minFontSizeSp = 10.5f
                    )
                }
            }
        }
    }
}

@Composable
fun PauseModal(
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onOpenLevelSelect: () -> Unit,
    onOpenSettings: () -> Unit,
    onBackToMap: () -> Unit
) {
    Dialog(
        onDismissRequest = onResume,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = AgalaPaper,
            border = BorderStroke(1.5.dp, AgalaInk.copy(alpha = 0.12f)),
            tonalElevation = 6.dp,
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 440.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "استراحة ع القهوة",
                    style = MaterialTheme.typography.headlineSmall,
                    color = AgalaInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                TactileGameButton(
                    onClick = onResume,
                    faceColor = AgalaPrimary,
                    faceHighlightColor = Color(0xFF14B8A6),
                    bevelColor = AgalaPrimaryDark,
                    contentColor = Color.White,
                    cornerRadius = 15.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pause_resume_button")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.size(6.dp))
                    ResponsiveButtonLabel(
                        text = "كمّل مشوارك",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                OutlinedButton(
                    onClick = onRestart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("pause_restart_button")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.size(6.dp))
                    ResponsiveButtonLabel(
                        text = "ابدأ من الأول",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                OutlinedButton(
                    onClick = onOpenLevelSelect,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("pause_levels_button")
                ) {
                    Icon(Icons.Filled.GridView, contentDescription = null)
                    Spacer(modifier = Modifier.size(6.dp))
                    ResponsiveButtonLabel(
                        text = "اختار مشوار",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                OutlinedButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("pause_settings_button")
                ) {
                    Icon(Icons.Filled.Settings, contentDescription = null)
                    Spacer(modifier = Modifier.size(6.dp))
                    ResponsiveButtonLabel(
                        text = "الضبط والصوت",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                TextButton(
                    onClick = onBackToMap,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("pause_map_button")
                ) {
                    ResponsiveButtonLabel(
                        text = "رجوع لخريطة البلد",
                        style = MaterialTheme.typography.labelLarge,
                        color = AgalaInk
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsModal(
    saveData: LaneSaveData,
    adManager: AdManager,
    iapState: IapUiState,
    onToggleMusic: (Boolean) -> Unit,
    onToggleAmbience: (Boolean) -> Unit,
    onToggleSfx: (Boolean) -> Unit,
    onToggleVoices: (Boolean) -> Unit,
    onMusicVolumeChange: (Float) -> Unit,
    onAmbienceVolumeChange: (Float) -> Unit,
    onSfxVolumeChange: (Float) -> Unit,
    onVoicesVolumeChange: (Float) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onPurchaseVip: () -> Unit,
    onRestorePurchases: () -> Unit,
    onDismiss: () -> Unit
) {
    val activity = LocalActivity.current
    val isAdFree by adManager.isAdFreeUser.collectAsState()
    val isVipOwned = isAdFree || iapState.isOwned

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = AgalaPaper,
            border = BorderStroke(1.5.dp, AgalaInk.copy(alpha = 0.12f)),
            tonalElevation = 6.dp,
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 460.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "ميكسر الصوت والضبط",
                    style = MaterialTheme.typography.headlineSmall,
                    color = AgalaInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                AudioMixerChannelCard(
                    title = "المزيكا الإقليمية",
                    subtitle = "موسيقى كل حي وإيقاع الشارع",
                    checked = saveData.musicEnabled,
                    volume = saveData.musicVolume,
                    toggleTag = "toggle_music",
                    sliderTag = "slider_music_volume",
                    onCheckedChange = onToggleMusic,
                    onVolumeChange = onMusicVolumeChange
                )

                AudioMixerChannelCard(
                    title = "زحمة الشارع والجو العام",
                    subtitle = "كلاكسات وحيوية الطريق في الخلفية",
                    checked = saveData.ambienceEnabled,
                    volume = saveData.ambienceVolume,
                    toggleTag = "toggle_ambience",
                    sliderTag = "slider_ambience_volume",
                    onCheckedChange = onToggleAmbience,
                    onVolumeChange = onAmbienceVolumeChange
                )

                AudioMixerChannelCard(
                    title = "مؤثرات الحركة واللعب",
                    subtitle = "تحريك العربيات والفتح والفوز",
                    checked = saveData.sfxEnabled,
                    volume = saveData.sfxVolume,
                    toggleTag = "toggle_sfx",
                    sliderTag = "slider_sfx_volume",
                    onCheckedChange = onToggleSfx,
                    onVolumeChange = onSfxVolumeChange
                )

                AudioMixerChannelCard(
                    title = "تعليقات السواقين",
                    subtitle = "إفيهات التصادم باللهجة المصرية",
                    checked = saveData.voicesEnabled,
                    volume = saveData.voicesVolume,
                    toggleTag = "toggle_voices",
                    sliderTag = "slider_voices_volume",
                    onCheckedChange = onToggleVoices,
                    onVolumeChange = onVoicesVolumeChange
                )

                SettingToggleRow(
                    title = "الهزّة التفاعلية",
                    checked = saveData.hapticsEnabled,
                    tag = "toggle_haptics",
                    onCheckedChange = onToggleHaptics
                )

                HorizontalDivider(color = AgalaInk.copy(alpha = 0.1f))

                // VIP Remove-Ads In-App Purchase + Restore Purchases Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isVipOwned) Color(0xFFECFDF5) else AgalaPaperVariant,
                    border = BorderStroke(
                        1.5.dp,
                        if (isVipOwned) AgalaSuccess.copy(alpha = 0.55f) else AgalaAccent.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vip_iap_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isVipOwned) Icons.Filled.CheckCircle else Icons.Filled.WorkspacePremium,
                                contentDescription = null,
                                tint = if (isVipOwned) AgalaSuccess else AgalaAccent
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "وضع السكة المفتوحة (VIP)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = AgalaInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isVipOwned) {
                                        "مفعّل — تجربة صافية وتلميحات مفتوحة دائماً"
                                    } else {
                                        "تجربة لعب صافية مع فتح التلميحات والترقية الفورية"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AgalaMutedInk
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = if (isVipOwned) AgalaSuccess.copy(alpha = 0.16f) else Color(0xFFFEF3C7)
                            ) {
                                ResponsiveButtonLabel(
                                    text = when {
                                        isVipOwned -> "مفعّل"
                                        !iapState.formattedPrice.isNullOrBlank() -> iapState.formattedPrice
                                        else -> "مرة واحدة"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isVipOwned) AgalaSuccess else AgalaInk,
                                    minFontSizeSp = 9.5f,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TactileGameButton(
                                onClick = onPurchaseVip,
                                enabled = !isVipOwned && !iapState.isPurchaseInProgress,
                                faceColor = AgalaAccent,
                                faceHighlightColor = Color(0xFFFBBF24),
                                bevelColor = AgalaAccentDark,
                                borderColor = Color.White.copy(alpha = 0.6f),
                                contentColor = AgalaInk,
                                cornerRadius = 14.dp,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .widthIn(min = 136.dp)
                                    .testTag("vip_purchase_button")
                            ) {
                                Icon(Icons.Filled.WorkspacePremium, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.size(5.dp))
                                ResponsiveButtonLabel(
                                    text = when {
                                        isVipOwned -> "مفعّل بالفعل"
                                        iapState.isPurchaseInProgress -> "جاري الشراء…"
                                        else -> "فتح الوضع المميز"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    minFontSizeSp = 10.5f
                                )
                            }

                            OutlinedButton(
                                onClick = onRestorePurchases,
                                enabled = !iapState.isPurchaseInProgress,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .widthIn(min = 136.dp)
                                    .heightIn(min = 48.dp)
                                    .testTag("restore_purchases_button")
                            ) {
                                Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.size(5.dp))
                                ResponsiveButtonLabel(
                                    text = "استعادة المشتريات",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    minFontSizeSp = 10.5f
                                )
                            }
                        }

                        if (!iapState.statusMessageAr.isNullOrBlank()) {
                            Text(
                                text = iapState.statusMessageAr,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isVipOwned) AgalaSuccess else AgalaInk,
                                modifier = Modifier.testTag("iap_status_message")
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        if (activity != null) {
                            adManager.showPrivacyOptionsForm(activity) {}
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("privacy_options_button")
                ) {
                    Icon(Icons.Filled.PrivacyTip, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    ResponsiveButtonLabel(
                        text = "إعدادات الخصوصية",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                TactileGameButton(
                    onClick = onDismiss,
                    faceColor = AgalaPrimary,
                    faceHighlightColor = Color(0xFF14B8A6),
                    bevelColor = AgalaPrimaryDark,
                    contentColor = Color.White,
                    cornerRadius = 15.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_close_button")
                ) {
                    ResponsiveButtonLabel(
                        text = "تم",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun AudioMixerChannelCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    volume: Float,
    toggleTag: String,
    sliderTag: String,
    onCheckedChange: (Boolean) -> Unit,
    onVolumeChange: (Float) -> Unit
) {
    val pct = (volume.coerceIn(0f, 1f) * 100f).toInt()
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = AgalaPaperVariant.copy(alpha = if (checked) 0.85f else 0.45f),
        border = BorderStroke(1.dp, AgalaInk.copy(alpha = 0.08f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = AgalaInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = AgalaMutedInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (checked) "${ArabicNumerals.format(pct)}٪" else "مكتوم",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (checked) AgalaPrimaryDark else AgalaMutedInk,
                        maxLines = 1,
                        softWrap = false
                    )
                    Switch(
                        checked = checked,
                        onCheckedChange = onCheckedChange,
                        modifier = Modifier.testTag(toggleTag),
                        colors = SwitchDefaults.colors(checkedTrackColor = AgalaPrimary)
                    )
                }
            }
            Slider(
                value = volume.coerceIn(0f, 1f),
                onValueChange = onVolumeChange,
                enabled = checked,
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = AgalaPrimary,
                    activeTrackColor = AgalaPrimary,
                    inactiveTrackColor = AgalaInk.copy(alpha = 0.14f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(sliderTag)
            )
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = AgalaInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag),
            colors = SwitchDefaults.colors(checkedTrackColor = AgalaPrimary)
        )
    }
}

@Composable
fun UndoChoiceDialog(
    isAdLoaded: Boolean,
    isAdFree: Boolean,
    onWatchAdForTacticalUndos: () -> Unit,
    onFreePositionRewind: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AgalaPaper,
        title = {
            Text("رصيد الرجوع الذكي خلص", style = MaterialTheme.typography.titleLarge, color = AgalaInk)
        },
        text = {
            Text(
                text = "استخدمت ٣ تراجعات ذكية في المشوار ده. تقدر تاخد شحنة تربو (+٣ تراجعات بتظبّط عداد الحركات)، أو ترجع خطوة في موضع العربيات ببلاش.",
                style = MaterialTheme.typography.bodyMedium,
                color = AgalaMutedInk
            )
        },
        confirmButton = {
            if (isAdLoaded || isAdFree) {
                Button(
                    onClick = onWatchAdForTacticalUndos,
                    colors = ButtonDefaults.buttonColors(containerColor = AgalaPrimary),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("ad_extra_undos_button")
                ) {
                    ResponsiveButtonLabel(
                        text = if (isAdFree) "+٣ تراجع تكتيكي" else "شحنة تربو (+٣ تراجع)",
                        style = MaterialTheme.typography.labelLarge,
                        minFontSizeSp = 10.5f
                    )
                }
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onFreePositionRewind,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("free_rewind_button")
            ) {
                ResponsiveButtonLabel(
                    text = "رجوع مجاني للموضع",
                    style = MaterialTheme.typography.labelLarge,
                    minFontSizeSp = 10.5f
                )
            }
        }
    )
}
