package com.egyphs.agalaqoddam.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.egyphs.agalaqoddam.R
import com.egyphs.agalaqoddam.ui.theme.AgalaAccent
import com.egyphs.agalaqoddam.ui.theme.AgalaInk
import com.egyphs.agalaqoddam.ui.theme.AgalaMutedInk
import com.egyphs.agalaqoddam.ui.theme.AgalaPaper
import com.egyphs.agalaqoddam.ui.theme.AgalaPrimary

@Composable
fun TwoStageSplashScreen(
    stage: AppScreen,
    onTapAdvance: () -> Unit,
    onStageShown: (AppScreen) -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }

    AnimatedContent(
        targetState = stage,
        transitionSpec = {
            (fadeIn(tween(340)) + scaleIn(initialScale = 0.96f, animationSpec = tween(340))) togetherWith
                fadeOut(tween(240))
        },
        label = "two_stage_splash"
    ) { activeStage ->
        when (activeStage) {
            AppScreen.SPLASH_STUDIO -> {
                // The hold timer starts here, on the stage's first composition, so a slow cold
                // start no longer eats the studio splash before anyone sees it.
                LaunchedEffect(Unit) { onStageShown(AppScreen.SPLASH_STUDIO) }
                val logoAlpha = remember { Animatable(0f) }
                val logoScale = remember { Animatable(0.90f) }
                LaunchedEffect(Unit) {
                    logoAlpha.animateTo(1f, tween(380))
                }
                LaunchedEffect(Unit) {
                    logoScale.animateTo(
                        1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessLow
                        )
                    )
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFFFCF8EE), AgalaPaper, Color(0xFFF0E6D2))
                            )
                        )
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = onTapAdvance
                        )
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(horizontal = 24.dp, vertical = 20.dp)
                        .testTag("splash_studio_stage"),
                    contentAlignment = Alignment.Center
                ) {
                    // The logo PNG is trimmed to its ink, so a bigger box now fills with the
                    // lockup itself instead of transparent margin.
                    val emblemSize = min(maxWidth * 0.66f, maxHeight * 0.38f).coerceIn(170.dp, 300.dp)
                    Column(
                        modifier = Modifier
                            .widthIn(max = 420.dp)
                            .graphicsLayer {
                                alpha = logoAlpha.value
                                scaleX = logoScale.value
                                scaleY = logoScale.value
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_egyphs_studio_logo),
                            contentDescription = "شعار استوديو إيجيفس",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(emblemSize)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "تطوير ونشر",
                            style = MaterialTheme.typography.labelLarge,
                            color = AgalaMutedInk,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            else -> {
                LaunchedEffect(Unit) { onStageShown(AppScreen.SPLASH_GAME) }
                val gameAlpha = remember { Animatable(0f) }
                val gameScale = remember { Animatable(0.88f) }
                LaunchedEffect(Unit) {
                    gameAlpha.animateTo(1f, tween(340))
                }
                LaunchedEffect(Unit) {
                    gameScale.animateTo(
                        1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF0A665F),
                                    Color(0xFF108D87),
                                    Color(0xFF084B45)
                                )
                            )
                        )
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = onTapAdvance
                        )
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(horizontal = 24.dp, vertical = 20.dp)
                        .testTag("splash_game_stage"),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            color = AgalaAccent.copy(alpha = 0.16f),
                            radius = size.minDimension * 0.44f,
                            center = Offset(size.width * 0.5f, size.height * 0.42f)
                        )
                        drawCircle(
                            color = AgalaPrimary.copy(alpha = 0.20f),
                            radius = size.minDimension * 0.62f,
                            center = Offset(size.width * 0.5f, size.height * 0.48f)
                        )
                    }

                    val emblemSize = min(maxWidth * 0.48f, maxHeight * 0.30f).coerceIn(136.dp, 220.dp)
                    Column(
                        modifier = Modifier
                            .widthIn(max = 460.dp)
                            .graphicsLayer {
                                alpha = gameAlpha.value
                                scaleX = gameScale.value
                                scaleY = gameScale.value
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(30.dp),
                            color = Color(0xFF108D87),
                            border = BorderStroke(2.5.dp, Color(0xFFFDE68A).copy(alpha = 0.85f)),
                            shadowElevation = 14.dp
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_app_logo_fg),
                                contentDescription = "شعار لعبة عجلة قدام",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(emblemSize)
                                    .padding(6.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Text(
                            text = "عجلة قدام",
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = Color.White.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.32f))
                        ) {
                            Text(
                                text = "مسار الإسعاف عبر معالم مصر",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFEF3C7),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
