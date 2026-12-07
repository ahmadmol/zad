package com.example.designsystem.component

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.designsystem.theme.IhsanTheme

/** Semantic name for the existing canonical filled button. */
@Composable
fun IhsanPrimaryButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit) = IhsanButton(onClick, modifier, enabled = enabled, content = content)

@Composable
fun IhsanButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = IhsanTheme.colors.primaryAction,
    contentColor: Color = IhsanTheme.colors.onPrimaryAction,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val interaction = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = IhsanTheme.dimens.minTouchTarget).ihsanPressScale(interaction),
        interactionSource = interaction,
        enabled = enabled,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        content = content
    )
}

@Composable
fun IhsanSecondaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    IhsanButton(
        onClick = onClick,
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        enabled = enabled,
        content = content
    )
}
