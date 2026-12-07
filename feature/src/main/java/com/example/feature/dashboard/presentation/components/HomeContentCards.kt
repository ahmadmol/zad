package com.example.feature.dashboard.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.designsystem.component.softBrandTonalFill
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.R

/**
 * Quiet, light "Name of Allah for today" card.
 */
@Composable
fun AsmaHighlightCard(
    name: String,
    @Suppress("UNUSED_PARAMETER") transliteration: String,
    meaning: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(144.dp)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = "اسم اليوم، $name، $meaning"
            }
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(20.dp))
                .background(softBrandTonalFill())
                .border(
                    BorderStroke(1.dp, IhsanTheme.colors.borderSubtle.copy(alpha = 0.5f)),
                    RoundedCornerShape(20.dp)
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.home_asma_today_title),
                        style = MaterialTheme.typography.labelMedium,
                        color = IhsanTheme.colors.accentContent.copy(alpha = 0.6f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = IhsanTheme.colors.accentContent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 22.sp,
                            lineHeight = 26.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = IhsanTheme.colors.accentContent,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = meaning,
                        style = MaterialTheme.typography.bodySmall,
                        color = IhsanTheme.colors.textSecondaryMuted,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        lineHeight = 14.sp,
                        fontSize = 12.sp,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.06f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.home_show_more),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = IhsanTheme.colors.accentContent,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.size(2.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = IhsanTheme.colors.accentContent,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun NearbyCharityCard(
    offersCount: Int,
    requestsCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null
) {
    val hasResults = offersCount > 0 || requestsCount > 0
    if (!hasResults) {
        NearbyCharityEmptyCard(
            onClick = onClick,
            onRetry = onRetry,
            modifier = modifier
        )
        return
    }

    HomeShortcutCard(
        eyebrow = stringResource(R.string.home_nearby_charity_title),
        title = if (offersCount + requestsCount == 1) {
            "عنصر واحد متاح"
        } else {
            "$offersCount عروض · $requestsCount طلبات"
        },
        description = stringResource(R.string.home_ehsan_empty_title),
        actionLabel = stringResource(R.string.home_open_ehsan),
        icon = Icons.Default.Place,
        onClick = onClick,
        contentDescription = "إحسان المحلي، $offersCount عروض و$requestsCount طلبات",
        modifier = modifier
    )
}

@Composable
private fun NearbyCharityEmptyCard(
    onClick: () -> Unit,
    onRetry: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val emptyBody = stringResource(R.string.home_nearby_charity_empty_body)
    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(144.dp)
            .semantics {
                role = Role.Button
                contentDescription = emptyBody
            }
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(20.dp))
                .background(softBrandTonalFill())
                .border(
                    BorderStroke(1.dp, IhsanTheme.colors.borderSubtle.copy(alpha = 0.5f)),
                    RoundedCornerShape(20.dp)
                )
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.home_nearby_charity_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = IhsanTheme.colors.accentContent.copy(alpha = 0.6f),
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.home_nearby_charity_empty_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = IhsanTheme.colors.accentContent,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = emptyBody,
                    style = MaterialTheme.typography.bodySmall,
                    color = IhsanTheme.colors.textSecondaryMuted,
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 15.sp
                )
                if (onRetry != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    TextButton(
                        onClick = onRetry,
                        contentPadding = PaddingValues(0.dp)
                    , colors = com.example.designsystem.theme.ihsanTextButtonColors()) {
                        Text(stringResource(R.string.home_retry))
                    }
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Place,
                    contentDescription = null,
                    tint = IhsanTheme.colors.accentContent,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
internal fun HomeShortcutCard(
    eyebrow: String,
    title: String,
    description: String,
    actionLabel: String,
    icon: ImageVector,
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(144.dp)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                this.contentDescription = contentDescription
            }
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(20.dp))
                .background(softBrandTonalFill())
                .border(
                    BorderStroke(1.dp, IhsanTheme.colors.borderSubtle.copy(alpha = 0.5f)),
                    RoundedCornerShape(20.dp)
                )
                .padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = eyebrow,
                    style = MaterialTheme.typography.labelMedium,
                    color = IhsanTheme.colors.accentContent.copy(alpha = 0.6f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 16.sp),
                    fontWeight = FontWeight.Bold,
                    color = IhsanTheme.colors.accentContent,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = IhsanTheme.colors.textSecondaryMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 15.sp,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.weight(1f))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = IhsanTheme.colors.accentContent,
                        fontSize = 12.sp,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = IhsanTheme.colors.accentContent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(
                modifier = Modifier.width(42.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = IhsanTheme.colors.accentContent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

/**
 * Requirement 4: Liquid Glass / Glassmorphism 3 Cards:
 *   1. القرآن الكريم
 *   2. أذكار الصباح
 *   3. أذكار المساء
 */
@Composable
fun HomeThreeGlassCards(
    onNavigateToQuran: () -> Unit,
    onNavigateToAzkar: () -> Unit,
    modifier: Modifier = Modifier
) {
    androidx.compose.foundation.layout.BoxWithConstraints(modifier.fillMaxWidth()) {
        val stack = maxWidth < 328.dp || androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.15f
        val cards: @Composable (Modifier, Boolean) -> Unit = { cardModifier, horizontal ->
            SingleGlassCard(stringResource(R.string.polish_quran_title), stringResource(R.string.polish_quran_subtitle),
                R.drawable.ihsan_quran_card_background, onNavigateToQuran, horizontal, cardModifier)
            SingleGlassCard(stringResource(R.string.polish_morning_title), stringResource(R.string.polish_morning_subtitle),
                R.drawable.ihsan_mosque_sunrise_landscape, onNavigateToAzkar, horizontal, cardModifier)
            SingleGlassCard(stringResource(R.string.polish_evening_title), stringResource(R.string.polish_evening_subtitle),
                R.drawable.ihsan_live_mosque_sunset, onNavigateToAzkar, horizontal, cardModifier)
        }
        if (stack) Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            cards(Modifier.fillMaxWidth(), true)
        } else Row(Modifier.height(androidx.compose.foundation.layout.IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            cards(Modifier.weight(1f).fillMaxHeight(), false)
        }
    }
}

@Composable
private fun SingleGlassCard(title: String, subtitle: String, imageRes: Int, onClick: () -> Unit,
    horizontal: Boolean, modifier: Modifier = Modifier) {
    Card(onClick = onClick, modifier = modifier,
        shape = RoundedCornerShape(IhsanTheme.dimens.radiusLarge),
        colors = CardDefaults.cardColors(containerColor = IhsanTheme.colors.surfaceElevated),
        border = BorderStroke(1.dp, IhsanTheme.colors.borderSubtle)) {
        val caption: @Composable () -> Unit = {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = IhsanTheme.colors.textPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = IhsanTheme.colors.textSecondary)
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = IhsanTheme.colors.accentContent,
                    modifier = Modifier.size(20.dp))
            }
        }
        if (horizontal) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(imageRes), null, contentScale = ContentScale.Crop, modifier = Modifier.width(80.dp).height(100.dp))
            Box(Modifier.weight(1f)) { caption() }
        } else Column {
            Image(painterResource(imageRes), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().height(80.dp))
            caption()
        }
    }
}
