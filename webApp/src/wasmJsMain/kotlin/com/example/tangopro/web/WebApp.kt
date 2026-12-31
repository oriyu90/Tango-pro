package com.example.tangopro.web

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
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
import com.example.tangopro.model.StudyGroupRecord
import com.example.tangopro.model.WordRecord
import com.example.tangopro.web.data.WebGroupStats
import kotlinx.coroutines.delay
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

// Shared size system for every screen, so text and controls keep the
// same proportion at any viewport (phone, PC, Safari standalone):
//
// Type scale (sp, defined once in TangoTheme typography; screens pick
// a style, never a raw size, except the study question/choices whose
// size follows the user's question-text setting):
//   11 labelSmall   badges, tags, legends, hints
//   12 bodySmall    secondary text, notes, counts
//   14 bodyMedium   standard body text, settings labels
//   15 labelLarge   button / chip / field labels
//   16 bodyLarge    list primary text, card titles (titleMedium)
//   18 titleLarge   emphasized numbers
//   20 headlineSmall screen titles, dialog titles
//   22 headlineMedium brand ("Tango pro") everywhere
//   24 headlineLarge wordbook name, summary title
//   28/32/40 display setup brand line is 22; score is 40
// Line heights are 1.5x body, ~1.3x titles, set in the typography.
//
// Spacing scale (dp): 4 / 8 / 12 / 16 / 20 / 24 only.
//   PageGutter 20 (16 on compact study), CardPadding 16,
//   DialogPadding 24, section gap 12, item gap 8, tight gap 4.
//
// Control heights (dp): ChipHeight 40, ControlHeight 48 (every
// button's minimum, the tap floor), PrimaryControlHeight 52,
// list rows 52. Choice buttons never go below ControlHeight.
//
// Content widths (dp): Content/Study 720, Words 880, StudyWide
// 1040, Dialog 520. Breakpoints: rail layout >= 700 wide, action
// grid 3 columns >= 560 content, study phone < 600, study wide
// (side-by-side) >= 640 and landscape, compact height < 560 study /
// < 520 setup (scroll fallback thresholds, purpose-specific).
private val ContentMaxWidth = 720.dp
private val StudyMaxWidth = 720.dp
private val StudyWideMaxWidth = 1040.dp
private val WordsMaxWidth = 880.dp
private val DialogMaxWidth = 520.dp
private val PageGutter = 20.dp
private val PageGutterCompact = 16.dp
private val CardPadding = 16.dp
private val DialogPadding = 24.dp
private val ChipHeight = 40.dp
private val ControlHeight = 48.dp
private val PrimaryControlHeight = 52.dp
private val ListRowHeight = 52.dp

// Achievement tape colors (meaning only): learned green, vague yellow,
// still-wrong red, unstudied gray. Fixed hues stay legible on both themes.
private val TapeLearned = Color(0xFF22C55E)
private val TapeVague = Color(0xFFFACC15)
private val TapeWrong = Color(0xFFEF4444)
private val TapeUnstudied = Color(0xFF6B7280)

// Round badge colors: the icon itself changes color as rounds advance.
private fun roundBadgeColor(round: Int): Color = when {
    round <= 1 -> Color(0xFF52525B)
    round == 2 -> Color(0xFF2563EB)
    round == 3 -> Color(0xFF7C3AED)
    else -> Color(0xFFC026D3)
}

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
            // Keep notices clear of the pinned "next" button at the
            // bottom of the study screen: a notice must never cover
            // the only way forward after answering.
            snackbarHost = {
                SnackbarHost(snackbar, Modifier.padding(bottom = 72.dp))
            },
            containerColor = MaterialTheme.colorScheme.background,
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding).safeContentPadding()) {
                when (state.screen) {
                    WebScreen.SETUP -> SetupScreen(state)
                    WebScreen.DASHBOARD -> Dashboard(state)
                    WebScreen.WORDS -> WordEditor(state)
                    WebScreen.MISTAKES -> MistakesScreen(state)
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
    val s = uiStrings(
        getSetting("uiLanguage")?.let(UiLanguage::fromCode)
            ?: UiLanguage.fromBrowserLanguages(browserLanguages()),
    )
    TangoTheme(darkTheme = prefersDarkTheme()) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(PageGutter), Alignment.Center) {
            OutlinedCard(Modifier.widthIn(max = DialogMaxWidth).fillMaxWidth()) {
                Column(
                    Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState())
                        .padding(DialogPadding),
                    Arrangement.spacedBy(12.dp),
                    Alignment.CenterHorizontally,
                ) {
                    Text(s.lockedTitle, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                    Text(
                        s.lockedMessage,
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
    // One type scale for the whole app (see the size-system comment
    // above the layout tokens). Material defaults are not used:
    // they made unstyled text 16sp while neighbouring explicit text
    // was 12-15sp, so the standard size never matched the controls.
    fun style(size: Int, lineHeight: Int, weight: FontWeight = FontWeight.Normal) =
        androidx.compose.ui.text.TextStyle(
            fontFamily = fontFamily,
            fontSize = size.sp,
            lineHeight = lineHeight.sp,
            fontWeight = weight,
        )
    val typography = androidx.compose.material3.Typography(
        displayLarge = style(40, 48, FontWeight.ExtraBold),
        displayMedium = style(32, 40, FontWeight.ExtraBold),
        displaySmall = style(28, 36, FontWeight.ExtraBold),
        headlineLarge = style(24, 32, FontWeight.ExtraBold),
        headlineMedium = style(22, 30, FontWeight.ExtraBold),
        headlineSmall = style(20, 28, FontWeight.Bold),
        titleLarge = style(18, 26, FontWeight.Bold),
        titleMedium = style(16, 24, FontWeight.Bold),
        titleSmall = style(14, 20, FontWeight.SemiBold),
        bodyLarge = style(16, 24),
        bodyMedium = style(14, 21),
        bodySmall = style(12, 18),
        labelLarge = style(15, 20, FontWeight.Medium),
        labelMedium = style(12, 16, FontWeight.SemiBold),
        labelSmall = style(11, 16, FontWeight.Medium),
    )
        MaterialTheme(colorScheme = colors, typography = typography, shapes = TangoShapes, content = content)
    }
}

@Composable
private fun BusyOverlay(label: String) {
    Box(
        Modifier.fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.42f))
            // Consume every pointer change (tap, drag, scroll) so the
            // screen underneath cannot be operated while work is in
            // progress (double execution guard).
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent().changes.forEach { it.consume() }
                    }
                }
            },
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

// Setup: choose which standard wordbooks to add, and/or add your own
// from CSV / study archive. Shown on first run and once when new
// standard books are added for existing users. From Settings the
// same screen is the management page: checked = shown on the
// dashboard, so an imported book can be unchecked to hide it (its
// history is kept) and checked again to show it. User-created
// books are never modified by this screen.
@Composable
private fun SetupScreen(state: WebAppState) {
    val s = state.strings
    val presentNames = state.groups.map { it.name }.toSet()
    // Legacy (superseded) books are shown only to users who
    // already have them; new users never see them here.
    val catalog = com.example.tangopro.domain.BundledGroupCatalog.all.filter {
        !it.isLegacy || it.id in state.setupAddedIds || it.id in state.setupNameConflictIds
    }
    // Row check state. In management the selection set itself is the
    // visible set; in setup, imported books are locked to their
    // current visibility and only pending books are selectable.
    fun isChecked(spec: com.example.tangopro.domain.BundledGroupSpec): Boolean {
        val alreadyAdded = spec.id in state.setupAddedIds
        val nameConflict = !alreadyAdded && spec.isPresentIn(presentNames)
        return when {
            // Legacy exact-old-name book: toggleable show/hide choice.
            nameConflict && spec.isLegacy -> spec.id in state.setupSelectedIds
            nameConflict -> false
            state.setupFromSettings -> spec.id in state.setupSelectedIds
            // Legacy books stay toggleable in the update setup:
            // unchecking hides the old book.
            alreadyAdded && spec.isLegacy -> spec.id in state.setupSelectedIds
            alreadyAdded -> spec.id !in state.setupHiddenIds
            else -> spec.id in state.setupSelectedIds
        }
    }
    // Language tabs: fixed order for known languages, then any others
    // in catalog order. Selection lives in state, so switching tabs
    // keeps every check. Start on the first language that has a
    // pre-checked (pending) book, e.g. a newly added French set.
    val languages = (listOf("en", "zh", "fr", "pt") + catalog.map { it.language })
        .distinct()
        .filter { language -> catalog.any { it.language == language } }
    var selectedTab by remember {
        mutableStateOf<String?>(
            languages.firstOrNull { language ->
                catalog.any { it.language == language && it.id in state.setupSelectedIds }
            } ?: languages.firstOrNull(),
        )
    }
    val visibleCatalog = catalog.filter { selectedTab == null || it.language == selectedTab }
    BoxWithConstraints(Modifier.fillMaxSize()) {
      val compactHeight = maxHeight < 520.dp
      Box(Modifier.fillMaxSize(), Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth().fillMaxHeight()
                .then(if (compactHeight) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .padding(horizontal = PageGutter, vertical = PageGutter),
            Arrangement.spacedBy(12.dp),
        ) {
            Column(
                // Short windows: the outer column scrolls as a whole, so
                // the inner list must not nest a second vertical scroll.
                if (compactHeight) Modifier
                else Modifier.weight(1f).verticalScroll(rememberScrollState()),
                Arrangement.spacedBy(12.dp),
            ) {
                Text("Tango pro", style = MaterialTheme.typography.headlineMedium)
                Text(if (state.setupFromSettings) s.manageBundledWordbooks else s.setupTitle, style = MaterialTheme.typography.headlineSmall)
                Text(
                    when {
                        state.setupFromSettings -> s.setupManageWelcome
                        state.setupIsReturning -> s.setupUpdateWelcome
                        else -> s.setupWelcome
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(CardPadding), Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(s.setupBundledTitle, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    if (state.setupFromSettings) s.setupManageNote else s.setupBundledNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                s.setupSelectedCount(
                                    catalog.count { isChecked(it) },
                                    catalog.size,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(
                                selected = selectedTab == null,
                                onClick = { selectedTab = null },
                                modifier = Modifier.heightIn(min = ChipHeight),
                                label = { Text(s.setupAllLanguages) },
                                colors = chipColors(),
                            )
                            languages.forEach { language ->
                                val inLanguage = catalog.filter { it.language == language }
                                val chosen = inLanguage.count { isChecked(it) }
                                FilterChip(
                                    selected = selectedTab == language,
                                    onClick = { selectedTab = language },
                                    modifier = Modifier.heightIn(min = ChipHeight),
                                    label = {
                                        Text(
                                            "${UiLanguage.entries.firstOrNull { it.code == language }?.nativeName ?: language.uppercase()} $chosen/${inLanguage.size}",
                                        )
                                    },
                                    colors = chipColors(),
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(
                                onClick = { state.selectAllSetup(selectedTab) },
                                modifier = Modifier.heightIn(min = ControlHeight),
                                colors = neutralTextButtonColors(),
                            ) {
                                Text(s.setupSelectAll)
                            }
                            TextButton(
                                onClick = { state.selectNoneSetup(selectedTab) },
                                modifier = Modifier.heightIn(min = ControlHeight),
                                colors = neutralTextButtonColors(),
                            ) {
                                Text(s.setupSelectNone)
                            }
                        }
                        visibleCatalog.forEach { spec ->
                            val alreadyAdded = spec.id in state.setupAddedIds
                            // A same-name user book wins: show it as a
                            // name conflict and never replace or hide it.
                            val nameConflict = !alreadyAdded && spec.isPresentIn(presentNames)
                            // Management: imported books can be unchecked
                            // to hide them. Setup: imported books stay
                            // locked to their current visibility.
                            val locked = (nameConflict && !spec.isLegacy) ||
                                (!state.setupFromSettings && alreadyAdded && !spec.isLegacy)
                            val checked = isChecked(spec)
                            Row(
                                Modifier.fillMaxWidth()
                                    .heightIn(min = ListRowHeight)
                                    .clip(MaterialTheme.shapes.small)
                                    .toggleable(
                                        value = checked,
                                        enabled = !locked,
                                        role = Role.Checkbox,
                                    ) { value ->
                                        state.toggleSetupSelection(spec.id, value)
                                    }
                                    .padding(horizontal = 4.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = checked,
                                    // The row owns the toggle; a second
                                    // nested target double-toggles on touch.
                                    onCheckedChange = null,
                                    modifier = Modifier.semantics {
                                        contentDescription = s.selectGroup(spec.displayName)
                                    },
                                )
                                Box(
                                    Modifier.clip(RoundedCornerShape(8.dp))
                                        .background(roundBadgeColor(1))
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                ) {
                                    Text(
                                        spec.language.uppercase().take(2),
                                        fontWeight = FontWeight.ExtraBold,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(spec.displayName, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                                val rowLabel = when {
                                    nameConflict && !spec.isLegacy -> s.setupNameInUse
                                    (alreadyAdded || nameConflict) && !checked -> s.setupHidden
                                    locked && alreadyAdded -> s.setupAlreadyAdded
                                    else -> null
                                }
                                if (rowLabel != null) {
                                    Text(
                                        rowLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(CardPadding), Arrangement.spacedBy(8.dp)) {
                        Text(s.setupOwnTitle, style = MaterialTheme.typography.titleMedium)
                        Text(
                            s.setupOwnNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        val ownAddedCount = state.groups.count { group -> catalog.none { spec -> group.name in spec.allNames } }
                        if (ownAddedCount > 0) {
                            Text(s.setupOwnAdded(ownAddedCount), style = MaterialTheme.typography.bodyMedium)
                        }
                        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = state::importCsv,
                                modifier = Modifier.weight(1f).heightIn(min = ControlHeight),
                                colors = neutralOutlinedButtonColors(),
                            ) { Text(s.addFromCsv, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center) }
                            OutlinedButton(
                                onClick = state::importStudyArchive,
                                modifier = Modifier.weight(1f).heightIn(min = ControlHeight),
                                colors = neutralOutlinedButtonColors(),
                            ) { Text(s.loadArchive, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center) }
                        }
                    }
                }
            }
            Button(
                onClick = state::completeSetup,
                modifier = Modifier.fillMaxWidth().heightIn(min = PrimaryControlHeight),
                shape = MaterialTheme.shapes.medium,
            ) {
                Text(
                    if (state.setupFromSettings) s.setupApply else s.setupStart,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            TextButton(
                onClick = if (state.setupFromSettings) {
                    state::closeSetupFromSettings
                } else {
                    state::skipSetup
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = ControlHeight),
                colors = neutralTextButtonColors(),
            ) { Text(if (state.setupFromSettings) s.setupBack else s.setupSkip) }
        }
      }
    }
}

@Composable
private fun Dashboard(state: WebAppState) {
    val s = state.strings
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
                        Text("Tango pro", style = MaterialTheme.typography.headlineMedium)
                        OutlinedButton(
                            onClick = { showGroups = !showGroups },
                            modifier = Modifier.heightIn(min = ControlHeight),
                            colors = neutralOutlinedButtonColors(),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        ) { Text(if (showGroups) s.close else s.wordbooks) }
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
    val s = state.strings
    Column(
        modifier
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = PageGutter, vertical = PageGutter),
    ) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            if (showTitle) {
                Column {
                    Text("Tango pro", style = MaterialTheme.typography.headlineMedium)
                    Text(s.tagline, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                Text(s.wordbooks, style = MaterialTheme.typography.titleMedium)
            }
            TextButton(
                onClick = state::importCsv,
                modifier = Modifier.heightIn(min = ControlHeight),
                colors = neutralTextButtonColors(),
            ) { Text(s.addCsv) }
        }
        Spacer(Modifier.height(12.dp))
        // weight(1f) bounds the list so it scrolls inside the rail instead of
        // pushing the header off-screen or disabling scroll on short windows.
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 4.dp),
        ) {
            items(state.visibleGroups, key = { it.id }) { group ->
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
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                ) {
                    val round = state.rounds[group.id] ?: 1
                    Column(Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                            // Language badge whose color advances with the round:
                            // 1 gray, 2 blue, 3 purple, 4+ magenta.
                            Box(
                                Modifier.clip(RoundedCornerShape(8.dp))
                                    .background(roundBadgeColor(round))
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    group.language.uppercase().take(2),
                                    fontWeight = FontWeight.ExtraBold,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    group.name,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                                Text(
                                    s.roundLabel(round),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        AchievementTape(state.groupStats[group.id], s)
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        // Tape + round-color legend so the sidebar encoding is readable.
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            LegendDot(TapeLearned, s.learned)
            LegendDot(TapeVague, s.vague)
            LegendDot(TapeWrong, s.wrong)
            LegendDot(TapeUnstudied, s.unstudied)
        }
        Spacer(Modifier.height(4.dp))
        Text(s.legendRoundColors, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(8.dp).clip(RoundedCornerShape(2.dp)).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// Achievement tape under each wordbook button: learned / vague /
// still-wrong / unstudied shares as one segmented bar.
@Composable
private fun AchievementTape(stats: WebGroupStats?, s: UiStrings) {
    val total = stats?.total ?: 0
    Row(
        Modifier.fillMaxWidth().height(6.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(TapeUnstudied)
            .semantics {
                contentDescription = s.progressDescription(
                    stats?.learned ?: 0, stats?.vague ?: 0, stats?.wrong ?: 0, stats?.unstudied ?: 0,
                )
            },
    ) {
        if (stats != null && total > 0) {
            listOf(
                stats.learned to TapeLearned,
                stats.vague to TapeVague,
                stats.wrong to TapeWrong,
                stats.unstudied to TapeUnstudied,
            ).forEach { (count, color) ->
                if (count > 0) {
                    Box(Modifier.weight(count.toFloat()).fillMaxHeight().background(color))
                }
            }
        }
    }
}

@Composable
private fun DashboardContent(state: WebAppState, modifier: Modifier = Modifier) {
    val s = state.strings
    val group = state.selectedGroup
    if (group == null) {
        // No visible wordbooks (none yet, or all standard books
        // hidden): the management screen is the way back.
        Box(modifier.padding(DialogPadding), Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(s.noWordbooks, style = MaterialTheme.typography.headlineSmall)
                Button(onClick = state::importCsv, modifier = Modifier.heightIn(min = ControlHeight)) { Text(s.addFromCsv) }
                OutlinedButton(
                    onClick = state::openSetupFromSettings,
                    modifier = Modifier.heightIn(min = ControlHeight),
                    colors = neutralOutlinedButtonColors(),
                ) { Text(s.manageBundledWordbooks) }
                LaunchedEffect(Unit) { state.refreshInstallState() }
                Text(s.installTitle, style = MaterialTheme.typography.bodyMedium)
                when (state.installState) {
                    "installed" -> Text(
                        s.installInstalled,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    "prompt", "install-api" -> OutlinedButton(
                        onClick = { state.installApp() },
                        modifier = Modifier.fillMaxWidth().heightIn(min = ControlHeight),
                        colors = neutralOutlinedButtonColors(),
                    ) { Text(s.installButton) }
                    else -> Text(
                        s.installHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedButton(
                    onClick = state::importStudyArchive,
                    modifier = Modifier.heightIn(min = ControlHeight),
                    colors = neutralOutlinedButtonColors(),
                ) { Text(s.loadArchive) }
            }
        }
        return
    }
    var showSettings by remember { mutableStateOf(false) }
    var showGroupEdit by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var showReset by remember { mutableStateOf(false) }
    var showCombine by remember { mutableStateOf(false) }
    // Simple display is always applied on Web: study options start closed.
    var showStudyOptions by remember(group.id) { mutableStateOf(false) }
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
                    Text(group.name, style = MaterialTheme.typography.headlineLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${s.wordsCount(state.words.size)}・${s.roundLabel(state.currentRound)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(
                    onClick = { showGroupEdit = true },
                    modifier = Modifier.heightIn(min = ControlHeight),
                    colors = neutralTextButtonColors(),
                ) { Text(s.edit) }
                TextButton(
                    onClick = { showSettings = true },
                    modifier = Modifier.heightIn(min = ControlHeight),
                    colors = neutralTextButtonColors(),
                ) { Text(s.settings) }
            }
            SimpleProgressCard(state)
            OutlinedButton(
                onClick = { showStudyOptions = !showStudyOptions },
                modifier = Modifier.fillMaxWidth().heightIn(min = ControlHeight),
                colors = neutralOutlinedButtonColors(),
            ) { Text(if (showStudyOptions) s.closeStudyOptions else s.openStudyOptions) }
            if (showStudyOptions) StudyOptions(state)
            Button(
                onClick = state::startStudy,
                modifier = Modifier.fillMaxWidth().heightIn(min = PrimaryControlHeight),
                enabled = state.words.isNotEmpty(),
                shape = MaterialTheme.shapes.medium,
            ) { Text(s.startStudy, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium) }
            ActionGrid(
                actions = listOf<Pair<String, () -> Unit>>(
                    s.wordListEdit to state::showWords,
                    s.recentMistakes to state::showMistakes,
                    s.combineWordbooks to { showCombine = true; Unit },
                    s.share to state::shareCsv,
                    s.saveArchive to state::exportStudyArchive,
                    s.loadArchive to state::importStudyArchive,
                    s.resetProgressAction to { showReset = true; Unit },
                ),
                destructiveLabel = s.deleteWordbook,
                onDestructive = { showDelete = true; Unit },
            )
            StorageCard(state)
            ExternalWebsiteFooter(state)
        }
    }
    if (showSettings) SettingsDialog(state) { showSettings = false }
    if (showGroupEdit) GroupEditDialog(state, group) { showGroupEdit = false }
    if (showDelete) ConfirmDialog(state, s.deleteTitle, s.deleteMessage(group.name), {
        showDelete = false; state.deleteSelectedGroup()
    }) { showDelete = false }
    if (showReset) ConfirmDialog(state, s.resetTitle, s.resetMessage, {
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
                            Text(label, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, maxLines = 2)
                        }
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun ExternalWebsiteFooter(state: WebAppState) {
    val s = state.strings
    // Stay in the dashboard's scroll flow; never cover the study controls.
    Column(Modifier.fillMaxWidth().padding(top = 4.dp), Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            TextButton(
                onClick = { openExternalWebsite("https://yukiorita.pages.dev/") },
                modifier = Modifier.weight(1f).heightIn(min = ControlHeight),
                colors = neutralTextButtonColors(),
            ) { Text(s.developerSite, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center) }
            TextButton(
                onClick = { openExternalWebsite("https://yukiorita.pages.dev/projects/tango-pro/") },
                modifier = Modifier.weight(1f).heightIn(min = ControlHeight),
                colors = neutralTextButtonColors(),
            ) { Text(s.homepage, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center) }
        }
        Text(s.opensNewTab, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

@Composable
private fun SimpleProgressCard(state: WebAppState) {
    val s = state.strings
    val total = state.words.size.coerceAtLeast(1)
    val studied = state.words.count { it.studyCount > 0 }
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(CardPadding), Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Text(s.studyProgress, style = MaterialTheme.typography.titleMedium)
                Text("${studied * 100 / total}%", style = MaterialTheme.typography.titleLarge)
            }
            LinearProgressIndicator(
                progress = { studied.toFloat() / total },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                color = MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
            Text(s.studiedOf(studied, state.words.size), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun StudyOptions(state: WebAppState) {
    val s = state.strings
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(CardPadding), Arrangement.spacedBy(12.dp)) {
            Text(s.studyOptionsTitle, style = MaterialTheme.typography.titleMedium)
            SectionLabel(s.answerMethod)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(state.multipleChoice, { state.setMultipleChoice(true) }, { Text(s.multipleChoice) }, modifier = Modifier.heightIn(min = ChipHeight), colors = chipColors())
                FilterChip(!state.multipleChoice, { state.setMultipleChoice(false) }, { Text(s.typing) }, modifier = Modifier.heightIn(min = ChipHeight), colors = chipColors())
            }
            SectionLabel(s.direction)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(state.directionForward, { state.setDirection(true) }, { Text(s.directionForward) }, modifier = Modifier.heightIn(min = ChipHeight), enabled = state.multipleChoice, colors = chipColors())
                FilterChip(!state.directionForward, { state.setDirection(false) }, { Text(s.directionReverse) }, modifier = Modifier.heightIn(min = ChipHeight), colors = chipColors())
            }
            DropdownSelector(
                label = s.filterLabel,
                selected = s.filterLabelFor(state.filterMode),
                options = StudyFilterMode.options.map { it.id to s.filterLabelFor(it.id) },
                onSelect = state::setFilter,
            )
            DropdownSelector(
                s.tagLabel,
                if (state.selectedTag == "すべて") s.all else state.selectedTag,
                state.tags.map { it to if (it == "すべて") s.all else it },
                state::setTag,
            )
            SectionLabel(s.questionCount)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5, 10, 20, 50, 100_000).forEach { count ->
                    FilterChip(state.quizCount == count, { state.setQuizCount(count) }, { Text(if (count == 100_000) s.allQuestions else "$count") }, modifier = Modifier.heightIn(min = ChipHeight), colors = chipColors())
                }
            }
            Row(
                Modifier.fillMaxWidth().heightIn(min = ListRowHeight)
                    .clip(MaterialTheme.shapes.small)
                    .toggleable(value = state.useRange, role = Role.Checkbox) {
                        state.setUseRange(it)
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = state.useRange,
                    onCheckedChange = null,
                    modifier = Modifier.semantics { contentDescription = s.useRange },
                )
                Text(s.useRange, style = MaterialTheme.typography.bodyMedium)
            }
            SectionLabel(s.timeLimit)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0, 5, 10, 15, 30, 60).forEach { limit ->
                    FilterChip(
                        state.timeLimitSeconds == limit,
                        { state.setTimeLimitSeconds(limit) },
                        { Text(if (limit == 0) s.noLimit else s.seconds(limit)) },
                        modifier = Modifier.heightIn(min = ChipHeight),
                        colors = chipColors(),
                    )
                }
            }
            if (state.useRange) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(state.rangeStart, state::setRangeStart, Modifier.weight(1f).semantics { contentDescription = s.rangeStart }, label = { Text(s.rangeStart) }, singleLine = true)
                    OutlinedTextField(state.rangeEnd, state::setRangeEnd, Modifier.weight(1f).semantics { contentDescription = s.rangeEnd }, label = { Text(s.rangeEnd) }, singleLine = true)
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
                Text("▼", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            DropdownMenu(
                expanded,
                { expanded = false },
                modifier = Modifier.widthIn(min = 200.dp, max = 320.dp),
            ) {
                options.forEach { (id, text) ->
                    DropdownMenuItem(
                        { Text(text) },
                        { onSelect(id); expanded = false },
                        modifier = Modifier.heightIn(min = ControlHeight),
                    )
                }
            }
        }
    }
}

private fun offlineStatusText(s: UiStrings, status: String?): String {
    if (status == null) return s.storageChecking
    val parts = status.split(":")
    val cached = parts.getOrNull(1)?.toIntOrNull() ?: 0
    val total = parts.getOrNull(2)?.toIntOrNull() ?: 0
    val usageMb = parts.getOrNull(3)?.toIntOrNull() ?: 0
    return when (parts.firstOrNull()) {
        "ready" -> s.offlineReady(cached, total, usageMb)
        "partial" -> s.offlinePartial(cached, total)
        else -> s.offlineUnavailable
    }
}

@Composable
private fun StorageCard(state: WebAppState) {
    val s = state.strings
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(CardPadding), Arrangement.spacedBy(4.dp)) {
            Text(s.storageTitle, style = MaterialTheme.typography.titleSmall)
            Text(
                when (state.persistentStorage) {
                    true -> s.storagePersistent
                    false -> s.storageNotPersistent
                    null -> s.storageChecking
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LaunchedEffect(Unit) { state.refreshOfflineStatus() }
            Text(
                offlineStatusText(s, state.offlineStatus),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SettingsDialog(state: WebAppState, dismiss: () -> Unit) {
    val s = state.strings
    AlertDialog(
        onDismissRequest = dismiss,
        confirmButton = { TextButton(onClick = dismiss, modifier = Modifier.heightIn(min = ControlHeight), colors = neutralTextButtonColors()) { Text(s.close) } },
        title = { Text(s.settingsTitle) },
        text = {
            Column(
                Modifier.heightIn(max = 560.dp).verticalScroll(rememberScrollState()),
                Arrangement.spacedBy(12.dp),
            ) {
                Text(s.theme, style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        ThemeMode.SYSTEM to s.themeSystem,
                        ThemeMode.LIGHT to s.themeLight,
                        ThemeMode.DARK to s.themeDark,
                    ).forEach { (mode, label) ->
                        FilterChip(
                            selected = state.themeMode == mode,
                            onClick = { state.setThemeMode(mode) },
                            modifier = Modifier.heightIn(min = ChipHeight),
                            label = { Text(label) },
                            colors = chipColors(),
                        )
                    }
                }
                Text(s.uiLanguageLabel, style = MaterialTheme.typography.bodyMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    UiLanguage.entries.forEach { language ->
                        FilterChip(
                            selected = state.uiLanguage == language,
                            onClick = { state.setUiLanguage(language) },
                            modifier = Modifier.heightIn(min = ChipHeight),
                            label = { Text(language.nativeName) },
                            colors = chipColors(),
                        )
                    }
                }
                SettingSwitch(s.evenLayout, state.evenStudyLayout, state::setEvenStudyLayout, s)
                SettingSwitch(s.tts, state.ttsEnabled, state::setTtsEnabled, s)
                Text(s.textSize((state.textScale * 100).toInt()), style = MaterialTheme.typography.bodyMedium)
                Slider(state.textScale, state::setTextScale, Modifier.semantics { contentDescription = s.textSize((state.textScale * 100).toInt()) }, valueRange = 0.8f..1.4f, steps = 2)
                Text(s.ttsVolume((state.ttsVolume * 100).toInt()), style = MaterialTheme.typography.bodyMedium)
                Slider(state.ttsVolume.toFloat(), { state.setTtsVolume(it.toDouble()) }, Modifier.semantics { contentDescription = s.ttsVolume((state.ttsVolume * 100).toInt()) })
                LaunchedEffect(Unit) { state.refreshSpeechInfo() }
                Text(s.speechDiagnostics, style = MaterialTheme.typography.bodyMedium)
                if (state.speechInfoText.isNotBlank()) {
                    Text(state.speechInfoText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { state.testSpeech() }, modifier = Modifier.heightIn(min = ControlHeight), colors = neutralOutlinedButtonColors()) { Text(s.speechTest) }
                    OutlinedButton(onClick = { state.refreshSpeechInfo() }, modifier = Modifier.heightIn(min = ControlHeight), colors = neutralOutlinedButtonColors()) { Text(s.speechRefresh) }
                }
                Text(s.soundVolume((state.soundVolume * 100).toInt()), style = MaterialTheme.typography.bodyMedium)
                Slider(
                    state.soundVolume.toFloat(),
                    { state.setSoundVolume(it.toDouble()) },
                    Modifier.semantics { contentDescription = s.soundVolume((state.soundVolume * 100).toInt()) },
                    onValueChangeFinished = { state.previewSound() },
                )
                Text(s.bundledWordbooks, style = MaterialTheme.typography.bodyMedium)
                OutlinedButton(
                    onClick = {
                        dismiss()
                        state.openSetupFromSettings()
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = ControlHeight),
                    colors = neutralOutlinedButtonColors(),
                ) { Text(s.manageBundledWordbooks) }
            }
        },
    )
}

@Composable
private fun CsvImportDialog(state: WebAppState, pending: PendingCsvImport) {
    val s = state.strings
    var name by remember(pending) { mutableStateOf(pending.suggestedName) }
    var language by remember(pending) { mutableStateOf("en") }
    AlertDialog(
        onDismissRequest = state::cancelCsvImport,
        confirmButton = {
            TextButton(onClick = { state.confirmCsvImport(name, language) }, modifier = Modifier.heightIn(min = ControlHeight), enabled = name.isNotBlank(), colors = neutralTextButtonColors()) { Text(s.add) }
        },
        dismissButton = { TextButton(onClick = state::cancelCsvImport, modifier = Modifier.heightIn(min = ControlHeight), colors = neutralTextButtonColors()) { Text(s.cancel) } },
        title = { Text(s.csvImportTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(name, { name = it.take(200) }, Modifier.fillMaxWidth().semantics { contentDescription = s.wordbookName }, label = { Text(s.wordbookName) }, singleLine = true)
                DropdownSelector(s.ttsLanguage, s.studyLanguageName(language), StudyLanguage.supported.map { it.code to s.studyLanguageName(it.code) }) { language = it }
            }
        },
    )
}

@Composable
private fun CombineDialog(state: WebAppState, dismiss: () -> Unit) {
    val s = state.strings
    var selected by remember { mutableStateOf(setOfNotNull(state.selectedGroup?.id)) }
    var name by remember { mutableStateOf(s.combinedWordbookDefault) }
    var language by remember { mutableStateOf(state.selectedGroup?.language ?: "en") }
    AlertDialog(
        onDismissRequest = dismiss,
        confirmButton = {
            TextButton(onClick = { state.combineGroups(selected.toList(), name, language); dismiss() }, modifier = Modifier.heightIn(min = ControlHeight), enabled = selected.size >= 2 && name.isNotBlank(), colors = neutralTextButtonColors()) { Text(s.combine) }
        },
        dismissButton = { TextButton(onClick = dismiss, modifier = Modifier.heightIn(min = ControlHeight), colors = neutralTextButtonColors()) { Text(s.cancel) } },
        title = { Text(s.combineTitle) },
        text = {
            Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
                Text(s.combineInstruction, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                state.visibleGroups.forEach { group ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = ListRowHeight)
                            .clip(MaterialTheme.shapes.small)
                            .toggleable(value = group.id in selected, role = Role.Checkbox) { checked ->
                                selected = if (checked) selected + group.id else selected - group.id
                            },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = group.id in selected,
                            onCheckedChange = null,
                            modifier = Modifier.semantics { contentDescription = s.selectGroup(group.name) },
                        )
                        Text(group.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                OutlinedTextField(name, { name = it.take(200) }, Modifier.fillMaxWidth().semantics { contentDescription = s.newWordbookName }, label = { Text(s.newWordbookName) }, singleLine = true)
                DropdownSelector(s.ttsLanguage, s.studyLanguageName(language), StudyLanguage.supported.map { it.code to s.studyLanguageName(it.code) }) { language = it }
            }
        },
    )
}

@Composable
private fun SettingSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit, s: UiStrings) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = ListRowHeight)
            .clip(MaterialTheme.shapes.small)
            .toggleable(value = checked, role = Role.Switch) { onChange(it) }
            .padding(horizontal = 4.dp),
        Arrangement.SpaceBetween,
        Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = null,
            modifier = Modifier.semantics {
                contentDescription = label
                stateDescription = if (checked) s.on else s.off
            },
        )
    }
}

@Composable
private fun GroupEditDialog(state: WebAppState, group: StudyGroupRecord, dismiss: () -> Unit) {
    val s = state.strings
    var name by remember(group.id) { mutableStateOf(group.name) }
    var language by remember(group.id) { mutableStateOf(group.language) }
    AlertDialog(
        onDismissRequest = dismiss,
        confirmButton = { TextButton(onClick = { state.renameGroup(name, language); dismiss() }, modifier = Modifier.heightIn(min = ControlHeight), enabled = name.isNotBlank(), colors = neutralTextButtonColors()) { Text(s.save) } },
        dismissButton = { TextButton(onClick = dismiss, modifier = Modifier.heightIn(min = ControlHeight), colors = neutralTextButtonColors()) { Text(s.cancel) } },
        title = { Text(s.groupEditTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(name, { name = it.take(200) }, Modifier.fillMaxWidth().semantics { contentDescription = s.wordbookName }, label = { Text(s.wordbookName) }, singleLine = true)
                DropdownSelector(s.ttsLanguage, s.studyLanguageName(language), StudyLanguage.supported.map { it.code to s.studyLanguageName(it.code) }) { language = it }
            }
        },
    )
}

@Composable
private fun ConfirmDialog(state: WebAppState, title: String, message: String, confirm: () -> Unit, dismiss: () -> Unit) {
    val s = state.strings
    AlertDialog(
        onDismissRequest = dismiss,
        confirmButton = { TextButton(onClick = confirm, modifier = Modifier.heightIn(min = ControlHeight), colors = neutralTextButtonColors()) { Text(s.execute, color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = dismiss, modifier = Modifier.heightIn(min = ControlHeight), colors = neutralTextButtonColors()) { Text(s.cancel) } },
        title = { Text(title) },
        text = { Text(message) },
    )
}

@Composable
private fun WordEditor(state: WebAppState) {
    val s = state.strings
    var editing by remember { mutableStateOf<WordRecord?>(null) }
    Box(Modifier.fillMaxSize(), Alignment.TopCenter) {
        Column(Modifier.widthIn(max = WordsMaxWidth).fillMaxWidth().fillMaxHeight()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = PageGutter, vertical = 12.dp),
                Arrangement.spacedBy(12.dp),
                Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = state::showDashboard,
                    modifier = Modifier.heightIn(min = ControlHeight),
                    colors = neutralOutlinedButtonColors(),
                ) { Text(s.back) }
                Column(Modifier.weight(1f)) {
                    Text(state.selectedGroup?.name.orEmpty(), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(s.wordsCount(state.words.size), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = PageGutter, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(state.words, key = { it.id }) { word ->
                    OutlinedCard(Modifier.fillMaxWidth().clickable { editing = word }) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                            Arrangement.spacedBy(12.dp),
                            Alignment.CenterVertically,
                        ) {
                            Text(
                                word.term,
                                Modifier.weight(1f),
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                word.meaning,
                                Modifier.weight(1.2f),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (word.tag.isNotBlank()) {
                                Text(
                                    word.tag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .widthIn(max = 84.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                            Text(s.edit, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
    editing?.let { word -> WordEditDialog(state, word, { editing = null }) { updated -> state.updateWord(updated); editing = null } }
}

@Composable
private fun MistakesScreen(state: WebAppState) {
    val s = state.strings
    val mistakes = state.recentMistakes
    Box(Modifier.fillMaxSize(), Alignment.TopCenter) {
        Column(Modifier.widthIn(max = WordsMaxWidth).fillMaxWidth().fillMaxHeight()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = PageGutter, vertical = 12.dp),
                Arrangement.spacedBy(12.dp),
                Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = state::showDashboard,
                    modifier = Modifier.heightIn(min = ControlHeight),
                    colors = neutralOutlinedButtonColors(),
                ) { Text(s.back) }
                Column(Modifier.weight(1f)) {
                    Text(s.mistakesTitle, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${state.selectedGroup?.name.orEmpty()}・${s.wordsCount(mistakes.size)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text(
                "${s.mistakesNote} ${s.mistakesTapNote}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = PageGutter, vertical = 10.dp),
            )
            if (mistakes.isNotEmpty()) {
                MistakesPlaybackControls(state, mistakes.size)
            }
            if (mistakes.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth().padding(PageGutter), Alignment.Center) {
                    Text(s.mistakesEmpty, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                val listState = rememberLazyListState()
                LaunchedEffect(state.mistakesPlayingIndex, state.mistakesPlaylistActive) {
                    val index = state.mistakesPlayingIndex
                    if (state.mistakesPlaylistActive && index in mistakes.indices) {
                        listState.animateScrollToItem(index)
                    }
                }
                LazyColumn(
                    Modifier.weight(1f).fillMaxWidth(),
                    state = listState,
                    contentPadding = PaddingValues(horizontal = PageGutter, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(mistakes, key = { _, word -> word.id }) { index, word ->
                        val playing = state.mistakesPlaylistActive && index == state.mistakesPlayingIndex
                        OutlinedCard(
                            Modifier.fillMaxWidth()
                                .then(
                                    if (playing) {
                                        Modifier.border(
                                            2.dp,
                                            MaterialTheme.colorScheme.secondary,
                                            RoundedCornerShape(12.dp),
                                        )
                                    } else {
                                        Modifier
                                    },
                                )
                                .clickable { state.speakMistakeAt(index) },
                            colors = if (playing) {
                                CardDefaults.outlinedCardColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                )
                            } else {
                                CardDefaults.outlinedCardColors()
                            },
                        ) {
                            Column(
                                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                                Arrangement.spacedBy(4.dp),
                            ) {
                                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                                    Text(
                                        word.term,
                                        Modifier.weight(1f),
                                        fontWeight = FontWeight.SemiBold,
                                        style = MaterialTheme.typography.bodyLarge,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        word.meaning,
                                        Modifier.weight(1.2f),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (word.tag.isNotBlank()) {
                                        Text(
                                            word.tag,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier
                                                .widthIn(max = 84.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                                .padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                                Text(
                                    "${s.studiedTimes(word.studyCount)}・${s.lastWrongAt(formatDateTime(word.lastStudiedAt.toDouble(), state.uiLanguage.localeTag))}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MistakesPlaybackControls(state: WebAppState, total: Int) {
    val s = state.strings
    Column(
        Modifier.fillMaxWidth().padding(horizontal = PageGutter, vertical = 4.dp),
        Arrangement.spacedBy(8.dp),
    ) {
        if (!state.mistakesPlaylistActive) {
            Button(
                onClick = { state.startMistakesPlaylist() },
                modifier = Modifier.fillMaxWidth().height(ControlHeight),
            ) { Text("▶ ${s.listenAll}") }
        } else {
            // Four labelled buttons clip on narrow phones (and in long
            // UI languages); wrap to two rows below 520dp.
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val narrow = maxWidth < 520.dp
                @Composable
                fun Previous(modifier: Modifier) {
                    OutlinedButton(
                        onClick = state::previousMistake,
                        modifier = modifier.height(ControlHeight),
                        colors = neutralOutlinedButtonColors(),
                    ) { Text("⏮ ${s.previousWord}", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
                @Composable
                fun PauseResume(modifier: Modifier) {
                    Button(
                        onClick = state::toggleMistakesPlaylistPause,
                        modifier = modifier.height(ControlHeight),
                    ) {
                        Text(
                            if (state.mistakesPlaylistPaused) "▶ ${s.resumePlayback}" else "⏸ ${s.pausePlayback}",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                @Composable
                fun Next(modifier: Modifier) {
                    OutlinedButton(
                        onClick = state::nextMistake,
                        modifier = modifier.height(ControlHeight),
                        colors = neutralOutlinedButtonColors(),
                    ) { Text("${s.nextWord} ⏭", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
                @Composable
                fun Stop(modifier: Modifier) {
                    OutlinedButton(
                        onClick = state::stopMistakesPlaylist,
                        modifier = modifier.height(ControlHeight),
                        colors = neutralOutlinedButtonColors(),
                    ) { Text("⏹ ${s.stop}", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
                if (narrow) {
                    Column(Modifier, Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                            Previous(Modifier.weight(1f))
                            PauseResume(Modifier.weight(1.2f))
                        }
                        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                            Next(Modifier.weight(1f))
                            Stop(Modifier.weight(1f))
                        }
                    }
                } else {
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                        Previous(Modifier.weight(1f))
                        PauseResume(Modifier.weight(1.2f))
                        Next(Modifier.weight(1f))
                        Stop(Modifier.weight(1f))
                    }
                }
            }
            Text(
                "${(state.mistakesPlayingIndex + 1).coerceAtLeast(1)} / $total",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun WordEditDialog(state: WebAppState, word: WordRecord, dismiss: () -> Unit, save: (WordRecord) -> Unit) {
    val s = state.strings
    var term by remember(word.id) { mutableStateOf(word.term) }
    var meaning by remember(word.id) { mutableStateOf(word.meaning) }
    var tag by remember(word.id) { mutableStateOf(word.tag) }
    var pronunciation by remember(word.id) { mutableStateOf(word.pronunciation) }
    AlertDialog(
        onDismissRequest = dismiss,
        confirmButton = { TextButton(onClick = { save(word.copy(term = term.trim(), meaning = meaning.trim(), tag = tag.trim(), pronunciation = pronunciation.trim())) }, modifier = Modifier.heightIn(min = ControlHeight), enabled = term.isNotBlank() && meaning.isNotBlank(), colors = neutralTextButtonColors()) { Text(s.save) } },
        dismissButton = { TextButton(onClick = dismiss, modifier = Modifier.heightIn(min = ControlHeight), colors = neutralTextButtonColors()) { Text(s.cancel) } },
        title = { Text(s.wordEditTitle) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(term, { term = it }, Modifier.fillMaxWidth().semantics { contentDescription = s.term }, label = { Text(s.term) })
                OutlinedTextField(meaning, { meaning = it }, Modifier.fillMaxWidth().semantics { contentDescription = s.meaning }, label = { Text(s.meaning) })
                OutlinedTextField(tag, { tag = it }, Modifier.fillMaxWidth().semantics { contentDescription = s.tag }, label = { Text(s.tag) }, supportingText = { Text(s.tagHint) })
                OutlinedTextField(pronunciation, { pronunciation = it }, Modifier.fillMaxWidth().semantics { contentDescription = s.pronunciation }, label = { Text(s.pronunciation) })
            }
        },
    )
}

@Composable
private fun StudyScreen(state: WebAppState) {
    val s = state.strings
    val question = state.questions.getOrNull(state.currentIndex) ?: return
    var typed by remember(state.currentIndex) { mutableStateOf("") }
    // Per-question countdown in milliseconds so the bar and the
    // tenths display move continuously instead of jumping each
    // second. Resets each question and freezes at the moment of
    // answering, so the remaining time stays visible after checking
    // (it does not empty or disappear). Reaching zero records an
    // incorrect result.
    var remainingMs by remember(state.currentIndex, state.timeLimitSeconds) {
        mutableStateOf(state.timeLimitSeconds * 1000.0)
    }
    LaunchedEffect(state.currentIndex, state.checked, state.timeLimitSeconds) {
        if (state.timeLimitSeconds > 0 && !state.checked) {
            // Wall-clock deadline so background-tab timer throttling does
            // not extend the limit; remaining is derived, not decremented.
            val deadline = epochMillis() + state.timeLimitSeconds * 1000.0
            remainingMs = state.timeLimitSeconds * 1000.0
            var lastTickSecond = Int.MAX_VALUE
            while (!state.checked) {
                val leftMs = deadline - epochMillis()
                remainingMs = leftMs.coerceAtLeast(0.0)
                // Audible countdown for the final seconds only.
                val wholeSeconds = kotlin.math.ceil(leftMs / 1000.0).toInt()
                if (wholeSeconds in 1..3 && wholeSeconds < lastTickSecond) {
                    lastTickSecond = wholeSeconds
                    state.playTimerTick()
                }
                if (leftMs <= 0) break
                delay(minOf(50.0, leftMs).toLong().coerceAtLeast(1))
            }
            if (!state.checked && remainingMs <= 0.0) state.timeoutAnswer()
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val phone = maxWidth < 600.dp
        // Side-by-side in landscape: a short wide window fits far
        // better with the card beside the answers than stacked.
        val wide = maxWidth >= 640.dp && maxWidth > maxHeight * 1.2f
        val compactHeight = maxHeight < 560.dp
        val edgePadding = if (phone) PageGutterCompact else PageGutter
        // The body is distributed by weight (question card and answer
        // area grow/shrink with the window height) instead of being
        // centered as a fixed-size group, so no dead space pools
        // above or below at any aspect ratio. The "next" button is
        // always pinned outside the body, in every layout, so it can
        // never scroll or be pushed off screen after answering.
        val verticalPadding = when {
            compactHeight -> 6.dp
            phone -> 8.dp
            else -> 12.dp
        }
        val chromeGap = when {
            compactHeight -> 6.dp
            maxHeight < 760.dp -> 8.dp
            else -> 12.dp
        }
        val headerHeight = if (compactHeight) 36.dp else 44.dp
        val progressHeight = 4.dp
        val timerHeight = 22.dp
        val nextHeight = if (compactHeight) ControlHeight else PrimaryControlHeight
        val twoColumns = !phone || (compactHeight && maxWidth >= 560.dp)
        // Explicit height allocation. Weight alone squeezed choices
        // below the 48dp tap floor on short windows (verified by
        // screenshot), so the card/choice heights are computed from
        // the exact chrome heights: minimums first, then the extra
        // height is shared between card and choices up to caps, and
        // only a small remainder is left for SpaceBetween to spread.
        val chromeHeight = verticalPadding * 2 + headerHeight + progressHeight +
            timerHeight + (if (state.checked) nextHeight else 0.dp) +
            chromeGap * (if (state.checked) 4 else 3)
        val bodyHeight = (maxHeight - chromeHeight).coerceAtLeast(0.dp)
        val choiceRows = if (wide || twoColumns) 2 else question.choices.size.coerceAtLeast(1)
        val resultReserve = when {
            !state.checked -> 0.dp
            compactHeight -> 72.dp
            else -> 80.dp
        }
        val answerGap = if (compactHeight) 3.dp else chromeGap
        val answerGapTotal = answerGap * (choiceRows - 1 + if (state.checked) 1 else 0)
        val cardMinHeight = if (compactHeight) 64.dp else 96.dp
        val cardMaxHeight = when {
            maxHeight > 900.dp -> 440.dp
            state.checked -> 300.dp
            else -> 360.dp
        }
        val choiceCap = when {
            wide -> 160.dp
            maxHeight > 900.dp -> 180.dp
            twoColumns -> 120.dp
            else -> 104.dp
        }
        val extraHeight = if (wide) {
            // The card sits beside the answers, so it does not
            // consume answer-column height.
            bodyHeight - resultReserve - answerGapTotal - ControlHeight * choiceRows
        } else {
            bodyHeight - chromeGap - cardMinHeight - resultReserve -
                answerGapTotal - ControlHeight * choiceRows
        }
        // Only genuinely impossible windows (very short and narrow,
        // where 48dp choices plus card and result cannot fit) fall
        // back to scrolling the body; the next button stays pinned.
        val scrollFallback = !wide && question.isMultipleChoice &&
            extraHeight < -(cardMinHeight - 56.dp)
        val cardHeight: androidx.compose.ui.unit.Dp
        val choiceHeight: androidx.compose.ui.unit.Dp
        if (extraHeight.value < 0f) {
            cardHeight = (cardMinHeight + extraHeight).coerceAtLeast(56.dp)
            choiceHeight = ControlHeight
        } else {
            var remaining = extraHeight.value
            var cardExtra = minOf(remaining * 0.45f, (cardMaxHeight - cardMinHeight).value)
            remaining -= cardExtra
            val choiceExtraTotal = minOf(
                remaining,
                (choiceCap - ControlHeight).value * choiceRows,
            )
            remaining -= choiceExtraTotal
            val cardExtra2 = minOf(
                remaining,
                (cardMaxHeight - cardMinHeight).value - cardExtra,
            )
            cardExtra += cardExtra2
            cardHeight = cardMinHeight + cardExtra.dp
            choiceHeight = ControlHeight + (choiceExtraTotal / choiceRows).dp
        }
        // Typed answers have a fixed-size answer area; give the rest
        // of the height to the question card instead.
        val effectiveCardHeight = if (question.isMultipleChoice) {
            cardHeight
        } else {
            val answerContent = if (state.checked) {
                resultReserve
            } else {
                72.dp + chromeGap + PrimaryControlHeight
            }
            (bodyHeight - chromeGap - answerContent)
                .coerceIn(cardMinHeight, maxOf(cardMaxHeight, 460.dp))
        }
        Box(Modifier.fillMaxSize(), Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = if (wide) StudyWideMaxWidth else StudyMaxWidth)
                    .fillMaxWidth().fillMaxHeight()
                    .padding(horizontal = edgePadding, vertical = verticalPadding),
                Arrangement.spacedBy(chromeGap),
            ) {
                Row(
                    Modifier.fillMaxWidth().height(headerHeight),
                    Arrangement.SpaceBetween,
                    Alignment.CenterVertically,
                ) {
                    Text("${state.currentIndex + 1} / ${state.questions.size}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                    Text(s.scoreLabel(state.score), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
                    TextButton(
                        onClick = state::stopStudy,
                        modifier = Modifier.height(headerHeight),
                        colors = neutralTextButtonColors(),
                    ) {
                        Text(s.stop, color = MaterialTheme.colorScheme.error)
                    }
                }
                LinearProgressIndicator(
                    progress = { (state.currentIndex + 1f) / state.questions.size },
                    modifier = Modifier.fillMaxWidth().height(progressHeight).clip(RoundedCornerShape(2.dp)),
                    color = MaterialTheme.colorScheme.secondary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                )
                if (state.timeLimitSeconds > 0) {
                    // Urgent in the final stretch; the frozen value after
                    // answering keeps the urgent styling if the answer
                    // landed there (or time ran out), so how close it
                    // was stays readable next to the result. Urgency is
                    // not color alone: the bar thickens, the text grows
                    // on a warning-tinted pill, and ticks sound.
                    val urgent = remainingMs <= timerUrgentThresholdSeconds(state.timeLimitSeconds) * 1000.0
                    val timerColor = if (urgent) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    val timerText = when {
                        state.checked && state.answer == s.timeUp -> s.timeUp
                        remainingMs <= 10_000.0 -> s.remainingSecondsTenths(formatRemainingTenths(remainingMs))
                        else -> s.remainingSeconds(kotlin.math.ceil(remainingMs / 1000.0).toInt())
                    }
                    Row(
                        // Fixed height: the urgent pill must not grow the
                        // row and push the answer screen into scrolling.
                        Modifier.fillMaxWidth().height(timerHeight)
                            .semantics { contentDescription = timerText },
                        Arrangement.SpaceBetween,
                        Alignment.CenterVertically,
                    ) {
                        LinearProgressIndicator(
                            progress = {
                                (remainingMs / (state.timeLimitSeconds.coerceAtLeast(1) * 1000.0))
                                    .toFloat().coerceIn(0f, 1f)
                            },
                            modifier = Modifier.weight(1f)
                                .height(if (urgent) 8.dp else 4.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = timerColor,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            timerText,
                            fontSize = if (urgent) 16.sp else 14.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = timerColor,
                            modifier = if (urgent) {
                                Modifier.clip(RoundedCornerShape(999.dp))
                                    .background(MaterialTheme.colorScheme.errorContainer)
                                    .padding(horizontal = 8.dp, vertical = 1.dp)
                            } else {
                                Modifier
                            },
                        )
                    }
                }
                if (wide) {
                    Row(Modifier.weight(1f).fillMaxWidth(), Arrangement.spacedBy(16.dp)) {
                        QuestionCard(
                            state,
                            question.questionText,
                            question.word.tag,
                            compact = compactHeight,
                            minimal = compactHeight,
                            fillHeight = true,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                        AnswerArea(
                            state,
                            typed,
                            { typed = it },
                            twoColumns = true,
                            gap = answerGap,
                            compact = compactHeight,
                            choiceHeight = choiceHeight,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                } else {
                    // Card and answer area share the available height
                    // (see the allocation above): on tall windows both
                    // grow, on short windows both shrink toward their
                    // minimums, and any remainder is spread between
                    // them instead of pooling above/below a centered
                    // fixed-size group.
                    if (scrollFallback) {
                        Column(
                            Modifier.weight(1f).fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(chromeGap),
                        ) {
                            QuestionCard(
                                state,
                                question.questionText,
                                question.word.tag,
                                compact = true,
                                minimal = compactHeight,
                                modifier = Modifier.fillMaxWidth().height(96.dp),
                            )
                            AnswerArea(
                                state,
                                typed,
                                { typed = it },
                                twoColumns = twoColumns,
                                gap = answerGap,
                                compact = compactHeight,
                                choiceHeight = 56.dp,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    } else {
                        Column(
                            Modifier.weight(1f).fillMaxWidth(),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            QuestionCard(
                                state,
                                question.questionText,
                                question.word.tag,
                                compact = state.checked || compactHeight,
                                minimal = compactHeight,
                                fillHeight = true,
                                modifier = Modifier.fillMaxWidth().height(effectiveCardHeight),
                            )
                            Spacer(Modifier.height(chromeGap))
                            AnswerArea(
                                state,
                                typed,
                                { typed = it },
                                twoColumns = twoColumns,
                                gap = answerGap,
                                compact = compactHeight,
                                choiceHeight = choiceHeight,
                                modifier = Modifier.fillMaxWidth()
                                    .height(bodyHeight - chromeGap - effectiveCardHeight),
                            )
                        }
                    }
                }
                // Always pinned below the body, in every layout and
                // aspect ratio, so answering can never push the way
                // forward off screen or into a scroll area.
                if (state.checked) NextQuestionButton(state, nextHeight)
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
    minimal: Boolean = false,
    fillHeight: Boolean = false,
    modifier: Modifier,
) {
    val s = state.strings
    OutlinedCard(modifier.clickable { state.speakCurrent() }) {
        Column(
            Modifier.fillMaxWidth()
                .then(if (fillHeight) Modifier.fillMaxHeight() else Modifier)
                .heightIn(min = if (compact) 64.dp else 96.dp)
                .padding(horizontal = 16.dp, vertical = if (minimal) 4.dp else if (compact) 8.dp else 16.dp),
            Arrangement.Center,
            Alignment.CenterHorizontally,
        ) {
            // Short windows: the tag and hint give way so the
            // question itself always fits the fixed card height.
            if (tag.isNotBlank() && !minimal) {
                Text(
                    tag,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
                Spacer(Modifier.height(6.dp))
            }
            // Long questions shrink instead of pushing the answer
            // area (and the pinned next button) off screen.
            val questionFont = when {
                text.length > 48 -> 20
                text.length > 28 -> 24
                // On short windows the card height is fixed, so the
                // text scale must not push the question out of it.
                minimal -> (24f / state.textScale.coerceAtLeast(1f)).toInt()
                compact -> 28
                else -> 32
            }
            Text(
                text,
                fontSize = (questionFont * state.textScale).sp,
                lineHeight = (questionFont * 1.28f * state.textScale).sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
            )
            if (!minimal) {
                Spacer(Modifier.height(6.dp))
                Text(s.tapToSpeak, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun AnswerArea(
    state: WebAppState,
    typed: String,
    setTyped: (String) -> Unit,
    twoColumns: Boolean,
    gap: androidx.compose.ui.unit.Dp = 8.dp,
    compact: Boolean = false,
    choiceHeight: androidx.compose.ui.unit.Dp = 56.dp,
    modifier: Modifier = Modifier,
) {
    val s = state.strings
    val question = state.questions[state.currentIndex]
    // Choices share the available height by weight (capped, with any
    // remainder spread between them), so the answer area fills its
    // share of the screen at any aspect ratio instead of sitting as
    // a fixed-size group with dead space around it. The result card
    // keeps its natural height and is always inside this area.
    Column(modifier, Arrangement.SpaceBetween) {
        if (question.isMultipleChoice) {
            if (twoColumns) {
                val rows = question.choices.chunked(2)
                rows.forEachIndexed { rowIndex, choices ->
                    Row(
                        Modifier.fillMaxWidth().height(choiceHeight),
                        Arrangement.spacedBy(gap),
                    ) {
                        choices.forEach { choice ->
                            AnswerChoice(
                                state,
                                choice,
                                question.correctAnswer,
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                        }
                        if (choices.size == 1) Spacer(Modifier.weight(1f))
                    }
                    if (rowIndex < rows.lastIndex || state.checked) {
                        Spacer(Modifier.height(gap))
                    }
                }
            } else {
                question.choices.forEachIndexed { choiceIndex, choice ->
                    AnswerChoice(
                        state,
                        choice,
                        question.correctAnswer,
                        modifier = Modifier.fillMaxWidth().height(choiceHeight),
                    )
                    if (choiceIndex < question.choices.lastIndex || state.checked) {
                        Spacer(Modifier.height(gap))
                    }
                }
            }
        } else if (!state.checked) {
            OutlinedTextField(
                typed,
                setTyped,
                Modifier.fillMaxWidth().heightIn(min = 72.dp)
                    .semantics { contentDescription = s.enterAnswer },
                label = { Text(s.enterAnswer) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { state.submitAnswer(typed) }),
            )
            Spacer(Modifier.height(gap))
            Button(
                { state.submitAnswer(typed) },
                Modifier.fillMaxWidth().height(PrimaryControlHeight),
                enabled = typed.isNotBlank(),
                shape = MaterialTheme.shapes.medium,
            ) { Text(s.judge, fontWeight = FontWeight.Bold) }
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
                    Modifier.fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = if (compact) 4.dp else 8.dp),
                    Arrangement.spacedBy(4.dp),
                    Alignment.CenterHorizontally,
                ) {
                    Text(
                        if (state.correct) s.correctMark else s.incorrectMark,
                        fontSize = if (compact) 14.sp else 16.sp,
                        lineHeight = if (compact) 20.sp else 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (state.correct) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                    )
                    Text(
                        s.yourAnswer(state.answer),
                        fontSize = if (compact) 12.sp else 14.sp,
                        lineHeight = if (compact) 15.sp else 17.sp,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        s.correctAnswer(question.correctAnswer),
                        fontSize = if (compact) 12.sp else 14.sp,
                        lineHeight = if (compact) 15.sp else 17.sp,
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
            .heightIn(min = ControlHeight)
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
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        val choiceFont = when {
            choice.length > 40 -> 12
            choice.length > 24 -> 14
            choice.length > 14 -> 15
            else -> 16
        }
        Text(
            choice,
            fontSize = (choiceFont * state.textScale).sp,
            lineHeight = (choiceFont * 1.35f * state.textScale).sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            color = contentColor,
        )
    }
}

@Composable
private fun NextQuestionButton(
    state: WebAppState,
    height: androidx.compose.ui.unit.Dp = PrimaryControlHeight,
) {
    val s = state.strings
    Button(
        state::nextQuestion,
        Modifier.fillMaxWidth().height(height),
        shape = MaterialTheme.shapes.medium,
    ) {
        Text(s.next, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun SummaryScreen(state: WebAppState) {
    val s = state.strings
    BoxWithConstraints(Modifier.fillMaxSize().padding(PageGutter)) {
        val availableHeight = maxHeight
        Box(Modifier.fillMaxSize(), Alignment.Center) {
        OutlinedCard(
            Modifier.widthIn(max = DialogMaxWidth).fillMaxWidth()
                .heightIn(max = availableHeight),
        ) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(DialogPadding),
                Arrangement.spacedBy(12.dp),
                Alignment.CenterHorizontally,
            ) {
                Text(s.summaryTitle, style = MaterialTheme.typography.headlineLarge)
                Text("${state.score} / ${state.questions.size}", style = MaterialTheme.typography.displayLarge)
                Text(
                    s.accuracy(state.score * 100 / state.questions.size.coerceAtLeast(1)),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(state::startStudy, Modifier.fillMaxWidth().heightIn(min = PrimaryControlHeight), shape = MaterialTheme.shapes.medium) {
                    Text(s.studyAgain, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    state::showDashboard,
                    Modifier.fillMaxWidth().heightIn(min = ControlHeight),
                    colors = neutralOutlinedButtonColors(),
                ) { Text(s.toDashboard) }
            }
        }
        }
    }
}
