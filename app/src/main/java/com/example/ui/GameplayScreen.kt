package com.egyphs.agalaqoddam.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.egyphs.agalaqoddam.ads.AdManager
import com.egyphs.agalaqoddam.ads.RewardButtonState
import com.egyphs.agalaqoddam.audio.SoundEngine
import com.egyphs.agalaqoddam.engine.AmbientStreetPlacement
import com.egyphs.agalaqoddam.engine.ArabicNumerals
import com.egyphs.agalaqoddam.engine.BoardEngine
import com.egyphs.agalaqoddam.engine.GridCell
import com.egyphs.agalaqoddam.engine.IsoConfig
import com.egyphs.agalaqoddam.engine.IsometricMath
import com.egyphs.agalaqoddam.engine.LevelGenerator
import com.egyphs.agalaqoddam.engine.StreetBackgroundProfile
import com.egyphs.agalaqoddam.engine.StreetCalibration
import com.egyphs.agalaqoddam.engine.VehicleAxis
import com.egyphs.agalaqoddam.engine.VehicleEntity
import com.egyphs.agalaqoddam.engine.VehicleKind
import com.egyphs.agalaqoddam.ui.theme.AgalaAccent
import com.egyphs.agalaqoddam.ui.theme.AgalaAccentDark
import com.egyphs.agalaqoddam.ui.theme.AgalaAsphaltLine
import com.egyphs.agalaqoddam.ui.theme.AgalaBevelNeutral
import com.egyphs.agalaqoddam.ui.theme.AgalaDanger
import com.egyphs.agalaqoddam.ui.theme.AgalaInk
import com.egyphs.agalaqoddam.ui.theme.AgalaMutedInk
import com.egyphs.agalaqoddam.ui.theme.AgalaPaper
import com.egyphs.agalaqoddam.ui.theme.AgalaPaperVariant
import com.egyphs.agalaqoddam.ui.theme.AgalaPrimary
import com.egyphs.agalaqoddam.ui.theme.AgalaPrimaryDark
import com.egyphs.agalaqoddam.ui.theme.AgalaSuccess
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private class CachedRoadbedGeometry(
    cfg: IsoConfig,
    profile: StreetBackgroundProfile
) {
    val roadShadowPath: Path
    val sidewalkApronPath: Path
    val roadPath: Path
    val feederLanePath: Path
    val exitBoulevardPath: Path
    val crossTopLanePath: Path
    val crossBottomLanePath: Path
    val lanePath: Path
    val gatePath: Path
    val roadGradientStart: Offset
    val roadGradientEnd: Offset
    val gateTop: Offset
    val gateBot: Offset
    val dashStart: Offset
    val dashEnd: Offset
    val gridSegments: List<Pair<Offset, Offset>>
    val curbSegments: List<Pair<Offset, Offset>>
    val solidWhiteEdgeLines: List<Pair<Offset, Offset>>
    val dashedWhiteLaneDividers: List<Pair<Offset, Offset>>
    val crosswalkBars: List<Pair<Offset, Offset>>
    val dashEffect: PathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
    val whiteLaneDashEffect: PathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f), 0f)
    val curbDashEffect: PathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 16f), 0f)

    init {
        val sTop = IsometricMath.gridToScreen(-0.48f, -0.48f, cfg)
        val sRight = IsometricMath.gridToScreen(6.55f, -0.48f, cfg)
        val sBottom = IsometricMath.gridToScreen(6.55f, 6.55f, cfg)
        val sLeft = IsometricMath.gridToScreen(-0.48f, 6.55f, cfg)
        roadShadowPath = Path().apply {
            moveTo(sTop.x, sTop.y + 12f)
            lineTo(sRight.x, sRight.y + 12f)
            lineTo(sBottom.x, sBottom.y + 12f)
            lineTo(sLeft.x, sLeft.y + 12f)
            close()
        }

        val aTop = IsometricMath.gridToScreen(-0.36f, -0.36f, cfg)
        val aRight = IsometricMath.gridToScreen(6.36f, -0.36f, cfg)
        val aBottom = IsometricMath.gridToScreen(6.36f, 6.36f, cfg)
        val aLeft = IsometricMath.gridToScreen(-0.36f, 6.36f, cfg)
        sidewalkApronPath = Path().apply {
            moveTo(aTop.x, aTop.y)
            lineTo(aRight.x, aRight.y)
            lineTo(aBottom.x, aBottom.y)
            lineTo(aLeft.x, aLeft.y)
            close()
        }

        // Four calibrated approaching / departing street arms aligning with 4-way Egyptian intersections
        fun buildArmPath(r0: Float, c0: Float, r1: Float, c1: Float): Path {
            val a = IsometricMath.gridToScreen(r0, c0, cfg)
            val b = IsometricMath.gridToScreen(r1, c0, cfg)
            val c = IsometricMath.gridToScreen(r1, c1, cfg)
            val d = IsometricMath.gridToScreen(r0, c1, cfg)
            return Path().apply {
                moveTo(a.x, a.y)
                lineTo(b.x, b.y)
                lineTo(c.x, c.y)
                lineTo(d.x, d.y)
                close()
            }
        }

        feederLanePath = buildArmPath(1.55f, -2.5f, 4.45f, 0.05f)
        exitBoulevardPath = buildArmPath(1.75f, 5.95f, 3.25f, 9.2f)
        crossTopLanePath = buildArmPath(-2.3f, 1.55f, 0.05f, 4.45f)
        crossBottomLanePath = buildArmPath(5.95f, 1.55f, 8.3f, 4.45f)

        val pTop = IsometricMath.gridToScreen(0f, 0f, cfg)
        val pRight = IsometricMath.gridToScreen(6f, 0f, cfg)
        val pBottom = IsometricMath.gridToScreen(6f, 6f, cfg)
        val pLeft = IsometricMath.gridToScreen(0f, 6f, cfg)

        roadGradientStart = Offset(pTop.x, pTop.y)
        roadGradientEnd = Offset(pBottom.x, pBottom.y)

        roadPath = Path().apply {
            moveTo(pTop.x, pTop.y)
            lineTo(pRight.x, pRight.y)
            lineTo(pBottom.x, pBottom.y)
            lineTo(pLeft.x, pLeft.y)
            close()
        }

        val r2a = IsometricMath.gridToScreen(2f, 0f, cfg)
        val r2b = IsometricMath.gridToScreen(3f, 0f, cfg)
        val r2c = IsometricMath.gridToScreen(3f, 6f, cfg)
        val r2d = IsometricMath.gridToScreen(2f, 6f, cfg)
        lanePath = Path().apply {
            moveTo(r2a.x, r2a.y)
            lineTo(r2b.x, r2b.y)
            lineTo(r2c.x, r2c.y)
            lineTo(r2d.x, r2d.y)
            close()
        }

        val lines = ArrayList<Pair<Offset, Offset>>(10)
        for (i in 1..5) {
            val hStart = IsometricMath.gridToScreen(i.toFloat(), 0f, cfg)
            val hEnd = IsometricMath.gridToScreen(i.toFloat(), 6f, cfg)
            lines.add(Offset(hStart.x, hStart.y) to Offset(hEnd.x, hEnd.y))
            val vStart = IsometricMath.gridToScreen(0f, i.toFloat(), cfg)
            val vEnd = IsometricMath.gridToScreen(6f, i.toFloat(), cfg)
            lines.add(Offset(vStart.x, vStart.y) to Offset(vEnd.x, vEnd.y))
        }
        gridSegments = lines

        // Alternating Cairo curbs along intersection edges (leaving the 4 road arms open)
        fun seg(r0: Float, c0: Float, r1: Float, c1: Float): Pair<Offset, Offset> {
            val p0 = IsometricMath.gridToScreen(r0, c0, cfg)
            val p1 = IsometricMath.gridToScreen(r1, c1, cfg)
            return Offset(p0.x, p0.y) to Offset(p1.x, p1.y)
        }

        curbSegments = listOf(
            seg(0f, 0f, 1.55f, 0f),
            seg(4.45f, 0f, 6f, 0f),
            seg(6f, 0f, 6f, 1.55f),
            seg(6f, 4.45f, 6f, 6f),
            seg(6f, 6f, 3.25f, 6f),
            seg(1.75f, 6f, 0f, 6f),
            seg(0f, 6f, 0f, 4.45f),
            seg(0f, 1.55f, 0f, 0f)
        )

        // Crisp white solid edge lines framing the outer street avenues
        solidWhiteEdgeLines = listOf(
            seg(1.62f, -2.4f, 1.62f, -0.05f),
            seg(4.38f, -2.4f, 4.38f, -0.05f),
            seg(1.82f, 6.02f, 1.82f, 9.0f),
            seg(3.18f, 6.02f, 3.18f, 9.0f),
            seg(-2.2f, 1.62f, -0.05f, 1.62f),
            seg(-2.2f, 4.38f, -0.05f, 4.38f),
            seg(6.05f, 1.62f, 8.2f, 1.62f),
            seg(6.05f, 4.38f, 8.2f, 4.38f)
        )

        // Calibrated white dashed centerlines for each outer road arm
        dashedWhiteLaneDividers = listOf(
            seg(3.0f, -2.4f, 3.0f, -0.68f),
            seg(2.5f, 6.62f, 2.5f, 9.0f),
            seg(-2.2f, 3.0f, -0.68f, 3.0f),
            seg(6.68f, 3.0f, 8.2f, 3.0f)
        )

        // Calibrated 4-way intersection crosswalk stripes matching background street orientation
        val cwBars = ArrayList<Pair<Offset, Offset>>(22)
        if (profile.hasTopCrosswalk) {
            for (b in 0..4) {
                val cPos = 1.80f + b * 0.58f
                cwBars.add(seg(-0.56f, cPos, -0.10f, cPos))
            }
        }
        if (profile.hasBottomCrosswalk) {
            for (b in 0..4) {
                val cPos = 1.80f + b * 0.58f
                cwBars.add(seg(6.10f, cPos, 6.56f, cPos))
            }
        }
        if (profile.hasFeederCrosswalk) {
            for (b in 0..4) {
                val rPos = 1.80f + b * 0.58f
                cwBars.add(seg(rPos, -0.56f, rPos, -0.10f))
            }
        }
        if (profile.hasExitCrosswalk) {
            for (b in 0..2) {
                val rPos = 2.15f + b * 0.35f
                cwBars.add(seg(rPos, 6.06f, rPos, 6.48f))
            }
        }
        crosswalkBars = cwBars

        val dStart = IsometricMath.gridToScreen(2.5f, 0.25f, cfg)
        val dEnd = IsometricMath.gridToScreen(2.5f, 5.95f, cfg)
        dashStart = Offset(dStart.x, dStart.y)
        dashEnd = Offset(dEnd.x, dEnd.y)

        val gTop = IsometricMath.gridToScreen(2f, 6f, cfg)
        val gBot = IsometricMath.gridToScreen(3f, 6f, cfg)
        val gOutTop = IsometricMath.gridToScreen(2f, 6.50f, cfg)
        val gOutBot = IsometricMath.gridToScreen(3f, 6.50f, cfg)
        gateTop = Offset(gTop.x, gTop.y)
        gateBot = Offset(gBot.x, gBot.y)
        gatePath = Path().apply {
            moveTo(gTop.x, gTop.y)
            lineTo(gBot.x, gBot.y)
            lineTo(gOutBot.x, gOutBot.y)
            lineTo(gOutTop.x, gOutTop.y)
            close()
        }
    }
}

@Composable
fun GameplayScreen(
    state: GameUiState,
    adManager: AdManager,
    soundEngine: SoundEngine,
    onDragCommit: (String, Int) -> Unit,
    onBlockedTap: (VehicleEntity) -> Unit,
    onDragCollision: (String, GridCell?) -> Unit,
    onUndoClick: () -> Unit,
    onResetClick: () -> Unit,
    onRetryLoad: () -> Unit,
    onBackToMap: () -> Unit,
    onHintAuthorized: (Boolean) -> Unit,
    onPauseClick: () -> Unit
) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val district = LevelGenerator.districtForIndex(state.activeLevel.districtIndex)
    val streetProfile = remember(state.activeLevel.districtIndex) {
        StreetCalibration.profileForDistrict(state.activeLevel.districtIndex)
    }
    val districtAccent = Color(district.accentHex)

    val isRewardedLoaded by adManager.isRewardedAdLoaded.collectAsState()
    val isRewardedLoading by adManager.isRewardedAdLoading.collectAsState()
    val isAdFree by adManager.isAdFreeUser.collectAsState()

    BackHandler(
        enabled = !state.showPauseModal &&
            !state.showSettingsModal &&
            !state.showUndoChoiceDialog &&
            !state.isLevelCompleted &&
            !state.isCelebratingWin &&
            state.levelSelectDistrictIndex == null
    ) {
        if (state.levelLoadError != null) {
            onBackToMap()
        } else {
            onPauseClick()
        }
    }

    val stageAnim = rememberInfiniteTransition(label = "stage_ambient")
    val pulseAlpha by stageAnim.animateFloat(
        initialValue = 0.36f,
        targetValue = 0.96f,
        animationSpec = infiniteRepeatable(tween(720), RepeatMode.Reverse),
        label = "pulse_alpha"
    )

    // Lightweight primitive drag-preview state (zero allocations during onDrag)
    var activeDragId by remember { mutableStateOf<String?>(null) }
    var activeDragAxis by remember { mutableStateOf(VehicleAxis.HORIZONTAL) }
    var activeDragFixedCoord by remember { mutableIntStateOf(0) }
    var activeDragMinCoord by remember { mutableIntStateOf(0) }
    var activeDragMaxCoord by remember { mutableIntStateOf(0) }
    var activeDragLen by remember { mutableIntStateOf(2) }
    var activeDragBlockedCell by remember { mutableStateOf<GridCell?>(null) }

    LaunchedEffect(state.activeLevel.levelNumber, state.boardSessionVersion) {
        activeDragId = null
        activeDragBlockedCell = null
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Layer 0: Full-bleed Cairo District Background with warm sunlight harmonization
        Image(
            painter = painterResource(id = ResourceMapper.districtBackgroundResId(district.bgKey)),
            contentDescription = district.nameAr,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.44f),
                            districtAccent.copy(alpha = 0.08f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.54f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .windowInsetsPadding(WindowInsets.safeDrawing),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top HUD Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = AgalaPaper.copy(alpha = 0.97f),
                    border = BorderStroke(1.5.dp, districtAccent.copy(alpha = 0.55f)),
                    shadowElevation = 6.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(6.dp)
                                .height(46.dp)
                                .padding(vertical = 8.dp)
                                .background(districtAccent, shape = RoundedCornerShape(99.dp))
                        )
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                            ResponsiveButtonLabel(
                                text = "مشوار ${ArabicNumerals.format(state.activeLevel.levelNumber)} • ${state.activeLevel.titleAr}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = AgalaInk,
                                textAlign = null,
                                minFontSizeSp = 11.5f
                            )
                            Text(
                                text = district.nameAr,
                                style = MaterialTheme.typography.bodySmall,
                                color = districtAccent,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                val onPar = state.moveCount <= state.activeLevel.parMoves
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (onPar) Color(0xFFECFDF5) else Color(0xFFFFFBEB),
                    border = BorderStroke(
                        1.5.dp,
                        if (onPar) AgalaSuccess.copy(alpha = 0.55f) else AgalaAccent.copy(alpha = 0.72f)
                    ),
                    shadowElevation = 6.dp
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "الحركات",
                            style = MaterialTheme.typography.labelSmall,
                            color = AgalaMutedInk,
                            maxLines = 1,
                            softWrap = false
                        )
                        ResponsiveButtonLabel(
                            text = "${ArabicNumerals.format(state.moveCount)} / ${ArabicNumerals.format(state.activeLevel.parMoves)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (onPar) AgalaSuccess else AgalaAccentDark,
                            fontWeight = FontWeight.Black,
                            minFontSizeSp = 11.5f
                        )
                    }
                }

                TactileCircleButton(
                    onClick = onPauseClick,
                    sizeDp = 48.dp,
                    faceColor = AgalaPaper.copy(alpha = 0.98f),
                    bevelColor = AgalaBevelNeutral,
                    borderColor = AgalaInk.copy(alpha = 0.22f),
                    modifier = Modifier.testTag("pause_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Pause,
                        contentDescription = "استراحة",
                        tint = AgalaInk
                    )
                }
            }

            // Guided Onboarding Banner
            AnimatedVisibility(visible = !state.isLevelLoading && state.levelLoadError == null && (state.showTutorialSlide || state.showTutorialConditional)) {
                // The arrow slides back and forth inside the existing strip: a drag hint, not an overlay.
                val tutorialTransition = rememberInfiniteTransition(label = "tutorial_drag_demo")
                val arrowShiftDp by tutorialTransition.animateFloat(
                    initialValue = -8f,
                    targetValue = 8f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 750, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "tutorial_arrow_shift"
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFFEF3C7),
                    border = BorderStroke(1.5.dp, AgalaAccent),
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 2.dp)
                        .fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Swipe,
                            contentDescription = null,
                            tint = AgalaInk,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (state.showTutorialConditional) {
                                "فضّي الخانة المنوّرة الأول عشان عربية الفول تتحرك"
                            } else {
                                "اسحب التاكسي في مساره عشان تفتح السكة للإسعاف"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = AgalaInk,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier.width(38.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = AgalaAccentDark,
                                modifier = Modifier
                                    .size(22.dp)
                                    .offset(x = arrowShiftDp.dp)
                            )
                        }
                    }
                }
            }

            // Central 6x6 Isometric Street Stage (smooth crossfade between rounds)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp)
            ) {
                when {
                    state.levelLoadError != null -> {
                        LevelErrorBoundaryCard(
                            message = state.levelLoadError,
                            onRetry = onRetryLoad,
                            onBackToMap = onBackToMap,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }

                    state.isLevelLoading -> {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = AgalaPaper.copy(alpha = 0.96f),
                            border = BorderStroke(1.5.dp, AgalaInk.copy(alpha = 0.14f)),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(24.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = AgalaPrimary,
                                    modifier = Modifier.size(26.dp),
                                    strokeWidth = 3.dp
                                )
                                Text(
                                    text = "بنجهّز الشارع…",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = AgalaInk
                                )
                            }
                        }
                    }

                    else -> {
                        AnimatedContent(
                            targetState = state.activeLevel.levelNumber,
                            transitionSpec = {
                                (fadeIn(tween(260)) + scaleIn(initialScale = 0.96f, animationSpec = tween(260))) togetherWith
                                    fadeOut(tween(180))
                            },
                            label = "level_stage_transition",
                            modifier = Modifier.fillMaxSize()
                        ) { _ ->
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                                    val density = LocalDensity.current
                                    val stageW = with(density) { maxWidth.toPx() }
                                    val stageH = with(density) { maxHeight.toPx() }
                                    val diamondW = min(stageW * 0.91f, stageH * 1.32f)
                                    val tileW = diamondW / 6f
                                    val tileH = tileW * (74f / 128f)
                                    val totalH = tileH * 6f
                                    val isoConfig = remember(stageW, stageH, streetProfile) {
                                        IsoConfig(
                                            originX = stageW / 2f,
                                            originY = ((stageH - totalH) / 2f) + tileH * streetProfile.stageVerticalBias,
                                            tileWidth = tileW,
                                            tileHeight = tileH
                                        )
                                    }
                                    val roadbedGeo = remember(isoConfig, streetProfile) { CachedRoadbedGeometry(isoConfig, streetProfile) }
                                    val reusableCellPath = remember { Path() }
                                    val roadTopColor = Color(streetProfile.roadAsphaltTopHex)
                                    val roadBottomColor = Color(streetProfile.roadAsphaltBottomHex)
                                    val sidewalkColor = Color(streetProfile.sidewalkApronHex)
                                    val markingColor = Color(streetProfile.markingColorHex)
                                    val curbPrimary = Color(streetProfile.curbPrimaryHex)
                                    val curbSecondary = Color(streetProfile.curbSecondaryHex)

                                    val dustProgress = remember { Animatable(1f) }
                                    var dustCenter by remember { mutableStateOf<Offset?>(null) }
                                    LaunchedEffect(state.moveCount, state.boardSessionVersion) {
                                        val movedId = state.lastMovedEntityId
                                        if (state.moveCount > 0 && movedId != null) {
                                            val lastMoved = state.entities.firstOrNull { it.id == movedId }
                                            if (lastMoved != null) {
                                                val pt = IsometricMath.entityCenterToScreen(
                                                    lastMoved.row.toFloat(),
                                                    lastMoved.col.toFloat(),
                                                    lastMoved.axis,
                                                    lastMoved.length,
                                                    isoConfig
                                                )
                                                dustCenter = Offset(pt.x, pt.y + tileH * 0.14f)
                                                dustProgress.snapTo(0f)
                                                dustProgress.animateTo(
                                                    1f,
                                                    animationSpec = tween(320, easing = FastOutSlowInEasing)
                                                )
                                            }
                                        }
                                    }

                                    val celebrationProgress = remember { Animatable(0f) }
                                    LaunchedEffect(state.isCelebratingWin) {
                                        if (state.isCelebratingWin) {
                                            celebrationProgress.snapTo(0f)
                                            celebrationProgress.animateTo(1f, tween(1_180, easing = FastOutSlowInEasing))
                                        } else {
                                            celebrationProgress.snapTo(0f)
                                        }
                                    }

                                    // Layer 1A: Calibrated Per-Region Intersection, 4-Way White Lines, Crosswalks & Curbs
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        // Soft intersection ground shadow
                                        drawPath(
                                            path = roadbedGeo.roadShadowPath,
                                            color = Color.Black.copy(alpha = 0.24f)
                                        )

                                        // 4 calibrated intersecting road arms blending into background street
                                        drawPath(path = roadbedGeo.feederLanePath, color = roadBottomColor.copy(alpha = 0.76f))
                                        drawPath(path = roadbedGeo.exitBoulevardPath, color = roadBottomColor.copy(alpha = 0.82f))
                                        drawPath(path = roadbedGeo.crossTopLanePath, color = roadTopColor.copy(alpha = 0.72f))
                                        drawPath(path = roadbedGeo.crossBottomLanePath, color = roadBottomColor.copy(alpha = 0.76f))

                                        // Sidewalk apron framing intersection corners
                                        drawPath(
                                            path = roadbedGeo.sidewalkApronPath,
                                            color = sidewalkColor.copy(alpha = 0.84f)
                                        )
                                        drawPath(
                                            path = roadbedGeo.sidewalkApronPath,
                                            color = Color.Black.copy(alpha = 0.25f),
                                            style = Stroke(width = 3f)
                                        )

                                        // District-calibrated sunlit diagonal asphalt surface
                                        drawPath(
                                            path = roadbedGeo.roadPath,
                                            brush = Brush.linearGradient(
                                                colors = listOf(
                                                    roadTopColor.copy(alpha = 0.94f),
                                                    roadBottomColor.copy(alpha = 0.95f)
                                                ),
                                                start = roadbedGeo.roadGradientStart,
                                                end = roadbedGeo.roadGradientEnd
                                            )
                                        )
                                        drawPath(
                                            path = roadbedGeo.roadPath,
                                            color = districtAccent.copy(alpha = 0.06f)
                                        )

                                        // Emergency lane subtle green-tinted track
                                        drawPath(
                                            roadbedGeo.lanePath,
                                            color = AgalaSuccess.copy(alpha = if (state.isAmbulancePathClear) 0.24f else 0.12f)
                                        )

                                        // Subtle asphalt grid seams inside active 6x6 board
                                        for (seg in roadbedGeo.gridSegments) {
                                            drawLine(
                                                color = AgalaAsphaltLine.copy(alpha = 0.14f),
                                                start = seg.first,
                                                end = seg.second,
                                                strokeWidth = 2f
                                            )
                                        }

                                        // Calibrated white solid street edge lines
                                        for (edge in roadbedGeo.solidWhiteEdgeLines) {
                                            drawLine(
                                                color = markingColor.copy(alpha = 0.78f),
                                                start = edge.first,
                                                end = edge.second,
                                                strokeWidth = 3.2f,
                                                cap = StrokeCap.Round
                                            )
                                        }

                                        // Calibrated white dashed lane dividers on all outer arms
                                        for (div in roadbedGeo.dashedWhiteLaneDividers) {
                                            drawLine(
                                                color = markingColor.copy(alpha = 0.72f),
                                                start = div.first,
                                                end = div.second,
                                                strokeWidth = 3f,
                                                pathEffect = roadbedGeo.whiteLaneDashEffect
                                            )
                                        }

                                        // Calibrated 4-way white crosswalk zebra stripes
                                        for (bar in roadbedGeo.crosswalkBars) {
                                            drawLine(
                                                color = markingColor.copy(alpha = 0.85f),
                                                start = bar.first,
                                                end = bar.second,
                                                strokeWidth = 7f,
                                                cap = StrokeCap.Butt
                                            )
                                        }

                                        // Alternating Cairo curb paint matched to each district
                                        for (curb in roadbedGeo.curbSegments) {
                                            drawLine(
                                                color = curbPrimary,
                                                start = curb.first,
                                                end = curb.second,
                                                strokeWidth = 7f,
                                                cap = StrokeCap.Round
                                            )
                                            drawLine(
                                                color = curbSecondary,
                                                start = curb.first,
                                                end = curb.second,
                                                strokeWidth = 7f,
                                                pathEffect = roadbedGeo.curbDashEffect
                                            )
                                        }

                                        // Center dashes inside ambulance lane
                                        drawLine(
                                            color = AgalaAccent.copy(alpha = 0.50f),
                                            start = roadbedGeo.dashStart,
                                            end = roadbedGeo.dashEnd,
                                            strokeWidth = 3f,
                                            pathEffect = roadbedGeo.dashEffect
                                        )
                                    }

                                    // Layer 1B: Round-Randomized, 100% STATIC Stationary Street Vehicles & Obstacles
                                    // Anchored strictly to calibrated outer lanes/crosswalks/curbs (never interactive/movable)
                                    state.ambientStreetProps.forEach { prop ->
                                        key(state.activeLevel.levelNumber, state.boardSessionVersion, prop.id) {
                                            AmbientStreetSprite(
                                                placement = prop,
                                                isoConfig = isoConfig,
                                                tileWidthPx = tileW
                                            )
                                        }
                                    }

                                    // Layer 1C: Dynamic Green & Red Move Signals, Trigger Highlights, Hints, Dust & Win Celebration
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val amb = state.entities.firstOrNull { it.kind == VehicleKind.EMERGENCY }
                                        val isRouteClear = state.isAmbulancePathClear || state.isCelebratingWin

                                        // Green Clear-Path Corridor when ambulance has an open line to the H gate
                                        if (isRouteClear && amb != null) {
                                            val startCol = (amb.col + amb.length).coerceAtMost(6)
                                            for (c in startCol until 6) {
                                                drawIsoCellHighlight(
                                                    path = reusableCellPath,
                                                    row = BoardEngine.AMBULANCE_ROW,
                                                    col = c,
                                                    cfg = isoConfig,
                                                    fillColor = AgalaSuccess.copy(alpha = 0.26f + 0.16f * pulseAlpha),
                                                    strokeColor = AgalaSuccess.copy(alpha = 0.85f),
                                                    strokeWidth = 4.5f
                                                )
                                            }
                                            drawPath(
                                                path = roadbedGeo.exitBoulevardPath,
                                                color = AgalaSuccess.copy(alpha = 0.18f + 0.12f * pulseAlpha)
                                            )
                                        }

                                        // Green Legal Reachable Cells during active drag (zero allocations!)
                                        val dragId = activeDragId
                                        if (dragId != null && !state.isCelebratingWin) {
                                            for (coord in activeDragMinCoord..activeDragMaxCoord) {
                                                for (part in 0 until activeDragLen) {
                                                    val r = if (activeDragAxis == VehicleAxis.VERTICAL) coord + part else activeDragFixedCoord
                                                    val c = if (activeDragAxis == VehicleAxis.HORIZONTAL) coord + part else activeDragFixedCoord
                                                    if (r in 0 until state.activeLevel.gridSize && c in 0 until state.activeLevel.gridSize) {
                                                        drawIsoCellHighlight(
                                                            path = reusableCellPath,
                                                            row = r,
                                                            col = c,
                                                            cfg = isoConfig,
                                                            fillColor = AgalaSuccess.copy(alpha = 0.24f),
                                                            strokeColor = AgalaSuccess.copy(alpha = 0.88f),
                                                            strokeWidth = 3.5f
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        // Brief Green Positive Snap Highlight on just-committed vehicle
                                        val positiveId = state.lastMovePositiveId
                                        if (positiveId != null && activeDragId == null && !state.isCelebratingWin) {
                                            val posEntity = state.entities.firstOrNull { it.id == positiveId }
                                            if (posEntity != null) {
                                                for (part in 0 until posEntity.length) {
                                                    val r = if (posEntity.axis == VehicleAxis.VERTICAL) posEntity.row + part else posEntity.row
                                                    val c = if (posEntity.axis == VehicleAxis.HORIZONTAL) posEntity.col + part else posEntity.col
                                                    drawIsoCellHighlight(
                                                        path = reusableCellPath,
                                                        row = r,
                                                        col = c,
                                                        cfg = isoConfig,
                                                        fillColor = AgalaSuccess.copy(alpha = 0.30f),
                                                        strokeColor = AgalaSuccess,
                                                        strokeWidth = 5f
                                                    )
                                                }
                                            }
                                        }

                                        // Red / Amber Blocked-Lane Impact Signal on collision or locked tap
                                        val impactCell = activeDragBlockedCell ?: state.blockedImpactCell
                                        if (impactCell != null) {
                                            drawIsoCellHighlight(
                                                path = reusableCellPath,
                                                row = impactCell.row,
                                                col = impactCell.col,
                                                cfg = isoConfig,
                                                fillColor = AgalaDanger.copy(alpha = 0.36f),
                                                strokeColor = AgalaDanger,
                                                strokeWidth = 6f
                                            )
                                            val impactPt = IsometricMath.gridToScreen(
                                                impactCell.row + 0.5f,
                                                impactCell.col + 0.5f,
                                                isoConfig
                                            )
                                            drawCircle(
                                                color = AgalaAccent.copy(alpha = 0.72f),
                                                radius = tileW * 0.22f,
                                                center = Offset(impactPt.x, impactPt.y),
                                                style = Stroke(width = 4f)
                                            )
                                        }

                                        // Pulsing Hospital Gate Glow
                                        drawPath(
                                            roadbedGeo.gatePath,
                                            color = AgalaSuccess.copy(
                                                alpha = if (isRouteClear) 0.55f + 0.35f * pulseAlpha else 0.30f + 0.30f * pulseAlpha
                                            )
                                        )
                                        drawLine(
                                            color = AgalaSuccess,
                                            start = roadbedGeo.gateTop,
                                            end = roadbedGeo.gateBot,
                                            strokeWidth = if (isRouteClear) 10f else 8f
                                        )

                                        // Conditional Blocker Unlock Triggers
                                        state.entities.forEach { e ->
                                            if (e.kind == VehicleKind.CONDITIONAL_BLOCKER && !BoardEngine.isUnlocked(e, state.entities)) {
                                                val trig = e.unlockTriggerCell
                                                if (trig != null) {
                                                    val isPulsed = state.pulsedTriggerCell == trig || state.showTutorialConditional
                                                    drawIsoCellHighlight(
                                                        path = reusableCellPath,
                                                        row = trig.row,
                                                        col = trig.col,
                                                        cfg = isoConfig,
                                                        fillColor = AgalaAccent.copy(alpha = if (isPulsed) 0.45f * pulseAlpha else 0.22f),
                                                        strokeColor = AgalaAccent,
                                                        strokeWidth = 5f
                                                    )
                                                }
                                            }
                                        }

                                        // Tier 2 Arrow Hint
                                        val hintState = state.hintState
                                        if (hintState is HintUiState.Tier2Arrow) {
                                            val targetVehicle = state.entities.firstOrNull { it.id == hintState.move.entityId }
                                            if (targetVehicle != null) {
                                                val fromPt = IsometricMath.entityCenterToScreen(
                                                    targetVehicle.row.toFloat(),
                                                    targetVehicle.col.toFloat(),
                                                    targetVehicle.axis,
                                                    targetVehicle.length,
                                                    isoConfig
                                                )
                                                val toPt = IsometricMath.entityCenterToScreen(
                                                    hintState.move.targetRow.toFloat(),
                                                    hintState.move.targetCol.toFloat(),
                                                    targetVehicle.axis,
                                                    targetVehicle.length,
                                                    isoConfig
                                                )
                                                drawLine(
                                                    color = AgalaAccent,
                                                    start = Offset(fromPt.x, fromPt.y),
                                                    end = Offset(toPt.x, toPt.y),
                                                    strokeWidth = 9f,
                                                    cap = StrokeCap.Round
                                                )
                                                drawCircle(
                                                    color = AgalaAccent,
                                                    radius = 14f,
                                                    center = Offset(toPt.x, toPt.y)
                                                )
                                            }
                                        }

                                        // Motion dust puffs
                                        val dc = dustCenter
                                        val dp = dustProgress.value
                                        if (dc != null && dp < 0.99f) {
                                            val alpha = (1f - dp) * 0.42f
                                            val spread = dp * tileW * 0.24f
                                            drawCircle(AgalaPaper.copy(alpha = alpha), radius = 5f + dp * 7f, center = Offset(dc.x - spread, dc.y - dp * 8f))
                                            drawCircle(AgalaPaper.copy(alpha = alpha * 0.85f), radius = 4f + dp * 6f, center = Offset(dc.x + spread * 0.7f, dc.y - dp * 5f))
                                        }

                                        // High-end round-finish celebratory sequence:
                                        // Speed light wake, boulevard sweep, twin gate shockwave rings, & 28-particle burst
                                        if (state.isCelebratingWin) {
                                            val cp = celebrationProgress.value
                                            val sweepHead = (3.8f + cp * 5.2f).coerceIn(3.8f, 9.0f)
                                            val sweepTail = (sweepHead - 3.0f).coerceAtLeast(1.8f)
                                            val wakeStart = IsometricMath.gridToScreen(2.5f, sweepTail, isoConfig)
                                            val wakeEnd = IsometricMath.gridToScreen(2.5f, sweepHead, isoConfig)
                                            drawLine(
                                                brush = Brush.linearGradient(
                                                    colors = listOf(
                                                        Color.Transparent,
                                                        AgalaSuccess.copy(alpha = 0.72f * (1f - cp * 0.25f)),
                                                        AgalaAccent.copy(alpha = 0.92f * (1f - cp * 0.25f))
                                                    ),
                                                    start = Offset(wakeStart.x, wakeStart.y),
                                                    end = Offset(wakeEnd.x, wakeEnd.y)
                                                ),
                                                start = Offset(wakeStart.x, wakeStart.y),
                                                end = Offset(wakeEnd.x, wakeEnd.y),
                                                strokeWidth = tileH * 0.56f,
                                                cap = StrokeCap.Round
                                            )

                                            val gateCenter = IsometricMath.gridToScreen(2.5f, 6.22f, isoConfig)
                                            drawCircle(
                                                color = AgalaSuccess.copy(alpha = (1f - cp) * 0.82f),
                                                radius = tileW * (0.35f + cp * 1.45f),
                                                center = Offset(gateCenter.x, gateCenter.y),
                                                style = Stroke(width = 7f * (1f - cp * 0.45f))
                                            )
                                            if (cp > 0.18f) {
                                                val ring2 = ((cp - 0.18f) / 0.82f).coerceIn(0f, 1f)
                                                drawCircle(
                                                    color = AgalaAccent.copy(alpha = (1f - ring2) * 0.72f),
                                                    radius = tileW * (0.25f + ring2 * 1.15f),
                                                    center = Offset(gateCenter.x, gateCenter.y),
                                                    style = Stroke(width = 5f * (1f - ring2 * 0.5f))
                                                )
                                            }
                                            val sparkAlpha = (1f - cp * 0.25f)
                                            for (i in 0 until 28) {
                                                val angle = i * (Math.PI * 2.0 / 28.0) + cp * 1.45
                                                val ringFactor = when (i % 3) {
                                                    0 -> 1.24f
                                                    1 -> 0.85f
                                                    else -> 0.56f
                                                }
                                                val dist = tileW * (0.22f + cp * 1.25f * ringFactor)
                                                val sx = gateCenter.x + (cos(angle) * dist).toFloat()
                                                val sy = gateCenter.y + (sin(angle) * dist * 0.68f).toFloat() - cp * 20f
                                                val color = when (i % 4) {
                                                    0 -> AgalaAccent
                                                    1 -> AgalaSuccess
                                                    2 -> Color(0xFF38BDF8)
                                                    else -> Color.White
                                                }
                                                drawCircle(
                                                    color = color.copy(alpha = sparkAlpha),
                                                    radius = (8.5f - cp * 4.0f).coerceAtLeast(2.4f),
                                                    center = Offset(sx, sy)
                                                )
                                            }
                                        }
                                    }

                                    // Hospital Exit "H" Gate Marker Badge (clamped safely inside stage bounds)
                                    val gateMarkerPt = IsometricMath.gridToScreen(2.5f, 6.28f, isoConfig)
                                    val badgeSizePx = with(density) { 36.dp.toPx() }
                                    val gateBadgeX = (gateMarkerPt.x - badgeSizePx / 2f)
                                        .coerceIn(4f, (stageW - badgeSizePx - 4f).coerceAtLeast(4f))
                                    val gateBadgeY = (gateMarkerPt.y - badgeSizePx / 2f)
                                        .coerceIn(4f, (stageH - badgeSizePx - 4f).coerceAtLeast(4f))
                                    Surface(
                                        shape = CircleShape,
                                        color = AgalaSuccess,
                                        border = BorderStroke(2.dp, Color.White),
                                        shadowElevation = 5.dp,
                                        modifier = Modifier
                                            .offset { IntOffset(gateBadgeX.roundToInt(), gateBadgeY.roundToInt()) }
                                            .size(36.dp)
                                            .zIndex(95f)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "H",
                                                color = Color.White,
                                                fontWeight = FontWeight.ExtraBold,
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                        }
                                    }

                                    // Layer 2: Painter's-Algorithm Sorted Active Puzzle Vehicles & Obstacles
                                    state.entities.forEach { entity ->
                                        key(state.activeLevel.levelNumber, state.boardSessionVersion, entity.id) {
                                            IsoVehicleSprite(
                                                entity = entity,
                                                allEntities = state.entities,
                                                gridSize = state.activeLevel.gridSize,
                                                isoConfig = isoConfig,
                                                tileWidthPx = tileW,
                                                isCelebratingWin = state.isCelebratingWin,
                                                isTier1Hinted = (state.hintState as? HintUiState.Tier1Vehicle)?.entityId == entity.id ||
                                                    (state.hintState as? HintUiState.Tier2Arrow)?.move?.entityId == entity.id,
                                                isTutorialHighlighted = state.showTutorialSlide && entity.id == "v1",
                                                isShaking = state.shakenEntityId == entity.id,
                                                isPositiveHighlighted = state.lastMovePositiveId == entity.id,
                                                pulseAlpha = pulseAlpha,
                                                soundEngine = soundEngine,
                                                onDragPreviewStart = { minC, maxC ->
                                                    activeDragId = entity.id
                                                    activeDragAxis = entity.axis
                                                    activeDragFixedCoord = if (entity.axis == VehicleAxis.HORIZONTAL) entity.row else entity.col
                                                    activeDragMinCoord = minC
                                                    activeDragMaxCoord = maxC
                                                    activeDragLen = entity.length
                                                    activeDragBlockedCell = null
                                                },
                                                onDragPreviewEnd = {
                                                    if (activeDragId == entity.id) {
                                                        activeDragId = null
                                                        activeDragBlockedCell = null
                                                    }
                                                },
                                                onDragCommit = { targetCoord -> onDragCommit(entity.id, targetCoord) },
                                                onBlockedTap = { onBlockedTap(entity) },
                                                onDragCollision = { impactCell ->
                                                    activeDragBlockedCell = impactCell
                                                    onDragCollision(entity.id, impactCell)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Layer 3: Safe-Area Clamped Top Stage Callouts (Win Banner, Clear-Path Chip, Collision Reaction Badge)
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.TopCenter)
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                                    .zIndex(280f),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = state.isCelebratingWin,
                                    enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.86f, animationSpec = spring(dampingRatio = 0.65f)),
                                    exit = fadeOut(tween(160)),
                                    modifier = Modifier
                                        .fillMaxWidth(0.92f)
                                        .widthIn(max = 360.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = AgalaSuccess,
                                        border = BorderStroke(2.dp, Color.White),
                                        shadowElevation = 10.dp
                                    ) {
                                        Text(
                                            text = "السكة سالكة! عاش يا أسطى!",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                        )
                                    }
                                }

                                androidx.compose.animation.AnimatedVisibility(
                                    visible = !state.isCelebratingWin && state.collisionCalloutText != null,
                                    enter = fadeIn(tween(140)) +
                                        slideInVertically(initialOffsetY = { -it / 3 }, animationSpec = spring(dampingRatio = 0.68f)) +
                                        scaleIn(initialScale = 0.88f, animationSpec = spring(dampingRatio = 0.66f)),
                                    exit = fadeOut(tween(160)) + slideOutVertically(targetOffsetY = { -it / 4 }),
                                    modifier = Modifier
                                        .wrapContentWidth()
                                        .widthIn(max = 340.dp)
                                        .testTag("collision_reaction_badge")
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(99.dp),
                                        color = Color(0xFFFEF2F2),
                                        border = BorderStroke(2.dp, AgalaDanger),
                                        shadowElevation = 8.dp
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = AgalaDanger,
                                                modifier = Modifier.size(26.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Campaign,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = state.collisionCalloutText.orEmpty(),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = AgalaInk,
                                                maxLines = 2,
                                                textAlign = TextAlign.Start
                                            )
                                        }
                                    }
                                }

                                androidx.compose.animation.AnimatedVisibility(
                                    visible = !state.isCelebratingWin && state.collisionCalloutText == null && state.isAmbulancePathClear,
                                    enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.90f, animationSpec = spring(dampingRatio = 0.7f)),
                                    exit = fadeOut(tween(150)),
                                    modifier = Modifier.wrapContentWidth()
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(99.dp),
                                        color = Color(0xFFECFDF5),
                                        border = BorderStroke(1.8.dp, AgalaSuccess),
                                        shadowElevation = 6.dp
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = null,
                                                tint = AgalaSuccess,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "السكة سالكة! طلّع الإسعاف للبوابة",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = AgalaSuccess,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Explicit Deadlock Recovery Banner
            AnimatedVisibility(visible = !state.isLevelLoading && state.levelLoadError == null && (state.isDeadlockedZeroMoves || state.isOscillationDeadlock)) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFFEE2E2),
                    border = BorderStroke(1.5.dp, AgalaDanger),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("deadlock_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Warning, contentDescription = null, tint = AgalaDanger)
                            Column {
                                Text(
                                    text = if (state.isDeadlockedZeroMoves) "السكة متقفّلة من كل ناحية!" else "لفّة في نفس الدايرة!",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = AgalaDanger,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "ارجع خطوة أو ظبّط الكادر من الأول",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AgalaInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Button(
                            onClick = onUndoClick,
                            colors = ButtonDefaults.buttonColors(containerColor = AgalaPrimary),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("deadlock_undo_button")
                        ) {
                            ResponsiveButtonLabel(
                                text = "ارجع خطوة",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                minFontSizeSp = 10.5f
                            )
                        }
                    }
                }
            }

            // Bottom Control Dock (>= 48dp touch targets, >= 8dp spacing, ZERO banner ads, ZERO 2-line button wrapping)
            val freeDailyHint = state.hintState != HintUiState.None ||
                isAdFree ||
                state.saveData.dailyFreeHintDate.isEmpty() ||
                state.saveData.dailyFreeHintsUsed < 1
            val hintButtonState = when {
                freeDailyHint -> RewardButtonState.FREE_AVAILABLE
                isRewardedLoaded -> RewardButtonState.AD_READY
                isRewardedLoading -> RewardButtonState.AD_LOADING
                else -> RewardButtonState.OFFLINE_OR_NO_FILL
            }

            @OptIn(ExperimentalLayoutApi::class)
            Surface(
                color = AgalaPaper.copy(alpha = 0.98f),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                border = BorderStroke(1.5.dp, AgalaInk.copy(alpha = 0.12f)),
                shadowElevation = 12.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    val widthTier = widthTierFor(maxWidth)
                    val fontScale = LocalDensity.current.fontScale
                    val useFlowDock = widthTier == WindowWidthTier.COMPACT && fontScale > 1.15f
                    val btnInnerPadH = if (widthTier == WindowWidthTier.COMPACT) 8.dp else 10.dp
                    val undoEnabled = state.undoStack.isNotEmpty() && !state.isLevelLoading && state.levelLoadError == null
                    val resetEnabled = !state.isLevelLoading && state.levelLoadError == null
                    val hintLabel = when {
                        state.isSolvingHint -> "بنحسبها…"
                        hintButtonState == RewardButtonState.FREE_AVAILABLE -> when (state.hintState) {
                            is HintUiState.Tier1Vehicle -> "شوف المسار"
                            is HintUiState.Tier2Arrow -> "نفّذ الحركة"
                            else -> "فكرة معلم"
                        }
                        hintButtonState == RewardButtonState.AD_READY -> "فكرة تيربو"
                        hintButtonState == RewardButtonState.AD_LOADING -> "بيجهّز الإعلان…"
                        else -> "مفيش إعلان دلوقتي"
                    }
                    val hintOffline = hintButtonState == RewardButtonState.OFFLINE_OR_NO_FILL

                    @Composable
                    fun UndoDockButton(modifier: Modifier) {
                        TactileGameButton(
                            onClick = onUndoClick,
                            enabled = undoEnabled,
                            faceColor = Color.White,
                            faceHighlightColor = Color.White,
                            bevelColor = AgalaBevelNeutral,
                            borderColor = when {
                                state.isOscillationDeadlock -> AgalaAccent
                                undoEnabled -> AgalaInk.copy(alpha = 0.25f)
                                else -> AgalaInk.copy(alpha = 0.10f)
                            },
                            contentColor = AgalaInk,
                            cornerRadius = 16.dp,
                            contentPadding = PaddingValues(horizontal = btnInnerPadH, vertical = 10.dp),
                            modifier = modifier.testTag("undo_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Undo,
                                contentDescription = "ارجع خطوة",
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            ResponsiveButtonLabel(
                                text = "ارجع خطوة",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                minFontSizeSp = 10f
                            )
                            if (state.freeTacticalUndosRemaining > 0) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Surface(
                                    shape = CircleShape,
                                    color = if (undoEnabled) AgalaPrimary.copy(alpha = 0.14f) else AgalaInk.copy(alpha = 0.08f)
                                ) {
                                    Text(
                                        text = ArabicNumerals.format(state.freeTacticalUndosRemaining),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Black,
                                        color = if (undoEnabled) AgalaPrimaryDark else AgalaMutedInk,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    @Composable
                    fun ResetDockButton(modifier: Modifier) {
                        TactileGameButton(
                            onClick = onResetClick,
                            enabled = resetEnabled,
                            faceColor = Color.White,
                            faceHighlightColor = Color.White,
                            bevelColor = AgalaBevelNeutral,
                            borderColor = AgalaInk.copy(alpha = if (resetEnabled) 0.24f else 0.10f),
                            contentColor = AgalaInk,
                            cornerRadius = 16.dp,
                            contentPadding = PaddingValues(horizontal = btnInnerPadH, vertical = 10.dp),
                            modifier = modifier.testTag("reset_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "ظبّط الكادر",
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            ResponsiveButtonLabel(
                                text = "ظبّط الكادر",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                minFontSizeSp = 10f
                            )
                        }
                    }

                    @Composable
                    fun HintDockButton(modifier: Modifier) {
                        TactileGameButton(
                            onClick = {
                                if (state.isSolvingHint) return@TactileGameButton
                                when (hintButtonState) {
                                    RewardButtonState.FREE_AVAILABLE -> onHintAuthorized(false)
                                    RewardButtonState.AD_READY -> {
                                        if (activity != null) {
                                            adManager.showRewardedAd(
                                                activity = activity,
                                                onRewardEarned = { onHintAuthorized(true) }
                                            )
                                        }
                                    }
                                    RewardButtonState.AD_LOADING -> Unit
                                    RewardButtonState.OFFLINE_OR_NO_FILL -> {
                                        adManager.preloadRewarded(context)
                                        coroutineScope.launch {
                                            snackbarHostState.currentSnackbarData?.dismiss()
                                            snackbarHostState.showSnackbar("مفيش إعلان متاح دلوقتي، جرّب تاني بعد شوية")
                                        }
                                    }
                                }
                            },
                            enabled = hintButtonState != RewardButtonState.AD_LOADING &&
                                !state.isSolvingHint &&
                                !state.isLevelLoading &&
                                state.levelLoadError == null,
                            faceColor = if (hintOffline) AgalaPaperVariant else AgalaAccent,
                            faceHighlightColor = if (hintOffline) AgalaPaperVariant else Color(0xFFFBBF24),
                            bevelColor = if (hintOffline) Color(0xFFD5CCB9) else AgalaAccentDark,
                            borderColor = if (hintOffline) Color(0xFFC5BCA9) else Color.White.copy(alpha = 0.55f),
                            contentColor = if (hintOffline) AgalaMutedInk else AgalaInk,
                            cornerRadius = 16.dp,
                            contentPadding = PaddingValues(horizontal = btnInnerPadH, vertical = 10.dp),
                            modifier = modifier.testTag("hint_button")
                        ) {
                            if (hintButtonState == RewardButtonState.AD_LOADING) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = LocalContentColor.current
                                )
                            } else {
                                Icon(
                                    imageVector = if (hintButtonState == RewardButtonState.AD_READY) Icons.Filled.Bolt else Icons.Filled.Lightbulb,
                                    contentDescription = hintLabel,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            ResponsiveButtonLabel(
                                text = hintLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (hintOffline) FontWeight.Bold else FontWeight.Black,
                                minFontSizeSp = 9f
                            )
                        }
                    }

                    if (useFlowDock) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            UndoDockButton(modifier = Modifier.weight(1f).widthIn(min = 104.dp))
                            ResetDockButton(modifier = Modifier.weight(1f).widthIn(min = 104.dp))
                            HintDockButton(modifier = Modifier.weight(1f).widthIn(min = 104.dp))
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            UndoDockButton(modifier = Modifier.weight(1.06f))
                            ResetDockButton(modifier = Modifier.weight(0.94f))
                            HintDockButton(modifier = Modifier.weight(1.00f))
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 82.dp)
                .testTag("gameplay_snackbar")
        )
    }
}

@Composable
private fun AmbientStreetSprite(
    placement: AmbientStreetPlacement,
    isoConfig: IsoConfig,
    tileWidthPx: Float
) {
    // Strictly static decorative prop (never draggable, never interactive as a puzzle entity)
    val density = LocalDensity.current
    val pt = IsometricMath.entityCenterToScreen(
        row = placement.row,
        col = placement.col,
        axis = placement.axis,
        length = placement.length,
        cfg = isoConfig
    )
    val widthMultiplier = ResourceMapper.vehicleWidthMultiplier(placement.length) * placement.perspectiveScale
    val hOverW = ResourceMapper.spriteHeightOverWidth(placement.spriteKey)
    val spriteW = tileWidthPx * widthMultiplier
    val spriteH = spriteW * hOverW
    val anchorY = when {
        hOverW > 0.95f -> 0.63f
        hOverW > 0.80f -> 0.60f
        else -> 0.57f
    }
    val wDp = with(density) { spriteW.toDp() }
    val hDp = with(density) { spriteH.toDp() }
    val depth = 5f + placement.row + placement.col

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    (pt.x - spriteW / 2f).roundToInt(),
                    (pt.y - spriteH * anchorY).roundToInt()
                )
            }
            .size(wDp, hDp)
            .zIndex(depth)
            .alpha(placement.alpha)
            .testTag("ambient_static_${placement.slotId}")
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 1.dp)
                .size(wDp * 0.54f, hDp * 0.15f)
                .background(Color.Black.copy(alpha = 0.24f), shape = CircleShape)
        )
        Image(
            painter = painterResource(id = ResourceMapper.spriteResId(placement.spriteKey)),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun LevelErrorBoundaryCard(
    message: String,
    onRetry: () -> Unit,
    onBackToMap: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = AgalaPaper,
        border = BorderStroke(2.dp, AgalaDanger.copy(alpha = 0.45f)),
        shadowElevation = 8.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(20.dp)
            .testTag("level_error_boundary")
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.ErrorOutline,
                contentDescription = null,
                tint = AgalaDanger,
                modifier = Modifier.size(40.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.titleMedium,
                color = AgalaInk,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(containerColor = AgalaPrimary),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("retry_load_button")
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("حاول تاني", style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = onBackToMap,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("error_back_map_button")
            ) {
                Text("رجوع لخريطة البلد", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

private fun DrawScope.drawIsoCellHighlight(
    path: Path,
    row: Int,
    col: Int,
    cfg: IsoConfig,
    fillColor: Color,
    strokeColor: Color,
    strokeWidth: Float = 5f
) {
    val a = IsometricMath.gridToScreen(row.toFloat(), col.toFloat(), cfg)
    val b = IsometricMath.gridToScreen((row + 1).toFloat(), col.toFloat(), cfg)
    val c = IsometricMath.gridToScreen((row + 1).toFloat(), (col + 1).toFloat(), cfg)
    val d = IsometricMath.gridToScreen(row.toFloat(), (col + 1).toFloat(), cfg)
    path.reset()
    path.moveTo(a.x, a.y)
    path.lineTo(b.x, b.y)
    path.lineTo(c.x, c.y)
    path.lineTo(d.x, d.y)
    path.close()
    drawPath(path, color = fillColor)
    drawPath(path, color = strokeColor, style = Stroke(width = strokeWidth))
}

@Composable
private fun IsoVehicleSprite(
    entity: VehicleEntity,
    allEntities: List<VehicleEntity>,
    gridSize: Int,
    isoConfig: IsoConfig,
    tileWidthPx: Float,
    isCelebratingWin: Boolean,
    isTier1Hinted: Boolean,
    isTutorialHighlighted: Boolean,
    isShaking: Boolean,
    isPositiveHighlighted: Boolean,
    pulseAlpha: Float,
    soundEngine: SoundEngine,
    onDragPreviewStart: (Int, Int) -> Unit,
    onDragPreviewEnd: () -> Unit,
    onDragCommit: (Int) -> Unit,
    onBlockedTap: () -> Unit,
    onDragCollision: (GridCell?) -> Unit
) {
    val density = LocalDensity.current
    val latestEntity by rememberUpdatedState(entity)
    val latestAllEntities by rememberUpdatedState(allEntities)
    val latestIsoConfig by rememberUpdatedState(isoConfig)
    val isUnlocked = BoardEngine.isUnlocked(entity, allEntities)

    var isDragging by remember { mutableStateOf(false) }
    var dragDeltaCells by remember { mutableFloatStateOf(0f) }
    var lastTickStep by remember { mutableIntStateOf(0) }

    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(isShaking) {
        if (isShaking) {
            for (v in listOf(-9f, 9f, -6f, 6f, 0f)) {
                shakeOffset.animateTo(v, tween(34))
            }
        } else {
            shakeOffset.snapTo(0f)
        }
    }

    val pickupScale by animateFloatAsState(
        targetValue = if (isDragging) 1.06f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 760f),
        label = "pickup_scale"
    )
    val liftOffsetPx by animateFloatAsState(
        targetValue = if (isDragging) with(density) { -7.dp.toPx() } else 0f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 760f),
        label = "pickup_lift"
    )

    val settlePulse = remember { Animatable(1f) }
    var previousCoord by remember { mutableIntStateOf(if (entity.axis == VehicleAxis.HORIZONTAL) entity.col else entity.row) }
    val currentEntityCoord = if (entity.axis == VehicleAxis.HORIZONTAL) entity.col else entity.row
    LaunchedEffect(currentEntityCoord) {
        if (currentEntityCoord != previousCoord) {
            previousCoord = currentEntityCoord
            settlePulse.snapTo(1.05f)
            settlePulse.animateTo(1f, spring(dampingRatio = 0.56f, stiffness = 680f))
        }
    }

    // Energetic Ambulance exit acceleration right down the continuing Hospital Boulevard
    val winExitOffset by animateFloatAsState(
        targetValue = if (isCelebratingWin && entity.kind == VehicleKind.EMERGENCY) 4.1f else 0f,
        animationSpec = tween(durationMillis = 1_120, easing = CubicBezierEasing(0.22f, 0f, 0.2f, 1f)),
        label = "win_exit_surge"
    )
    val winExitAlpha = if (isCelebratingWin && entity.kind == VehicleKind.EMERGENCY && winExitOffset > 2.9f) {
        (1f - ((winExitOffset - 2.9f) / 1.2f)).coerceIn(0f, 1f)
    } else {
        1f
    }

    val targetAnimRow by animateFloatAsState(
        targetValue = if (isDragging && entity.axis == VehicleAxis.VERTICAL) {
            entity.row + dragDeltaCells
        } else {
            entity.row.toFloat()
        },
        animationSpec = spring(dampingRatio = 0.64f, stiffness = 700f),
        label = "anim_row"
    )
    val targetAnimCol by animateFloatAsState(
        targetValue = if (isDragging && entity.axis == VehicleAxis.HORIZONTAL) {
            entity.col + dragDeltaCells
        } else {
            entity.col.toFloat() + winExitOffset
        },
        animationSpec = spring(dampingRatio = 0.64f, stiffness = 700f),
        label = "anim_col"
    )

    val drawRow = if (isDragging && entity.axis == VehicleAxis.VERTICAL) entity.row + dragDeltaCells else targetAnimRow
    val drawCol = if (isDragging && entity.axis == VehicleAxis.HORIZONTAL) entity.col + dragDeltaCells else targetAnimCol

    val centerPt = IsometricMath.entityCenterToScreen(
        row = drawRow,
        col = drawCol,
        axis = entity.axis,
        length = entity.length,
        cfg = isoConfig
    )

    val widthMultiplier = ResourceMapper.vehicleWidthMultiplier(entity.length)
    val hOverW = ResourceMapper.spriteHeightOverWidth(entity.spriteKey)
    val spriteWidthPx = tileWidthPx * widthMultiplier
    val spriteHeightPx = spriteWidthPx * hOverW
    val anchorY = when {
        hOverW > 0.95f -> 0.63f
        hOverW > 0.80f -> 0.60f
        else -> 0.57f
    }

    val minTouchPx = with(density) { 48.dp.toPx() }
    val boxWidthPx = maxOf(spriteWidthPx, minTouchPx)
    val boxHeightPx = maxOf(spriteHeightPx, minTouchPx)

    val spriteWidthDp = with(density) { spriteWidthPx.toDp() }
    val spriteHeightDp = with(density) { spriteHeightPx.toDp() }
    val boxWidthDp = with(density) { boxWidthPx.toDp() }
    val boxHeightDp = with(density) { boxHeightPx.toDp() }

    val zDepth = (if (isDragging) 120f else if (isCelebratingWin && entity.kind == VehicleKind.EMERGENCY) 110f else 20f) +
        drawRow + drawCol + (entity.length * 0.45f)

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    (centerPt.x - boxWidthPx / 2f + shakeOffset.value).roundToInt(),
                    (centerPt.y - spriteHeightPx * anchorY - (boxHeightPx - spriteHeightPx) / 2f).roundToInt()
                )
            }
            .size(boxWidthDp, boxHeightDp)
            .zIndex(zDepth)
            .alpha(winExitAlpha)
            .pointerInput(entity.id) {
                detectTapGestures(
                    onTap = {
                        val cur = latestEntity
                        val all = latestAllEntities
                        if (!BoardEngine.isUnlocked(cur, all)) {
                            onBlockedTap()
                        } else {
                            soundEngine.playTapSelect()
                        }
                    }
                )
            }
            .pointerInput(entity.id) {
                // Zero-allocation drag loop: legal range, blockers, & impact cells computed once per drag start
                var dragBaseCoord = 0
                var dragMinDelta = 0f
                var dragMaxDelta = 0f
                var rawDeltaAccum = 0f
                var hasMinBlocker = false
                var hasMaxBlocker = false
                var minImpactCell: GridCell? = null
                var maxImpactCell: GridCell? = null

                detectDragGestures(
                    onDragStart = {
                        val cur = latestEntity
                        val all = latestAllEntities
                        if (!BoardEngine.isUnlocked(cur, all)) {
                            onBlockedTap()
                        } else {
                            val range = BoardEngine.legalRange(cur.id, all, gridSize)
                            dragBaseCoord = if (cur.axis == VehicleAxis.HORIZONTAL) cur.col else cur.row
                            dragMinDelta = (range.first - dragBaseCoord).toFloat()
                            dragMaxDelta = (range.last - dragBaseCoord).toFloat()
                            hasMinBlocker = BoardEngine.adjacentBlockerAt(cur.id, range.first, -1, all, gridSize) != null
                            hasMaxBlocker = BoardEngine.adjacentBlockerAt(cur.id, range.last, +1, all, gridSize) != null
                            minImpactCell = if (hasMinBlocker) BoardEngine.collisionBoundaryCell(cur.id, range.first, -1, all, gridSize) else null
                            maxImpactCell = if (hasMaxBlocker) BoardEngine.collisionBoundaryCell(cur.id, range.last, +1, all, gridSize) else null
                            rawDeltaAccum = 0f
                            dragDeltaCells = 0f
                            lastTickStep = 0
                            isDragging = true
                            onDragPreviewStart(range.first, range.last)
                            soundEngine.playTapSelect()
                        }
                    },
                    onDragEnd = {
                        if (isDragging) {
                            val targetCoord = (dragBaseCoord + dragDeltaCells).roundToInt()
                            isDragging = false
                            dragDeltaCells = 0f
                            onDragPreviewEnd()
                            if (targetCoord != dragBaseCoord) {
                                onDragCommit(targetCoord)
                            }
                        }
                    },
                    onDragCancel = {
                        isDragging = false
                        dragDeltaCells = 0f
                        onDragPreviewEnd()
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        if (!isDragging) return@detectDragGestures
                        val deltaCells = IsometricMath.projectDragToAxis(
                            dragAmount.x,
                            dragAmount.y,
                            latestEntity.axis,
                            latestIsoConfig
                        )
                        rawDeltaAccum = (rawDeltaAccum + deltaCells)
                            .coerceIn(dragMinDelta - 0.35f, dragMaxDelta + 0.35f)

                        if (rawDeltaAccum < dragMinDelta - 0.14f && hasMinBlocker) {
                            rawDeltaAccum = dragMinDelta
                            onDragCollision(minImpactCell)
                        } else if (rawDeltaAccum > dragMaxDelta + 0.14f && hasMaxBlocker) {
                            rawDeltaAccum = dragMaxDelta
                            onDragCollision(maxImpactCell)
                        }

                        val clamped = rawDeltaAccum.coerceIn(dragMinDelta, dragMaxDelta)
                        val newStep = clamped.roundToInt()
                        if (newStep != lastTickStep) {
                            lastTickStep = newStep
                            soundEngine.playSlideTick()
                        }
                        dragDeltaCells = clamped
                    }
                )
            }
            .testTag("vehicle_${entity.id}"),
        contentAlignment = Alignment.Center
    ) {
        // Ground contact shadow underneath tires
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 2.dp)
                .size(
                    spriteWidthDp * (if (isDragging) 0.62f else 0.56f),
                    spriteHeightDp * (if (isDragging) 0.18f else 0.16f)
                )
                .background(
                    Color(0xFF14120F).copy(alpha = if (isDragging) 0.28f else 0.22f),
                    shape = CircleShape
                )
        )

        // Green positive / red blocked / hint / win-siren aura
        val showHalo = isShaking ||
            isPositiveHighlighted ||
            isTier1Hinted ||
            isTutorialHighlighted ||
            (isCelebratingWin && entity.kind == VehicleKind.EMERGENCY)

        if (showHalo) {
            val haloColor = when {
                isShaking -> AgalaDanger
                isCelebratingWin && entity.kind == VehicleKind.EMERGENCY ->
                    if (pulseAlpha > 0.65f) Color(0xFFEF4444) else Color(0xFF38BDF8)
                isPositiveHighlighted -> AgalaSuccess
                else -> AgalaAccent
            }
            Box(
                modifier = Modifier
                    .size(spriteWidthDp, spriteHeightDp)
                    .graphicsLayer {
                        scaleX = pickupScale * settlePulse.value
                        scaleY = pickupScale * settlePulse.value
                        translationY = liftOffsetPx
                    }
                    .border(
                        width = if (isShaking || isPositiveHighlighted) 3.5.dp else 3.dp,
                        color = haloColor.copy(alpha = if (isShaking || isPositiveHighlighted) 0.92f else pulseAlpha),
                        shape = RoundedCornerShape(14.dp)
                    )
            )
        }

        Image(
            painter = painterResource(id = ResourceMapper.spriteResId(entity.spriteKey)),
            contentDescription = entity.id,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(spriteWidthDp, spriteHeightDp)
                .graphicsLayer {
                    scaleX = pickupScale * settlePulse.value
                    scaleY = pickupScale * settlePulse.value
                    translationY = liftOffsetPx
                }
                .alpha(if (entity.kind == VehicleKind.STATIC_BLOCKER) 0.96f else 1f)
        )

        // Lock badge for conditional / static blockers
        if (entity.kind == VehicleKind.CONDITIONAL_BLOCKER && !isUnlocked) {
            Surface(
                shape = CircleShape,
                color = AgalaAccent,
                border = BorderStroke(1.5.dp, Color.White),
                shadowElevation = 3.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .size(24.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "عربة مقفولة",
                        tint = AgalaInk,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        } else if (entity.kind == VehicleKind.STATIC_BLOCKER) {
            Surface(
                shape = CircleShape,
                color = AgalaDanger.copy(alpha = 0.88f),
                border = BorderStroke(1.5.dp, Color.White),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .size(20.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Block,
                        contentDescription = "حاجز ثابت",
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}
