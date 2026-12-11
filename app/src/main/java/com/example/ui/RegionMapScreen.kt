package com.egyphs.agalaqoddam.ui

import androidx.activity.compose.LocalActivity
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.egyphs.agalaqoddam.R
import com.egyphs.agalaqoddam.engine.ArabicNumerals
import com.egyphs.agalaqoddam.engine.DistrictInfo
import com.egyphs.agalaqoddam.engine.LevelGenerator
import com.egyphs.agalaqoddam.ui.theme.AgalaAsphalt
import com.egyphs.agalaqoddam.ui.theme.AgalaAccent
import com.egyphs.agalaqoddam.ui.theme.AgalaInk
import com.egyphs.agalaqoddam.ui.theme.AgalaMutedInk
import com.egyphs.agalaqoddam.ui.theme.AgalaPaper
import com.egyphs.agalaqoddam.ui.theme.AgalaPaperVariant
import com.egyphs.agalaqoddam.ui.theme.AgalaPrimary
import com.egyphs.agalaqoddam.ui.theme.AgalaPrimaryDark
import com.egyphs.agalaqoddam.ui.theme.AgalaSuccess
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RegionMapScreen(
    state: GameUiState,
    onPlayNow: () -> Unit,
    onOpenDistrict: (Int) -> Unit,
    onOpenSettings: () -> Unit
) {
    val activity = LocalActivity.current
    val totalStars = state.saveData.starsByLevel.values.sum()
    val maxStars = LevelGenerator.CAMPAIGN_TOTAL_LEVELS * 3
    val currentActiveDistrictIdx = ((state.saveData.highestUnlockedLevel - 1) / LevelGenerator.LEVELS_PER_DISTRICT)
        .coerceIn(0, LevelGenerator.DISTRICTS.lastIndex)

    val mapMotion = rememberInfiniteTransition(label = "map_street_motion")
    val dashPhase by mapMotion.animateFloat(
        initialValue = 0f,
        targetValue = 48f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
        label = "road_dash_phase"
    )
    val beaconPulse by mapMotion.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(950), RepeatMode.Reverse),
        label = "beacon_pulse"
    )
    val ambientFloat by mapMotion.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(tween(5200, easing = LinearEasing), RepeatMode.Restart),
        label = "ambient_float"
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFFFDF8EE), AgalaPaper, Color(0xFFE9DEC8))
                )
            )
    ) {
        val widthTier = widthTierFor(maxWidth)
        val isCompact = widthTier == WindowWidthTier.COMPACT
        val isExpanded = widthTier == WindowWidthTier.EXPANDED
        val outerPadH = if (isCompact) 12.dp else 16.dp
        val maxContentWidth = if (isExpanded) 720.dp else 560.dp

        // Subtle ambient Egyptian skyline & Nile shimmer backdrop
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                color = AgalaAccent.copy(alpha = 0.08f),
                radius = w * 0.36f,
                center = Offset(w * 0.14f, h * 0.14f + sin(ambientFloat) * 10f)
            )
            drawCircle(
                color = AgalaPrimary.copy(alpha = 0.06f),
                radius = w * 0.42f,
                center = Offset(w * 0.88f, h * 0.56f - sin(ambientFloat * 0.8f) * 12f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = maxContentWidth)
                .align(Alignment.Center)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(bottom = 8.dp)
        ) {
            // Top bar with logo, stars, share action, and settings (responsive across <360dp, phones, and tablets)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = outerPadH, vertical = if (isCompact) 8.dp else 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF108D87),
                            border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.6f)),
                            shadowElevation = 4.dp
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_app_logo_fg),
                                contentDescription = "شعار عجلة قدام",
                                modifier = Modifier
                                    .size(if (isCompact) 44.dp else 50.dp)
                                    .padding(3.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            ResponsiveButtonLabel(
                                text = "عجلة قدام",
                                style = if (isCompact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Black,
                                color = AgalaInk,
                                textAlign = null,
                                minFontSizeSp = 15f
                            )
                            ResponsiveButtonLabel(
                                text = "مسار الإسعاف عبر معالم مصر",
                                style = if (isCompact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                                color = AgalaMutedInk,
                                textAlign = null,
                                minFontSizeSp = 9.5f
                            )
                        }
                    }

                    TactileCircleButton(
                        onClick = onOpenSettings,
                        sizeDp = 48.dp,
                        faceColor = Color.White,
                        bevelColor = Color(0xFFD0C6B4),
                        modifier = Modifier.testTag("settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "الإعدادات",
                            tint = AgalaInk
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFFEF3C7),
                        border = BorderStroke(1.5.dp, AgalaAccent.copy(alpha = 0.72f)),
                        shadowElevation = 3.dp,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = if (isCompact) 10.dp else 12.dp,
                                vertical = 10.dp
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = "مجموع النجوم",
                                tint = AgalaAccent,
                                modifier = Modifier.size(if (isCompact) 17.dp else 19.dp)
                            )
                            ResponsiveButtonLabel(
                                text = "${ArabicNumerals.format(totalStars)}/${ArabicNumerals.format(maxStars)}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = AgalaInk,
                                minFontSizeSp = 10.5f
                            )
                        }
                    }

                    Surface(
                        onClick = { shareGame(activity) },
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        border = BorderStroke(1.5.dp, AgalaPrimary.copy(alpha = 0.45f)),
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("map_share_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = if (isCompact) 10.dp else 14.dp,
                                vertical = 10.dp
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = "شارك اللعبة",
                                tint = AgalaPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            ResponsiveButtonLabel(
                                text = "شارك اللعبة",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = AgalaPrimaryDark,
                                minFontSizeSp = 10.5f
                            )
                        }
                    }
                }
            }

            // Primary Play / Resume CTA with strict single-line responsive text
            val hasResume = state.saveData.activeLevelSnapshot != null
            val targetLevelNum = state.saveData.activeLevelSnapshot?.levelNumber
                ?: state.saveData.highestUnlockedLevel
            TactileGameButton(
                onClick = onPlayNow,
                faceColor = AgalaPrimary,
                faceHighlightColor = Color(0xFF14B8A6),
                bevelColor = AgalaPrimaryDark,
                borderColor = Color.White.copy(alpha = 0.45f),
                contentColor = Color.White,
                bevelDepth = 5.dp,
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(
                    horizontal = if (isCompact) 10.dp else 14.dp,
                    vertical = 10.dp
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = outerPadH)
                    .testTag("play_now_button")
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.width(6.dp))
                ResponsiveButtonLabel(
                    text = if (hasResume) {
                        "كمّل المشوار — مستوى ${ArabicNumerals.format(targetLevelNum)}"
                    } else {
                        "شغّل التربو — مستوى ${ArabicNumerals.format(targetLevelNum)}"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    minFontSizeSp = 11f
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = outerPadH, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Route,
                        contentDescription = null,
                        tint = AgalaPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    ResponsiveButtonLabel(
                        text = "طريق الرحلة المصرية (١٢٠+ مستوى)",
                        style = if (isCompact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = AgalaInk,
                        textAlign = null,
                        minFontSizeSp = 8.5f,
                        modifier = Modifier.weight(1f)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = AgalaPrimary.copy(alpha = 0.12f)
                ) {
                    ResponsiveButtonLabel(
                        text = "٦ محطات",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = AgalaPrimary,
                        minFontSizeSp = 9.5f,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            val routeScrollState = rememberScrollState()
            val districts = LevelGenerator.DISTRICTS

            if (isExpanded) {
                // Expanded Tablet / Landscape canonical 2-column grid layout (no stretched cards)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(routeScrollState)
                        .padding(horizontal = outerPadH, vertical = 10.dp)
                        .testTag("district_expanded_grid"),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    districts.chunked(2).forEach { rowPair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowPair.forEach { district ->
                                val startLevel = district.index * LevelGenerator.LEVELS_PER_DISTRICT + 1
                                val endLevel = startLevel + LevelGenerator.LEVELS_PER_DISTRICT - 1
                                val isUnlocked = state.saveData.highestUnlockedLevel >= startLevel
                                val isCompleted = state.saveData.highestUnlockedLevel > endLevel
                                val isCurrent = district.index == currentActiveDistrictIdx

                                Box(modifier = Modifier.weight(1f)) {
                                    DistrictCard(
                                        district = district,
                                        widthTier = widthTier,
                                        isUnlocked = isUnlocked,
                                        isCompleted = isCompleted,
                                        isCurrent = isCurrent,
                                        starsByLevel = state.saveData.starsByLevel,
                                        onClick = { onOpenDistrict(district.index) }
                                    )
                                }
                            }
                            if (rowPair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            } else {
                // Connected Animated Street Map linking all 6 iconic Egyptian stops end-to-end
                val pinBoxSize = if (isCompact) 44.dp else 52.dp
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(routeScrollState)
                        .padding(horizontal = outerPadH, vertical = 8.dp)
                ) {
                    Canvas(
                        modifier = Modifier
                            .matchParentSize()
                            .testTag("connected_street_canvas")
                    ) {
                        val count = districts.size
                        if (count < 2) return@Canvas
                        val trackOffsetPx = (pinBoxSize * 0.5f).toPx()
                        val trackX = if (layoutDirection == LayoutDirection.Rtl) {
                            size.width - trackOffsetPx
                        } else {
                            trackOffsetPx
                        }
                        val stepH = size.height / count.toFloat()
                        val startY = stepH * 0.5f

                        val roadPath = Path().apply {
                            moveTo(trackX, startY)
                            for (i in 0 until count - 1) {
                                val y0 = stepH * (i + 0.5f)
                                val y1 = stepH * (i + 1.5f)
                                val curveSwing = if (i % 2 == 0) -16.dp.toPx() else 12.dp.toPx()
                                cubicTo(
                                    trackX + curveSwing, y0 + (y1 - y0) * 0.35f,
                                    trackX + curveSwing, y0 + (y1 - y0) * 0.65f,
                                    trackX, y1
                                )
                            }
                        }

                        drawPath(
                            path = roadPath,
                            color = Color(0xFFD2C7B2),
                            style = Stroke(width = 22.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawPath(
                            path = roadPath,
                            color = AgalaAsphalt.copy(alpha = 0.90f),
                            style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                        )

                        if (currentActiveDistrictIdx > 0) {
                            val activePath = Path().apply {
                                moveTo(trackX, startY)
                                for (i in 0 until currentActiveDistrictIdx) {
                                    val y0 = stepH * (i + 0.5f)
                                    val y1 = stepH * (i + 1.5f)
                                    val curveSwing = if (i % 2 == 0) -16.dp.toPx() else 12.dp.toPx()
                                    cubicTo(
                                        trackX + curveSwing, y0 + (y1 - y0) * 0.35f,
                                        trackX + curveSwing, y0 + (y1 - y0) * 0.65f,
                                        trackX, y1
                                    )
                                }
                            }
                            drawPath(
                                path = activePath,
                                color = AgalaPrimary.copy(alpha = 0.72f),
                                style = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }

                        drawPath(
                            path = roadPath,
                            color = Color(0xFFFDE68A).copy(alpha = 0.92f),
                            style = Stroke(
                                width = 2.6.dp.toPx(),
                                cap = StrokeCap.Round,
                                pathEffect = PathEffect.dashPathEffect(
                                    intervals = floatArrayOf(18f, 22f),
                                    phase = -dashPhase
                                )
                            )
                        )
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(if (isCompact) 10.dp else 13.dp)
                    ) {
                        districts.forEach { district ->
                            val startLevel = district.index * LevelGenerator.LEVELS_PER_DISTRICT + 1
                            val endLevel = startLevel + LevelGenerator.LEVELS_PER_DISTRICT - 1
                            val isUnlocked = state.saveData.highestUnlockedLevel >= startLevel
                            val isCompleted = state.saveData.highestUnlockedLevel > endLevel
                            val isCurrent = district.index == currentActiveDistrictIdx

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 10.dp)
                            ) {
                                Box(
                                    modifier = Modifier.size(pinBoxSize),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val accentColor = Color(district.accentHex)
                                    if (isCurrent) {
                                        Box(
                                            modifier = Modifier
                                                .size((38f + 9f * beaconPulse).dp)
                                                .clip(CircleShape)
                                                .background(accentColor.copy(alpha = 0.25f * (1.15f - beaconPulse * 0.5f)))
                                        )
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = when {
                                            isCompleted -> AgalaSuccess
                                            isCurrent -> accentColor
                                            isUnlocked -> Color.White
                                            else -> Color(0xFFD7CEC0)
                                        },
                                        border = BorderStroke(
                                            width = 2.5.dp,
                                            color = when {
                                                isCompleted || isCurrent -> Color.White
                                                isUnlocked -> accentColor
                                                else -> Color(0xFFB5AA98)
                                            }
                                        ),
                                        shadowElevation = if (isUnlocked) 5.dp else 1.dp,
                                        modifier = Modifier.size(if (isCompact) 34.dp else 38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            when {
                                                !isUnlocked -> Icon(
                                                    imageVector = Icons.Filled.Lock,
                                                    contentDescription = "محطة مغلقة",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                isCompleted -> Icon(
                                                    imageVector = Icons.Filled.CheckCircle,
                                                    contentDescription = "محطة مكتملة",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                else -> Text(
                                                    text = ArabicNumerals.format(district.index + 1),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = if (isCurrent) Color.White else accentColor,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }

                                Box(modifier = Modifier.weight(1f)) {
                                    DistrictCard(
                                        district = district,
                                        widthTier = widthTier,
                                        isUnlocked = isUnlocked,
                                        isCompleted = isCompleted,
                                        isCurrent = isCurrent,
                                        starsByLevel = state.saveData.starsByLevel,
                                        onClick = { onOpenDistrict(district.index) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DistrictCard(
    district: DistrictInfo,
    widthTier: WindowWidthTier,
    isUnlocked: Boolean,
    isCompleted: Boolean,
    isCurrent: Boolean,
    starsByLevel: Map<Int, Int>,
    onClick: () -> Unit
) {
    val startLevel = district.index * LevelGenerator.LEVELS_PER_DISTRICT + 1
    val earnedStars = (0 until LevelGenerator.LEVELS_PER_DISTRICT)
        .sumOf { starsByLevel[startLevel + it] ?: 0 }
    val progress = earnedStars / (LevelGenerator.LEVELS_PER_DISTRICT * 3f)
    val accentColor = Color(district.accentHex)
    val isCompact = widthTier == WindowWidthTier.COMPACT

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val cardScale by animateFloatAsState(
        targetValue = if (pressed && isUnlocked) 0.98f else 1f,
        animationSpec = spring(stiffness = 700f),
        label = "district_card_scale"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = cardScale; scaleY = cardScale }
            .clip(RoundedCornerShape(18.dp))
            .clickable(
                enabled = isUnlocked,
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick
            )
            .testTag("district_card_${district.index}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isUnlocked) Color.White else AgalaPaperVariant.copy(alpha = 0.92f)
        ),
        border = BorderStroke(
            width = if (isCurrent) 2.2.dp else 1.5.dp,
            color = when {
                isCurrent -> accentColor
                isUnlocked -> accentColor.copy(alpha = 0.42f)
                else -> Color(0xFFD5CCB9)
            }
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (isCurrent) 6.dp else if (isUnlocked) 3.dp else 0.dp
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (isCompact) 10.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isCompact) 10.dp else 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (isCompact) 60.dp else 70.dp)
                    .clip(RoundedCornerShape(14.dp))
            ) {
                Image(
                    painter = painterResource(id = ResourceMapper.districtBackgroundResId(district.bgKey)),
                    contentDescription = district.nameAr,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (!isUnlocked) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.56f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "منطقة مغلقة",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                } else if (isCurrent) {
                    Surface(
                        shape = RoundedCornerShape(bottomEnd = 10.dp),
                        color = accentColor.copy(alpha = 0.92f),
                        modifier = Modifier.align(Alignment.TopStart)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DirectionsCar,
                            contentDescription = "موقعك الحالي",
                            tint = Color.White,
                            modifier = Modifier
                                .padding(4.dp)
                                .size(14.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                ResponsiveButtonLabel(
                    text = district.nameAr,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isUnlocked) AgalaInk else AgalaMutedInk,
                    textAlign = null,
                    minFontSizeSp = 9.5f,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(3.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = if (isUnlocked) accentColor.copy(alpha = 0.12f) else AgalaPaperVariant
                    ) {
                        ResponsiveButtonLabel(
                            text = district.subtitleAr,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isUnlocked) accentColor else AgalaMutedInk,
                            fontWeight = FontWeight.Bold,
                            minFontSizeSp = 8.5f,
                            modifier = Modifier.padding(
                                horizontal = if (isCompact) 6.dp else 8.dp,
                                vertical = 3.dp
                            )
                        )
                    }
                    if (district.landmarkAr.isNotEmpty()) {
                        ResponsiveButtonLabel(
                            text = district.landmarkAr,
                            style = MaterialTheme.typography.bodySmall,
                            color = AgalaMutedInk,
                            textAlign = null,
                            minFontSizeSp = 8.5f,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                LinearProgressIndicator(
                    progress = { progress },
                    color = accentColor,
                    trackColor = AgalaPaperVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp))
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ResponsiveButtonLabel(
                        text = when {
                            isCurrent -> "المحطة الحالية • اضغط للعب"
                            isCompleted -> "مكتمل • أعد للـ ٣ نجوم"
                            isUnlocked -> "اضغط لاختيار المستوى"
                            else -> "كمّل المشوار اللي قبله عشان تفتح"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isCurrent) accentColor else AgalaMutedInk,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                        textAlign = null,
                        minFontSizeSp = 9.5f,
                        modifier = Modifier.weight(1f)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = AgalaAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        ResponsiveButtonLabel(
                            text = "${ArabicNumerals.format(earnedStars)}/${ArabicNumerals.format(60)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = AgalaInk,
                            minFontSizeSp = 10f
                        )
                    }
                }
            }
        }
    }
}
