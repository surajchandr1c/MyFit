package com.myfitroutine.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.myfitroutine.core.designsystem.R as DesignR
import com.myfitroutine.core.designsystem.theme.FitGreen
import com.myfitroutine.core.designsystem.theme.FitOrange
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun MyFitSplashScreen(
    onFinished: () -> Unit
) {
    val logoAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.68f) }
    val glowAlpha = remember { Animatable(0f) }
    val nameProgress = remember { Animatable(0f) } // 0 -> 1 reveals "MyFit"
    val lineWidthProgress = remember { Animatable(0f) }
    val taglineAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        // Step 1: Smooth fade-in + subtle spring scale of the MyFit logo image
        launch {
            logoAlpha.animateTo(1f, animationSpec = tween(durationMillis = 720, easing = FastOutSlowInEasing))
        }
        launch {
            logoScale.animateTo(
                1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
        launch {
            glowAlpha.animateTo(0.28f, animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing))
        }

        // Wait briefly so the logo takes center stage first
        delay(680L)

        // Step 2: Reveal the "MyFit" name smoothly + accent bar + tagline
        launch {
            nameProgress.animateTo(1f, animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing))
        }
        delay(180L)
        launch {
            lineWidthProgress.animateTo(1f, animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing))
        }
        delay(140L)
        launch {
            taglineAlpha.animateTo(1f, animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing))
        }

        // Hold briefly for polish, then transition cleanly to Login / Signup (or Home if signed in)
        delay(980L)
        onFinished()
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF07110B), Color(0xFF0A0C0E), Color(0xFF0A0C0E))
                )
            )
    ) {
        // Soft ambient emerald halo behind logo
        Box(
            modifier = Modifier
                .size(280.dp)
                .alpha(glowAlpha.value)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(FitGreen.copy(alpha = 0.55f), Color.Transparent)
                    )
                )
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 32.dp)
        ) {
            // Logo image fade-in + spring scale
            Image(
                painter = painterResource(id = DesignR.drawable.myfit_logo),
                contentDescription = "MyFit logo",
                modifier = Modifier
                    .size(116.dp)
                    .scale(logoScale.value)
                    .alpha(logoAlpha.value)
                    .clip(RoundedCornerShape(28.dp))
            )

            Spacer(Modifier.height(24.dp))

            // Smooth reveal of "MyFit" name (fade + upward glide + subtle scale)
            Text(
                text = "MyFit",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 52.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.5.sp
                ),
                color = Color.White,
                maxLines = 1,
                modifier = Modifier.graphicsLayer {
                    val p = nameProgress.value
                    alpha = p
                    translationY = (1f - p) * 34f
                    scaleX = 0.92f + 0.08f * p
                    scaleY = 0.92f + 0.08f * p
                }
            )

            Spacer(Modifier.height(10.dp))

            // Expanding green-to-orange accent bar
            Box(
                modifier = Modifier
                    .height(4.dp)
                    .width((96 * lineWidthProgress.value).dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.horizontalGradient(listOf(FitGreen, FitOrange))
                    )
            )

            Spacer(Modifier.height(14.dp))

            // Subtle tagline fade-in
            Text(
                text = "TRAIN SMARTER • BUILD MUSCLE",
                style = MaterialTheme.typography.labelMedium.copy(
                    letterSpacing = 2.2.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 2,
                modifier = Modifier.graphicsLayer {
                    alpha = taglineAlpha.value
                    translationY = (1f - taglineAlpha.value) * 16f
                }
            )
        }
    }
}
