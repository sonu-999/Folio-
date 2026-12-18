package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.ViewKanban
import androidx.compose.material.icons.outlined.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DatabaseRecord
import com.example.data.DatabaseViewType
import com.example.data.FolioDatabase
import com.example.data.RecordPriority
import com.example.data.RecordStatus
import com.example.data.UiState
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.PriorityBadge
import com.example.ui.components.StatusPill

private enum class RecordSort(val label: String) {
    ORDER("Default"),
    PRIORITY("Priority"),
    TITLE("Title"),
    DUE("Due Date")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DatabaseDetailScreen(
    database: FolioDatabase?,
    recordsState: UiState<List<DatabaseRecord>>,
    onBack: () -> Unit,
    onChangeView: (String, DatabaseViewType) -> Unit,
    onCreateRecord: (String, String, String, RecordStatus, RecordPriority, String, List<String>) -> Unit,
    onUpdateRecord: (String, String, String, String, RecordStatus, RecordPriority, String, List<String>) -> Unit,
    onMoveRecordStatus: (String, String, RecordStatus) -> Unit,
    onDeleteRecord: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    if (database == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            TextButton(onClick = onBack) { Text("Database not found — go back") }
        }
        return
    }

    var activeView by remember(database.id) { mutableStateOf(database.resolvedView) }
    var statusFilter by remember { mutableStateOf<RecordStatus?>(null) }
    var sortMode by remember { mutableStateOf(RecordSort.ORDER) }
    var editingRecord by remember { mutableStateOf<DatabaseRecord?>(null) }
    var creatingInStatus by remember { mutableStateOf<RecordStatus?>(null) }

    val allRecords = remember(recordsState) {
        (recordsState as? UiState.Success)?.data.orEmpty()
    }
    val filteredRecords = remember(allRecords, statusFilter, sortMode) {
        val base = if (statusFilter == null) allRecords else allRecords.filter { it.resolvedStatus == statusFilter }
        when (sortMode) {
            RecordSort.ORDER -> base.sortedBy { it.position }
            RecordSort.PRIORITY -> base.sortedByDescending { it.resolvedPriority.rank }
            RecordSort.TITLE -> base.sortedBy { it.title.lowercase() }
            RecordSort.DUE -> base.sortedBy { it.dueDate.ifBlank { "9999-99-99" } }
        }
    }

    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("db_detail_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text(database.icon.ifBlank { "🗂️" }, fontSize = 22.sp)
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = database.title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${allRecords.size} items",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // View Switcher (Board / Table / List)
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                DatabaseViewType.entries.forEachIndexed { idx, vt ->
                    val icon = when (vt) {
                        DatabaseViewType.TABLE -> Icons.Outlined.TableChart
                        DatabaseViewType.BOARD -> Icons.Outlined.ViewKanban
                        DatabaseViewType.LIST -> Icons.Outlined.ViewList
                    }
                    SegmentedButton(
                        selected = activeView == vt,
                        onClick = {
                            activeView = vt
                            onChangeView(database.id, vt)
                        },
                        shape = SegmentedButtonDefaults.itemShape(idx, DatabaseViewType.entries.size),
                        icon = {
                            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag("db_view_${vt.name.lowercase()}")
                    ) {
                        Text(vt.label)
                    }
                }
            }

            // Filter & Sort Chips
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                if (activeView != DatabaseViewType.BOARD) {
                    FilterChip(
                        selected = statusFilter == null,
                        onClick = { statusFilter = null },
                        label = { Text("All") }
                    )
                    RecordStatus.entries.forEach { st ->
                        FilterChip(
                            selected = statusFilter == st,
                            onClick = { statusFilter = if (statusFilter == st) null else st },
                            label = { Text(st.label) }
                        )
                    }
                }
                RecordSort.entries.forEach { sm ->
                    FilterChip(
                        selected = sortMode == sm,
                        onClick = { sortMode = sm },
                        label = { Text("Sort: ${sm.label}") }
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            when (recordsState) {
                is UiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    Box(Modifier.padding(20.dp)) {
                        EmptyStatePanel(
                            icon = Icons.Outlined.TableChart,
                            title = "Could not load records",
                            subtitle = recordsState.message
                        )
                    }
                }
                is UiState.Success -> {
                    when (activeView) {
                        DatabaseViewType.BOARD -> {
                            LazyRow(
                                contentPadding = PaddingValues(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(RecordStatus.entries) { columnStatus ->
                                    val colItems = filteredRecords.filter { it.resolvedStatus == columnStatus }
                                    KanbanColumn(
                                        status = columnStatus,
                                        items = colItems,
                                        onAddItem = { creatingInStatus = columnStatus },
                                        onEditItem = { editingRecord = it },
                                        onMoveStatus = { rec, next ->
                                            onMoveRecordStatus(database.id, rec.id, next)
                                        }
                                    )
                                }
                            }
                        }
                        DatabaseViewType.TABLE -> {
                            if (filteredRecords.isEmpty()) {
                                Box(Modifier.padding(20.dp)) {
                                    EmptyStatePanel(
                                        icon = Icons.Outlined.TableChart,
                                        title = "No rows yet",
                                        subtitle = "Add your first item to populate the table.",
                                        actionLabel = "Add Item",
                                        onAction = { creatingInStatus = RecordStatus.TO_DO }
                                    )
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .horizontalScroll(rememberScrollState())
                                ) {
                                    // Header Row
                                    Row(
                                        modifier = Modifier
                                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                            .padding(horizontal = 16.dp, vertical = 12.dp)
                                    ) {
                                        Text("Title", Modifier.width(200.dp), style = MaterialTheme.typography.labelLarge)
                                        Text("Status", Modifier.width(120.dp), style = MaterialTheme.typography.labelLarge)
                                        Text("Priority", Modifier.width(96.dp), style = MaterialTheme.typography.labelLarge)
                                        Text("Due Date", Modifier.width(110.dp), style = MaterialTheme.typography.labelLarge)
                                        Text("Tags", Modifier.width(140.dp), style = MaterialTheme.typography.labelLarge)
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                                    LazyColumn(contentPadding = PaddingValues(bottom = 96.dp)) {
                                        items(filteredRecords, key = { it.id }) { rec ->
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .clickable { editingRecord = rec }
                                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                                            ) {
                                                Text(
                                                    text = rec.title,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.width(200.dp).padding(end = 8.dp)
                                                )
                                                Box(Modifier.width(120.dp)) {
                                                    StatusPill(status = rec.resolvedStatus)
                                                }
                                                Box(Modifier.width(96.dp)) {
                                                    PriorityBadge(priority = rec.resolvedPriority)
                                                }
                                                Text(
                                                    text = rec.dueDate.ifBlank { "—" },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.width(110.dp)
                                                )
                                                Text(
                                                    text = rec.tags.joinToString(", ") { "#$it" }.ifBlank { "—" },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.width(140.dp)
                                                )
                                            }
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                        }
                                    }
                                }
                            }
                        }
                        DatabaseViewType.LIST -> {
                            if (filteredRecords.isEmpty()) {
                                Box(Modifier.padding(20.dp)) {
                                    EmptyStatePanel(
                                        icon = Icons.Outlined.ViewList,
                                        title = "No matching items",
                                        subtitle = "Try clearing filters or add a new item.",
                                        actionLabel = "Add Item",
                                        onAction = { creatingInStatus = RecordStatus.TO_DO }
                                    )
                                }
                            } else {
                                LazyColumn(
                                    contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(filteredRecords, key = { it.id }) { rec ->
                                        Surface(
                                            color = MaterialTheme.colorScheme.surface,
                                            shape = RoundedCornerShape(14.dp),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { editingRecord = rec }
                                        ) {
                                            Column(Modifier.padding(14.dp)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Text(
                                                        text = rec.title,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    PriorityBadge(rec.resolvedPriority)
                                                }
                                                if (rec.notes.isNotBlank()) {
                                                    Spacer(Modifier.height(4.dp))
                                                    Text(
                                                        text = rec.notes,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Spacer(Modifier.height(10.dp))
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    StatusPill(rec.resolvedStatus)
                                                    if (rec.dueDate.isNotBlank()) {
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            Icon(
                                                                Icons.Outlined.CalendarToday,
                                                                contentDescription = null,
                                                                modifier = Modifier.size(13.dp),
                                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                            Spacer(Modifier.width(4.dp))
                                                            Text(
                                                                rec.dueDate,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                    }
                                                    rec.tags.forEach { tag ->
                                                        Surface(
                                                            color = MaterialTheme.colorScheme.surfaceContainer,
                                                            shape = RoundedCornerShape(6.dp)
                                                        ) {
                                                            Text(
                                                                "#$tag",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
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
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { creatingInStatus = RecordStatus.TO_DO },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("add_record_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Add database item")
        }
    }

    val createStatus = creatingInStatus
    if (createStatus != null) {
        RecordEditorSheet(
            initial = null,
            defaultStatus = createStatus,
            onSave = { title, notes, status, priority, dueDate, tags ->
                onCreateRecord(database.id, title, notes, status, priority, dueDate, tags)
                creatingInStatus = null
            },
            onDelete = null,
            onDismiss = { creatingInStatus = null }
        )
    }

    val editTarget = editingRecord
    if (editTarget != null) {
        RecordEditorSheet(
            initial = editTarget,
            defaultStatus = editTarget.resolvedStatus,
            onSave = { title, notes, status, priority, dueDate, tags ->
                onUpdateRecord(database.id, editTarget.id, title, notes, status, priority, dueDate, tags)
                editingRecord = null
            },
            onDelete = {
                onDeleteRecord(database.id, editTarget.id)
                editingRecord = null
            },
            onDismiss = { editingRecord = null }
        )
    }
}

@Composable
private fun KanbanColumn(
    status: RecordStatus,
    items: List<DatabaseRecord>,
    onAddItem: () -> Unit,
    onEditItem: (DatabaseRecord) -> Unit,
    onMoveStatus: (DatabaseRecord, RecordStatus) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.width(272.dp)
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(status = status)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = items.size.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onAddItem) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add item to ${status.label}", modifier = Modifier.size(18.dp))
                }
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 84.dp)
            ) {
                items(items, key = { it.id }) { rec ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onEditItem(rec) }
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(
                                text = rec.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (rec.notes.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = rec.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PriorityBadge(rec.resolvedPriority)
                                if (rec.dueDate.isNotBlank()) {
                                    Text(
                                        text = rec.dueDate,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            ) {
                                RecordStatus.entries.filter { it != status }.forEach { target ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier.clickable { onMoveStatus(rec, target) }
                                    ) {
                                        Text(
                                            text = "→ ${target.label}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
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
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun RecordEditorSheet(
    initial: DatabaseRecord?,
    defaultStatus: RecordStatus,
    onSave: (title: String, notes: String, status: RecordStatus, priority: RecordPriority, dueDate: String, tags: List<String>) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }
    var status by remember { mutableStateOf(initial?.resolvedStatus ?: defaultStatus) }
    var priority by remember { mutableStateOf(initial?.resolvedPriority ?: RecordPriority.MEDIUM) }
    var dueDate by remember { mutableStateOf(initial?.dueDate.orEmpty()) }
    var tagsText by remember { mutableStateOf(initial?.tags?.joinToString(", ").orEmpty()) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Text(
                text = if (initial == null) "New Item" else "Edit Item",
                style = MaterialTheme.typography.titleLarge
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(200) },
                label = { Text("Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("record_title_input")
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(4000) },
                label = { Text("Notes") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )
            Text("Status", style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RecordStatus.entries.forEach { st ->
                    FilterChip(
                        selected = status == st,
                        onClick = { status = st },
                        label = { Text(st.label) }
                    )
                }
            }
            Text("Priority", style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RecordPriority.entries.forEach { pr ->
                    FilterChip(
                        selected = priority == pr,
                        onClick = { priority = pr },
                        label = { Text(pr.label) }
                    )
                }
            }
            OutlinedTextField(
                value = dueDate,
                onValueChange = { dueDate = it.take(32) },
                label = { Text("Due Date (e.g. 2026-12-30)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = tagsText,
                onValueChange = { tagsText = it },
                label = { Text("Tags (comma separated)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)
            ) {
                if (onDelete != null) {
                    OutlinedButton(
                        onClick = onDelete,
                        modifier = Modifier.height(50.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Delete,
                            contentDescription = "Delete item",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Button(
                    onClick = {
                        val tags = tagsText.split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(8)
                        onSave(title.ifBlank { "Untitled Item" }, notes, status, priority, dueDate, tags)
                    },
                    modifier = Modifier.weight(1f).height(50.dp).testTag("save_record_button")
                ) {
                    Text(if (initial == null) "Add Item" else "Save Changes")
                }
            }
        }
    }
}
