package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.theme.ChakraNavy
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPink
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TricolorGreen
import com.example.ui.theme.TricolorSaffron
import com.example.ui.theme.TricolorWhite
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun formatCompactCount(count: Int): String {
    return when {
        count >= 1_000_000 -> String.format("%.1fM", count / 1_000_000f).replace(".0M", "M")
        count >= 1_000 -> String.format("%.1fK", count / 1_000f).replace(".0K", "K")
        else -> count.toString()
    }
}

/**
 * Original geometric play-pulse emblem with neon cyan, neon pink,
 * and an Indian tricolor ribbon arc + Chakra spoke motif underneath.
 */
@Composable
fun TikTokIndiaBrandMark(
    size: Dp = 88.dp,
    animateGlow: Boolean = true,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "brand_glow")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val glowAlpha = if (animateGlow) 0.34f * pulse else 0.25f

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val center = Offset(w / 2f, h * 0.45f)

        // Ambient dual neon radial glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(NeonCyan.copy(alpha = glowAlpha), Color.Transparent),
                center = Offset(center.x - w * 0.14f, center.y),
                radius = w * 0.52f
            ),
            radius = w * 0.52f,
            center = Offset(center.x - w * 0.14f, center.y)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(NeonPink.copy(alpha = glowAlpha), Color.Transparent),
                center = Offset(center.x + w * 0.14f, center.y),
                radius = w * 0.52f
            ),
            radius = w * 0.52f,
            center = Offset(center.x + w * 0.14f, center.y)
        )

        // Outer rounded square container
        val boxSize = w * 0.66f
        val topLeft = Offset((w - boxSize) / 2f, h * 0.08f)
        drawRoundRect(
            color = ObsidianElevated,
            topLeft = topLeft,
            size = Size(boxSize, boxSize),
            cornerRadius = CornerRadius(w * 0.18f, w * 0.18f)
        )
        drawRoundRect(
            brush = Brush.linearGradient(listOf(NeonCyan, NeonPink)),
            topLeft = topLeft,
            size = Size(boxSize, boxSize),
            cornerRadius = CornerRadius(w * 0.18f, w * 0.18f),
            style = Stroke(width = w * 0.045f)
        )

        // Offset chromatic play triangles
        val triLeft = w * 0.42f
        val triRight = w * 0.64f
        val triTop = h * 0.27f
        val triBottom = h * 0.54f
        val triMidY = (triTop + triBottom) / 2f

        val cyanPlay = Path().apply {
            moveTo(triLeft - w * 0.025f, triTop)
            lineTo(triRight - w * 0.025f, triMidY)
            lineTo(triLeft - w * 0.025f, triBottom)
            close()
        }
        drawPath(cyanPlay, color = NeonCyan.copy(alpha = 0.85f))

        val pinkPlay = Path().apply {
            moveTo(triLeft + w * 0.025f, triTop)
            lineTo(triRight + w * 0.025f, triMidY)
            lineTo(triLeft + w * 0.025f, triBottom)
            close()
        }
        drawPath(pinkPlay, color = NeonPink.copy(alpha = 0.85f))

        val centerPlay = Path().apply {
            moveTo(triLeft, triTop)
            lineTo(triRight, triMidY)
            lineTo(triLeft, triBottom)
            close()
        }
        drawPath(centerPlay, color = TricolorWhite)

        // Indian tricolor wave ribbon underneath
        val ribbonY = h * 0.83f
        val startX = w * 0.18f
        val endX = w * 0.82f
        val strokeW = h * 0.038f

        fun drawTricolorBand(yOffset: Float, color: Color) {
            val bandPath = Path().apply {
                moveTo(startX, ribbonY + yOffset)
                quadraticTo(
                    w * 0.50f,
                    ribbonY + yOffset + h * 0.07f,
                    endX,
                    ribbonY + yOffset - h * 0.02f
                )
            }
            drawPath(
                path = bandPath,
                color = color,
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )
        }

        drawTricolorBand(-strokeW, TricolorSaffron)
        drawTricolorBand(0f, TricolorWhite)
        drawTricolorBand(strokeW, TricolorGreen)

        // Subtle Chakra-inspired geometric wheel emblem on the white center band
        val wheelCenter = Offset(w * 0.50f, ribbonY + h * 0.024f)
        val wheelRadius = h * 0.036f
        drawCircle(
            color = ChakraNavy,
            radius = wheelRadius,
            center = wheelCenter,
            style = Stroke(width = h * 0.012f)
        )
        for (i in 0 until 8) {
            val angle = (i * 45.0) * PI / 180.0
            drawLine(
                color = ChakraNavy,
                start = wheelCenter,
                end = Offset(
                    wheelCenter.x + (wheelRadius * cos(angle)).toFloat(),
                    wheelCenter.y + (wheelRadius * sin(angle)).toFloat()
                ),
                strokeWidth = h * 0.008f
            )
        }
    }
}

@Composable
fun TricolorAccentBar(
    modifier: Modifier = Modifier,
    height: Dp = 3.dp
) {
    Row(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(50))
    ) {
        Box(modifier = Modifier.weight(1f).height(height).background(TricolorSaffron))
        Box(modifier = Modifier.weight(1f).height(height).background(TricolorWhite))
        Box(modifier = Modifier.weight(1f).height(height).background(TricolorGreen))
    }
}

@Composable
fun IndiaTricolorBadgePill(
    label: String = "BHARAT",
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(ObsidianBlack.copy(alpha = 0.72f))
            .border(
                width = 1.dp,
                brush = Brush.horizontalGradient(listOf(TricolorSaffron, TricolorWhite, TricolorGreen)),
                shape = RoundedCornerShape(50)
            )
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier
                .size(width = 12.dp, height = 8.dp)
                .clip(RoundedCornerShape(2.dp))
        ) {
            Box(modifier = Modifier.weight(1f).height(8.dp).background(TricolorSaffron))
            Box(modifier = Modifier.weight(1f).height(8.dp).background(TricolorWhite))
            Box(modifier = Modifier.weight(1f).height(8.dp).background(TricolorGreen))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = TricolorWhite
        )
    }
}

@Composable
fun CreatorAvatarBadge(
    initials: String,
    accentColor: Color,
    size: Dp = 44.dp,
    showTricolorRing: Boolean = false,
    isVerified: Boolean = false,
    photoUri: String? = null,
    @DrawableRes avatarDrawableRes: Int? = null,
    modifier: Modifier = Modifier
) {
    val ringBrush = if (showTricolorRing) {
        Brush.sweepGradient(listOf(TricolorSaffron, TricolorWhite, TricolorGreen, NeonCyan, TricolorSaffron))
    } else {
        Brush.linearGradient(listOf(accentColor, NeonPink))
    }

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .border(width = 2.dp, brush = ringBrush, shape = CircleShape)
                .padding(3.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(accentColor.copy(alpha = 0.35f), ObsidianElevated)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            when {
                photoUri != null -> {
                    AsyncImage(
                        model = photoUri,
                        contentDescription = "Profile photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                }
                avatarDrawableRes != null -> {
                    Image(
                        painter = painterResource(id = avatarDrawableRes),
                        contentDescription = "Creator avatar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                }
                else -> {
                    Text(
                        text = initials,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    )
                }
            }
        }
        if (isVerified) {
            Icon(
                imageVector = Icons.Rounded.Verified,
                contentDescription = "Verified creator",
                tint = NeonCyan,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(16.dp)
                    .background(ObsidianBlack, CircleShape)
            )
        }
    }
}

@Composable
fun PrototypeNoticeBanner(
    text: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianSurfaceVariant.copy(alpha = 0.9f))
            .border(1.dp, NeonCyan.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start
    ) {
        Icon(
            imageVector = Icons.Outlined.Info,
            contentDescription = "Prototype notice",
            tint = NeonCyan,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
    }
}
