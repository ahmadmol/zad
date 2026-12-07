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
import androidx.compose.ui.res.stringResource

/**
 * Unified Hero Banner Header for Ehsan Create flows (Offer / Request).
 * Features cyan sky-blue gradient, mosque silhouette artwork, integrated status bar,
 * top navigation buttons, center logo, city/date badge, title, subtitle, and curved wave transition.
 */
@Composable
fun EhsanHeroHeader(
    title: String,
    subtitle: String,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    cityName: String? = "حلب",
    islamicDate: String? = "12 ربيع الأول 1448",
    logoPainter: Painter? = null,
    onSearchClick: (() -> Unit)? = null
) {
    IhsanSkylineHeader(title = title, subtitle = subtitle, location = cityName,
        hijriDate = islamicDate, showBrand = true, onBack = onBackClick, modifier = modifier,
        actions = {
            if (onSearchClick != null) IconButton(onSearchClick, Modifier.size(48.dp)) {
                Icon(Icons.Default.Search, "بحث", modifier = Modifier.size(20.dp))
            }
        })
}

/**
 * Step Indicator — 3-stage progress stepper matching reference UI.
 */
@androidx.compose.runtime.Immutable
data class StepItem(
    val stepNumber: Int,
    val title: String
)

@Composable
fun EhsanStepIndicator(
    steps: List<StepItem>,
    currentStep: Int,
    onStepClick: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = IhsanTheme.colors
    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
        Box(modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Box(Modifier.fillMaxWidth().padding(horizontal = 48.dp).padding(top = 17.dp).height(2.dp).background(colors.borderSubtle))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                steps.forEach { step ->
                    val active = step.stepNumber <= currentStep
                    Column(Modifier.weight(1f).clickable(enabled = active) { onStepClick(step.stepNumber) }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(36.dp).background(if (active) colors.brand else colors.surfaceMuted, CircleShape), contentAlignment = Alignment.Center) {
                            Text(step.stepNumber.toString(), color = if (active) colors.onBrand else colors.textSecondary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        }
                        Text(step.title, fontSize = 12.sp, lineHeight = 18.sp, color = if (active) colors.textPrimary else colors.textSecondary, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
        }
    }
}

/**
 * Category Cards Grid/Row matching reference UI (e.g., ملابس، أثاث، مواد غذائية، كتب).
 * Displays selected card in dark teal with top-corner checkmark badge.
 */
@androidx.compose.runtime.Immutable
data class CategoryCardOption(
    val key: String,
    val label: String,
    val icon: ImageVector
)

@Composable
fun EhsanCategoryGrid(
    categories: List<CategoryCardOption>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = IhsanTheme.colors

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        categories.forEach { category ->
            val isSelected = category.key == selectedKey

            Surface(
                onClick = { onSelect(category.key) },
                shape = RoundedCornerShape(FormCornerMedium),
                color = if (isSelected) colors.selectedContainer else colors.fieldContainer,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isSelected) colors.brand else colors.fieldBorder
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 78.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Selected checkmark badge in corner
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(colors.onBrand.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = colors.onBrand,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 4.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = category.icon,
                            contentDescription = null,
                            tint = if (isSelected) colors.onBrand else if (IhsanTheme.isDark) colors.textSecondary else colors.brand,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = category.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) colors.onBrand else colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Review Summary Card shown in Step 3 before publishing/submitting.
 */
@Composable
fun EhsanReviewSummaryCard(
    title: String,
    category: String,
    city: String,
    description: String,
    contactPhone: String,
    modifier: Modifier = Modifier
) {
    EhsanFormCard(modifier = modifier) {
        EhsanSectionHeader(
            title = stringResource(R.string.ui_ehsan_form_wizard_e20a9fff),
            description = stringResource(R.string.ui_ehsan_form_wizard_8c4d9faf)
        )
        Spacer(Modifier.height(14.dp))
        ReadOnlyRow(label = stringResource(R.string.ui_ehsan_form_wizard_baffa49c), value = title)
        Spacer(Modifier.height(8.dp))
        ReadOnlyRow(label = stringResource(R.string.ui_ehsan_form_wizard_7c75fec5), value = category)
        Spacer(Modifier.height(8.dp))
        ReadOnlyRow(label = "المدينة", value = city)
        Spacer(Modifier.height(8.dp))
        ReadOnlyRow(label = stringResource(R.string.ui_ehsan_form_wizard_0e222d59), value = contactPhone)
        Spacer(Modifier.height(8.dp))
        ReadOnlyRow(label = stringResource(R.string.ui_ehsan_form_wizard_a9965b94), value = description)
    }
}
