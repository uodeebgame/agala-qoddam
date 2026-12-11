package com.egyphs.agalaqoddam.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.egyphs.agalaqoddam.R
import com.egyphs.agalaqoddam.engine.ArabicNumerals
import com.egyphs.agalaqoddam.engine.DistrictInfo
import com.egyphs.agalaqoddam.engine.LevelGenerator
import com.egyphs.agalaqoddam.storage.LaneSaveData
import com.egyphs.agalaqoddam.ui.theme.AgalaAccent
import com.egyphs.agalaqoddam.ui.theme.AgalaInk
import com.egyphs.agalaqoddam.ui.theme.AgalaMutedInk
import com.egyphs.agalaqoddam.ui.theme.AgalaPaper
import com.egyphs.agalaqoddam.ui.theme.AgalaPaperVariant
import com.egyphs.agalaqoddam.ui.theme.AgalaPrimary

object ResourceMapper {
    fun spriteResId(key: String): Int {
        return when (key) {
            "spr_obs_foul_cart_se" -> R.drawable.spr_obs_foul_cart_se
            "spr_obs_police_barrier_se" -> R.drawable.spr_obs_police_barrier_se
            "spr_obs_road_barrier_ne" -> R.drawable.spr_obs_road_barrier_ne
            "spr_obs_tuktuk_ne" -> R.drawable.spr_obs_tuktuk_ne
            "spr_obs_utility_pit" -> R.drawable.spr_obs_utility_pit
            "spr_obs_utility_truck_se" -> R.drawable.spr_obs_utility_truck_se
            "spr_veh_ambulance_ne" -> R.drawable.spr_veh_ambulance_ne
            "spr_veh_bw_taxi_se" -> R.drawable.spr_veh_bw_taxi_se
            "spr_veh_delivery_truck_se" -> R.drawable.spr_veh_delivery_truck_se
            "spr_veh_hatchback_blue_ne" -> R.drawable.spr_veh_hatchback_blue_ne
            "spr_veh_microbus_ne" -> R.drawable.spr_veh_microbus_ne
            "spr_veh_microbus_se" -> R.drawable.spr_veh_microbus_se
            "spr_veh_suv_silver_se" -> R.drawable.spr_veh_suv_silver_se
            "spr_veh_white_taxi_ne" -> R.drawable.spr_veh_white_taxi_ne
            else -> R.drawable.spr_veh_white_taxi_ne
        }
    }

    fun spriteHeightOverWidth(key: String): Float {
        return when (key) {
            "spr_obs_foul_cart_se" -> 384f / 351f
            "spr_obs_police_barrier_se" -> 316f / 384f
            "spr_obs_road_barrier_ne" -> 291f / 384f
            "spr_obs_tuktuk_ne" -> 384f / 352f
            "spr_obs_utility_pit" -> 320f / 384f
            "spr_obs_utility_truck_se" -> 273f / 384f
            "spr_veh_ambulance_ne" -> 345f / 384f
            "spr_veh_bw_taxi_se" -> 285f / 384f
            "spr_veh_delivery_truck_se" -> 384f / 380f
            "spr_veh_hatchback_blue_ne" -> 299f / 384f
            "spr_veh_microbus_ne" -> 381f / 384f
            "spr_veh_microbus_se" -> 341f / 384f
            "spr_veh_suv_silver_se" -> 309f / 384f
            "spr_veh_white_taxi_ne" -> 278f / 384f
            else -> 0.80f
        }
    }

    fun vehicleWidthMultiplier(length: Int): Float {
        // Isometric bounding width of a 1 x L footprint is (L + 1) / 2 * tileWidth.
        // Using ~76% fill keeps clean asphalt lane & bumper clearance so cars never touch.
        return when (length) {
            3 -> 1.52f
            2 -> 1.14f
            else -> 0.75f
        }
    }

    fun districtBackgroundResId(bgKey: String): Int {
        return when (bgKey) {
            "img_bg_hospital" -> R.drawable.img_bg_hospital
            "img_bg_metro" -> R.drawable.img_bg_metro
            "img_bg_corniche" -> R.drawable.img_bg_corniche
            "img_bg_market" -> R.drawable.img_bg_market
            "img_bg_flyover" -> R.drawable.img_bg_flyover
            "img_bg_sunset" -> R.drawable.img_bg_sunset
            else -> R.drawable.img_bg_hospital
        }
    }
}

enum class WindowWidthTier {
    COMPACT,
    MEDIUM,
    EXPANDED
}

fun widthTierFor(maxWidth: Dp): WindowWidthTier {
    return when {
        maxWidth < 360.dp -> WindowWidthTier.COMPACT
        maxWidth < 600.dp -> WindowWidthTier.MEDIUM
        else -> WindowWidthTier.EXPANDED
    }
}

/**
 * Single-line text helper for buttons and compact pills:
 * strictly prevents multi-line wrapping (`maxLines = 1`, `softWrap = false`)
 * and gracefully steps down font size before falling back to ellipsis.
 */
@Composable
fun ResponsiveButtonLabel(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = TextAlign.Center,
    minFontSizeSp: Float = 10.5f
) {
    val startSp = if (style.fontSize != TextUnit.Unspecified) style.fontSize.value else 13f
    var currentSp by remember(text, startSp) { mutableFloatStateOf(startSp) }

    Text(
        text = text,
        style = style.copy(
            fontSize = currentSp.sp,
            lineHeight = (currentSp * 1.25f).sp
        ),
        color = color,
        fontWeight = fontWeight,
        textAlign = textAlign,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { result ->
            if ((result.hasVisualOverflow || result.didOverflowWidth) && currentSp > minFontSizeSp) {
                currentSp = (currentSp - 0.75f).coerceAtLeast(minFontSizeSp)
            }
        },
        modifier = modifier
    )
}

fun shareGame(activity: Activity?) {
    if (activity == null) return
    val shareText = "جرّب لعبة عجلة قدام! حرّك العربيات وافتح طريق الإسعاف في شوارع مصر:\nhttps://play.google.com/store/apps/details?id=com.egyphs.agalaqoddam"
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, shareText)
    }
    val chooser = Intent.createChooser(sendIntent, "شارك اللعبة")
    try {
        activity.startActivity(chooser)
    } catch (_: ActivityNotFoundException) {
    }
}

@Composable
fun TactileGameButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    faceColor: Color = AgalaPrimary,
    faceHighlightColor: Color = faceColor.copy(alpha = 0.88f),
    bevelColor: Color = Color(0xFF0A665F),
    borderColor: Color = Color.White.copy(alpha = 0.45f),
    contentColor: Color = Color.White,
    disabledFaceColor: Color = AgalaPaperVariant,
    disabledBevelColor: Color = Color(0xFFD5CCB9),
    disabledContentColor: Color = AgalaMutedInk.copy(alpha = 0.60f),
    bevelDepth: Dp = 4.dp,
    cornerRadius: Dp = 16.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressOffset by animateDpAsState(
        targetValue = when {
            !enabled -> bevelDepth * 0.5f
            pressed -> bevelDepth * 0.82f
            else -> 0.dp
        },
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 850f),
        label = "tactile_btn_offset"
    )
    val pressScale by animateFloatAsState(
        targetValue = if (enabled && pressed) 0.975f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 850f),
        label = "tactile_btn_scale"
    )

    val shape: Shape = RoundedCornerShape(cornerRadius)
    val activeFace = if (enabled) faceColor else disabledFaceColor
    val activeTop = if (enabled) faceHighlightColor else disabledFaceColor
    val activeBevel = if (enabled) bevelColor else disabledBevelColor
    val activeBorder = if (enabled) borderColor else Color(0xFFC5BCA9)
    val activeContent = if (enabled) contentColor else disabledContentColor

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .graphicsLayer { scaleX = pressScale; scaleY = pressScale }
            .padding(bottom = bevelDepth)
    ) {
        // Bottom 3D bevel lip
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = bevelDepth)
                .clip(shape)
                .background(activeBevel)
        )

        // Interactive top face with vertical sheen gradient & specular rim
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .offset(y = pressOffset)
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(activeTop, activeFace)
                    )
                )
                .border(1.5.dp, activeBorder, shape)
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = ripple(),
                    role = Role.Button,
                    onClick = onClick
                )
                .padding(contentPadding),
            contentAlignment = Alignment.Center
        ) {
            CompositionLocalProvider(LocalContentColor provides activeContent) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    content = content
                )
            }
        }
    }
}

@Composable
fun TactileCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 48.dp,
    faceColor: Color = Color.White,
    bevelColor: Color = Color(0xFFD0C6B4),
    borderColor: Color = AgalaInk.copy(alpha = 0.18f),
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressOffset by animateDpAsState(
        targetValue = if (pressed) 3.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 850f),
        label = "tactile_circle_offset"
    )
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 850f),
        label = "tactile_circle_scale"
    )

    Box(
        modifier = modifier
            .size(sizeDp)
            .graphicsLayer { scaleX = pressScale; scaleY = pressScale }
            .padding(bottom = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = 3.dp)
                .clip(CircleShape)
                .background(bevelColor)
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = pressOffset)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(faceColor, faceColor.copy(alpha = 0.92f))
                    )
                )
                .border(1.5.dp, borderColor, CircleShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true),
                    role = Role.Button,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LevelSelectSheet(
    district: DistrictInfo,
    saveData: LaneSaveData,
    onSelectLevel: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val startLevel = district.index * LevelGenerator.LEVELS_PER_DISTRICT + 1
    var selectionTriggered by remember(district.index) { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = AgalaPaper
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            val tier = widthTierFor(maxWidth)
            val horizPad = if (tier == WindowWidthTier.COMPACT) 12.dp else 16.dp
            val gridColumns = if (tier == WindowWidthTier.EXPANDED) 5 else 4

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = if (tier == WindowWidthTier.EXPANDED) 600.dp else 520.dp)
                    .align(Alignment.Center)
                    .padding(horizontal = horizPad)
                    .padding(bottom = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = district.nameAr,
                            style = MaterialTheme.typography.headlineSmall,
                            color = AgalaInk,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "اختر مستوى للعب أو إعادة المحاولة لـ ٣ نجوم",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AgalaMutedInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val earnedInDistrict = (0 until LevelGenerator.LEVELS_PER_DISTRICT)
                        .sumOf { saveData.starsByLevel[startLevel + it] ?: 0 }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFFEF3C7)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = "النجوم",
                                tint = AgalaAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            ResponsiveButtonLabel(
                                text = "${ArabicNumerals.format(earnedInDistrict)} / ${ArabicNumerals.format(60)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = AgalaInk,
                                minFontSizeSp = 10.5f
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                LazyVerticalGrid(
                    columns = GridCells.Fixed(gridColumns),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                ) {
                items(LevelGenerator.LEVELS_PER_DISTRICT) { offset ->
                    val levelNum = startLevel + offset
                    val isUnlocked = levelNum <= saveData.highestUnlockedLevel
                    val stars = saveData.starsByLevel[levelNum] ?: 0
                    val needsMastery = isUnlocked && stars < 3

                    val borderColor = when {
                        !isUnlocked -> Color(0xFFD6CEC0)
                        stars == 3 -> AgalaAccent
                        stars in 1..2 -> AgalaPrimary
                        else -> AgalaPrimary
                    }
                    val cardBg = when {
                        !isUnlocked -> AgalaPaperVariant.copy(alpha = 0.7f)
                        stars == 3 -> Color(0xFFFFFBEB)
                        else -> Color.White
                    }

                    Card(
                        modifier = Modifier
                            .height(60.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = isUnlocked && !selectionTriggered) {
                                selectionTriggered = true
                                onSelectLevel(levelNum)
                            }
                            .testTag("level_tile_$levelNum"),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        border = BorderStroke(if (needsMastery) 2.dp else 1.5.dp, borderColor)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            if (!isUnlocked) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = "مستوى مغلق",
                                    tint = AgalaMutedInk,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = ArabicNumerals.format(levelNum),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AgalaMutedInk
                                )
                            } else {
                                Text(
                                    text = ArabicNumerals.format(levelNum),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = AgalaInk,
                                    textAlign = TextAlign.Center
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    for (s in 1..3) {
                                        Icon(
                                            imageVector = if (s <= stars) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                            contentDescription = null,
                                            tint = if (s <= stars) AgalaAccent else Color(0xFFC5BEB0),
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "المستويات ذات الإطار الملوّن جاهزة لرفع التقييم إلى ٣ نجوم",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AgalaPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
