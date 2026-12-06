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

/**
 * Standard text input — the workhorse of both forms.
 *
 *  • Outlined M3 field
 *  • Rounded 16dp
 *  • Subtle border that becomes the brand green on focus
 *  • Optional helper text and error state
 *  • Optional leading icon
 */
@Composable
fun EhsanTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    helperText: String? = null,
    errorText: String? = null,
    leadingIcon: ImageVector? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 6,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = if (singleLine) ImeAction.Next else ImeAction.Default,
    readOnly: Boolean = false,
    enabled: Boolean = true
) {
    val colors = IhsanTheme.colors
    val isError = errorText != null
    val focused = remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth()) {
        EhsanFieldLabel(text = label)

        Spacer(Modifier.height(4.dp))

        BasicTextField(value = value, onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth().onFocusChanged { focused.value = it.isFocused }, singleLine = singleLine, minLines = minLines, maxLines = maxLines,
            readOnly = readOnly, enabled = enabled,
            cursorBrush = SolidColor(if (IhsanTheme.isDark) colors.accentContent else colors.fieldFocusedBorder),
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textBody),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
            decorationBox = { field ->
                Row(Modifier.fillMaxWidth().heightIn(min = if (singleLine) 56.dp else 96.dp)
                    .background(if (IhsanTheme.isDark) colors.fieldContainer else colors.surfaceElevated, RoundedCornerShape(10.dp))
                    .border(1.dp, if (isError) MaterialTheme.colorScheme.error else if (IhsanTheme.isDark && focused.value) colors.fieldFocusedBorder else colors.fieldBorder, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        if (value.isEmpty() && !placeholder.isNullOrBlank()) Text(placeholder,
                            color = colors.textSecondary, style = MaterialTheme.typography.bodySmall)
                        field()
                    }
                    if (leadingIcon != null) Icon(leadingIcon, null, tint = colors.textSecondary,
                        modifier = Modifier.padding(start = 8.dp).size(18.dp))
                }
            })

        if (isError) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = errorText ?: "",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        } else if (!helperText.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = helperText,
                color = colors.textSecondary,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

/**
 * Read-only "selector" field — used for City picker.
 * Behaves like a TextField but is tappable and shows a caret
 * instead of a cursor.
 */
@Composable
fun EhsanSelectorField(
    value: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true,
    errorText: String? = null
) {
    val colors = IhsanTheme.colors
    val display = value.ifBlank { placeholder.orEmpty() }
    val isError = errorText != null

    Column(modifier = modifier.fillMaxWidth()) {
        EhsanFieldLabel(text = label)

        Spacer(Modifier.height(8.dp))

        Surface(
            onClick = onClick,
            enabled = enabled,
            shape = RoundedCornerShape(FormCornerMedium),
            color = colors.fieldContainer,
            border = BorderStroke(
                width = 1.dp,
                color = if (isError) MaterialTheme.colorScheme.error else colors.fieldBorder
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = FormFieldMinHeight)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                }

                Text(
                    text = display,
                    modifier = Modifier.weight(1f),
                    color = if (value.isBlank()) colors.textSecondary else colors.textPrimary,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        if (isError) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = errorText ?: "",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

/**
 * Segmented toggle — pick between two related intents
 * (e.g. "تبرع" vs "مساعدة"). M3 FilterChip-but-toned-down
 * so it does not feel like a row of pills.
 */
@Composable
fun EhsanSegmentedToggle(
    options: List<SegmentedOption>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = IhsanTheme.colors
    val shape = RoundedCornerShape(FormCornerSmall)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceMuted)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEach { option ->
            val isSelected = option.key == selectedKey
            Surface(
                onClick = { onSelect(option.key) },
                shape = RoundedCornerShape(10.dp),
                color = if (isSelected) colors.selectedContainer else Color.Transparent,
                border = if (isSelected) BorderStroke(1.dp, colors.borderSubtle) else null,
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 40.dp)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (option.icon != null) {
                        Icon(
                            imageVector = option.icon,
                            contentDescription = null,
                            tint = if (isSelected) colors.accentContent else colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = option.label,
                        color = if (isSelected) colors.textPrimary else colors.textSecondary,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@androidx.compose.runtime.Immutable
data class SegmentedOption(
    val key: String,
    val label: String,
    val icon: ImageVector? = null
)

/**
 * Chip row used to choose a single category. Wraps content so
 * long category lists do not horizontally scroll-cut labels.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EhsanChoiceChipRow(
    options: List<SegmentedOption>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = IhsanTheme.colors

    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { option ->
            val isSelected = option.key == selectedKey
            Surface(
                onClick = { onSelect(option.key) },
                shape = RoundedCornerShape(999.dp),
                color = if (isSelected) colors.charityOfferContainer else colors.surfaceMuted,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isSelected) colors.brand.copy(alpha = 0.2f) else colors.borderSubtle
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (option.icon != null) {
                        Icon(
                            imageVector = option.icon,
                            contentDescription = null,
                            tint = if (isSelected) colors.accentContent else colors.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = option.label,
                        color = if (isSelected && !IhsanTheme.isDark) colors.brand else colors.textPrimary,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
