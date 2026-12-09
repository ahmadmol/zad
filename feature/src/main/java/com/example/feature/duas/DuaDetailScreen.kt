package com.example.feature.duas

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.R
import com.example.feature.duas.domain.model.Dua
import com.example.feature.duas.presentation.DuaSections
import com.example.feature.quran.util.OfficialRecitationLink
import androidx.compose.ui.res.stringResource

@Composable
fun DuaDetailScreen(
    dua: Dua?,
    onBack: () -> Unit,
    onToggleFavorite: (Long, Boolean) -> Unit,
    isLoading: Boolean = true,
    loadError: String? = null,
    onRetry: () -> Unit = {}
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            containerColor = IhsanTheme.colors.surfaceBase,
        ) { padding ->
            if (dua == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        loadError != null -> com.example.designsystem.component.IhsanErrorState(
                            title = stringResource(R.string.ui_dua_screen_98ddb90a), message = loadError,
                            onRetry = onRetry, retryLabel = stringResource(R.string.common_retry)
                        )
                        isLoading -> CircularProgressIndicator(color = IhsanTheme.colors.accentContent)
                        else -> com.example.designsystem.component.IhsanEmptyState(
                            message = stringResource(R.string.dua_details_missing)
                        )
                    }
                    Box(Modifier.align(Alignment.TopStart)) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_back))
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                ) {
                    // 1. Top Mosque Hero Image Header
                    Image(
                        painter = painterResource(id = R.drawable.ihsan_mosque_sunrise_landscape),
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp),
                        contentScale = ContentScale.Crop,
                    )

                    // 2. Main Scrollable Content
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                    ) {
                        // Spacer matching header height minus overlap
                        Spacer(modifier = Modifier.height(148.dp))

                        // Overlapping Curved Container
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            shape = RoundedCornerShape(
                                topStart = 44.dp,
                                topEnd = 44.dp,
                                bottomStart = 28.dp,
                                bottomEnd = 28.dp,
                            ),
                            color = IhsanTheme.colors.surfaceElevated,
                            border = BorderStroke(1.dp, IhsanTheme.colors.borderSubtle),
                            shadowElevation = 2.dp,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                // Dua Title
                                Text(
                                    text = dua.title,
                                    style = TextStyle(
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = IhsanTheme.colors.textPrimary,
                                        textAlign = TextAlign.Center
                                    )
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                // Dua Main Verse / Text
                                Text(
                                    text = dua.text,
                                    style = TextStyle(
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = IhsanTheme.colors.accentContent,
                                        textAlign = TextAlign.Center,
                                        lineHeight = 40.sp
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                // Category / Source Pill Badge
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = IhsanTheme.colors.surfaceMuted,
                                    border = BorderStroke(1.dp, IhsanTheme.colors.borderSubtle)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = null,
                                            tint = IhsanTheme.colors.accentContent,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = dua.category.ifBlank { "من السنة النبوية" },
                                            color = IhsanTheme.colors.accentContent,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                DuaReadAloud(dua, Modifier.fillMaxWidth())
                                Spacer(Modifier.height(8.dp))

                                // Copy and save actions
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    // Action 2: Copy (نسخ)
                                    Card(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(18.dp),
                                        colors = CardDefaults.cardColors(containerColor = IhsanTheme.colors.surfaceElevated),
                                        border = BorderStroke(1.dp, IhsanTheme.colors.borderSubtle)
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    clipboardManager.setText(AnnotatedString(dua.text))
                                                    Toast.makeText(context, "تم نسخ الدعاء", Toast.LENGTH_SHORT).show()
                                                }
                                                .padding(vertical = 10.dp, horizontal = 8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(CircleShape)
                                                    .background(IhsanTheme.colors.surfaceMuted),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.ContentCopy,
                                                    contentDescription = "نسخ",
                                                    tint = IhsanTheme.colors.accentContent,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                text = stringResource(R.string.asma_copy_action),
                                                color = IhsanTheme.colors.accentContent,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    // Action 3: Favorite / Likes Count
                                    Card(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(18.dp),
                                        colors = CardDefaults.cardColors(containerColor = IhsanTheme.colors.surfaceElevated),
                                        border = BorderStroke(1.dp, IhsanTheme.colors.borderSubtle)
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    onToggleFavorite(dua.id, dua.isFavorite)
                                                }
                                                .padding(vertical = 10.dp, horizontal = 8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(CircleShape)
                                                    .background(IhsanTheme.colors.surfaceMuted),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = if (dua.isFavorite) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                                                    contentDescription = stringResource(R.string.ui_dua_detail_screen_a1916b1b),
                                                    tint = IhsanTheme.colors.favorite,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                text = if (dua.isFavorite) "محفوظ" else "حفظ",
                                                color = IhsanTheme.colors.favorite,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 3. Lower Content Sections ("شرح الدعاء" & "متى يقال؟")
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 16.dp)
                        ) {
                            // Section 1: "شرح الدعاء"
                            Text(
                                text = stringResource(R.string.ui_dua_detail_screen_89488989),
                                style = TextStyle(
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = IhsanTheme.colors.textPrimary
                                )
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = getDuaExplanation(dua),
                                style = TextStyle(
                                    fontSize = 14.sp,
                                    color = IhsanTheme.colors.textSecondary,
                                    lineHeight = 24.sp,
                                    textAlign = TextAlign.Start
                                )
                            )
                            dua.verifiedVerseReference()?.let { (surah, ayah) ->
                                val tafsir = OfficialRecitationLink.quranComTafsir(surah, ayah)
                                if (tafsir != null) OutlinedButton(onClick = {
                                    com.example.feature.core.util.openExternalActivity(context, Intent(Intent.ACTION_VIEW, Uri.parse(tafsir)))
                                }) { Text(stringResource(R.string.dua_open_tafsir)) }
                            }

                            Spacer(modifier = Modifier.height(24.dp))

                            // Section 2: "متى يقال؟"
                            Text(
                                text = stringResource(R.string.ui_dua_detail_screen_358c2129),
                                style = TextStyle(
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = IhsanTheme.colors.textPrimary
                                )
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = getDuaWhenToSay(dua),
                                style = TextStyle(
                                    fontSize = 14.sp,
                                    color = IhsanTheme.colors.textSecondary,
                                    lineHeight = 24.sp,
                                    textAlign = TextAlign.Start
                                )
                            )

                            Spacer(Modifier.height(24.dp))
                            Text(stringResource(R.string.dua_source), style = MaterialTheme.typography.titleMedium)
                            Text(dua.source, style = MaterialTheme.typography.bodyMedium)
                            Text(dua.reference, style = MaterialTheme.typography.bodySmall, color = IhsanTheme.colors.textSecondary)

                            Spacer(modifier = Modifier.height(32.dp))
                        }
                    }

                    // 4. Overlay Top Floating Action Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Back Button (Top Left)
                        Surface(
                            modifier = Modifier.size(48.dp),
                            shape = CircleShape,
                            color = IhsanTheme.colors.onBrand.copy(alpha = 0.92f),
                            shadowElevation = 3.dp
                        ) {
                            IconButton(onClick = onBack) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "رجوع",
                                    tint = IhsanTheme.colors.accentContent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // Right Action Buttons (Share & Bookmark)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                modifier = Modifier.size(48.dp),
                                shape = CircleShape,
                                color = IhsanTheme.colors.onBrand.copy(alpha = 0.92f),
                                shadowElevation = 3.dp
                            ) {
                                IconButton(
                                    onClick = {
                                        val sendIntent = Intent().apply {
                                            action = Intent.ACTION_SEND
                                            putExtra(Intent.EXTRA_TEXT, "${dua.title}\n\n${dua.text}\n\nالمصدر: ${dua.source}")
                                            type = "text/plain"
                                        }
                                        val shareIntent = Intent.createChooser(sendIntent, null)
                                        com.example.feature.core.util.openExternalActivity(context, shareIntent)
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Share,
                                        contentDescription = "مشاركة",
                                        tint = IhsanTheme.colors.accentContent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Surface(
                                modifier = Modifier.size(48.dp),
                                shape = CircleShape,
                                color = IhsanTheme.colors.onBrand.copy(alpha = 0.92f),
                                shadowElevation = 3.dp
                            ) {
                                IconButton(
                                    onClick = {
                                        onToggleFavorite(dua.id, dua.isFavorite)
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (dua.isFavorite) Icons.Default.Bookmark else Icons.Outlined.BookmarkBorder,
                                        contentDescription = "المفضلة",
                                        tint = IhsanTheme.colors.accentContent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun getDuaExplanation(dua: Dua): String = dua.explanation.ifBlank {
    "لم يتوفر شرح معتمد لهذا الدعاء في البيانات الحالية."
}

internal fun getDuaWhenToSay(dua: Dua): String = dua.whenToSay.ifBlank {
    when {
        DuaSections.matches(DuaSections.MORNING, dua.category) -> "من أذكار الصباح."
        DuaSections.matches(DuaSections.EVENING, dua.category) -> "من أذكار المساء."
        DuaSections.matches(DuaSections.AFTER_PRAYER, dua.category) -> "من الأذكار التي تُقال بعد الصلاة."
        else -> "لم يتوفر وقت أو موضع موثق لهذا الدعاء في البيانات الحالية."
    }
}
