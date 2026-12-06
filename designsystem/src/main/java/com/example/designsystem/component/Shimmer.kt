package com.example.designsystem.component

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.example.designsystem.theme.IhsanMotion
import com.example.designsystem.theme.rememberIhsanMotionEnabled
import kotlinx.coroutines.delay

private val LocalSkeletonOpacity = compositionLocalOf<State<Float>?> { null }

@Composable
fun IhsanSkeleton(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val opacity = if (rememberIhsanMotionEnabled()) skeletonOpacity() else null
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(IhsanMotion.Standard.toLong())
        visible = true
    }
    CompositionLocalProvider(LocalSkeletonOpacity provides opacity) {
        Box(modifier.clearAndSetSemantics { contentDescription = "جارٍ التحميل" }) {
            if (visible) content()
        }
    }
}

@Composable
private fun skeletonOpacity() = rememberInfiniteTransition(label = "skeleton").animateFloat(
    initialValue = 1f,
    targetValue = .55f,
    animationSpec = infiniteRepeatable(tween(IhsanMotion.SkeletonPulse / 2), RepeatMode.Reverse),
    label = "skeletonOpacity"
)

/** Placeholders inside [IhsanSkeleton] share a pulse and read it during drawing. */
fun Modifier.shimmerEffect(): Modifier = composed {
    val fill = MaterialTheme.colorScheme.surfaceVariant
    val opacity = LocalSkeletonOpacity.current ?: if (rememberIhsanMotionEnabled()) skeletonOpacity() else null
    drawWithCache {
        onDrawBehind {
            drawRect(fill, alpha = opacity?.value ?: 1f)
        }
    }
}
