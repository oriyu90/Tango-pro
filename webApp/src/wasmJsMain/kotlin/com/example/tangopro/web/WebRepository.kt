package com.example.tangopro.web

import androidx.room3.Room
import androidx.room3.withWriteTransaction
import com.example.tangopro.csv.CsvCodec
import com.example.tangopro.domain.BundledGroupCatalog
import com.example.tangopro.domain.StudyLanguage
import com.example.tangopro.model.StudyGroupRecord
import com.example.tangopro.model.WordRecord
import com.example.tangopro.sqlite.createSQLiteWasmDriver
import com.example.tangopro.web.data.AppMeta
import com.example.tangopro.web.data.TangoWebDatabase
import com.example.tangopro.web.data.WebStudyGroup
import com.example.tangopro.web.data.WebWord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class WebRepository private constructor(private val database: TangoWebDatabase) {
    private val dao = database.wordDao()

    val groups: Flow<List<StudyGroupRecord>> = dao.observeGroups().map { groups -> groups.map(WebStudyGroup::record) }
    val rounds: Flow<Map<Long, Int>> = dao.observeRounds().map { rows ->
        rows.associate { it.groupId to (it.minimumStudyCount.coerceAtLeast(0) + 1) }
    }
    val groupStats: Flow<Map<Long, com.example.tangopro.web.data.WebGroupStats>> =
        dao.observeGroupStats().map { rows -> rows.associateBy { it.groupId } }

    fun words(groupId: Long): Flow<List<WordRecord>> = dao.observeWords(groupId).map { words -> words.map(WebWord::record) }
    suspend fun wordsDirect(groupId: Long): List<WordRecord> = dao.getWords(groupId).map(WebWord::record)
    suspend fun groupsDirect(): List<StudyGroupRecord> = dao.getGroups().map(WebStudyGroup::record)
    suspend fun tags(groupId: Long): List<String> = dao.getTags(groupId)

    suspend fun bootstrapBundledGroups(onProgress: (Int, Int) -> Unit) {
        val existingNames = dao.getGroups().mapTo(mutableSetOf()) { it.name }
        BundledGroupCatalog.all.forEachIndexed { index, spec ->
            val marker = "bundled.${spec.id}"
            if (spec.isLegacy || dao.getMeta(marker) != null || spec.isPresentIn(existingNames)) {
                markBundledDecided(spec.id)
            } else {
                val groupId = importCsv(spec.displayName, spec.language, fetchBundledCsv(spec.assetFileName), appendAtEnd = true)
                existingNames += spec.displayName
                dao.putMeta(AppMeta(marker, bundledGroupMarker(groupId)))
                markContentVersion(spec)
            }
            onProgress(index + 1, BundledGroupCatalog.all.size)
        }
    }

    // Renamed standard books: an app-imported book (identified by
    // its recorded group id, never by name alone, so a same-name
    // user book is untouched) still carrying a legacyName is
    // renamed to the current display name. Covers the 2026-12-31
    // legacy English books ("<old name>（旧）") and the 2027-01-01
    // English rename to "Lv.<n><stage>英単熟語". History is kept;
    // the user renamed themselves is left alone.
    suspend fun renameLegacyBundledGroups() {
        val groups = dao.getGroups()
        val names = groups.mapTo(mutableSetOf()) { it.name }
        for (spec in BundledGroupCatalog.all.filter { it.isLegacy || it.renameImported }) {
            val groupId = bundledMarkerGroupId(dao.getMeta("bundled.${spec.id}")) ?: continue
            val group = groups.firstOrNull { it.id == groupId } ?: continue
            if (group.name in spec.legacyNames && spec.displayName !in names) {
                dao.updateGroup(group.copy(name = spec.displayName))
                names -= group.name
                names += spec.displayName
            }
        }
    }

    // Standard-book content replacement (same id and display
    // name, catalog contentVersion bumped; 2027-01-01 English
    // books v1 -> v2). Books this app imported (recorded group
    // id only, so same-name user books and the （旧） legacy books
    // are never touched) are reconciled to the new CSV contents
    // on launch: a term that remains keeps its row and study
    // history, including a term that moved to another book
    // updated in the same pass; meaning/tag/pronunciation follow
    // the new CSV; new terms are added unstudied; terms no
    // longer in the standard contents are removed with the book
    // contents. All CSVs are fetched before anything is
    // mutated, and the whole reconciliation is one transaction,
    // so a failure leaves the previous contents and version
    // untouched for a retry on the next launch. Books the user
    // declined or deleted are not re-imported; importing one
    // later records the current content version directly.
    // storedVersionOverride exists so tests can simulate a user
    // who imported the previous contents.
    suspend fun syncBundledContentUpdates(
        loadCsv: suspend (String) -> String = ::fetchBundledCsv,
        storedVersionOverride: Int? = null,
    ) {
        val groupIds = dao.getGroups().mapTo(mutableSetOf()) { it.id }
        val targets = mutableListOf<Pair<com.example.tangopro.domain.BundledGroupSpec, Long>>()
        for (spec in BundledGroupCatalog.all.filter { !it.isLegacy && it.contentVersion > 1 }) {
            val stored = storedVersionOverride
                ?: dao.getMeta(contentVersionKey(spec.id))?.toIntOrNull()
                ?: 1
            if (stored >= spec.contentVersion) continue
            val groupId = bundledMarkerGroupId(dao.getMeta("bundled.${spec.id}"))
            if (groupId == null || groupId !in groupIds) {
                markContentVersion(spec)
            } else {
                targets += spec to groupId
            }
        }
        if (targets.isEmpty()) return
        val newRows = targets.associate { (spec, _) -> spec.id to parseCsvRows(loadCsv(spec.assetFileName)) }
        database.withWriteTransaction {
            val pool = targets.flatMap { (_, groupId) -> dao.getWords(groupId) }
            val usedIds = mutableSetOf<Long>()
            for ((spec, groupId) in targets) {
                for (row in newRows.getValue(spec.id)) {
                    val match = pool.firstOrNull {
                        it.id !in usedIds && it.english == row[0] && it.groupId == groupId
                    } ?: pool.firstOrNull { it.id !in usedIds && it.english == row[0] }
                    if (match != null) {
                        usedIds += match.id
                        val updated = match.copy(
                            groupId = groupId,
                            japanese = row[1],
                            tag = row[2],
                            pronunciation = row[3],
                        )
                        if (updated != match) dao.updateWord(updated)
                    } else {
                        dao.insertWords(
                            listOf(
                                WebWord(
                                    groupId = groupId,
                                    english = row[0],
                                    japanese = row[1],
                                    tag = row[2],
                                    pronunciation = row[3],
                                )
                            )
                        )
                    }
                }
                markContentVersion(spec)
            }
            pool.filter { it.id !in usedIds }.forEach { dao.deleteWord(it.id) }
        }
    }

    private suspend fun markContentVersion(spec: com.example.tangopro.domain.BundledGroupSpec) {
        dao.putMeta(AppMeta(contentVersionKey(spec.id), spec.contentVersion.toString()))
    }

    // Record a catalog entry as decided. The marker value is
    // "group:<id>" when this app imported the book (so a renamed
    // book is still recognised as the same standard book), or "1"
    // when it was declined / blocked by a same-name user book. A
    // recorded group id is never overwritten with "1".
    private suspend fun markBundledDecided(specId: String) {
        val key = "bundled.$specId"
        if (bundledMarkerGroupId(dao.getMeta(key)) == null) dao.putMeta(AppMeta(key, "1"))
    }

    // --- Setup (first run and catalog additions) ---
    // Two app_meta rows drive the setup screen; no schema change.
    // setup.started is recorded when the setup screen is first shown,
    // setup.completed when it finishes or is skipped. Every catalog
    // entry decided in setup (selected, declined, already present, or
    // blocked by a same-name user wordbook) gets a bundled.<id> marker.
    // Therefore a later catalog addition is exactly an entry with no
    // marker and no same-name group: existing users see setup once for
    // that addition, and completing/skipping marks it decided so it is
    // not shown again. User-created/imported groups are never renamed,
    // overwritten, deleted, or merged by this flow; a same-name user
    // group takes precedence and blocks the standard book.
    //
    // Visibility (management screen) is a separate app_meta row,
    // hidden.<id> = the hidden group id ("0" / absent = visible).
    // Hiding never deletes the group or its study history; it only
    // removes it from the dashboard list until shown again. A hidden
    // book keeps its bundled.<id> marker, so setup never re-offers
    // or re-imports it.
    suspend fun setupInfo(): SetupInfo {
        val groups = dao.getGroups()
        val existingNames = groups.mapTo(mutableSetOf()) { it.name }
        val groupIds = groups.mapTo(mutableSetOf()) { it.id }
        val decidedIds = mutableSetOf<String>()
        val presentById = mutableSetOf<String>()
        val hiddenIds = mutableSetOf<String>()
        val hiddenGroupIds = mutableSetOf<Long>()
        for (spec in BundledGroupCatalog.all) {
            val marker = dao.getMeta("bundled.${spec.id}")
            if (marker != null) decidedIds += spec.id
            val markerGroupId = bundledMarkerGroupId(marker)
            if (markerGroupId != null && markerGroupId in groupIds) presentById += spec.id
            val hiddenGroupId = dao.getMeta("hidden.${spec.id}")?.toLongOrNull()
            if (hiddenGroupId != null && hiddenGroupId in groupIds) {
                hiddenIds += spec.id
                hiddenGroupIds += hiddenGroupId
            }
        }
        val presentByName = BundledGroupCatalog.all
            .filter { it.isPresentIn(existingNames) }
            .mapTo(mutableSetOf()) { it.id }
        // A hidden book is present by definition (its group id is
        // recorded), even if it was renamed after import.
        val presentIds = presentByName + presentById + hiddenIds
        val nameConflictIds = (presentByName - decidedIds) - presentById
        val pendingIds = BundledGroupCatalog.all
            // Legacy (superseded) books are never offered to users
            // who do not already have them.
            .filter { !it.isLegacy && it.id !in decidedIds && it.id !in presentIds }
            .mapTo(mutableSetOf()) { it.id }
        return SetupInfo(
            setupStarted = dao.getMeta(SETUP_STARTED_KEY) == "1",
            setupCompleted = dao.getMeta(SETUP_COMPLETED_KEY) == "1",
            hasGroups = groups.isNotEmpty(),
            hasBundledMarker = decidedIds.isNotEmpty(),
            pendingBundledIds = pendingIds,
            addedBundledIds = presentIds intersect decidedIds,
            nameConflictBundledIds = nameConflictIds,
            hiddenBundledIds = hiddenIds,
            hiddenGroupIds = hiddenGroupIds,
        )
    }

    suspend fun markSetupStarted() = dao.putMeta(AppMeta(SETUP_STARTED_KEY, "1"))

    suspend fun markSetupCompleted() = dao.putMeta(AppMeta(SETUP_COMPLETED_KEY, "1"))

    // Import only the selected bundled books, mark every catalog entry
    // (selected or declined) as decided, and complete setup. Idempotent:
    // books already present by name are kept, never duplicated, so a
    // crash mid-setup can safely re-run completion.
    suspend fun completeSetup(
        selectedIds: Set<String>,
        onProgress: (Int, Int) -> Unit,
        loadCsv: suspend (String) -> String = ::fetchBundledCsv,
    ) {
        renameLegacyBundledGroups()
        val groups = dao.getGroups()
        val existingNames = groups.mapTo(mutableSetOf()) { it.name }
        val groupIds = groups.mapTo(mutableSetOf()) { it.id }
        BundledGroupCatalog.all.forEachIndexed { index, spec ->
            val markerGroupId = bundledMarkerGroupId(dao.getMeta("bundled.${spec.id}"))
            val alreadyPresent = spec.isPresentIn(existingNames) ||
                (markerGroupId != null && markerGroupId in groupIds)
            if (spec.isLegacy) {
                // Update setup choice for existing users: checked
                // keeps the old book visible, unchecked hides it
                // (never deletes it or its history). A legacy book
                // the user does not have is never imported.
                // Marker-identified group, or (for users who
                // imported before group ids were recorded) the
                // exact old-name group the user just saw labelled
                // （旧） in this setup and chose to show/hide.
                val standardGroup = groups.firstOrNull { it.id == markerGroupId }
                    ?: groups.firstOrNull { it.name in spec.allNames }
                if (standardGroup != null) {
                    if (standardGroup.name in spec.legacyNames &&
                        groups.none { it.name == spec.displayName }
                    ) {
                        dao.updateGroup(standardGroup.copy(name = spec.displayName))
                    }
                    dao.putMeta(AppMeta("bundled.${spec.id}", bundledGroupMarker(standardGroup.id)))
                    dao.putMeta(
                        AppMeta(
                            "hidden.${spec.id}",
                            if (spec.id in selectedIds) "0" else standardGroup.id.toString(),
                        ),
                    )
                } else {
                    markBundledDecided(spec.id)
                }
            } else if (spec.id in selectedIds && !alreadyPresent) {
                val groupId = importCsv(spec.displayName, spec.language, loadCsv(spec.assetFileName), appendAtEnd = true)
                existingNames += spec.displayName
                groupIds += groupId
                dao.putMeta(AppMeta("bundled.${spec.id}", bundledGroupMarker(groupId)))
                markContentVersion(spec)
            } else {
                markBundledDecided(spec.id)
            }
            onProgress(index + 1, BundledGroupCatalog.all.size)
        }
        markSetupCompleted()
    }

    // Skip: no bundled books now; all are marked decided so the next
    // launch does not auto-import them. They can be added later.
    suspend fun skipSetup() {
        BundledGroupCatalog.all.forEach { spec ->
            markBundledDecided(spec.id)
        }
        markSetupCompleted()
    }

    // Management screen: make exactly the checked standard books
    // visible. A checked book that is not imported yet is imported;
    // a checked hidden book is shown again with its history intact;
    // an unchecked imported book is hidden (never deleted). A
    // same-name user book keeps precedence and is never hidden,
    // imported over, or otherwise touched. Idempotent.
    suspend fun applyBundledVisibility(
        visibleIds: Set<String>,
        onProgress: (Int, Int) -> Unit,
        loadCsv: suspend (String) -> String = ::fetchBundledCsv,
    ) {
        renameLegacyBundledGroups()
        // Legacy exact-old-name groups (pre-marker imports) are
        // renamed here, on the user's management action.
        run {
            val current = dao.getGroups()
            val names = current.mapTo(mutableSetOf()) { it.name }
            for (spec in BundledGroupCatalog.all.filter { it.isLegacy }) {
                val group = current.firstOrNull { it.name in spec.legacyNames } ?: continue
                if (spec.displayName !in names) {
                    dao.updateGroup(group.copy(name = spec.displayName))
                    names += spec.displayName
                }
            }
        }
        val groups = dao.getGroups().toMutableList()
        BundledGroupCatalog.all.forEachIndexed { index, spec ->
            val marker = dao.getMeta("bundled.${spec.id}")
            val markerGroupId = bundledMarkerGroupId(marker)
            val hiddenGroupId = dao.getMeta("hidden.${spec.id}")?.toLongOrNull()
            // The standard book itself: the group this app imported
            // (by recorded id), the hidden group, or — for books
            // imported before group ids were recorded — the same-name
            // group of an already-decided entry. A same-name group
            // with no decision marker is the user's own book and
            // keeps precedence.
            val standardGroup = groups.firstOrNull { it.id == markerGroupId }
                ?: groups.firstOrNull { it.id == hiddenGroupId }
                ?: if (marker != null || spec.isLegacy) {
                    groups.firstOrNull { it.name in spec.allNames }
                } else null
            val nameConflict = standardGroup == null &&
                spec.isPresentIn(groups.mapTo(mutableSetOf()) { it.name })
            when {
                nameConflict -> markBundledDecided(spec.id)
                spec.id in visibleIds -> {
                    if (standardGroup == null && spec.isLegacy) {
                        // Superseded book the user does not have:
                        // never import it for a new user.
                        dao.putMeta(AppMeta("hidden.${spec.id}", "0"))
                        markBundledDecided(spec.id)
                    } else if (standardGroup == null) {
                        val groupId = importCsv(
                            spec.displayName, spec.language,
                            loadCsv(spec.assetFileName), appendAtEnd = true,
                        )
                        groups += WebStudyGroup(groupId, spec.displayName, 0, spec.language, 0)
                        dao.putMeta(AppMeta("bundled.${spec.id}", bundledGroupMarker(groupId)))
                        markContentVersion(spec)
                    } else {
                        dao.putMeta(AppMeta("bundled.${spec.id}", bundledGroupMarker(standardGroup.id)))
                    }
                    dao.putMeta(AppMeta("hidden.${spec.id}", "0"))
                }
                standardGroup != null -> {
                    dao.putMeta(AppMeta("hidden.${spec.id}", standardGroup.id.toString()))
                    dao.putMeta(AppMeta("bundled.${spec.id}", bundledGroupMarker(standardGroup.id)))
                }
                else -> {
                    // Not imported and not checked: declined for now,
                    // still addable later from this screen.
                    dao.putMeta(AppMeta("hidden.${spec.id}", "0"))
                    markBundledDecided(spec.id)
                }
            }
            onProgress(index + 1, BundledGroupCatalog.all.size)
        }
        markSetupCompleted()
    }

    // Add one bundled book after setup (settings / empty state).
    // Returns false when a group with the same name already exists.
    suspend fun addBundledGroup(
        specId: String,
        loadCsv: suspend (String) -> String = ::fetchBundledCsv,
    ): Boolean {
        val spec = BundledGroupCatalog.all.firstOrNull { it.id == specId } ?: return false
        if (spec.isLegacy) {
            markBundledDecided(spec.id)
            return false
        }
        if (spec.isPresentIn(dao.getGroups().mapTo(mutableSetOf()) { it.name })) {
            markBundledDecided(spec.id)
            return false
        }
        val groupId = importCsv(spec.displayName, spec.language, loadCsv(spec.assetFileName), appendAtEnd = true)
        dao.putMeta(AppMeta("bundled.${spec.id}", bundledGroupMarker(groupId)))
        markContentVersion(spec)
        dao.putMeta(AppMeta("hidden.${spec.id}", "0"))
        return true
    }

    suspend fun importCsv(name: String, language: String, text: String, appendAtEnd: Boolean = false): Long {
        val rows = parseCsvRows(text)
        require(rows.isNotEmpty()) { "no-valid-words" }
        require(name.isNotBlank() && name.length <= 200) { "invalid-wordbook-name" }
        val normalizedLanguage = StudyLanguage.normalize(language)
        return database.withWriteTransaction {
            val groups = dao.getGroups()
            val order = if (appendAtEnd) (groups.maxOfOrNull { it.sortOrder } ?: -1) + 1
            else (groups.minOfOrNull { it.sortOrder } ?: 1) - 1
            val groupId = dao.insertGroup(
                WebStudyGroup(
                    name = name,
                    createdAt = epochMillis().toLong(),
                    language = normalizedLanguage,
                    sortOrder = order,
                )
            )
            rows.chunked(5_000).forEach { chunk ->
                dao.insertWords(chunk.map { fields ->
                    WebWord(
                        groupId = groupId,
                        english = fields[0],
                        japanese = fields[1],
                        tag = fields[2],
                        pronunciation = fields[3],
                    )
                })
            }
            groupId
        }
    }

    suspend fun updateGroup(group: StudyGroupRecord) {
        dao.updateGroup(group.entity())
    }

    suspend fun updateWord(word: WordRecord) {
        dao.updateWord(word.entity())
    }

    suspend fun deleteGroup(groupId: Long) = database.withWriteTransaction { dao.deleteGroupWithWords(groupId) }
    suspend fun resetProgress(groupId: Long) = dao.resetProgress(groupId)

    suspend fun recordResult(wordId: Long, correct: Boolean) {
        check(dao.recordStudyResult(wordId, correct, epochMillis().toLong()) == 1) { "result-save-failed" }
    }

    suspend fun exportCsv(groupId: Long): String = CsvCodec.serializeRows(
        dao.getWords(groupId).map { listOf(it.english, it.japanese, it.tag, it.pronunciation) }
    )

    suspend fun combine(groupIds: List<Long>, name: String, language: String): Long {
        val ids = groupIds.distinct()
        require(ids.size >= 2) { "select-two-or-more" }
        val rows = ids.flatMap { dao.getWords(it) }
            .distinctBy { listOf(it.english, it.japanese, it.tag, it.pronunciation) }
        val csv = CsvCodec.serializeRows(rows.map { listOf(it.english, it.japanese, it.tag, it.pronunciation) })
        return importCsv(name, language, csv)
    }

    suspend fun importArchive(groups: List<ImportedArchiveGroup>): Pair<Int, Int> = database.withWriteTransaction {
        val localGroups = dao.getGroups().toMutableList()
        val localCsv = localGroups.associateWith { group ->
            CsvCodec.serializeRows(dao.getWords(group.id).map { listOf(it.english, it.japanese, it.tag, it.pronunciation) })
        }.toMutableMap()
        val names = localGroups.mapTo(mutableSetOf()) { it.name }
        var merged = 0
        var added = 0
        groups.forEach { incoming ->
            val matching = localCsv.entries.firstOrNull { it.value == incoming.canonicalCsv }?.key
            if (matching != null) {
                val localWords = dao.getWords(matching.id)
                incoming.words.forEachIndexed { index, word ->
                    val local = localWords[index]
                    val latestIncoming = when {
                        local.studyCount == 0 && word.studyCount > 0 -> word
                        word.studyCount == 0 -> null
                        local.studyCount == 0 -> word
                        word.lastStudiedAt > local.lastStudiedAt -> word
                        word.lastStudiedAt < local.lastStudiedAt -> null
                        word.studyCount > local.studyCount -> word
                        else -> null
                    }
                    val mergedWord = local.copy(
                        studyCount = maxOf(local.studyCount, word.studyCount),
                        isCorrectLast = latestIncoming?.isCorrectLast ?: local.isCorrectLast,
                        lastStudiedAt = maxOf(local.lastStudiedAt, word.lastStudiedAt),
                    )
                    if (mergedWord != local) dao.updateWord(mergedWord)
                }
                merged += 1
            } else {
                var resolvedName = incoming.name
                var suffix = 2
                while (resolvedName in names) resolvedName = "${incoming.name} ${suffix++}"
                names += resolvedName
                val sortOrder = (localGroups.minOfOrNull { it.sortOrder } ?: 1) - 1
                val groupId = dao.insertGroup(WebStudyGroup(0, resolvedName, epochMillis().toLong(), incoming.language, sortOrder))
                incoming.words.chunked(5_000).forEach { chunk ->
                    dao.insertWords(chunk.map { word -> word.copy(id = 0, groupId = groupId) })
                }
                val newGroup = WebStudyGroup(groupId, resolvedName, epochMillis().toLong(), incoming.language, sortOrder)
                localGroups += newGroup
                localCsv[newGroup] = incoming.canonicalCsv
                added += 1
            }
        }
        merged to added
    }

    companion object {
        fun open(databaseName: String = "tango-pro.db"): WebRepository {
            require(databaseName.isNotBlank() && '/' !in databaseName && '\\' !in databaseName) { "invalid-database-name" }
            val builder = if (databaseName == ":memory:") {
                Room.inMemoryDatabaseBuilder<TangoWebDatabase>()
            } else {
                Room.databaseBuilder<TangoWebDatabase>(databaseName)
            }
            val database = builder
                .setDriver(createSQLiteWasmDriver())
                .setSingleConnectionPool()
                .build()
            return WebRepository(database)
        }
    }
}

data class SetupInfo(
    val setupStarted: Boolean,
    val setupCompleted: Boolean,
    val hasGroups: Boolean,
    val hasBundledMarker: Boolean,
    val pendingBundledIds: Set<String> = emptySet(),
    val addedBundledIds: Set<String> = emptySet(),
    val nameConflictBundledIds: Set<String> = emptySet(),
    // Imported standard books currently hidden from the dashboard
    // (management screen). Their groups and history are kept.
    val hiddenBundledIds: Set<String> = emptySet(),
    val hiddenGroupIds: Set<Long> = emptySet(),
) {
    val isExistingUser: Boolean get() = hasGroups || hasBundledMarker

    // Show setup for a true first run, an unfinished setup, or once
    // when a newly added catalog book has not been decided yet. After
    // completion/skip every current catalog entry has a marker, so
    // pendingBundledIds is empty until the catalog grows again.
    val needsSetup: Boolean
        get() = pendingBundledIds.isNotEmpty() ||
            (!setupCompleted && (setupStarted || !isExistingUser))

    // Existing users (including pre-setup users with only their own
    // books) get the "new standard wordbooks" wording. A first setup
    // left unfinished still counts as the first setup.
    val isReturningSetup: Boolean
        get() = setupCompleted || hasBundledMarker || (hasGroups && !setupStarted)
}

private fun parseCsvRows(text: String): List<List<String>> =
    CsvCodec.parse(text, maxRecords = 100_000).mapNotNull { fields ->
        if (fields.size < 2) return@mapNotNull null
        val term = fields[0].trim()
        val meaning = fields[1].trim()
        if (term.isBlank() || meaning.isBlank()) return@mapNotNull null
        listOf(term, meaning, fields.getOrElse(2) { "" }.trim(), fields.getOrElse(3) { "" }.trim())
    }

private fun contentVersionKey(specId: String): String = "bundled.$specId.contentVersion"

private const val SETUP_STARTED_KEY = "setup.started"
private const val SETUP_COMPLETED_KEY = "setup.completed"

// bundled.<id> marker values: "1" = decided without an imported
// group (declined / name conflict / pre-existing book), or
// "group:<id>" = the group this app imported for the catalog entry.
private fun bundledGroupMarker(groupId: Long): String = "group:$groupId"
private fun bundledMarkerGroupId(marker: String?): Long? =
    marker?.removePrefix("group:")?.takeIf { marker.startsWith("group:") }?.toLongOrNull()

data class ImportedArchiveGroup(
    val name: String,
    val language: String,
    val words: List<WebWord>,
    val canonicalCsv: String,
)

private fun WebStudyGroup.record() = StudyGroupRecord(id, name, createdAt, language, sortOrder)
private fun WebWord.record() = WordRecord(
    id = id,
    groupId = groupId,
    term = english,
    meaning = japanese,
    tag = tag,
    pronunciation = pronunciation,
    studyCount = studyCount,
    isCorrectLast = isCorrectLast,
    lastStudiedAt = lastStudiedAt,
)
private fun StudyGroupRecord.entity() = WebStudyGroup(id, name, createdAt, language, sortOrder)
private fun WordRecord.entity() = WebWord(
    id, groupId, term, meaning, tag, pronunciation, studyCount, isCorrectLast, lastStudiedAt
)
