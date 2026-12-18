package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BlockType
import com.example.data.DatabaseRecord
import com.example.data.DatabaseViewType
import com.example.data.FolioDatabase
import com.example.data.FolioPage
import com.example.data.FolioRepository
import com.example.data.MarkdownExporter
import com.example.data.PageBlock
import com.example.data.PageFontStyle
import com.example.data.RecordPriority
import com.example.data.RecordStatus
import com.example.data.TemplateBlockSpec
import com.example.data.ThemeMode
import com.example.data.UiState
import com.example.data.WorkspaceMeta
import com.example.data.WorkspaceTemplate
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SyncStatus(val label: String) {
    SYNCED("Synced"),
    SAVING("Saving..."),
    ERROR("Sync error")
}

@OptIn(ExperimentalCoroutinesApi::class)
class FolioViewModel(
    private val repository: FolioRepository,
    val currentUserId: String,
    userDisplayName: String?
) : ViewModel() {

    private val _selectedPageId = MutableStateFlow<String?>(null)
    val selectedPageId: StateFlow<String?> = _selectedPageId.asStateFlow()

    private val _selectedDatabaseId = MutableStateFlow<String?>(null)
    val selectedDatabaseId: StateFlow<String?> = _selectedDatabaseId.asStateFlow()

    private val _syncStatus = MutableStateFlow(SyncStatus.SYNCED)
    val syncStatus: StateFlow<SyncStatus> = _syncStatus.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    val workspaceMeta: StateFlow<WorkspaceMeta?> = repository.observeWorkspaceMeta(currentUserId)
        .catch { error ->
            if (isPureCancellation(error)) throw error
            Log.w(TAG, "Failed observing workspace meta", unwrapFirestoreError(error))
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = null
        )

    val pagesState: StateFlow<UiState<List<FolioPage>>> = repository.observePages(currentUserId)
        .map<List<FolioPage>, UiState<List<FolioPage>>> { UiState.Success(it) }
        .catch { error ->
            if (isPureCancellation(error)) throw error
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing pages", root)
            emit(UiState.Error(root.message ?: "Unable to load pages"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val activeBlocksState: StateFlow<UiState<List<PageBlock>>> = _selectedPageId
        .flatMapLatest { pageId ->
            if (pageId.isNullOrBlank()) {
                flowOf<UiState<List<PageBlock>>>(UiState.Success(emptyList()))
            } else {
                repository.observeBlocks(currentUserId, pageId)
                    .map<List<PageBlock>, UiState<List<PageBlock>>> { UiState.Success(it) }
                    .catch { error ->
                        if (isPureCancellation(error)) throw error
                        val root = unwrapFirestoreError(error)
                        Log.w(TAG, "Error observing blocks for $pageId", root)
                        emit(UiState.Error(root.message ?: "Unable to load blocks"))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val databasesState: StateFlow<UiState<List<FolioDatabase>>> = repository.observeDatabases(currentUserId)
        .map<List<FolioDatabase>, UiState<List<FolioDatabase>>> { UiState.Success(it) }
        .catch { error ->
            if (isPureCancellation(error)) throw error
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing databases", root)
            emit(UiState.Error(root.message ?: "Unable to load databases"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val activeRecordsState: StateFlow<UiState<List<DatabaseRecord>>> = _selectedDatabaseId
        .flatMapLatest { dbId ->
            if (dbId.isNullOrBlank()) {
                flowOf<UiState<List<DatabaseRecord>>>(UiState.Success(emptyList()))
            } else {
                repository.observeRecords(currentUserId, dbId)
                    .map<List<DatabaseRecord>, UiState<List<DatabaseRecord>>> { UiState.Success(it) }
                    .catch { error ->
                        if (isPureCancellation(error)) throw error
                        val root = unwrapFirestoreError(error)
                        Log.w(TAG, "Error observing records for $dbId", root)
                        emit(UiState.Error(root.message ?: "Unable to load database records"))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    init {
        viewModelScope.launch {
            val res = repository.ensureWorkspaceSeeded(userDisplayName)
            if (res.isFailure) {
                emitMessage("Offline or unable to initialize starter pages yet.")
            }
        }
    }

    fun selectPage(pageId: String?) {
        _selectedPageId.value = pageId
    }

    fun selectDatabase(dbId: String?) {
        _selectedDatabaseId.value = dbId
    }

    fun setThemeMode(mode: ThemeMode) {
        launchMutation {
            repository.updateThemeMode(mode)
        }
    }

    fun createNewPage(
        title: String = "Untitled",
        icon: String = "📄",
        coverKey: String = "",
        parentPageId: String = "",
        openImmediately: Boolean = true,
        onCreated: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _syncStatus.value = SyncStatus.SAVING
            val res = repository.createPage(
                title = title,
                icon = icon,
                coverKey = coverKey,
                parentPageId = parentPageId,
                starterBlocks = listOf(TemplateBlockSpec(BlockType.PARAGRAPH, ""))
            )
            res.onSuccess { newId ->
                _syncStatus.value = SyncStatus.SYNCED
                if (openImmediately) {
                    _selectedPageId.value = newId
                }
                onCreated(newId)
            }.onFailure { err ->
                _syncStatus.value = SyncStatus.ERROR
                emitMessage(err.localizedMessage ?: "Failed to create page")
            }
        }
    }

    fun createSubPageBlock(parentPageId: String, title: String, icon: String = "📄", position: Long) {
        viewModelScope.launch {
            _syncStatus.value = SyncStatus.SAVING
            val pageRes = repository.createPage(
                title = title.ifBlank { "Untitled Sub-page" },
                icon = icon,
                parentPageId = parentPageId,
                starterBlocks = listOf(TemplateBlockSpec(BlockType.PARAGRAPH, ""))
            )
            pageRes.onSuccess { childId ->
                val blockRes = repository.addBlock(
                    pageId = parentPageId,
                    blockType = BlockType.SUBPAGE,
                    content = title.ifBlank { "Untitled Sub-page" },
                    secondaryContent = icon,
                    linkedPageId = childId,
                    position = position
                )
                if (blockRes.isSuccess) {
                    _syncStatus.value = SyncStatus.SYNCED
                    emitMessage("Sub-page created")
                } else {
                    _syncStatus.value = SyncStatus.ERROR
                    emitMessage("Sub-page created, but link failed")
                }
            }.onFailure { err ->
                _syncStatus.value = SyncStatus.ERROR
                emitMessage(err.localizedMessage ?: "Failed to create sub-page")
            }
        }
    }

    fun createFromTemplate(template: WorkspaceTemplate, onCreated: (String) -> Unit = {}) {
        viewModelScope.launch {
            _syncStatus.value = SyncStatus.SAVING
            val res = repository.createPageFromTemplate(template)
            res.onSuccess { id ->
                _syncStatus.value = SyncStatus.SYNCED
                _selectedPageId.value = id
                emitMessage("Created from \"${template.title}\" template")
                onCreated(id)
            }.onFailure { err ->
                _syncStatus.value = SyncStatus.ERROR
                emitMessage(err.localizedMessage ?: "Failed to apply template")
            }
        }
    }

    fun updatePageTitle(pageId: String, title: String) {
        launchMutation { repository.updatePageFields(pageId, mapOf("title" to title.take(200))) }
    }

    fun updatePageIcon(pageId: String, icon: String) {
        launchMutation { repository.updatePageFields(pageId, mapOf("icon" to icon.take(16))) }
    }

    fun updatePageCover(pageId: String, coverKey: String, coverUri: String = "") {
        launchMutation {
            repository.updatePageFields(
                pageId,
                mapOf("coverKey" to coverKey.take(40), "coverUri" to coverUri.take(500))
            )
        }
    }

    fun updatePageFontStyle(pageId: String, style: PageFontStyle) {
        launchMutation { repository.updatePageFields(pageId, mapOf("fontStyle" to style.name)) }
    }

    fun updatePageFullWidth(pageId: String, fullWidth: Boolean) {
        launchMutation { repository.updatePageFields(pageId, mapOf("fullWidth" to fullWidth)) }
    }

    fun updatePageSmallText(pageId: String, smallText: Boolean) {
        launchMutation { repository.updatePageFields(pageId, mapOf("smallText" to smallText)) }
    }

    fun updatePageTags(pageId: String, tags: List<String>) {
        val clean = tags.map { it.trim().take(24) }.filter { it.isNotEmpty() }.distinct().take(10)
        launchMutation { repository.updatePageFields(pageId, mapOf("tags" to clean)) }
    }

    fun updatePageSnippet(pageId: String, snippet: String) {
        launchMutation { repository.updatePageFields(pageId, mapOf("snippet" to snippet.trim().take(220))) }
    }

    fun toggleFavoritePage(page: FolioPage) {
        launchMutation {
            repository.updatePageFields(page.id, mapOf("favorite" to !page.favorite))
        }
    }

    fun movePageToTrash(page: FolioPage, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _syncStatus.value = SyncStatus.SAVING
            val res = repository.updatePageFields(page.id, mapOf("trashed" to true, "favorite" to false))
            res.onSuccess {
                _syncStatus.value = SyncStatus.SYNCED
                if (_selectedPageId.value == page.id) _selectedPageId.value = null
                emitMessage("Moved \"${page.title.ifBlank { "Untitled" }}\" to Trash")
                onDone()
            }.onFailure { err ->
                _syncStatus.value = SyncStatus.ERROR
                emitMessage(err.localizedMessage ?: "Failed to move page to Trash")
            }
        }
    }

    fun restorePageFromTrash(page: FolioPage) {
        launchMutation(successMsg = "Restored \"${page.title.ifBlank { "Untitled" }}\"") {
            repository.updatePageFields(page.id, mapOf("trashed" to false))
        }
    }

    fun deletePageForever(pageId: String) {
        launchMutation(successMsg = "Page deleted permanently") {
            repository.deletePagePermanently(pageId)
        }
    }

    fun emptyTrash(trashedPages: List<FolioPage>) {
        if (trashedPages.isEmpty()) return
        launchMutation(successMsg = "Trash emptied") {
            repository.emptyTrash(trashedPages.map { it.id })
        }
    }

    fun duplicatePage(page: FolioPage, blocks: List<PageBlock>, onDuplicated: (String) -> Unit = {}) {
        viewModelScope.launch {
            _syncStatus.value = SyncStatus.SAVING
            val res = repository.duplicatePage(page, blocks)
            res.onSuccess { newId ->
                _syncStatus.value = SyncStatus.SYNCED
                emitMessage("Page duplicated")
                onDuplicated(newId)
            }.onFailure { err ->
                _syncStatus.value = SyncStatus.ERROR
                emitMessage(err.localizedMessage ?: "Failed to duplicate page")
            }
        }
    }

    // -------------------- Blocks --------------------

    fun addBlock(pageId: String, type: BlockType, position: Long) {
        if (type == BlockType.SUBPAGE) {
            createSubPageBlock(pageId, "Untitled Sub-page", "📄", position)
            return
        }
        launchMutation {
            repository.addBlock(pageId = pageId, blockType = type, position = position)
        }
    }

    fun updateBlockContent(pageId: String, blockId: String, content: String, updateSnippet: Boolean = false) {
        viewModelScope.launch {
            _syncStatus.value = SyncStatus.SAVING
            val res = repository.updateBlockFields(pageId, blockId, mapOf("content" to content.take(10_000)))
            if (updateSnippet && content.isNotBlank()) {
                repository.updatePageFields(pageId, mapOf("snippet" to content.trim().take(220)))
            }
            _syncStatus.value = if (res.isSuccess) SyncStatus.SYNCED else SyncStatus.ERROR
        }
    }

    fun updateBlockSecondary(pageId: String, blockId: String, secondaryContent: String) {
        launchMutation {
            repository.updateBlockFields(pageId, blockId, mapOf("secondaryContent" to secondaryContent.take(4_000)))
        }
    }

    fun updateBlockColorTag(pageId: String, blockId: String, colorTag: String) {
        launchMutation {
            repository.updateBlockFields(pageId, blockId, mapOf("colorTag" to colorTag.take(32)))
        }
    }

    fun toggleBlockChecked(pageId: String, block: PageBlock) {
        launchMutation {
            repository.updateBlockFields(pageId, block.id, mapOf("checked" to !block.checked))
        }
    }

    fun toggleBlockExpanded(pageId: String, block: PageBlock) {
        launchMutation {
            repository.updateBlockFields(pageId, block.id, mapOf("expanded" to !block.expanded))
        }
    }

    fun convertBlockType(pageId: String, block: PageBlock, newType: BlockType) {
        val updates = mutableMapOf<String, Any>("blockType" to newType.name)
        if (newType == BlockType.CALLOUT && block.colorTag.isBlank()) {
            updates["colorTag"] = "warm"
            if (block.secondaryContent.isBlank()) updates["secondaryContent"] = "💡"
        }
        if (newType == BlockType.CODE && block.secondaryContent.isBlank()) {
            updates["secondaryContent"] = "kotlin"
        }
        if (newType == BlockType.TOGGLE) {
            updates["expanded"] = true
        }
        launchMutation { repository.updateBlockFields(pageId, block.id, updates) }
    }

    fun duplicateBlock(pageId: String, block: PageBlock) {
        launchMutation {
            repository.addBlock(
                pageId = pageId,
                blockType = block.resolvedType,
                content = block.content,
                secondaryContent = block.secondaryContent,
                colorTag = block.colorTag,
                linkedPageId = block.linkedPageId,
                position = (block.position + 1L).coerceAtMost(1_000_000L)
            )
        }
    }

    fun deleteBlock(pageId: String, blockId: String) {
        launchMutation { repository.deleteBlock(pageId, blockId) }
    }

    fun moveBlockUp(pageId: String, blocks: List<PageBlock>, index: Int) {
        if (index <= 0 || index >= blocks.size) return
        val current = blocks[index]
        val prev = blocks[index - 1]
        val newCurrentPos = if (prev.position == current.position) (index - 1).toLong() else prev.position
        val newPrevPos = if (prev.position == current.position) index.toLong() else current.position
        launchMutation {
            repository.swapBlockPositions(pageId, current.id, newCurrentPos, prev.id, newPrevPos)
        }
    }

    fun moveBlockDown(pageId: String, blocks: List<PageBlock>, index: Int) {
        if (index < 0 || index >= blocks.size - 1) return
        val current = blocks[index]
        val next = blocks[index + 1]
        val newCurrentPos = if (next.position == current.position) (index + 1).toLong() else next.position
        val newNextPos = if (next.position == current.position) index.toLong() else current.position
        launchMutation {
            repository.swapBlockPositions(pageId, current.id, newCurrentPos, next.id, newNextPos)
        }
    }

    // -------------------- Databases --------------------

    fun createDatabase(
        title: String,
        icon: String,
        description: String,
        defaultView: DatabaseViewType,
        onCreated: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _syncStatus.value = SyncStatus.SAVING
            val res = repository.createDatabase(title, icon, description, defaultView)
            res.onSuccess { dbId ->
                _syncStatus.value = SyncStatus.SYNCED
                _selectedDatabaseId.value = dbId
                emitMessage("Database \"$title\" created")
                onCreated(dbId)
            }.onFailure { err ->
                _syncStatus.value = SyncStatus.ERROR
                emitMessage(err.localizedMessage ?: "Failed to create database")
            }
        }
    }

    fun updateDatabaseView(dbId: String, viewType: DatabaseViewType) {
        launchMutation {
            repository.updateDatabaseFields(dbId, mapOf("defaultView" to viewType.name))
        }
    }

    fun toggleFavoriteDatabase(db: FolioDatabase) {
        launchMutation {
            repository.updateDatabaseFields(db.id, mapOf("favorite" to !db.favorite))
        }
    }

    fun deleteDatabase(dbId: String, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            _syncStatus.value = SyncStatus.SAVING
            val res = repository.deleteDatabase(dbId)
            res.onSuccess {
                _syncStatus.value = SyncStatus.SYNCED
                if (_selectedDatabaseId.value == dbId) _selectedDatabaseId.value = null
                emitMessage("Database deleted")
                onDeleted()
            }.onFailure { err ->
                _syncStatus.value = SyncStatus.ERROR
                emitMessage(err.localizedMessage ?: "Failed to delete database")
            }
        }
    }

    fun createRecord(
        dbId: String,
        title: String,
        notes: String,
        status: RecordStatus,
        priority: RecordPriority,
        dueDate: String,
        tags: List<String>
    ) {
        launchMutation(successMsg = "Item added") {
            repository.createRecord(dbId, title, notes, status, priority, dueDate, tags)
        }
    }

    fun updateRecord(
        dbId: String,
        recordId: String,
        title: String,
        notes: String,
        status: RecordStatus,
        priority: RecordPriority,
        dueDate: String,
        tags: List<String>
    ) {
        launchMutation {
            repository.updateRecordFields(
                dbId,
                recordId,
                mapOf(
                    "title" to title.trim().ifEmpty { "Untitled Item" }.take(200),
                    "notes" to notes.trim().take(4000),
                    "status" to status.name,
                    "priority" to priority.name,
                    "dueDate" to dueDate.trim().take(32),
                    "tags" to tags.take(8).map { it.trim().take(24) }.filter { it.isNotEmpty() }
                )
            )
        }
    }

    fun moveRecordStatus(dbId: String, recordId: String, newStatus: RecordStatus) {
        launchMutation {
            repository.updateRecordFields(dbId, recordId, mapOf("status" to newStatus.name))
        }
    }

    fun deleteRecord(dbId: String, recordId: String) {
        launchMutation(successMsg = "Item removed") {
            repository.deleteRecord(dbId, recordId)
        }
    }

    // -------------------- Export --------------------

    fun buildPageMarkdown(page: FolioPage, blocks: List<PageBlock>): String =
        MarkdownExporter.exportPage(page, blocks)

    fun buildWorkspaceMarkdown(pages: List<FolioPage>, databases: List<FolioDatabase>): String =
        MarkdownExporter.exportWorkspaceSummary(pages, databases)

    fun notifyMessage(message: String) {
        emitMessage(message)
    }

    private fun launchMutation(
        successMsg: String? = null,
        block: suspend () -> Result<*>
    ) {
        viewModelScope.launch {
            _syncStatus.value = SyncStatus.SAVING
            val res = block()
            res.onSuccess {
                _syncStatus.value = SyncStatus.SYNCED
                if (successMsg != null) emitMessage(successMsg)
            }.onFailure { err ->
                _syncStatus.value = SyncStatus.ERROR
                emitMessage(err.localizedMessage ?: "Could not save changes")
            }
        }
    }

    private fun emitMessage(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    private fun unwrapFirestoreError(error: Throwable): Throwable =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull() ?: error

    private fun isPureCancellation(error: Throwable): Boolean {
        val fsErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        return fsErr == null && error is CancellationException
    }

    private companion object {
        const val TAG = "FolioVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
