package com.example.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.IhsanTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Short messages at the bottom of a screen, with an optional action such as undo.
 * A new message replaces the one on screen: quick taps show the latest result, not a backlog.
 */
@Stable
class IhsanMessages internal constructor(
    internal val host: SnackbarHostState,
    private val scope: CoroutineScope
) {
    private var job: Job? = null

    fun show(message: String, actionLabel: String? = null, onAction: () -> Unit = {}) {
        job?.cancel()
        job = scope.launch {
            val result = host.showSnackbar(
                message = message,
                actionLabel = actionLabel,
                duration = if (actionLabel == null) SnackbarDuration.Short else SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) onAction()
        }
    }

    fun dismiss() { job?.cancel() }
}

@Composable
fun rememberIhsanMessages(): IhsanMessages {
    val scope = rememberCoroutineScope()
    return remember(scope) { IhsanMessages(SnackbarHostState(), scope) }
}

@Composable
fun IhsanMessageHost(messages: IhsanMessages, modifier: Modifier = Modifier) {
    SnackbarHost(messages.host, modifier) { data ->
        Snackbar(
            snackbarData = data,
            shape = RoundedCornerShape(IhsanTheme.dimens.radiusMedium),
            containerColor = MaterialTheme.colorScheme.inverseSurface,
            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
            actionColor = if (IhsanTheme.isDark) IhsanTheme.colors.brand else IhsanTheme.colors.goldOnBrand
        )
    }
}

/** A plain 48dp icon button drawn with the Ihsan icon set. */
@Composable
fun IhsanIconButton(
    @DrawableRes icon: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = IhsanTheme.colors.textPrimary,
    iconSize: Dp = 24.dp
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.size(48.dp),
        enabled = enabled,
        colors = IconButtonDefaults.iconButtonColors(
            contentColor = tint,
            disabledContentColor = IhsanTheme.colors.textDisabled
        )
    ) {
        Icon(painterResource(icon), contentDescription, Modifier.size(iconSize))
    }
}

/** Small rounded button: a shortcut in a header, or a filter when [selected] is given. */
@Composable
fun IhsanPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    selected: Boolean? = null,
    maxLines: Int = 1
) {
    val colors = IhsanTheme.colors
    val on = selected == true
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp).semantics {
            if (selected != null) this.selected = selected
        }.padding(vertical = 4.dp),
        shape = CircleShape,
        color = if (on) colors.brand else colors.surfaceElevated,
        contentColor = if (on) colors.onBrand else colors.textPrimary,
        border = if (on) null else BorderStroke(1.dp, colors.borderSubtle)
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (icon != null) {
                Icon(painterResource(icon), null, Modifier.size(18.dp), tint = if (on) colors.onBrand else colors.accentContent)
            }
            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = maxLines,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        }
    }
}

/** One choice out of a few short ones, all visible. */
@Composable
fun IhsanSegmentedChoice(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = IhsanTheme.colors
    Surface(
        modifier.fillMaxWidth(),
        shape = RoundedCornerShape(IhsanTheme.dimens.radiusMedium),
        color = colors.surfaceMuted
    ) {
        Row(Modifier.height(IntrinsicSize.Min).padding(4.dp).selectableGroup()) {
            options.forEachIndexed { index, label ->
                val on = index == selectedIndex
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .selectable(selected = on, role = Role.Tab, onClick = { onSelect(index) }),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        Modifier.matchParentSize(),
                        shape = RoundedCornerShape(11.dp),
                        color = if (on) colors.surfaceElevated else Color.Transparent,
                        shadowElevation = if (on && !IhsanTheme.isDark) 1.dp else 0.dp
                    ) {}
                    Text(
                        label,
                        Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                        color = if (on) colors.accentContent else colors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

/** A row inside a grouped card: icon, title, one short line, and a trailing slot. */
@Composable
fun IhsanListRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    @DrawableRes icon: Int? = null,
    iconTint: Color = IhsanTheme.colors.accentContent,
    trailing: @Composable RowScope.() -> Unit = {
        Icon(painterResource(com.example.designsystem.R.drawable.ihsan_icon_chevron), null,
            Modifier.size(20.dp), tint = IhsanTheme.colors.textSecondary)
    }
) {
    Surface(onClick = onClick, modifier = modifier.fillMaxWidth(), color = Color.Transparent,
        contentColor = IhsanTheme.colors.textPrimary) {
        Row(
            Modifier.heightIn(min = 58.dp).padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (icon != null) Icon(painterResource(icon), null, Modifier.size(24.dp), tint = iconTint)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                if (!subtitle.isNullOrBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = IhsanTheme.colors.textSecondary)
                }
            }
            trailing()
        }
    }
}

/** Card that holds [IhsanListRow]s without inner padding of its own. */
@Composable
fun IhsanGroupedCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        modifier.fillMaxWidth(),
        shape = RoundedCornerShape(IhsanTheme.dimens.radiusLarge),
        color = IhsanTheme.colors.surfaceElevated,
        contentColor = IhsanTheme.colors.textPrimary,
        border = BorderStroke(1.dp, IhsanTheme.colors.borderSubtle)
    ) { Column { content() } }
}

/** Title line of a redesigned tab root: large title, optional line under it, actions at the end. */
@Composable
fun IhsanScreenTitle(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 56.dp)
            .padding(start = if (onBack == null) 16.dp else 4.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (onBack != null) {
            IhsanIconButton(com.example.designsystem.R.drawable.ihsan_icon_back,
                androidx.compose.ui.res.stringResource(com.example.designsystem.R.string.back_desc), onBack)
        }
        Column(Modifier.weight(1f)) {
            Text(title, Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleLarge, color = IhsanTheme.colors.textPrimary)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = IhsanTheme.colors.textSecondary)
            }
        }
        actions()
    }
}
