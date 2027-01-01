package com.example.tangopro.web

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.tangopro.domain.AnswerNormalizer
import com.example.tangopro.domain.QuizQuestionFactory
import com.example.tangopro.domain.StudyFilterMode
import com.example.tangopro.domain.StudyLanguage
import com.example.tangopro.domain.StudyProgress
import com.example.tangopro.domain.StudyRound
import com.example.tangopro.domain.WordTags
import com.example.tangopro.model.StudyGroupRecord
import com.example.tangopro.model.StudyQuestion
import com.example.tangopro.model.WordRecord
import com.example.tangopro.web.data.WebGroupStats
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

enum class WebScreen { SETUP, DASHBOARD, WORDS, MISTAKES, STUDY, SUMMARY }
enum class ThemeMode { SYSTEM, LIGHT, DARK }
data class PendingCsvImport(val suggestedName: String, val text: String)

class WebAppState(
    private val repository: WebRepository,
    private val scope: CoroutineScope,
) {
    private val archiveService = WebArchiveService(repository)
    var groups by mutableStateOf<List<StudyGroupRecord>>(emptyList())
        private set
    var rounds by mutableStateOf<Map<Long, Int>>(emptyMap())
        private set
    var groupStats by mutableStateOf<Map<Long, WebGroupStats>>(emptyMap())
        private set
    var selectedGroup by mutableStateOf<StudyGroupRecord?>(null)
        private set
    var words by mutableStateOf<List<WordRecord>>(emptyList())
        private set
    var screen by mutableStateOf(WebScreen.DASHBOARD)
        private set
    var isBusy by mutableStateOf(true)
        private set
    // Saved choice wins; otherwise follow the browser language list.
    var uiLanguage by mutableStateOf(
        getSetting("uiLanguage")?.let(UiLanguage::fromCode)
            ?: UiLanguage.fromBrowserLanguages(browserLanguages()),
    )
        private set
    val strings: UiStrings get() = uiStrings(uiLanguage)
    var bootstrapProgress by mutableStateOf(uiStrings(uiLanguage).preparingDatabase)
        private set
    var notice by mutableStateOf<String?>(null)
        private set
    var pendingCsvImport by mutableStateOf<PendingCsvImport?>(null)
        private set
    var setupSelectedIds by mutableStateOf<Set<String>>(emptySet())
        private set
    var setupAddedIds by mutableStateOf<Set<String>>(emptySet())
        private set
    var setupNameConflictIds by mutableStateOf<Set<String>>(emptySet())
        private set
    var setupHiddenIds by mutableStateOf<Set<String>>(emptySet())
        private set
    // Groups hidden from the dashboard via the management screen.
    // The groups and their study history are kept; only the list
    // (sidebar / combine dialog) excludes them.
    var hiddenGroupIds by mutableStateOf<Set<Long>>(emptySet())
        private set
    val visibleGroups: List<StudyGroupRecord>
        get() = groups.filter { it.id !in hiddenGroupIds }
    var setupIsReturning by mutableStateOf(false)
        private set
    // True when the setup screen was opened manually from Settings
    // instead of being shown automatically at launch.
    var setupFromSettings by mutableStateOf(false)
        private set

    var directionForward by mutableStateOf(settingBoolean("directionForward", true))
        private set
    var multipleChoice by mutableStateOf(settingBoolean("multipleChoice", true))
        private set
    var filterMode by mutableStateOf(getSetting("filterMode") ?: StudyFilterMode.RECOMMEND)
        private set
    var selectedTag by mutableStateOf("すべて")
        private set
    var useRange by mutableStateOf(false)
        private set
    var rangeStart by mutableStateOf("1")
        private set
    var rangeEnd by mutableStateOf("")
        private set
    var quizCount by mutableStateOf((getSetting("quizCount")?.toIntOrNull() ?: 10).takeIf { it in setOf(5, 10, 20, 50, 100_000) } ?: 10)
        private set
    // Per-question time limit in seconds for the selected group; 0 = none.
    var timeLimitSeconds by mutableStateOf(0)
        private set
    // Follow the browser/OS color scheme by default. An explicit choice
    // (including the legacy darkTheme switch) is kept until changed.
    var themeMode by mutableStateOf(
        when (getSetting("themeMode")) {
            "light" -> ThemeMode.LIGHT
            "dark" -> ThemeMode.DARK
            "system" -> ThemeMode.SYSTEM
            else -> when (getSetting("darkTheme")) {
                "true" -> ThemeMode.DARK
                "false" -> ThemeMode.LIGHT
                else -> ThemeMode.SYSTEM
            }
        },
    )
        private set
    var systemDarkTheme by mutableStateOf(prefersDarkTheme())
        private set
    val darkTheme: Boolean
        get() = when (themeMode) {
            ThemeMode.SYSTEM -> systemDarkTheme
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }
    var evenStudyLayout by mutableStateOf(settingBoolean("evenStudyLayout", false))
        private set
    var textScale by mutableStateOf(getSetting("textScale")?.toFloatOrNull()?.coerceIn(0.8f, 1.4f) ?: 1f)
        private set
    var ttsEnabled by mutableStateOf(settingBoolean("ttsEnabled", true))
        private set
    var ttsVolume by mutableStateOf(getSetting("ttsVolume")?.toDoubleOrNull()?.coerceIn(0.0, 1.0) ?: 1.0)
        private set
    var soundVolume by mutableStateOf(getSetting("soundVolume")?.toDoubleOrNull()?.coerceIn(0.0, 1.0) ?: 0.5)
        private set
    var persistentStorage by mutableStateOf<Boolean?>(null)
        private set
    var offlineStatus by mutableStateOf<String?>(null)
        private set

    fun refreshOfflineStatus() {
        offlineStatus { offlineStatus = it }
    }
    var installState by mutableStateOf("unavailable")
        private set

    fun refreshInstallState() {
        installState = pwaInstallState()
    }

    fun installApp() {
        promptPwaInstall { refreshInstallState() }
    }

    var questions by mutableStateOf<List<StudyQuestion>>(emptyList())
        private set
    var currentIndex by mutableStateOf(0)
        private set
    var checked by mutableStateOf(false)
        private set
    var answer by mutableStateOf("")
        private set
    var correct by mutableStateOf(false)
        private set
    var score by mutableStateOf(0)
        private set

    private var wordsJob: Job? = null

    init {
        onSystemThemeChange { systemDarkTheme = it; if (themeMode == ThemeMode.SYSTEM) applyTheme(it) }
        applyTheme(darkTheme)
        scope.launch {
            repository.groups.collectLatest { updated ->
                groups = updated
                val visible = updated.filter { it.id !in hiddenGroupIds }
                val currentId = selectedGroup?.id ?: getSetting("lastGroup")?.toLongOrNull()
                val next = visible.firstOrNull { it.id == currentId } ?: visible.firstOrNull()
                if (next?.id != selectedGroup?.id) selectGroup(next)
            }
        }
        scope.launch { repository.rounds.collectLatest { rounds = it } }
        scope.launch { repository.groupStats.collectLatest { groupStats = it } }
        scope.launch {
            try {
                repository.renameLegacyBundledGroups()
                repository.syncBundledContentUpdates()
                val info = repository.setupInfo()
                hiddenGroupIds = info.hiddenGroupIds
                setupHiddenIds = info.hiddenBundledIds
                // The groups flow may have selected a hidden book
                // before the hidden set was loaded.
                if (selectedGroup?.id in hiddenGroupIds) {
                    selectGroup(visibleGroups.firstOrNull())
                }
                when {
                    info.needsSetup -> {
                        // True first run, unfinished setup, or a catalog
                        // addition an existing user has not decided yet.
                        // Default-check only pending books: previously
                        // declined/deleted books stay unchecked, added
                        // books are shown as added, and a same-name user
                        // book blocks (and is never touched by) setup.
                        // Pending (new) books start checked. Legacy
                        // books the user already has also start
                        // checked when visible, so unchecking one in
                        // this update setup hides it.
                        setupSelectedIds = info.pendingBundledIds +
                            com.example.tangopro.domain.BundledGroupCatalog.all
                                .filter {
                                    it.isLegacy &&
                                        (it.id in info.addedBundledIds ||
                                            it.id in info.nameConflictBundledIds) &&
                                        it.id !in info.hiddenBundledIds
                                }
                                .map { it.id }
                        setupAddedIds = info.addedBundledIds
                        setupNameConflictIds = info.nameConflictBundledIds
                        setupIsReturning = info.isReturningSetup
                        repository.markSetupStarted()
                        screen = WebScreen.SETUP
                    }
                    else -> {
                        // No undecided catalog books. Bootstrap only
                        // records markers for same-name groups here; any
                        // future addition will route through setup above
                        // instead of being auto-imported.
                        if (!info.setupCompleted) repository.markSetupCompleted()
                        repository.bootstrapBundledGroups { completed, total ->
                            bootstrapProgress = strings.preparingBundled(completed, total)
                        }
                    }
                }
                requestPersistentStorage { persistentStorage = it }
            } catch (error: Throwable) {
                notice = strings.initFailed(localizedErrorText(uiLanguage, error))
            } finally {
                isBusy = false
                removeLoading()
            }
        }
    }

    // --- Setup selection ---
    fun toggleSetupSelection(specId: String, selected: Boolean) {
        setupSelectedIds = if (selected) setupSelectedIds + specId else setupSelectedIds - specId
    }

    // Select-all / select-none apply to the visible language tab
    // (language == null means the "all languages" tab).
    fun selectAllSetup(language: String? = null) {
        // In the management screen this also re-checks hidden books
        // (show them again); in first setup added books are locked
        // checked either way. Name conflicts stay unselectable.
        val tabIds = com.example.tangopro.domain.BundledGroupCatalog.all
            .filter { language == null || it.language == language }
            .filter { !it.isLegacy || it.id in setupAddedIds || it.id in setupNameConflictIds }
            .filter { it.isLegacy || it.id !in setupNameConflictIds }
            .map { it.id }
            .toSet()
        setupSelectedIds = setupSelectedIds + tabIds
    }

    fun selectNoneSetup(language: String? = null) {
        val tabIds = com.example.tangopro.domain.BundledGroupCatalog.all
            .filter { language == null || it.language == language }
            .map { it.id }
            .toSet()
        setupSelectedIds = setupSelectedIds - tabIds
    }

    // Open the standard-wordbook management screen from Settings at
    // any time. Checked = shown on the dashboard: visible imported
    // books start checked, hidden and not-yet-imported books start
    // unchecked. Applying imports newly checked books, shows hidden
    // ones again, and hides unchecked imported ones (never deletes).
    // Same-name user books keep precedence and stay locked.
    fun openSetupFromSettings() {
        scope.launch {
            runBusy(strings.preparingDatabase) {
                val info = repository.setupInfo()
                setupSelectedIds = (info.addedBundledIds - info.hiddenBundledIds) +
                    com.example.tangopro.domain.BundledGroupCatalog.all
                        .filter { it.isLegacy && it.id in info.nameConflictBundledIds }
                        .map { it.id }
                setupAddedIds = info.addedBundledIds
                setupNameConflictIds = info.nameConflictBundledIds
                setupHiddenIds = info.hiddenBundledIds
                hiddenGroupIds = info.hiddenGroupIds
                setupIsReturning = true
                setupFromSettings = true
                screen = WebScreen.SETUP
            }
        }
    }

    // Leave a manually opened setup screen without deciding anything:
    // no markers are written, so an undecided catalog addition still
    // shows setup automatically on the next launch.
    fun closeSetupFromSettings() {
        setupSelectedIds = emptySet()
        setupFromSettings = false
        screen = WebScreen.DASHBOARD
    }

    fun completeSetup() {
        scope.launch {
            runBusy(strings.setupPreparing(0, com.example.tangopro.domain.BundledGroupCatalog.all.size)) {
                if (setupFromSettings) {
                    // Management screen: checked = visible.
                    repository.applyBundledVisibility(
                        setupSelectedIds,
                        onProgress = { completed, total ->
                            bootstrapProgress = strings.setupPreparing(completed, total)
                        },
                    )
                } else {
                    repository.completeSetup(
                        setupSelectedIds,
                        onProgress = { completed, total ->
                            bootstrapProgress = strings.setupPreparing(completed, total)
                        },
                    )
                }
                val info = repository.setupInfo()
                hiddenGroupIds = info.hiddenGroupIds
                setupHiddenIds = info.hiddenBundledIds
                setupAddedIds = info.addedBundledIds
                // If the selected book was just hidden, move to the
                // first visible one (or none).
                if (selectedGroup?.id in hiddenGroupIds) {
                    selectGroup(visibleGroups.firstOrNull())
                }
                setupFromSettings = false
                screen = WebScreen.DASHBOARD
            }
        }
    }

    fun skipSetup() {
        scope.launch {
            runBusy(strings.preparingDatabase) {
                repository.skipSetup()
                screen = WebScreen.DASHBOARD
            }
        }
    }

    // Add a standard book after setup (settings / empty state).
    fun addBundledGroup(specId: String) {
        scope.launch {
            runBusy(strings.preparingDatabase) {
                val spec = com.example.tangopro.domain.BundledGroupCatalog.all
                    .firstOrNull { it.id == specId }
                if (repository.addBundledGroup(specId) && spec != null) {
                    notice = strings.addedWordbook(spec.displayName)
                }
            }
        }
    }

    fun selectGroup(group: StudyGroupRecord?) {
        stopMistakesPlaylist()
        selectedGroup = group
        wordsJob?.cancel()
        words = emptyList()
        if (group == null) return
        setSetting("lastGroup", group.id.toString())
        multipleChoice = groupBoolean(group.id, "multipleChoice", settingBoolean("multipleChoice", true))
        directionForward = multipleChoice && groupBoolean(group.id, "directionForward", settingBoolean("directionForward", true))
        filterMode = StudyFilterMode.normalize(groupSetting(group.id, "filterMode") ?: getSetting("filterMode"))
        selectedTag = groupSetting(group.id, "selectedTag") ?: "すべて"
        useRange = groupBoolean(group.id, "useRange", false)
        rangeStart = groupSetting(group.id, "rangeStart") ?: "1"
        rangeEnd = groupSetting(group.id, "rangeEnd") ?: ""
        quizCount = (groupSetting(group.id, "quizCount")?.toIntOrNull() ?: getSetting("quizCount")?.toIntOrNull() ?: 10)
            .takeIf { it in setOf(5, 10, 20, 50, 100_000) } ?: 10
        timeLimitSeconds = (groupSetting(group.id, "timeLimitSeconds")?.toIntOrNull() ?: 0)
            .takeIf { it in TIME_LIMIT_OPTIONS } ?: 0
        wordsJob = scope.launch {
            repository.words(group.id).collectLatest { updated ->
                words = updated
                if (selectedTag != "すべて" && WordTags.allTags(updated.map { it.tag }).none { it.equals(selectedTag, ignoreCase = true) }) selectedTag = "すべて"
            }
        }
    }

    fun showDashboard() { stopMistakesPlaylist(); screen = WebScreen.DASHBOARD }
    fun showWords() { if (selectedGroup != null) { stopMistakesPlaylist(); screen = WebScreen.WORDS } }
    fun showMistakes() { if (selectedGroup != null) screen = WebScreen.MISTAKES }
    fun clearNotice() { notice = null }

    fun setDirection(value: Boolean) {
        directionForward = multipleChoice && value
        setCurrentGroupSetting("directionForward", directionForward.toString())
    }
    fun setMultipleChoice(value: Boolean) {
        multipleChoice = value
        if (!value) directionForward = false
        setCurrentGroupSetting("multipleChoice", value.toString())
        setCurrentGroupSetting("directionForward", directionForward.toString())
    }
    fun setFilter(value: String) { filterMode = StudyFilterMode.normalize(value); setCurrentGroupSetting("filterMode", filterMode) }
    fun setTag(value: String) { selectedTag = value; setCurrentGroupSetting("selectedTag", value) }
    fun setUseRange(value: Boolean) { useRange = value; setCurrentGroupSetting("useRange", value.toString()) }
    fun setRangeStart(value: String) { rangeStart = value.filter(Char::isDigit).take(6); setCurrentGroupSetting("rangeStart", rangeStart) }
    fun setRangeEnd(value: String) { rangeEnd = value.filter(Char::isDigit).take(6); setCurrentGroupSetting("rangeEnd", rangeEnd) }
    fun setQuizCount(value: Int) { quizCount = value; setCurrentGroupSetting("quizCount", value.toString()) }
    fun setTimeLimitSeconds(value: Int) {
        timeLimitSeconds = value.takeIf { it in TIME_LIMIT_OPTIONS } ?: 0
        setCurrentGroupSetting("timeLimitSeconds", timeLimitSeconds.toString())
    }
    fun setUiLanguage(value: UiLanguage) {
        uiLanguage = value
        setSetting("uiLanguage", value.code)
    }
    fun setThemeMode(value: ThemeMode) {
        themeMode = value
        setSetting("themeMode", value.name.lowercase())
        applyTheme(darkTheme)
    }
    fun setDarkTheme(value: Boolean) = setThemeMode(if (value) ThemeMode.DARK else ThemeMode.LIGHT)
    fun setEvenStudyLayout(value: Boolean) { evenStudyLayout = value; setSetting("evenStudyLayout", value.toString()) }
    fun setTextScale(value: Float) { textScale = value.coerceIn(0.8f, 1.4f); setSetting("textScale", textScale.toString()) }
    fun setTtsEnabled(value: Boolean) { ttsEnabled = value; setSetting("ttsEnabled", value.toString()) }
    fun setTtsVolume(value: Double) { ttsVolume = value.coerceIn(0.0, 1.0); setSetting("ttsVolume", ttsVolume.toString()) }
    fun setSoundVolume(value: Double) { soundVolume = value.coerceIn(0.0, 1.0); setSetting("soundVolume", soundVolume.toString()) }

    // Sound effects (SFX Kit, CC0). Volume 0 in settings is silent;
    // playback only ever starts from a user action or the answer
    // timer the user enabled, never on page load.
    fun playEffect(kind: String) {
        if (soundVolume > 0.0) playSoundEffect(kind, soundVolume)
    }

    fun playTimerTick() = playEffect("tick")

    // Settings slider preview so the volume can be judged by ear.
    fun previewSound() = playEffect("correct")

    fun importCsv() {
        pickTextFile(".csv,text/csv,text/plain") { filename, text ->
            pendingCsvImport = PendingCsvImport(filename.substringBeforeLast('.').ifBlank { strings.newWordbookDefault }, text)
        }
    }

    fun cancelCsvImport() { pendingCsvImport = null }

    fun confirmCsvImport(name: String, language: String) {
        val pending = pendingCsvImport ?: return
        if (name.isBlank()) return
        pendingCsvImport = null
        scope.launch {
            runBusy(strings.loadingCsv) {
                val normalizedName = name.trim().take(200)
                val id = repository.importCsv(normalizedName, language, pending.text)
                selectGroup(repository.groupsDirect().firstOrNull { it.id == id })
                notice = strings.addedWordbook(normalizedName)
            }
        }
    }

    fun combineGroups(groupIds: List<Long>, name: String, language: String) {
        scope.launch {
            runBusy(strings.combining) {
                val normalizedName = name.trim().take(200)
                val id = repository.combine(groupIds, normalizedName, language)
                selectGroup(repository.groupsDirect().firstOrNull { it.id == id })
                notice = strings.createdWordbook(normalizedName)
            }
        }
    }

    // CSV leaves the app through the share sheet; shareTextFile falls back
    // to a plain download where the Web Share API is unavailable.
    fun shareCsv() {
        val group = selectedGroup ?: return
        scope.launch {
            try {
                val csv = repository.exportCsv(group.id)
                val filename = "${safeFilename(group.name)}.csv"
                shareTextFile(filename, csv, "text/csv;charset=utf-8")
            } catch (error: Throwable) {
                notice = strings.csvExportFailed(localizedErrorText(uiLanguage, error))
            }
        }
    }

    fun exportStudyArchive() {
        scope.launch {
            runBusy(strings.creatingArchive) {
                archiveService.export()
                notice = strings.archiveSaved
            }
        }
    }

    fun importStudyArchive() {
        pickStudyArchive { entriesJson, error ->
            if (error.isNotBlank()) {
                notice = strings.archiveOpenFailed(localizedErrorText(uiLanguage, error))
                return@pickStudyArchive
            }
            scope.launch {
                runBusy(strings.verifyingArchive) {
                    val (merged, added) = archiveService.import(entriesJson)
                    notice = strings.archiveLoaded(merged, added)
                }
            }
        }
    }

    fun renameGroup(name: String, language: String) {
        val group = selectedGroup ?: return
        if (name.isBlank()) return
        scope.launch {
            try {
                val updated = group.copy(name = name.trim().take(200), language = StudyLanguage.normalize(language))
                repository.updateGroup(updated)
                selectedGroup = updated
                notice = strings.groupUpdated
            } catch (error: Throwable) { notice = strings.updateFailed(localizedErrorText(uiLanguage, error)) }
        }
    }

    fun updateWord(word: WordRecord) {
        if (word.term.isBlank() || word.meaning.isBlank()) return
        scope.launch {
            try { repository.updateWord(word); notice = strings.wordUpdated }
            catch (error: Throwable) { notice = strings.updateFailed(localizedErrorText(uiLanguage, error)) }
        }
    }

    fun deleteSelectedGroup() {
        val group = selectedGroup ?: return
        scope.launch {
            runBusy(strings.deleting) {
                repository.deleteGroup(group.id)
                selectGroup(null)
                screen = WebScreen.DASHBOARD
                notice = strings.deletedWordbook(group.name)
            }
        }
    }

    fun resetProgress() {
        val group = selectedGroup ?: return
        scope.launch {
            try { repository.resetProgress(group.id); notice = strings.progressResetDone }
            catch (error: Throwable) { notice = strings.resetFailed(localizedErrorText(uiLanguage, error)) }
        }
    }

    fun startStudy() {
        val source = words.let { all ->
            val ranged = if (useRange) {
                val start = (rangeStart.toIntOrNull() ?: 1).coerceAtLeast(1)
                val end = (rangeEnd.toIntOrNull() ?: all.size).coerceAtLeast(start)
                all.drop(start - 1).take(end - start + 1)
            } else all
            ranged.filter { WordTags.matches(it.tag, selectedTag) }
        }
        val selected = StudyFilterMode.select(source, filterMode)
            .let { if (quizCount == 100_000) it else it.take(quizCount) }
        if (selected.isEmpty()) {
            notice = strings.noMatchingWords
            return
        }
        stopMistakesPlaylist()
        questions = QuizQuestionFactory.create(selected, words, directionForward, multipleChoice)
        currentIndex = 0
        score = 0
        answer = ""
        checked = false
        correct = false
        screen = WebScreen.STUDY
        preloadSoundEffects()
        playEffect("tap")
        speakCurrent()
    }

    fun submitAnswer(value: String) {
        if (checked || value.isBlank()) return
        val question = questions.getOrNull(currentIndex) ?: return
        answer = value
        correct = AnswerNormalizer.matches(value, question.correctAnswer)
        checked = true
        if (correct) score += 1
        playEffect(if (correct) "correct" else "wrong")
        scope.launch {
            try { repository.recordResult(question.word.id, correct) }
            catch (error: Throwable) { notice = strings.resultSaveFailed(localizedErrorText(uiLanguage, error)) }
        }
    }

    // Time ran out: record as incorrect and reveal the answer, same as a
    // wrong submission but without requiring any input.
    fun timeoutAnswer() {
        if (checked) return
        val question = questions.getOrNull(currentIndex) ?: return
        answer = strings.timeUp
        correct = false
        checked = true
        playEffect("timeout")
        scope.launch {
            try { repository.recordResult(question.word.id, false) }
            catch (error: Throwable) { notice = strings.resultSaveFailed(localizedErrorText(uiLanguage, error)) }
        }
    }

    fun nextQuestion() {
        if (!checked) return
        if (currentIndex + 1 >= questions.size) {
            screen = WebScreen.SUMMARY
            playEffect("complete")
            return
        }
        playEffect("tap")
        currentIndex += 1
        checked = false
        answer = ""
        correct = false
        speakCurrent()
    }

    fun stopStudy() { screen = WebScreen.DASHBOARD }

    // Speech failures are surfaced once per language per session instead
    // of failing silently on every question (e.g. browsers with no voice).
    private val speechNoticeShownFor = mutableSetOf<String>()

    private fun reportSpeechStatus(language: String, status: String, always: Boolean = false) {
        if (status.isEmpty()) return
        if (!always && !speechNoticeShownFor.add(language)) return
        notice = if (status == "no-voice" || status == "unsupported") {
            strings.speechNoVoice
        } else {
            strings.speechFailed
        }
    }

    fun speakCurrent() {
        if (!ttsEnabled) return
        val question = questions.getOrNull(currentIndex) ?: return
        val group = selectedGroup ?: return
        // Before answering, read the question as shown. After answering,
        // read the term in the group's language so pronunciation can be
        // checked even in reverse (Japanese question) mode.
        val (text, language) = if (checked) {
            question.word.term to StudyLanguage.fromCode(group.language).speechTag
        } else if (question.directionForward) {
            question.questionText to StudyLanguage.fromCode(group.language).speechTag
        } else {
            question.questionText to "ja-JP"
        }
        val speechText = speechText(text)
        if (language != null && speechText.isNotBlank()) {
            speak(speechText, language, ttsVolume) { status -> reportSpeechStatus(language, status) }
        }
    }

    // Settings diagnostics: which voices the browser exposes, plus an
    // audible test that always reports failure.
    var speechInfoText by mutableStateOf("")
        private set

    fun refreshSpeechInfo() {
        speechInfoText = runCatching { speechInfo() }.getOrDefault("")
    }

    fun testSpeech() {
        refreshSpeechInfo()
        speak("Hello, this is a speech test.", "en-US", ttsVolume.coerceAtLeast(0.5)) { status ->
            reportSpeechStatus("en-US", status, always = true)
        }
    }


    // --- Recent-mistakes listening (流し聞き) ---
    // Plays term (group language) then meaning (Japanese) for each word,
    // chaining on speakAndWait completion. Media Session metadata and a
    // silent-audio keep-alive are set so lock-screen controls work and
    // the OS treats the page as playing media; a Wake Lock is held
    // while playing. speechSynthesis background behaviour still depends
    // on the browser (Android Chrome generally continues, iOS Safari
    // may suspend when locked).
    var mistakesPlaylistActive by mutableStateOf(false)
        private set
    var mistakesPlaylistPaused by mutableStateOf(false)
        private set
    var mistakesPlayingIndex by mutableStateOf(-1)
        private set
    private var mistakesPlaylistJob: Job? = null
    private var mistakesPlaylistGeneration = 0

    fun startMistakesPlaylist(fromIndex: Int = 0) {
        val items = recentMistakes
        if (items.isEmpty()) return
        runMistakesPlaylist(fromIndex.coerceIn(0, items.lastIndex), single = false)
    }

    // Tapping a word reads just that word (term, then meaning), or jumps
    // to it when the playlist is already running.
    fun speakMistakeAt(index: Int) {
        if (index !in recentMistakes.indices) return
        runMistakesPlaylist(index, single = !mistakesPlaylistActive)
    }

    fun toggleMistakesPlaylistPause() {
        if (!mistakesPlaylistActive) return
        if (mistakesPlaylistPaused) {
            mistakesPlaylistPaused = false
            resumeSpeech()
        } else {
            mistakesPlaylistPaused = true
            pauseSpeech()
        }
        updateMistakesMediaSession()
    }

    fun nextMistake() {
        if (!mistakesPlaylistActive) return
        val next = mistakesPlayingIndex + 1
        if (next > recentMistakes.lastIndex) stopMistakesPlaylist()
        else runMistakesPlaylist(next, single = false)
    }

    fun previousMistake() {
        if (!mistakesPlaylistActive) return
        runMistakesPlaylist((mistakesPlayingIndex - 1).coerceAtLeast(0), single = false)
    }

    fun stopMistakesPlaylist() {
        if (!mistakesPlaylistActive && mistakesPlaylistJob == null) return
        mistakesPlaylistGeneration += 1
        mistakesPlaylistJob?.cancel()
        mistakesPlaylistJob = null
        mistakesPlaylistActive = false
        mistakesPlaylistPaused = false
        mistakesPlayingIndex = -1
        stopSpeech()
        clearMediaSession()
        setPlaybackKeepAlive(sessionActive = false, wakeActive = false)
    }

    private fun runMistakesPlaylist(fromIndex: Int, single: Boolean) {
        val group = selectedGroup ?: return
        val items = recentMistakes
        if (items.isEmpty()) return
        mistakesPlaylistGeneration += 1
        val generation = mistakesPlaylistGeneration
        mistakesPlaylistJob?.cancel()
        stopSpeech()
        mistakesPlaylistActive = true
        mistakesPlaylistPaused = false
        mistakesPlaylistJob = scope.launch {
            val termLanguage = StudyLanguage.fromCode(group.language).speechTag
            val volume = ttsVolume.coerceAtLeast(0.5)
            var index = fromIndex
            while (index in items.indices && generation == mistakesPlaylistGeneration) {
                val word = items[index]
                mistakesPlayingIndex = index
                updateMistakesMediaSession()
                setPlaybackKeepAlive(sessionActive = true, wakeActive = !mistakesPlaylistPaused)
                val failure = speakMistakeWord(word, termLanguage, volume)
                if (generation != mistakesPlaylistGeneration) return@launch
                if (failure != null) {
                    // No voice / speech failure: stop and tell the user
                    // instead of silently skipping through the list.
                    reportSpeechStatus(termLanguage ?: "ja-JP", failure, always = true)
                    break
                }
                if (single) break
                pauseAwareDelay(MISTAKES_WORD_PAUSE_MS)
                awaitPlaylistResumed()
                index += 1
            }
            if (generation == mistakesPlaylistGeneration) stopMistakesPlaylist()
        }
    }

    // Returns a failure status, or null when the word was read (or there
    // was nothing to read in one of the two parts).
    // Pause must also hold between utterances: while paused, do not
    // start the next word/meaning even if the inter-word delay elapsed.
    private suspend fun awaitPlaylistResumed() {
        while (mistakesPlaylistPaused && mistakesPlaylistActive) delay(100)
    }

    private suspend fun pauseAwareDelay(totalMs: Long) {
        var elapsed = 0L
        while (elapsed < totalMs) {
            awaitPlaylistResumed()
            val step = minOf(50L, totalMs - elapsed)
            delay(step)
            if (!mistakesPlaylistPaused) elapsed += step
        }
    }

    private suspend fun speakMistakeWord(word: WordRecord, termLanguage: String?, volume: Double): String? {
        awaitPlaylistResumed()
        if (termLanguage != null && speechText(word.term).isNotBlank()) {
            val status = speakAndWaitSuspend(word.term, termLanguage, volume)
            if (status.isNotEmpty()) return status
            pauseAwareDelay(MISTAKES_TERM_MEANING_PAUSE_MS)
        }
        awaitPlaylistResumed()
        if (speechText(word.meaning).isNotBlank()) {
            val status = speakAndWaitSuspend(word.meaning, "ja-JP", volume)
            if (status.isNotEmpty()) return status
        }
        return null
    }

    private suspend fun speakAndWaitSuspend(text: String, language: String, volume: Double): String =
        suspendCancellableCoroutine { continuation ->
            speakAndWait(speechText(text), language, volume) { status ->
                if (continuation.isActive) continuation.resume(status)
            }
            continuation.invokeOnCancellation { stopSpeech() }
        }

    private fun updateMistakesMediaSession() {
        val word = recentMistakes.getOrNull(mistakesPlayingIndex)
        setMediaSession(
            title = word?.term.orEmpty(),
            artist = word?.meaning.orEmpty(),
            album = selectedGroup?.name.orEmpty(),
            playing = mistakesPlaylistActive && !mistakesPlaylistPaused,
        ) { action ->
            when (action) {
                "play" -> if (mistakesPlaylistPaused) toggleMistakesPlaylistPause()
                "pause" -> if (!mistakesPlaylistPaused) toggleMistakesPlaylistPause()
                "stop" -> stopMistakesPlaylist()
                "nexttrack" -> nextMistake()
                "previoustrack" -> previousMistake()
            }
        }
        setPlaybackKeepAlive(
            sessionActive = mistakesPlaylistActive,
            wakeActive = mistakesPlaylistActive && !mistakesPlaylistPaused,
        )
    }

    // Latest result incorrect, newest first, capped at 200. Derived from
    // existing per-word fields; no history table is introduced.
    val recentMistakes: List<WordRecord>
        get() = words
            .filter { it.studyCount > 0 && !it.isCorrectLast }
            .sortedByDescending { it.lastStudiedAt }
            .take(200)
    val learned: Int get() = words.count(StudyProgress::isLearned)
    val vague: Int get() = words.count(StudyProgress::isVague)
    val review: Int get() = words.size - learned - vague
    val currentRound: Int get() = StudyRound.current(words)
    val tags: List<String> get() = listOf("すべて") + WordTags.allTags(words.map { it.tag }).sorted()

    private suspend fun runBusy(label: String, block: suspend () -> Unit) {
        isBusy = true
        bootstrapProgress = label
        try { block() }
        catch (error: Throwable) { notice = localizedErrorText(uiLanguage, error).ifBlank { strings.genericFailure } }
        finally { isBusy = false }
    }

    private fun setCurrentGroupSetting(key: String, value: String) {
        selectedGroup?.let { setSetting("group.${it.id}.$key", value) }
    }
}

private fun settingBoolean(key: String, default: Boolean): Boolean =
    getSetting(key)?.toBooleanStrictOrNull() ?: default

private fun groupSetting(groupId: Long, key: String): String? = getSetting("group.$groupId.$key")
private fun groupBoolean(groupId: Long, key: String, default: Boolean): Boolean =
    groupSetting(groupId, key)?.toBooleanStrictOrNull() ?: default

val TIME_LIMIT_OPTIONS = setOf(0, 5, 10, 15, 30, 60)

private const val MISTAKES_TERM_MEANING_PAUSE_MS = 350L
private const val MISTAKES_WORD_PAUSE_MS = 700L

private fun safeFilename(value: String): String = value.replace(Regex("[\\/:*?\"<>|]"), "_").take(100)

// Seconds at or below which the answer timer turns urgent (red,
// thicker bar, tick each second): the last fifth of the limit,
// clamped so short limits still warn and long ones do not warn
// for a long stretch.
fun timerUrgentThresholdSeconds(limitSeconds: Int): Double =
    (limitSeconds * 0.2).coerceIn(3.0, 5.0)

// Remaining time in tenths of a second, rounded up so the display
// never reads 0.0 before the limit actually expires.
fun formatRemainingTenths(remainingMs: Double): String {
    val tenths = kotlin.math.ceil(remainingMs.coerceAtLeast(0.0) / 100.0).toInt()
    return "${tenths / 10}.${tenths % 10}"
}

// Wordbooks write the blank in a phrase pattern with a tilde
// (e.g. "too ～ for", "～について聞く"). That mark is for the eye
// only: passed to speech synthesis it is read aloud as "tilde".
// Replace every tilde-like character with a space for speech, then
// tidy the spacing. The displayed term/meaning is unchanged.
fun speechText(text: String): String =
    text.replace(Regex("[~〜～∼∽⁓]"), " ")
        .replace(Regex("\\s+"), " ")
        .replace(Regex(" ([,.!?;:、。！？；：）)」』】])"), "$1")
        .replace(Regex("([（「『【]) "), "$1")
        .trim()
