package com.example.feature.onboarding

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.designsystem.component.*
import com.example.designsystem.theme.*
import com.example.feature.splashScreen.StartupViewModel
import kotlinx.coroutines.launch
import androidx.compose.ui.res.stringResource
import com.example.feature.R
import kotlin.math.absoluteValue

private data class Highlight(val icon: ImageVector, val text: String)

private data class WelcomePage(
    val eyebrow: String,
    val title: String,
    val description: String,
    val highlights: List<Highlight>,
    val scene: IhsanScene
)

private val pages = listOf(
    WelcomePage(
        "أهلًا بك في إحسان", "خير يرافق يومك", "رفيقك للعبادة والخير، بخطوات صغيرة تصنع يومًا أجمل.",
        listOf(
            Highlight(Icons.Outlined.AccessTime, "مواقيت دقيقة وأذان في وقته"),
            Highlight(Icons.AutoMirrored.Outlined.MenuBook, "مصحف كامل بصفحات مريحة"),
            Highlight(Icons.Outlined.Lock, "بياناتك محفوظة على جهازك فقط")
        ),
        IhsanScene.WELCOME
    ),
    WelcomePage(
        "صلاتك ووقتك", "لكل صلاة مساحة", "تابع الصلاة القادمة ومواقيت يومك، واعرف اتجاه القبلة أينما كنت.",
        listOf(
            Highlight(Icons.Outlined.NotificationsActive, "تذكير قبل الأذان لتستعد للصلاة"),
            Highlight(Icons.Outlined.Explore, "بوصلة قبلة دقيقة"),
            Highlight(Icons.Outlined.Place, "موقع تلقائي أو مدينة تختارها")
        ),
        IhsanScene.PRAYER
    ),
    WelcomePage(
        "القرآن والأذكار", "قربٌ يتجدد", "أكمل قراءتك من موضعك المحفوظ، واجعل للأذكار نصيبًا من يومك.",
        listOf(
            Highlight(Icons.Outlined.Headphones, "تلاوة آية بآية بأصوات كبار القرّاء"),
            Highlight(Icons.Outlined.BookmarkBorder, "علامات وموضع قراءة محفوظ"),
            Highlight(Icons.Outlined.WbSunny, "أذكار الصباح والمساء مع عدّاد")
        ),
        IhsanScene.QURAN
    ),
    WelcomePage(
        "رحلة الخير", "على قدر خطوتك", "اختر أهدافك اليومية، وتعلّم على مهل، ونظّم مبادرات الخير محليًا.",
        listOf(
            Highlight(Icons.Outlined.TaskAlt, "أهداف يومية تختارها بنفسك"),
            Highlight(Icons.Outlined.School, "سلاسل تعليمية ميسّرة"),
            Highlight(Icons.Outlined.VolunteerActivism, "مبادرات خير في مجتمعك")
        ),
        IhsanScene.JOURNEY
    )
)

@Composable
fun OnboardingScreen(onFinish: () -> Unit,
    viewModel: StartupViewModel = org.koin.androidx.compose.koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.completionSaved) { if (state.completionSaved) onFinish() }
    OnboardingContent(state.loading || state.saving || state.onboardingCompleted == null,
        state.error, viewModel::completeOnboarding, viewModel::retry)
}

@Composable
private fun OnboardingContent(busy: Boolean = false, error: String? = null,
    onComplete: () -> Unit = {}, onRetry: () -> Unit = {}) {
    val pager = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    val motion = rememberIhsanMotionEnabled()
    val colors = IhsanTheme.colors
    val isLast = pager.currentPage == pages.lastIndex

    fun goTo(page: Int) {
        scope.launch { if (motion) pager.animateScrollToPage(page) else pager.scrollToPage(page) }
    }

    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(colors.surfaceMint, colors.surfaceBase)))
        .windowInsetsPadding(WindowInsets.safeDrawing)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 24.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            IhsanTextWithKaabaIcon("إحسان", colors.accentContent, logoHeight = 40.dp)
            if (!isLast) {
                TextButton(onComplete, enabled = !busy, colors = ihsanTextButtonColors()) {
                    Text(stringResource(R.string.ui_onboarding_screen_d467da0e))
                }
            }
        }
        HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth(), key = { it }) { index ->
            val page = pages[index]
            // 0 when this page is settled, 1 when it is a full page away: drives a gentle parallax.
            val offset = ((pager.currentPage - index) + pager.currentPageOffsetFraction).absoluteValue.coerceIn(0f, 1f)
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                IhsanIllustration(
                    page.scene,
                    Modifier.fillMaxWidth().heightIn(max = 300.dp).aspectRatio(1.08f).graphicsLayer {
                        val s = lerp(1f, .86f, offset)
                        scaleX = s; scaleY = s
                        alpha = lerp(1f, .3f, offset)
                    }
                )
                Text(page.eyebrow, style = MaterialTheme.typography.labelLarge, color = colors.accentContent,
                    modifier = Modifier.padding(top = 8.dp, bottom = 6.dp))
                Text(page.title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineLarge,
                    textAlign = TextAlign.Center, color = colors.textPrimary)
                Text(page.description, Modifier.padding(top = 10.dp, bottom = 20.dp),
                    style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, color = colors.textSecondary)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.surfaceElevated,
                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.borderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        page.highlights.forEach { item ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(34.dp).background(colors.surfaceMint, CircleShape), contentAlignment = Alignment.Center) {
                                    Icon(item.icon, null, tint = colors.accentContent, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.width(12.dp))
                                Text(item.text, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = colors.textBody)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.semantics(mergeDescendants = true) { contentDescription = "الصفحة ${pager.currentPage + 1} من ${pages.size}" },
                horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                repeat(pages.size) { index ->
                    val width by animateDpAsState(if (index == pager.currentPage) 28.dp else 7.dp,
                        tween(if (motion) IhsanMotion.Quick else 0), label = "pageIndicator")
                    Box(Modifier.width(width).height(7.dp).background(
                        if (index == pager.currentPage) colors.accentContent else colors.borderSubtle, CircleShape))
                }
            }
            error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                TextButton(onRetry) { Text(stringResource(R.string.prayer_retry_location)) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (pager.currentPage > 0) {
                    IhsanSecondaryButton(
                        onClick = { goTo(pager.currentPage - 1) },
                        modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                        enabled = !busy
                    ) { Text(stringResource(R.string.ui_islamic_calendar_screen_f533ebab), style = MaterialTheme.typography.titleMedium) }
                }
                IhsanPrimaryButton(onClick = {
                    if (isLast) onComplete() else goTo(pager.currentPage + 1)
                }, modifier = Modifier.weight(if (pager.currentPage > 0) 2f else 1f).heightIn(min = 56.dp), enabled = !busy) {
                    Text(if (isLast) stringResource(R.string.ui_onboarding_screen_3a938f74) else "التالي", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

@Preview(name = "Welcome", locale = "ar", showBackground = true)
@Preview(name = "Welcome large type", locale = "ar", fontScale = 2f, showBackground = true)
@Preview(name = "Welcome night", locale = "ar", uiMode = 0x20, showBackground = true)
@Composable
private fun WelcomePreview() { IhsanTheme { OnboardingContent() } }
