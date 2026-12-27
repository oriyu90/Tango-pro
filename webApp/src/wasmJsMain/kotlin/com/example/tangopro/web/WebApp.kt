package com.example.tangopro.web

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Shapes
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tangopro.domain.StudyFilterMode
import com.example.tangopro.domain.StudyLanguage
import com.example.tangopro.domain.StudyRound
import com.example.tangopro.model.StudyGroupRecord
import com.example.tangopro.model.WordRecord
import com.example.tangopro.web.generated.resources.Res
import com.example.tangopro.web.generated.resources.tango_pro_unicode
import org.jetbrains.compose.resources.Font

// Modern monochrome design system. Dark is the lead theme: a true black
// background, white text, and surface layers stepped up in neutral gray so
// hierarchy comes from tone and hairline borders, not color. Green, amber,
// and red are reserved for progress / correct / vague / error meaning only.
// Light mirrors the same roles in neutral gray so both themes stay legible.
private val TangoLight = lightColorScheme(
    primary = Color(0xFF000000),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFECECEF),
    onPrimaryContainer = Color(0xFF000000),
    secondary = Color(0xFF15803D),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDCFCE7),
    onSecondaryContainer = Color(0xFF14532D),
    tertiary = Color(0xFFB45309),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF78350F),
    background = Color(0xFFFAFAFA),
    onBackground = Color(0xFF09090B),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF09090B),
    surfaceVariant = Color(0xFFF4F4F5),
    onSurfaceVariant = Color(0xFF52525B),
    outline = Color(0xFFA1A1AA),
    outlineVariant = Color(0xFFE4E4E7),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
    inverseSurface = Color(0xFF18181B),
    inverseOnSurface = Color(0xFFFAFAFA),
    scrim = Color(0xFF000000),
)

private val TangoDark = darkColorScheme(
    primary = Color(0xFFFFFFFF),
    onPrimary = Color(0xFF000000),
    primaryContainer = Color(0xFF27272A),
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFF4ADE80),
    onSecondary = Color(0xFF052E16),
    secondaryContainer = Color(0xFF14532D),
    onSecondaryContainer = Color(0xFFBBF7D0),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF451A03),
    tertiaryContainer = Color(0xFF451A03),
    onTertiaryContainer = Color(0xFFFDE68A),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF0A0A0B),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF18181B),
    onSurfaceVariant = Color(0xFFA1A1AA),
    outline = Color(0xFF3F3F46),
    outlineVariant = Color(0xFF27272A),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF450A0A),
    onErrorContainer = Color(0xFFFECACA),
    inverseSurface = Color(0xFFFAFAFA),
    inverseOnSurface = Color(0xFF09090B),
    scrim = Color(0xFF000000),
)

// One shape scale for every card, button, field, chip, and dialog.
private val TangoShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

// Shared layout rhythm: one content column width, one page gutter, one
// card padding, and one control height across dashboard, words, study,
// and summary so screens feel like a single surface at any viewport.
private val ContentMaxWidth = 720.dp
private val StudyMaxWidth = 720.dp
private val StudyWideMaxWidth = 1040.dp
private val WordsMaxWidth = 880.dp
private val DialogMaxWidth = 520.dp
private val PageGutter = 20.dp
private val PageGutterCompact = 16.dp
private val CardPadding = 18.dp
private val ControlHeight = 48.dp
private val PrimaryControlHeight = 52.dp

@Composable
private fun neutralOutlinedButtonColors() = ButtonDefaults.outlinedButtonColors(
    contentColor = MaterialTheme.colorScheme.onSurface,
    disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
)


@Composable
private fun neutralTextButtonColors() = ButtonDefaults.textButtonColors(
    contentColor = MaterialTheme.colorScheme.onSurface,
    disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
)

@Composable
private fun chipColors() = FilterChipDefaults.filterChipColors(
    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    selectedContainerColor = MaterialTheme.colorScheme.primary,
    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
    disabledLabelColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
    disabledSelectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.38f),
)

@Composable
fun TangoWebApp(state: WebAppState) {
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.notice) {
        state.notice?.let {
            snackbar.showSnackbar(it)
            state.clearNotice()
        }
    }
    TangoTheme(darkTheme = state.darkTheme) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbar) },
            containerColor = MaterialTheme.colorScheme.background,
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding).safeContentPadding()) {
                when (state.screen) {
                    WebScreen.DASHBOARD -> Dashboard(state)
                    WebScreen.WORDS -> WordEditor(state)
                    WebScreen.STUDY -> StudyScreen(state)
                    WebScreen.SUMMARY -> SummaryScreen(state)
                }
                if (state.isBusy) BusyOverlay(state.bootstrapProgress)
            }
        }
        state.pendingCsvImport?.let { pending -> CsvImportDialog(state, pending) }
    }
}

@Composable
fun DatabaseLockedScreen() {
    TangoTheme(darkTheme = prefersDarkTheme()) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(PageGutter), Alignment.Center) {
            OutlinedCard(Modifier.widthIn(max = DialogMaxWidth).fillMaxWidth()) {
                Column(Modifier.padding(24.dp), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) {
                    Text("Tango pro は別のタブで開いています", fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    Text(
                        "学習記録を安全に保存するため、同時に開けるタブは1つです。既存のタブへ戻るか、そのタブを閉じてから再読み込みしてください。",
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun TangoTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    // A generated OFL derivative covering CJK, extended Latin, math, and common
    // symbols used by arbitrary UTF-8 CSV vocabulary.
    val fontFamily = FontFamily(Font(Res.font.tango_pro_unicode))
    val colors = if (darkTheme) TangoDark else TangoLight
    MaterialTheme(colorScheme = colors, shapes = TangoShapes) {
        val base = MaterialTheme.typography
        val typography = base.copy(
            displayLarge = base.displayLarge.copy(fontFamily = fontFamily),
            displayMedium = base.displayMedium.copy(fontFamily = fontFamily),
            displaySmall = base.displaySmall.copy(fontFamily = fontFamily),
            headlineLarge = base.headlineLarge.copy(fontFamily = fontFamily),
            headlineMedium = base.headlineMedium.copy(fontFamily = fontFamily),
            headlineSmall = base.headlineSmall.copy(fontFamily = fontFamily),
            titleLarge = base.titleLarge.copy(fontFamily = fontFamily),
            titleMedium = base.titleMedium.copy(fontFamily = fontFamily),
            titleSmall = base.titleSmall.copy(fontFamily = fontFamily),
            bodyLarge = base.bodyLarge.copy(fontFamily = fontFamily),
            bodyMedium = base.bodyMedium.copy(fontFamily = fontFamily),
            bodySmall = base.bodySmall.copy(fontFamily = fontFamily),
            labelLarge = base.labelLarge.copy(fontFamily = fontFamily),
            labelMedium = base.labelMedium.copy(fontFamily = fontFamily),
            labelSmall = base.labelSmall.copy(fontFamily = fontFamily),
            displayLargeEmphasized = base.displayLargeEmphasized.copy(fontFamily = fontFamily),
            displayMediumEmphasized = base.displayMediumEmphasized.copy(fontFamily = fontFamily),
            displaySmallEmphasized = base.displaySmallEmphasized.copy(fontFamily = fontFamily),
            headlineLargeEmphasized = base.headlineLargeEmphasized.copy(fontFamily = fontFamily),
            headlineMediumEmphasized = base.headlineMediumEmphasized.copy(fontFamily = fontFamily),
            headlineSmallEmphasized = base.headlineSmallEmphasized.copy(fontFamily = fontFamily),
            titleLargeEmphasized = base.titleLargeEmphasized.copy(fontFamily = fontFamily),
            titleMediumEmphasized = base.titleMediumEmphasized.copy(fontFamily = fontFamily),
            titleSmallEmphasized = base.titleSmallEmphasized.copy(fontFamily = fontFamily),
            bodyLargeEmphasized = base.bodyLargeEmphasized.copy(fontFamily = fontFamily),
            bodyMediumEmphasized = base.bodyMediumEmphasized.copy(fontFamily = fontFamily),
            bodySmallEmphasized = base.bodySmallEmphasized.copy(fontFamily = fontFamily),
            labelLargeEmphasized = base.labelLargeEmphasized.copy(fontFamily = fontFamily),
            labelMediumEmphasized = base.labelMediumEmphasized.copy(fontFamily = fontFamily),
            labelSmallEmphasized = base.labelSmallEmphasized.copy(fontFamily = fontFamily),
        )
        MaterialTheme(colorScheme = colors, typography = typography, shapes = TangoShapes, content = content)
    }
}

@Composable
private fun BusyOverlay(label: String) {
    Box(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.42f)),
        contentAlignment = Alignment.Center,
    ) {
        Card(shape = MaterialTheme.shapes.large) {
            Row(Modifier.padding(horizontal = 20.dp, vertical = 16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp)
                Text(label, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun Dashboard(state: WebAppState) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        when {
            maxWidth >= 700.dp -> {
                // Rail width follows the viewport within bounds: wide enough
                // for group names, never squeezing the content column on
                // tablets or stretching pointlessly on large monitors.
                val railWidth = if (maxWidth >= 1024.dp) {
                    (maxWidth * 0.26f).coerceIn(272.dp, 320.dp)
                } else {
                    (maxWidth * 0.34f).coerceIn(240.dp, 280.dp)
                }
                Row(Modifier.fillMaxSize()) {
                    GroupRail(state, Modifier.width(railWidth).fillMaxHeight())
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    DashboardContent(state, Modifier.weight(1f))
                }
            }
            else -> {
                var showGroups by remember { mutableStateOf(false) }
                Column(Modifier.fillMaxSize()) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = PageGutter, vertical = 12.dp),
                        Arrangement.SpaceBetween,
                        Alignment.CenterVertically,
                    ) {
                        Text("Tango pro", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                        OutlinedButton(
                            onClick = { showGroups = !showGroups },
                            colors = neutralOutlinedButtonColors(),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        ) { Text(if (showGroups) "閉じる" else "単語帳") }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    if (showGroups) {
                        GroupRail(state, Modifier.fillMaxWidth().weight(1f), showTitle = false) { showGroups = false }
                    } else {
                        DashboardContent(state, Modifier.fillMaxWidth().weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupRail(
    state: WebAppState,
    modifier: Modifier = Modifier,
    showTitle: Boolean = true,
    onGroupSelected: () -> Unit = {},
) {
    Column(
        modifier
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = PageGutterCompact, vertical = PageGutter),
    ) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            if (showTitle) {
                Column {
                    Text("Tango pro", fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                    Text("端末内で学ぶ単語帳", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                Text("単語帳", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            TextButton(onClick = state::importCsv, colors = neutralTextButtonColors()) { Text("＋ CSV") }
        }
        Spacer(Modifier.height(12.dp))
        // weight(1f) bounds the list so it scrolls inside the rail instead of
        // pushing the header off-screen or disabling scroll on short windows.
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(bottom = 4.dp),
        ) {
            items(state.groups, key = { it.id }) { group ->
                val selected = group.id == state.selectedGroup?.id
                val shape = MaterialTheme.shapes.medium
                Box(
                    Modifier.fillMaxWidth()
                        .clip(shape)
                        .background(
                            if (selected) MaterialTheme.colorScheme.primaryContainer
                            else Color.Transparent
                        )
                        .border(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.outline
                            else MaterialTheme.colorScheme.outlineVariant,
                            shape,
                        )
                        .clickable {
                            state.selectGroup(group)
                            onGroupSelected()
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                        Text(
                            StudyLanguage.fromCode(group.language).shortName,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                group.name,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 15.sp,
                            )
                            Text(
                                StudyRound.label(state.rounds[group.id] ?: 1),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardContent(state: WebAppState, modifier: Modifier = Modifier) {
    val group = state.selectedGroup
    if (group == null) {
        Box(modifier.padding(24.dp), Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("単語帳がありません", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Button(onClick = state::importCsv) { Text("CSVから単語帳を追加") }
            }
        }
        return
    }
    var showSettings by remember { mutableStateOf(false) }
    var showGroupEdit by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var showReset by remember { mutableStateOf(false) }
    var showCombine by remember { mutableStateOf(false) }
    var showStudyOptions by remember(group.id) { mutableStateOf(!state.simpleMode) }
    LaunchedEffect(state.simpleMode) { if (state.simpleMode) showStudyOptions = false }
    // Center the column and cap its width so wide PC windows do not stretch
    // cards edge-to-edge (the old layout left content biased to one side).
    Box(modifier, Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = PageGutter, vertical = PageGutter),
            Arrangement.spacedBy(12.dp),
        ) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(group.name, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${state.words.size}語・${StudyRound.label(state.currentRound)}",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = { showGroupEdit = true }, colors = neutralTextButtonColors()) { Text("編集") }
                TextButton(onClick = { showSettings = true }, colors = neutralTextButtonColors()) { Text("設定") }
            }
            if (state.simpleMode) {
                SimpleProgressCard(state)
                OutlinedButton(
                    onClick = { showStudyOptions = !showStudyOptions },
                    modifier = Modifier.fillMaxWidth().heightIn(min = ControlHeight),
                    colors = neutralOutlinedButtonColors(),
                ) { Text(if (showStudyOptions) "出題設定を閉じる" else "出題設定を開く") }
                if (showStudyOptions) StudyOptions(state)
            } else {
                ProgressCard(state)
                StudyOptions(state)
            }
            Button(
                onClick = state::startStudy,
                modifier = Modifier.fillMaxWidth().heightIn(min = PrimaryControlHeight),
                enabled = state.words.isNotEmpty(),
                shape = MaterialTheme.shapes.medium,
            ) { Text("学習を始める", fontWeight = FontWeight.Bold, fontSize = 16.sp) }
            ActionGrid(
                actions = listOf<Pair<String, () -> Unit>>(
                    "単語一覧・編集" to state::showWords,
                    "単語帳を連結" to { showCombine = true; Unit },
                    "CSV保存" to { state.exportCsv(false) },
                    "共有" to { state.exportCsv(true) },
                    "学習記録ZIP保存" to state::exportStudyArchive,
                    "学習記録ZIP読込" to state::importStudyArchive,
                    "進捗リセット" to { showReset = true; Unit },
                ),
                destructiveLabel = "単語帳を削除",
                onDestructive = { showDelete = true; Unit },
            )
            StorageCard(state)
            ExternalWebsiteFooter()
        }
    }
    if (showSettings) SettingsDialog(state) { showSettings = false }
    if (showGroupEdit) GroupEditDialog(state, group) { showGroupEdit = false }
    if (showDelete) ConfirmDialog("単語帳を削除", "「${group.name}」と学習記録を削除します。この操作は元に戻せません。", {
        showDelete = false; state.deleteSelectedGroup()
    }) { showDelete = false }
    if (showReset) ConfirmDialog("学習記録をリセット", "この単語帳の正誤・周回記録を0に戻します。", {
        showReset = false; state.resetProgress()
    }) { showReset = false }
    if (showCombine) CombineDialog(state) { showCombine = false }
}

@Composable
private fun ActionGrid(
    actions: List<Pair<String, () -> Unit>>,
    destructiveLabel: String,
    onDestructive: () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = if (maxWidth >= 560.dp) 3 else 2
        val all = actions + (destructiveLabel to onDestructive)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            all.chunked(columns).forEach { row ->
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                    row.forEach { (label, action) ->
                        val destructive = label == destructiveLabel
                        OutlinedButton(
                            onClick = action,
                            modifier = Modifier.weight(1f).heightIn(min = ControlHeight),
                            colors = if (destructive) {
                                ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                            } else {
                                neutralOutlinedButtonColors()
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        ) {
                            Text(label, fontSize = 13.sp, textAlign = TextAlign.Center, maxLines = 2)
                        }
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun ExternalWebsiteFooter() {
    // Stay in the dashboard's scroll flow; never cover the study controls.
    Column(Modifier.fillMaxWidth().padding(top = 4.dp), Arrangement.spacedBy(2.dp), Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            TextButton(
                onClick = { openExternalWebsite("https://yukiorita.pages.dev/") },
                modifier = Modifier.weight(1f).heightIn(min = ControlHeight),
                colors = neutralTextButtonColors(),
            ) { Text("開発者サイトを開く", fontSize = 13.sp, textAlign = TextAlign.Center) }
            TextButton(
                onClick = { openExternalWebsite("https://yukiorita.pages.dev/projects/tango-pro/") },
                modifier = Modifier.weight(1f).heightIn(min = ControlHeight),
                colors = neutralTextButtonColors(),
            ) { Text("Tango pro ホームページを開く", fontSize = 13.sp, textAlign = TextAlign.Center) }
        }
        Text("新しいタブで開きます", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

@Composable
private fun ProgressCard(state: WebAppState) {
    val total = state.words.size.coerceAtLeast(1)
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(CardPadding), Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Text("学習状況", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text("${state.learned * 100 / total}%", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
            }
            LinearProgressIndicator(
                progress = { state.learned.toFloat() / total },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                color = MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
            Row(Modifier.fillMaxWidth()) {
                Stat("学習済", state.learned, MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                Stat("うろ覚え", state.vague, MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
                Stat("復習", state.review, MaterialTheme.colorScheme.error, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SimpleProgressCard(state: WebAppState) {
    val total = state.words.size.coerceAtLeast(1)
    val studied = state.words.count { it.studyCount > 0 }
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(CardPadding), Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Text("学習進捗", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text("${studied * 100 / total}%", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
            }
            LinearProgressIndicator(
                progress = { studied.toFloat() / total },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                color = MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
            Text("$studied / ${state.words.size}語を学習", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Stat(label: String, count: Int, color: Color, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(count.toString(), fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, color = color)
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun StudyOptions(state: WebAppState) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(CardPadding), Arrangement.spacedBy(10.dp)) {
            Text("出題設定", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            SectionLabel("回答方法")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(state.multipleChoice, { state.setMultipleChoice(true) }, { Text("4択") }, colors = chipColors())
                FilterChip(!state.multipleChoice, { state.setMultipleChoice(false) }, { Text("タイピング") }, colors = chipColors())
            }
            SectionLabel("出題方向")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(state.directionForward, { state.setDirection(true) }, { Text("対象言語 → 日本語") }, enabled = state.multipleChoice, colors = chipColors())
                FilterChip(!state.directionForward, { state.setDirection(false) }, { Text("日本語 → 対象言語") }, colors = chipColors())
            }
            DropdownSelector(
                label = "出題条件",
                selected = StudyFilterMode.options.first { it.id == state.filterMode }.label,
                options = StudyFilterMode.options.map { it.id to it.label },
                onSelect = state::setFilter,
            )
            DropdownSelector("タグ", state.selectedTag, state.tags.map { it to it }, state::setTag)
            SectionLabel("問題数")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5, 10, 20, 50, 100_000).forEach { count ->
                    FilterChip(state.quizCount == count, { state.setQuizCount(count) }, { Text(if (count == 100_000) "すべて" else "$count") }, colors = chipColors())
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = state.useRange,
                    onCheckedChange = state::setUseRange,
                    modifier = Modifier.semantics { contentDescription = "出題範囲を指定" },
                )
                Text("出題範囲を指定", fontSize = 14.sp)
            }
            if (state.useRange) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(state.rangeStart, state::setRangeStart, Modifier.weight(1f).semantics { contentDescription = "出題範囲の開始" }, label = { Text("開始") }, singleLine = true)
                    OutlinedTextField(state.rangeEnd, state::setRangeEnd, Modifier.weight(1f).semantics { contentDescription = "出題範囲の終了" }, label = { Text("終了（空欄=末尾）") }, singleLine = true)
                }
            }
        }
    }
}

@Composable
private fun DropdownSelector(label: String, selected: String, options: List<Pair<String, String>>, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SectionLabel(label)
        Box {
            OutlinedButton(
                onClick = { expanded = true },
                modifier = Modifier.fillMaxWidth().heightIn(min = ControlHeight).semantics { contentDescription = "$label: $selected" },
                colors = neutralOutlinedButtonColors(),
            ) {
                Text(selected, Modifier.weight(1f), textAlign = TextAlign.Start, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("▼", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            DropdownMenu(expanded, { expanded = false }, modifier = Modifier.widthIn(min = 240.dp)) {
                options.forEach { (id, text) -> DropdownMenuItem({ Text(text) }, { onSelect(id); expanded = false }) }
            }
        }
    }
}

@Composable
private fun StorageCard(state: WebAppState) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(CardPadding), Arrangement.spacedBy(3.dp)) {
            Text("保存先: この端末のブラウザ (SQLite / OPFS)", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Text(
                when (state.persistentStorage) {
                    true -> "永続ストレージが許可されています。"
                    false -> "ブラウザの容量整理で削除される可能性があります。大切な単語帳はCSVでも保存してください。"
                    null -> "保存状態を確認しています。"
                },
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SettingsDialog(state: WebAppState, dismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = dismiss,
        confirmButton = { TextButton(onClick = dismiss, colors = neutralTextButtonColors()) { Text("閉じる") } },
        title = { Text("表示・音声設定") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(10.dp)) {
                Text("テーマ", fontSize = 14.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        ThemeMode.SYSTEM to "システム",
                        ThemeMode.LIGHT to "ライト",
                        ThemeMode.DARK to "ダーク",
                    ).forEach { (mode, label) ->
                        FilterChip(
                            selected = state.themeMode == mode,
                            onClick = { state.setThemeMode(mode) },
                            label = { Text(label) },
                            colors = chipColors(),
                        )
                    }
                }
                SettingSwitch("シンプルモード", state.simpleMode, state::setSimpleMode)
                SettingSwitch("問題画面を均等配置", state.evenStudyLayout, state::setEvenStudyLayout)
                SettingSwitch("問題を読み上げる", state.ttsEnabled, state::setTtsEnabled)
                Text("問題文字サイズ ${(state.textScale * 100).toInt()}%", fontSize = 14.sp)
                Slider(state.textScale, state::setTextScale, Modifier.semantics { contentDescription = "問題文字サイズ" }, valueRange = 0.8f..1.4f, steps = 2)
                Text("読み上げ音量 ${(state.ttsVolume * 100).toInt()}%", fontSize = 14.sp)
                Slider(state.ttsVolume.toFloat(), { state.setTtsVolume(it.toDouble()) }, Modifier.semantics { contentDescription = "読み上げ音量" })
                Text("効果音量 ${(state.soundVolume * 100).toInt()}%", fontSize = 14.sp)
                Slider(state.soundVolume.toFloat(), { state.setSoundVolume(it.toDouble()) }, Modifier.semantics { contentDescription = "効果音量" })
            }
        },
    )
}

@Composable
private fun CsvImportDialog(state: WebAppState, pending: PendingCsvImport) {
    var name by remember(pending) { mutableStateOf(pending.suggestedName) }
    var language by remember(pending) { mutableStateOf("en") }
    AlertDialog(
        onDismissRequest = state::cancelCsvImport,
        confirmButton = {
            TextButton(onClick = { state.confirmCsvImport(name, language) }, enabled = name.isNotBlank(), colors = neutralTextButtonColors()) { Text("追加") }
        },
        dismissButton = { TextButton(onClick = state::cancelCsvImport, colors = neutralTextButtonColors()) { Text("キャンセル") } },
        title = { Text("CSV単語帳を追加") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(name, { name = it.take(200) }, Modifier.fillMaxWidth().semantics { contentDescription = "単語帳名" }, label = { Text("単語帳名") }, singleLine = true)
                DropdownSelector("読み上げ言語", StudyLanguage.fromCode(language).displayName, StudyLanguage.supported.map { it.code to it.displayName }) { language = it }
            }
        },
    )
}

@Composable
private fun CombineDialog(state: WebAppState, dismiss: () -> Unit) {
    var selected by remember { mutableStateOf(setOfNotNull(state.selectedGroup?.id)) }
    var name by remember { mutableStateOf("連結単語帳") }
    var language by remember { mutableStateOf(state.selectedGroup?.language ?: "en") }
    AlertDialog(
        onDismissRequest = dismiss,
        confirmButton = {
            TextButton(onClick = { state.combineGroups(selected.toList(), name, language); dismiss() }, enabled = selected.size >= 2 && name.isNotBlank(), colors = neutralTextButtonColors()) { Text("連結") }
        },
        dismissButton = { TextButton(onClick = dismiss, colors = neutralTextButtonColors()) { Text("キャンセル") } },
        title = { Text("単語帳を連結") },
        text = {
            Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()), Arrangement.spacedBy(6.dp)) {
                Text("連結する単語帳を2冊以上選択してください。", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                state.groups.forEach { group ->
                    Row(Modifier.fillMaxWidth().clickable {
                        selected = if (group.id in selected) selected - group.id else selected + group.id
                    }, verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = group.id in selected,
                            onCheckedChange = { checked -> selected = if (checked) selected + group.id else selected - group.id },
                            modifier = Modifier.semantics { contentDescription = "${group.name}を選択" },
                        )
                        Text(group.name, Modifier.weight(1f), fontSize = 14.sp)
                    }
                }
                OutlinedTextField(name, { name = it.take(200) }, Modifier.fillMaxWidth().semantics { contentDescription = "新しい単語帳名" }, label = { Text("新しい単語帳名") }, singleLine = true)
                DropdownSelector("読み上げ言語", StudyLanguage.fromCode(language).displayName, StudyLanguage.supported.map { it.code to it.displayName }) { language = it }
            }
        },
    )
}

@Composable
private fun SettingSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Text(label, fontSize = 14.sp)
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            modifier = Modifier.semantics {
                contentDescription = label
                stateDescription = if (checked) "オン" else "オフ"
            },
        )
    }
}

@Composable
private fun GroupEditDialog(state: WebAppState, group: StudyGroupRecord, dismiss: () -> Unit) {
    var name by remember(group.id) { mutableStateOf(group.name) }
    var language by remember(group.id) { mutableStateOf(group.language) }
    AlertDialog(
        onDismissRequest = dismiss,
        confirmButton = { TextButton(onClick = { state.renameGroup(name, language); dismiss() }, enabled = name.isNotBlank(), colors = neutralTextButtonColors()) { Text("保存") } },
        dismissButton = { TextButton(onClick = dismiss, colors = neutralTextButtonColors()) { Text("キャンセル") } },
        title = { Text("単語帳を編集") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(name, { name = it.take(200) }, Modifier.fillMaxWidth().semantics { contentDescription = "単語帳名" }, label = { Text("単語帳名") }, singleLine = true)
                DropdownSelector("読み上げ言語", StudyLanguage.fromCode(language).displayName, StudyLanguage.supported.map { it.code to it.displayName }) { language = it }
            }
        },
    )
}

@Composable
private fun ConfirmDialog(title: String, message: String, confirm: () -> Unit, dismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = dismiss,
        confirmButton = { TextButton(onClick = confirm, colors = neutralTextButtonColors()) { Text("実行", color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = dismiss, colors = neutralTextButtonColors()) { Text("キャンセル") } },
        title = { Text(title) },
        text = { Text(message) },
    )
}

@Composable
private fun WordEditor(state: WebAppState) {
    var editing by remember { mutableStateOf<WordRecord?>(null) }
    Box(Modifier.fillMaxSize(), Alignment.TopCenter) {
        Column(Modifier.widthIn(max = WordsMaxWidth).fillMaxWidth().fillMaxHeight()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = PageGutter, vertical = 12.dp),
                Arrangement.spacedBy(10.dp),
                Alignment.CenterVertically,
            ) {
                OutlinedButton(onClick = state::showDashboard, colors = neutralOutlinedButtonColors()) { Text("← 戻る") }
                Column(Modifier.weight(1f)) {
                    Text(state.selectedGroup?.name.orEmpty(), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${state.words.size}語", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                OutlinedButton(onClick = { state.exportCsv(false) }, colors = neutralOutlinedButtonColors()) { Text("CSV保存") }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = PageGutter, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(state.words, key = { it.id }) { word ->
                    OutlinedCard(Modifier.fillMaxWidth().clickable { editing = word }) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp),
                            Arrangement.spacedBy(12.dp),
                            Alignment.CenterVertically,
                        ) {
                            Text(word.term, Modifier.weight(1f), fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            Text(word.meaning, Modifier.weight(1f), fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (word.tag.isNotBlank()) {
                                Text(
                                    word.tag,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                            Text("編集", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
    editing?.let { word -> WordEditDialog(word, { editing = null }) { updated -> state.updateWord(updated); editing = null } }
}

@Composable
private fun WordEditDialog(word: WordRecord, dismiss: () -> Unit, save: (WordRecord) -> Unit) {
    var term by remember(word.id) { mutableStateOf(word.term) }
    var meaning by remember(word.id) { mutableStateOf(word.meaning) }
    var tag by remember(word.id) { mutableStateOf(word.tag) }
    var pronunciation by remember(word.id) { mutableStateOf(word.pronunciation) }
    AlertDialog(
        onDismissRequest = dismiss,
        confirmButton = { TextButton(onClick = { save(word.copy(term = term.trim(), meaning = meaning.trim(), tag = tag.trim(), pronunciation = pronunciation.trim())) }, enabled = term.isNotBlank() && meaning.isNotBlank(), colors = neutralTextButtonColors()) { Text("保存") } },
        dismissButton = { TextButton(onClick = dismiss, colors = neutralTextButtonColors()) { Text("キャンセル") } },
        title = { Text("単語を編集") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(9.dp)) {
                OutlinedTextField(term, { term = it }, Modifier.fillMaxWidth().semantics { contentDescription = "対象言語" }, label = { Text("対象言語") })
                OutlinedTextField(meaning, { meaning = it }, Modifier.fillMaxWidth().semantics { contentDescription = "日本語" }, label = { Text("日本語") })
                OutlinedTextField(tag, { tag = it }, Modifier.fillMaxWidth().semantics { contentDescription = "タグ" }, label = { Text("タグ") })
                OutlinedTextField(pronunciation, { pronunciation = it }, Modifier.fillMaxWidth().semantics { contentDescription = "発音" }, label = { Text("発音") })
            }
        },
    )
}

@Composable
private fun StudyScreen(state: WebAppState) {
    val question = state.questions.getOrNull(state.currentIndex) ?: return
    var typed by remember(state.currentIndex) { mutableStateOf("") }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val phone = maxWidth < 600.dp
        val wide = maxWidth >= 900.dp && maxWidth > maxHeight
        val edgePadding = if (phone) PageGutterCompact else PageGutter
        Box(Modifier.fillMaxSize(), Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = if (wide) StudyWideMaxWidth else StudyMaxWidth)
                    .fillMaxWidth().fillMaxHeight()
                    .padding(horizontal = edgePadding, vertical = 16.dp),
                Arrangement.spacedBy(10.dp),
            ) {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Text("${state.currentIndex + 1} / ${state.questions.size}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("正解 ${state.score}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.secondary)
                    TextButton(onClick = state::stopStudy, colors = neutralTextButtonColors()) {
                        Text("中断", color = MaterialTheme.colorScheme.error)
                    }
                }
                LinearProgressIndicator(
                    progress = { (state.currentIndex + 1f) / state.questions.size },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                    color = MaterialTheme.colorScheme.secondary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                )
                if (wide) {
                    Row(Modifier.weight(1f).fillMaxWidth(), Arrangement.spacedBy(14.dp)) {
                        QuestionCard(
                            state,
                            question.questionText,
                            question.word.tag,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                        Column(
                            Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            AnswerArea(state, typed, { typed = it }, twoColumns = true)
                            if (state.checked) NextQuestionButton(state)
                        }
                    }
                } else {
                    // The question card sizes to its content (heightIn minimum,
                    // never a fixed fraction of the window), so long words wrap
                    // instead of being squashed or clipped. The whole area
                    // scrolls; only the "next" button stays pinned.
                    Column(
                        Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                        verticalArrangement = if (!phone && state.evenStudyLayout) {
                            Arrangement.SpaceEvenly
                        } else {
                            Arrangement.spacedBy(10.dp)
                        },
                    ) {
                        QuestionCard(
                            state,
                            question.questionText,
                            question.word.tag,
                            compact = state.checked,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        AnswerArea(state, typed, { typed = it }, twoColumns = !phone)
                    }
                    if (state.checked) NextQuestionButton(state)
                }
            }
        }
    }
}

@Composable
private fun QuestionCard(
    state: WebAppState,
    text: String,
    tag: String,
    compact: Boolean = false,
    modifier: Modifier,
) {
    OutlinedCard(modifier.clickable { state.speakCurrent() }) {
        Column(
            Modifier.fillMaxWidth().heightIn(min = if (compact) 104.dp else 168.dp)
                .padding(horizontal = 20.dp, vertical = if (compact) 14.dp else 24.dp),
            Arrangement.Center,
            Alignment.CenterHorizontally,
        ) {
            if (tag.isNotBlank()) {
                Text(
                    tag,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                )
                Spacer(Modifier.height(10.dp))
            }
            Text(
                text,
                fontSize = ((if (compact) 28 else 34) * state.textScale).sp,
                lineHeight = ((if (compact) 36 else 44) * state.textScale).sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            Text("タップして読み上げ", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AnswerArea(
    state: WebAppState,
    typed: String,
    setTyped: (String) -> Unit,
    twoColumns: Boolean,
) {
    val question = state.questions[state.currentIndex]
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        if (question.isMultipleChoice) {
            if (twoColumns) {
                question.choices.chunked(2).forEach { choices ->
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                        choices.forEach { choice ->
                            AnswerChoice(state, choice, question.correctAnswer, modifier = Modifier.weight(1f))
                        }
                        if (choices.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            } else {
                question.choices.forEach { choice ->
                    AnswerChoice(state, choice, question.correctAnswer, modifier = Modifier.fillMaxWidth())
                }
            }
        } else if (!state.checked) {
            OutlinedTextField(
                typed,
                setTyped,
                Modifier.fillMaxWidth().semantics { contentDescription = "解答を入力" },
                label = { Text("解答を入力") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { state.submitAnswer(typed) }),
            )
            Button(
                { state.submitAnswer(typed) },
                Modifier.fillMaxWidth().heightIn(min = PrimaryControlHeight),
                enabled = typed.isNotBlank(),
                shape = MaterialTheme.shapes.medium,
            ) { Text("判定する", fontWeight = FontWeight.Bold) }
        }
        if (state.checked) {
            Card(
                Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(
                    containerColor = if (state.correct) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    },
                    contentColor = if (state.correct) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onErrorContainer
                    },
                ),
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    Arrangement.spacedBy(3.dp),
                    Alignment.CenterHorizontally,
                ) {
                    Text(
                        if (state.correct) "正解！" else "不正解",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (state.correct) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                    )
                    Text(
                        "あなたの回答: ${state.answer}",
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        "正解: ${question.correctAnswer}",
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun AnswerChoice(state: WebAppState, choice: String, correctAnswer: String, modifier: Modifier) {
    val containerColor = when {
        state.checked && choice == correctAnswer -> MaterialTheme.colorScheme.secondaryContainer
        state.checked && choice == state.answer && !state.correct -> MaterialTheme.colorScheme.errorContainer
        else -> MaterialTheme.colorScheme.surface
    }
    val contentColor = when {
        state.checked && choice == correctAnswer -> MaterialTheme.colorScheme.onSecondaryContainer
        state.checked && choice == state.answer && !state.correct -> MaterialTheme.colorScheme.onErrorContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    val shape = MaterialTheme.shapes.medium
    Box(
        modifier
            .heightIn(min = PrimaryControlHeight)
            .clip(shape)
            .background(containerColor)
            .border(
                1.dp,
                if (state.checked && (choice == correctAnswer || choice == state.answer)) {
                    contentColor.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
                shape,
            )
            .clickable(enabled = !state.checked) { state.submitAnswer(choice) }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            choice,
            fontSize = (15 * state.textScale).sp,
            lineHeight = (21 * state.textScale).sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            color = contentColor,
        )
    }
}

@Composable
private fun NextQuestionButton(state: WebAppState) {
    Button(
        state::nextQuestion,
        Modifier.fillMaxWidth().heightIn(min = PrimaryControlHeight),
        shape = MaterialTheme.shapes.medium,
    ) {
        Text("次へ →", fontWeight = FontWeight.Bold, fontSize = 15.sp)
    }
}

@Composable
private fun SummaryScreen(state: WebAppState) {
    Box(Modifier.fillMaxSize().padding(PageGutter), Alignment.Center) {
        OutlinedCard(Modifier.widthIn(max = DialogMaxWidth).fillMaxWidth()) {
            Column(Modifier.padding(24.dp), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
                Text("学習完了", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                Text("${state.score} / ${state.questions.size}", fontSize = 40.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    "正答率 ${state.score * 100 / state.questions.size.coerceAtLeast(1)}%",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(state::startStudy, Modifier.fillMaxWidth().heightIn(min = PrimaryControlHeight), shape = MaterialTheme.shapes.medium) {
                    Text("同じ条件でもう一度", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    state::showDashboard,
                    Modifier.fillMaxWidth().heightIn(min = ControlHeight),
                    colors = neutralOutlinedButtonColors(),
                ) { Text("ダッシュボードへ") }
            }
        }
    }
}
