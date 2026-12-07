package com.example.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.IhsanTheme

enum class IhsanBentoTone { Surface, Brand, Gold, Mint }

@Composable
fun IhsanBentoTile(
    modifier: Modifier = Modifier,
    tone: IhsanBentoTone = IhsanBentoTone.Surface,
    radius: Dp = IhsanTheme.dimens.radiusLarge,
    contentPadding: Dp = 16.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = IhsanTheme.colors
    val container = when (tone) {
        IhsanBentoTone.Surface -> colors.surfaceElevated
        IhsanBentoTone.Brand -> colors.brand
        IhsanBentoTone.Gold -> colors.surfaceWarm
        IhsanBentoTone.Mint -> colors.surfaceMint
    }
    val foreground = if (tone == IhsanBentoTone.Brand) colors.onBrand else colors.textPrimary
    val shape = RoundedCornerShape(radius)
    val border = if (tone == IhsanBentoTone.Surface) BorderStroke(1.dp, colors.borderSubtle) else null
    val body: @Composable () -> Unit = {
        Column(
            Modifier.fillMaxWidth().padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            content = content
        )
    }

    if (onClick == null) {
        Surface(modifier, shape, container, foreground, border = border, content = body)
    } else {
        val interaction = remember { MutableInteractionSource() }
        Surface(
            onClick = onClick,
            modifier = modifier.defaultMinSize(minHeight = IhsanTheme.dimens.minTouchTarget)
                .ihsanPressScale(interaction),
            shape = shape,
            color = container,
            contentColor = foreground,
            border = border,
            interactionSource = interaction,
            content = body
        )
    }
}

fun ihsanArchShape(radius: Dp, bottom: Dp = 8.dp) = RoundedCornerShape(
    topStart = radius, topEnd = radius, bottomStart = bottom, bottomEnd = bottom
)

@Composable
fun IhsanArchIcon(
    icon: Int,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    container: Color = IhsanTheme.colors.goldAccent,
    foreground: Color = com.example.designsystem.theme.OnSurfaceDark
) {
    Surface(
        modifier = modifier.size(width = size, height = size * 1.15f),
        shape = ihsanArchShape(size / 2),
        color = container,
        contentColor = foreground
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(painterResource(icon), null, Modifier.size(size / 2))
        }
    }
}

@Composable
fun IhsanBentoProgress(
    value: Float,
    modifier: Modifier = Modifier,
    color: Color = IhsanTheme.colors.progressActive,
    track: Color = IhsanTheme.colors.progressTrack
) {
    LinearProgressIndicator(
        progress = { value.coerceIn(0f, 1f) },
        modifier = modifier.fillMaxWidth(),
        color = color,
        trackColor = track,
        strokeCap = StrokeCap.Round
    )
}
