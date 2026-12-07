package com.example.feature.support

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.designsystem.component.*
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.core.util.openExternalActivity
import androidx.compose.ui.res.stringResource
import com.example.feature.R

/** Populate only after the owner approves a public contact address. Never derive it from a private profile. */
object IhsanPublicSupport { val approvedEmail: String? = null }

@Composable
fun SupportScreen(onBack: () -> Unit, approvedEmail: String? = IhsanPublicSupport.approvedEmail) {
    val context = LocalContext.current
    val version = remember(context) { runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName
    }.getOrNull().orEmpty().ifBlank { "غير متاح" } }
    var message by rememberSaveable { mutableStateOf("") }
    var suggestion by rememberSaveable { mutableStateOf(false) }
    var copied by remember { mutableStateOf(false) }
    val contact = approvedEmail?.takeIf { android.util.Patterns.EMAIL_ADDRESS.matcher(it).matches() }
    val subject = if (suggestion) "اقتراح لإحسان" else "الإبلاغ عن مشكلة في إحسان"
    val body = "$subject\nإصدار التطبيق: $version\n\n$message"
    Column(Modifier.fillMaxSize()) {
        IhsanTopBar(stringResource(R.string.settings_support_title), onNavigateBack = onBack)
        LazyColumn(Modifier.weight(1f).imePadding().navigationBarsPadding(), contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)) {
            item(key = "support_intro") {
                IhsanGlassCard(Modifier.fillMaxWidth()) {
                    IhsanIconContainer(Icons.AutoMirrored.Outlined.HelpOutline)
                    Text(stringResource(R.string.ui_support_screen_31d43445), style = MaterialTheme.typography.headlineSmall)
                    Text(stringResource(R.string.ui_support_screen_3e863806), style = MaterialTheme.typography.bodyLarge,
                        color = IhsanTheme.colors.textSecondary)
                }
            }
            item(key = "support_howto") {
                IhsanContentCard {
                    IhsanSectionHeader(stringResource(R.string.ui_support_screen_bdcdb471))
                    Text(stringResource(R.string.ui_support_screen_98703aca))
                    Text(stringResource(R.string.ui_support_screen_0123004c))
                }
            }
            item(key = "support_faq") {
                IhsanContentCard {
                    IhsanSectionHeader(stringResource(R.string.ui_support_screen_90b224ff))
                    Faq(stringResource(R.string.ui_support_screen_8c9bebcf), stringResource(R.string.ui_support_screen_139c569f))
                    Faq(stringResource(R.string.ui_support_screen_d6393f05), stringResource(R.string.ui_support_screen_d327bf1c))
                    Faq(stringResource(R.string.ui_support_screen_43b3eed9), stringResource(R.string.ui_support_screen_2dde69b5))
                    Faq(stringResource(R.string.ui_support_screen_90a981ee), stringResource(R.string.ui_support_screen_ff3cf6ba))
                }
            }
            item(key = "support_feedback") {
                IhsanContentCard {
                    IhsanSectionHeader(stringResource(R.string.ui_support_screen_b290bce7))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        FilterChip(!suggestion, { suggestion = false; copied = false }, label = { Text(stringResource(R.string.ui_support_screen_f0527174)) })
                        FilterChip(suggestion, { suggestion = true; copied = false }, label = { Text(stringResource(R.string.ui_support_screen_6b28d31d)) })
                    }
                    OutlinedTextField(message, { message = it.take(3000); copied = false }, Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.ui_support_screen_a1d1f2dd)) }, minLines = 4, shape = MaterialTheme.shapes.medium)
                    Text(stringResource(R.string.ui_support_screen_d2832826),
                        style = MaterialTheme.typography.bodySmall, color = IhsanTheme.colors.textSecondary)
                    IhsanSecondaryButton({
                        (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText(subject, body))
                        copied = true
                    }, enabled = message.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text(if (copied) "تم نسخ الرسالة" else "نسخ الرسالة") }
                    if (contact != null) IhsanPrimaryButton({
                        openExternalActivity(context, Intent(Intent.ACTION_SENDTO, Uri.fromParts("mailto", contact, null))
                            .putExtra(Intent.EXTRA_SUBJECT, subject).putExtra(Intent.EXTRA_TEXT, body))
                    }, enabled = message.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.ui_support_screen_a8bdbf58)) }
                    else Surface(
                        shape = MaterialTheme.shapes.small,
                        color = IhsanTheme.colors.surfaceMint,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "ملاحظة: لا يتوفر خادم أو بريد إلكتروني معتمد لتلقي الرسائل تلقائياً حالياً. يتم نسخ مسودتك إلى الحافظة عند الضغط على «نسخ الرسالة»؛ لم يُرسل بلاغ تلقائي ولم يُفتح طلب دعم.",
                            style = MaterialTheme.typography.bodySmall,
                            color = IhsanTheme.colors.textSecondary,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
            item(key = "support_about") {
                IhsanContentCard {
                    IhsanSectionHeader(stringResource(R.string.ui_support_screen_0fcf465b))
                    Text(stringResource(R.string.ui_support_screen_892a6a39))
                    Text(stringResource(R.string.ui_support_screen_c90ff765))
                    Text(stringResource(R.string.ui_support_screen_26c90bd3, version), style = MaterialTheme.typography.labelLarge, color = IhsanTheme.colors.accentContent)
                }
            }
        }
    }
}

@Composable
private fun Faq(title: String, answer: String) {
    var expanded by rememberSaveable(title) { mutableStateOf(false) }
    TextButton({ expanded = !expanded }, modifier = Modifier.fillMaxWidth(), colors = com.example.designsystem.theme.ihsanTextButtonColors()) { Text(title, Modifier.fillMaxWidth()) }
    if (expanded) Text(answer, style = MaterialTheme.typography.bodyMedium, color = IhsanTheme.colors.textSecondary)
    HorizontalDivider(color = IhsanTheme.colors.divider)
}
