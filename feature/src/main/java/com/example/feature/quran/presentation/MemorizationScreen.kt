package com.example.feature.quran.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.designsystem.component.*
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.quran.domain.model.ReviewResult
import org.koin.androidx.compose.koinViewModel
import java.time.LocalDate
import androidx.compose.ui.res.stringResource
import com.example.feature.R

@Composable
fun MemorizationScreen(onBack: () -> Unit, onRead: (Int, Int) -> Unit,
    viewModel: MemorizationViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val canWrite = state.dataReady && !state.busy
    var editor by rememberSaveable { mutableStateOf(false) }
    var editId by rememberSaveable { mutableStateOf<String?>(null) }
    var surah by rememberSaveable { mutableStateOf(1) }
    var first by rememberSaveable { mutableStateOf("1") }
    var last by rememberSaveable { mutableStateOf("7") }
    var menu by rememberSaveable { mutableStateOf(false) }
    var confirmId by rememberSaveable { mutableStateOf<String?>(null) }
    var archiveId by rememberSaveable { mutableStateOf<String?>(null) }
    var testId by rememberSaveable { mutableStateOf<String?>(null) }
    var revealed by rememberSaveable { mutableStateOf(false) }
    var planTab by rememberSaveable { mutableIntStateOf(0) }
    val history = planTab == 2
    val listState=androidx.compose.foundation.lazy.rememberLazyListState()
    LaunchedEffect(editor, editId, testId) { if(editor || testId != null) listState.animateScrollToItem(0) }
    LaunchedEffect(state.error) { if(state.error != null) listState.animateScrollToItem(0) }
    val test = state.plans.firstOrNull { it.id == testId }
    LaunchedEffect(test?.id) { test?.let { viewModel.loadVerses(it) } }
    LaunchedEffect(state.saved) { if (state.saved > 0) { editor=false; confirmId=null; archiveId=null; testId=null; viewModel.consumeSaved() } }
    androidx.activity.compose.BackHandler(enabled = testId != null || editor) {
        if (testId != null) testId = null else editor = false
    }
    val date by com.example.feature.core.util.rememberCurrentDate()
    val today = remember(date, viewModel) { viewModel.today() }
    Scaffold(topBar = { IhsanTopBar(if (test != null) "اختبار ذاتي يدوي" else "الحفظ والمراجعة", onNavigateBack = {
        if (testId != null) testId=null else if(editor) editor=false else onBack()
    }) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).imePadding(), state=listState, contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (state.loading) item { IhsanLoadingState() }
            state.error?.let { item { IhsanErrorState(stringResource(R.string.ui_memorization_screen_b42394fa), message=it, onRetry={viewModel.reload(); test?.let(viewModel::loadVerses)}) } }
            if (test != null) {
                item { IhsanContentCard {
                    Text(stringResource(R.string.ui_memorization_screen_60258b0e, test.surahId, test.firstAyah, test.lastAyah))
                    Text(stringResource(R.string.ui_memorization_screen_c475b2ba))
                    IhsanSecondaryButton(onClick={ revealed=!revealed }) { Text(if (revealed) stringResource(R.string.ui_memorization_screen_fd5a6a3e) else stringResource(R.string.ui_memorization_screen_c1290ce8)) }
                    IhsanSecondaryButton(onClick={ onRead(test.surahId,test.firstAyah) }) { Text(stringResource(R.string.ui_memorization_screen_d320b563)) }
                } }
                if (revealed) {
                    if (state.verses.isEmpty() && state.error == null) item { IhsanLoadingState() }
                    items(state.verses, key={it.id}) { verse -> IhsanContentCard {
                        Text(stringResource(R.string.home_quran_ayah_format, verse.verseNumber), style=MaterialTheme.typography.labelLarge)
                        Text(verse.text, style=MaterialTheme.typography.headlineSmall)
                    } }
                }
                item { IhsanContentCard {
                    if (test.dueDay != null && test.dueDay <= today && !test.archived) {
                        Text(stringResource(R.string.ui_memorization_screen_5905d67c))
                        ReviewResult.entries.forEach { result ->
                            IhsanSecondaryButton(onClick={viewModel.review(test.id,result)}, enabled=revealed && state.verses.isNotEmpty() && canWrite) { Text(result.label) }
                        }
                    } else Text(stringResource(R.string.ui_memorization_screen_ad6d8214))
                    IhsanSecondaryButton(onClick={testId=null}) { Text(stringResource(R.string.ui_memorization_screen_fac271fc)) }
                } }
            } else {
                val due = state.plans.filter { !it.archived && it.dueDay != null && it.dueDay <= today }
                item { IhsanBentoTile(Modifier.fillMaxWidth(), IhsanBentoTone.Brand, 20.dp) {
                    val confirmed = state.plans.filter { !it.archived && it.confirmedDay != null }
                    Text(stringResource(R.string.ui_memorization_screen_ff264876, confirmed.size, confirmed.sumOf { it.lastAyah - it.firstAyah + 1 }),
                        style = MaterialTheme.typography.titleLarge)
                    Text(stringResource(R.string.ui_memorization_screen_6773f7be, due.size), color = IhsanTheme.colors.onBrandMuted)
                    FilledTonalButton(onClick = { planTab = 0; editId = null; editor = true }, enabled = canWrite) {
                        Text(stringResource(R.string.ui_memorization_screen_434254cd))
                    }
                } }
                item {
                    TabRow(selectedTabIndex = planTab) {
                        listOf(R.string.memorization_active, R.string.memorization_due, R.string.memorization_archive)
                            .forEachIndexed { index, label ->
                                Tab(selected = planTab == index, onClick = { planTab = index }, text = { Text(stringResource(label)) })
                            }
                    }
                }
                if (editor) item { IhsanContentCard {
                    Text(if(editId==null) "نطاق حفظ جديد" else "تعديل النطاق يؤرشف النسخة السابقة ويحفظ تاريخها")
                    Box {
                        IhsanSecondaryButton(onClick={menu=true}) { Text(state.surahs.firstOrNull { it.id==surah }?.name ?: "اختيار السورة") }
                        DropdownMenu(expanded=menu,onDismissRequest={menu=false}) {
                            state.surahs.forEach { s -> DropdownMenuItem(text={Text("${s.id}. ${s.name} • ${s.totalVerses} آية")},onClick={surah=s.id; first="1"; last="${s.totalVerses}"; menu=false}) }
                        }
                    }
                    OutlinedTextField(first,{first=it},label={Text(stringResource(R.string.ui_memorization_screen_c06333d3))},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),modifier=Modifier.fillMaxWidth(),singleLine=true)
                    OutlinedTextField(last,{last=it},label={Text(stringResource(R.string.ui_memorization_screen_b7a64e45))},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),modifier=Modifier.fillMaxWidth(),singleLine=true)
                    IhsanButton(onClick={viewModel.save(editId,surah,first.toIntOrNull() ?: 0,last.toIntOrNull() ?: 0)},enabled=canWrite && state.surahs.isNotEmpty()) { Text(stringResource(R.string.ui_memorization_screen_74db8adb)) }
                    IhsanSecondaryButton(onClick={editor=false},enabled=canWrite) { Text(stringResource(R.string.common_cancel)) }
                    if(state.surahs.isEmpty()) Text(stringResource(R.string.ui_memorization_screen_21e5d68f))
                } }
                val plans = (if (planTab == 1) due else state.plans.filter { it.archived == history })
                    .sortedWith(compareBy({ it.dueDay ?: Long.MAX_VALUE }, { it.createdDay }))
                if (!state.loading && plans.isEmpty()) item {
                    IhsanEmptyState(message = stringResource(when (planTab) {
                        1 -> R.string.memorization_no_due
                        2 -> R.string.ui_memorization_screen_815d301f
                        else -> R.string.memorization_no_active
                    }))
                }
                items(plans,key={it.id}) { plan -> IhsanContentCard {
                    Text("${state.surahs.firstOrNull {it.id==plan.surahId}?.name ?: plan.surahId} • ${plan.firstAyah}–${plan.lastAyah}",style=MaterialTheme.typography.titleMedium)
                    Text(if(plan.confirmedDay==null) "بانتظار تأكيد حفظك" else "حفظ مؤكد بتاريخ ${LocalDate.ofEpochDay(plan.confirmedDay)}")
                    plan.dueDay?.let { Text("${if(it<=today) "مستحقة" else "المراجعة التالية"}: ${LocalDate.ofEpochDay(it)}") }
                    IhsanSecondaryButton(onClick={onRead(plan.surahId,plan.firstAyah)}) { Text(stringResource(R.string.ui_memorization_screen_96591389)) }
                    if(!plan.archived) {
                        if(plan.confirmedDay==null) IhsanButton(onClick={confirmId=plan.id},enabled=canWrite) { Text(stringResource(R.string.ui_memorization_screen_fa0389d3)) }
                        else IhsanButton(onClick={revealed=false; testId=plan.id},enabled=canWrite) { Text(stringResource(R.string.ui_memorization_screen_18ea3917)) }
                        if(plan.confirmedDay != null) {
                            var scheduling by rememberSaveable(plan.id) { mutableStateOf(false) }
                            var dueText by rememberSaveable(plan.id) { mutableStateOf("") }
                            var invalidDate by rememberSaveable(plan.id) { mutableStateOf(false) }
                            IhsanSecondaryButton(onClick={scheduling=!scheduling;dueText=LocalDate.ofEpochDay(plan.dueDay ?: today+1).toString()}) { Text(stringResource(R.string.ui_memorization_screen_1c6576d5)) }
                            if(scheduling) {
                                OutlinedTextField(dueText,{dueText=it;invalidDate=false},label={Text(stringResource(R.string.ui_memorization_screen_0c1df9bb))},
                                    modifier=Modifier.fillMaxWidth(),singleLine=true,isError=invalidDate)
                                if(invalidDate) Text(stringResource(R.string.ui_memorization_screen_9ef71832),color=MaterialTheme.colorScheme.error)
                                IhsanSecondaryButton(onClick={
                                    val day=runCatching{LocalDate.parse(dueText.trim()).toEpochDay()}.getOrNull()
                                    if(day==null || day !in today+1..today+365) invalidDate=true
                                    else viewModel.reschedule(plan.id,day)
                                },enabled=canWrite) { Text(stringResource(R.string.ui_memorization_screen_9ab04edc)) }
                            }
                        }
                        IhsanSecondaryButton(onClick={editId=plan.id; surah=plan.surahId; first="${plan.firstAyah}"; last="${plan.lastAyah}"; editor=true},enabled=canWrite) { Text(stringResource(R.string.ui_memorization_screen_89711b4e)) }
                        IhsanSecondaryButton(onClick={archiveId=plan.id},enabled=canWrite) { Text(stringResource(R.string.ui_memorization_screen_21dee457)) }
                    }
                    val events = state.reviews.filter { it.planId==plan.id }
                    Text(stringResource(R.string.ui_memorization_screen_57f26a84, events.size))
                    events.forEach { event -> Text(stringResource(R.string.ui_memorization_screen_9cfbef38, LocalDate.ofEpochDay(event.reviewedDay), ReviewResult.entries.firstOrNull {it.name==event.result}?.label ?: event.result, LocalDate.ofEpochDay(event.nextDueDay)),style=MaterialTheme.typography.bodySmall) }
                } }
            }
            item { Spacer(Modifier.navigationBarsPadding().height(16.dp)) }
        }
    }
    if(confirmId!=null || archiveId!=null) AlertDialog(onDismissRequest={if(!state.busy){confirmId=null;archiveId=null}},
        title={Text(if(confirmId!=null) "تأكيد الحفظ الفعلي" else stringResource(R.string.ui_memorization_screen_deb345f2))},
        text={Column {
            Text(if(confirmId!=null) "أؤكد أنني حفظت جميع الآيات المحددة. تبدأ المراجعة غدًا." else "تتوقف المراجعات لهذه الخطة وتبقى الآيات والنتائج السابقة محفوظة.")
            state.error?.let { Text(it,color=MaterialTheme.colorScheme.error) }
        }},
        confirmButton={TextButton(onClick={confirmId?.let(viewModel::confirm) ?: archiveId?.let(viewModel::archive)},enabled=canWrite) {Text(stringResource(R.string.ui_manual_learning_progress_card_911aafd4))}},
        dismissButton={TextButton(onClick={confirmId=null;archiveId=null},enabled=canWrite){Text(stringResource(R.string.common_cancel))}})
}
