package com.example.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.designsystem.R
import com.example.designsystem.theme.IhsanTheme

/* ============================================================
 * EhsanForm.kt
 * ------------------------------------------------------------
 * A small, opinionated kit of M3 form primitives shared by the
 * "Add Donation" and "Request Help" screens.
 *
 * Goals:
 *   • One calm visual rhythm across both flows.
 *   • Strong but soft hierarchy — section → label → field.
 *   • Liquid Glass is reserved for the section cards (cards
 *     that benefit from depth). Fields use a flat tonal fill
 *     so the text inside stays perfectly legible.
 *   • RTL is honored because all paddings use Modifier
 *     .padding(horizontal = ...) — no hard-coded Left/Right.
 *   • The designsystem module deliberately does NOT depend on
 *     Coil — image rendering is delegated to the consumer via
 *     a content slot in [EhsanImagePicker].
 * ============================================================ */

/* --- Tokens (kept private; consumers go through composables) --- */
internal val FormCornerLarge: Dp = 20.dp

internal val FormCornerMedium: Dp = 16.dp

internal val FormCornerSmall: Dp = 12.dp

internal val FormFieldMinHeight: Dp = 48.dp

private val FormCardPadding: Dp = 20.dp

/**
 * Section card — the calm "container" that groups related fields.
 *
 * Visual recipe:
 *   • soft white/elevated surface
 *   • 1px hairline border
 *   • 20dp padding inside, 20dp corner radius
 *   • optional `LiquidGlass(Elevated)` for a hint of sheen on
 *     the topmost card of the form
 */
@Composable
fun EhsanFormCard(
    modifier: Modifier = Modifier,
    useLiquidGlass: Boolean = false,
    contentPadding: Dp = FormCardPadding,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = IhsanTheme.colors
    val shape = RoundedCornerShape(FormCornerLarge)

    val baseModifier = modifier
        .fillMaxWidth()
        .clip(shape)
        .background(colors.surfaceElevated)
        .border(
            width = 1.dp,
            color = colors.borderSubtle,
            shape = shape
        )

    val finalModifier = if (useLiquidGlass) {
        baseModifier.liquidGlass(
            style = LiquidGlassStyle.Elevated,
            shape = shape,
            cornerRadius = 0.dp // already clipped
        )
    } else baseModifier

    Column(modifier = finalModifier.padding(contentPadding), content = content)
}

/**
 * Section header — title + optional supporting copy.
 * Stays outside the card so the title reads as a paragraph of
 * the page, not as part of the input.
 */
@Composable
fun EhsanSectionHeader(
    title: String,
    description: String? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = IhsanTheme.colors.textPrimary,
            fontWeight = FontWeight.SemiBold
        )
        if (!description.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = IhsanTheme.colors.textSecondary
            )
        }
    }
}

/**
 * Label rendered above a field.
 *
 * We keep a small uppercase-feeling style: 12sp, medium weight,
 * 0.5 tracking — it gives the form a calm "form-like" rhythm
 * without screaming "label" in all caps.
 */
@Composable
fun EhsanFieldLabel(
    text: String,
    required: Boolean = false,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            style = LocalTextStyle.current.copy(
                fontSize = 13.sp,
                lineHeight = 16.sp,
                letterSpacing = 0.sp,
                fontWeight = FontWeight.Medium
            ),
            color = IhsanTheme.colors.textPrimary
        )
        if (required) {
            Spacer(Modifier.width(4.dp))
            Text(
                text = "•",
                color = IhsanTheme.colors.accentContent,
                style = LocalTextStyle.current.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold)
            )
        }
    }
}

/* Re-export commonly-used spacer values so screens can keep
 * their gap rhythm consistent without re-declaring them. */
object EhsanFormSpacing {
    val SectionGap: Dp = 12.dp
    val CardGap: Dp = 16.dp
    val FieldGap: Dp = 10.dp
    val InlineGap: Dp = 8.dp
}
