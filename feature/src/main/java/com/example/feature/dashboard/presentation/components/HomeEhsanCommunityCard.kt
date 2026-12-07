package com.example.feature.dashboard.presentation.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.R

@Composable
fun HomeEhsanCommunityCard(
    onNavigateToDonations: () -> Unit,
    modifier: Modifier = Modifier,
    offersCount: Int = 0,
    requestsCount: Int = 0,
    userOffersCount: Int = 0,
    userRequestsCount: Int = 0,
    demoOffersCount: Int = 0,
    demoRequestsCount: Int = 0
) {
    val totalOffers = if (offersCount > 0) offersCount else (userOffersCount + demoOffersCount)
    val totalRequests = if (requestsCount > 0) requestsCount else (userRequestsCount + demoRequestsCount)
    val isDemoOnly = userOffersCount == 0 && userRequestsCount == 0 && (demoOffersCount > 0 || demoRequestsCount > 0)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = IhsanTheme.colors.surfaceElevated,
        border = BorderStroke(1.dp, IhsanTheme.colors.borderSubtle)
    ) {
        Row(
            Modifier.padding(14.dp).height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        stringResource(R.string.correction_community_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (isDemoOnly) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                        ) {
                            Text(
                                text = "أمثلة محلية",
                                style = MaterialTheme.typography.labelSmall,
                                color = IhsanTheme.colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                val subtitle = when {
                    userOffersCount > 0 || userRequestsCount > 0 ->
                        "لديك $userOffersCount عروض و $userRequestsCount طلبات مسجلة محلياً"
                    isDemoOnly ->
                        "تصفح النماذج الاسترشادية أو سجّل مساهمتك محلياً"
                    else ->
                        stringResource(R.string.polish_community_subtitle)
                }

                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = IhsanTheme.colors.textSecondary
                )

                Spacer(Modifier.height(4.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(
                        onClick = onNavigateToDonations,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.weight(1f),
                        colors = com.example.designsystem.theme.ihsanTextButtonColors()
                    ) {
                        Icon(Icons.Outlined.CardGiftcard, null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        val label = if (totalOffers > 0) stringResource(R.string.ui_home_ehsan_community_card_7c8264ff, totalOffers) else stringResource(R.string.home_ehsan_offers_label)
                        Text(label, style = MaterialTheme.typography.labelSmall)
                    }
                    TextButton(
                        onClick = onNavigateToDonations,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.weight(1f),
                        colors = com.example.designsystem.theme.ihsanTextButtonColors()
                    ) {
                        Icon(Icons.Outlined.VolunteerActivism, null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        val label = if (totalRequests > 0) stringResource(R.string.ui_home_ehsan_community_card_1ce55e18, totalRequests) else stringResource(R.string.home_ehsan_requests_label)
                        Text(label, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            Image(
                painter = painterResource(R.drawable.ihsan_charity_growth),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(90.dp)
                    .height(86.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
        }
    }
}
