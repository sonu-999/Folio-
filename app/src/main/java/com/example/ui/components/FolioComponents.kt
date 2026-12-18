package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.HorizontalRule
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Title
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.BlockType
import com.example.data.DatabaseViewType
import com.example.data.FolioPage
import com.example.data.RecordPriority
import com.example.data.RecordStatus
import com.example.data.WorkspaceTemplate
import com.example.data.WorkspaceTemplates
import com.example.ui.theme.CalloutAmberDark
import com.example.ui.theme.CalloutAmberLight
import com.example.ui.theme.CalloutRoseDark
import com.example.ui.theme.CalloutRoseLight
import com.example.ui.theme.CalloutSageDark
import com.example.ui.theme.CalloutSageLight
import com.example.ui.theme.CalloutSlateDark
import com.example.ui.theme.CalloutSlateLight
import com.example.ui.theme.CalloutWarmDark
import com.example.ui.theme.CalloutWarmLight
import com.example.ui.theme.FolioSage
import com.example.ui.theme.FolioSlate
import com.example.ui.theme.FolioTerracotta
import com.example.ui.theme.PriorityHigh
import com.example.ui.theme.PriorityLow
import com.example.ui.theme.PriorityMedium
import com.example.ui.theme.PriorityUrgent
import com.example.ui.theme.StatusDoneBgLight
import com.example.ui.theme.StatusDoneLight
import com.example.ui.theme.StatusProgressBgLight
import com.example.ui.theme.StatusProgressLight
import com.example.ui.theme.StatusReviewBgLight
import com.example.ui.theme.StatusReviewLight
import com.example.ui.theme.StatusTodoBgLight
import com.example.ui.theme.StatusTodoLight

fun blockTypeIcon(type: BlockType): ImageVector = when (type) {
    BlockType.PARAGRAPH -> Icons.Outlined.TextFields
    BlockType.HEADING_1, BlockType.HEADING_2, BlockType.HEADING_3 -> Icons.Outlined.Title
    BlockType.TODO -> Icons.Outlined.CheckBox
    BlockType.BULLET -> Icons.Outlined.FormatListBulleted
    BlockType.NUMBERED -> Icons.Outlined.FormatListNumbered
    BlockType.TOGGLE -> Icons.Outlined.ExpandMore
    BlockType.QUOTE -> Icons.Outlined.FormatQuote
    BlockType.CALLOUT -> Icons.Outlined.Lightbulb
    BlockType.CODE -> Icons.Outlined.Code
    BlockType.DIVIDER -> Icons.Outlined.HorizontalRule
    BlockType.SUBPAGE -> Icons.Outlined.Description
}

@Composable
fun calloutSurfaceColor(colorTag: String): Color {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return when (colorTag) {
        "sage" -> if (isDark) CalloutSageDark else CalloutSageLight
        "slate" -> if (isDark) CalloutSlateDark else CalloutSlateLight
        "amber" -> if (isDark) CalloutAmberDark else CalloutAmberLight
        "rose" -> if (isDark) CalloutRoseDark else CalloutRoseLight
        else -> if (isDark) CalloutWarmDark else CalloutWarmLight
    }
}

@Composable
fun statusColors(status: RecordStatus): Pair<Color, Color> {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return if (isDark) {
        when (status) {
            RecordStatus.TO_DO -> Color(0xFF332E29) to Color(0xFFD9D2C7)
            RecordStatus.IN_PROGRESS -> Color(0xFF3D2B12) to Color(0xFFF3C677)
            RecordStatus.REVIEW -> Color(0xFF212D45) to Color(0xFFB4C6ED)
            RecordStatus.DONE -> Color(0xFF1A362C) to Color(0xFF8CD1BA)
        }
    } else {
        when (status) {
            RecordStatus.TO_DO -> StatusTodoBgLight to StatusTodoLight
            RecordStatus.IN_PROGRESS -> StatusProgressBgLight to StatusProgressLight
            RecordStatus.REVIEW -> StatusReviewBgLight to StatusReviewLight
            RecordStatus.DONE -> StatusDoneBgLight to StatusDoneLight
        }
    }
}

fun priorityAccentColor(priority: RecordPriority): Color = when (priority) {
    RecordPriority.URGENT -> PriorityUrgent
    RecordPriority.HIGH -> PriorityHigh
    RecordPriority.MEDIUM -> PriorityMedium
    RecordPriority.LOW -> PriorityLow
}

@Composable
fun CoverBanner(
    coverKey: String,
    coverUri: String = "",
    modifier: Modifier = Modifier,
    height: Dp = 156.dp
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        when {
            coverUri.isNotBlank() -> {
                AsyncImage(
                    model = coverUri,
                    contentDescription = "Page cover image",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            coverKey == "architecture" -> {
                Image(
                    painter = painterResource(id = R.drawable.img_cover_architecture_1797612882581),
                    contentDescription = "Architectural studio cover",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            coverKey == "botanical" -> {
                Image(
                    painter = painterResource(id = R.drawable.img_cover_botanical_1797612883451),
                    contentDescription = "Botanical cover",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            coverKey == "dusk" -> {
                Image(
                    painter = painterResource(id = R.drawable.img_cover_dusk_1797612881865),
                    contentDescription = "Desert dusk cover",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            coverKey == "grad_warm" -> {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(FolioTerracotta, Color(0xFFE39E76), Color(0xFFF3D5C1))
                            )
                        )
                )
            }
            coverKey == "grad_sage" -> {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(FolioSage, Color(0xFF7CA799), Color(0xFFD7E8E1))
                            )
                        )
                )
            }
            coverKey == "grad_slate" -> {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF28334A), FolioSlate, Color(0xFFAEBBD9))
                            )
                        )
                )
            }
        }
    }
}

@Composable
fun StatusPill(
    status: RecordStatus,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val (bg, fg) = statusColors(status)
    Surface(
        color = bg,
        shape = RoundedCornerShape(999.dp),
        modifier = if (onClick != null) {
            modifier.clickable(onClick = onClick)
        } else modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Box(
                Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(fg)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = status.label,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun PriorityBadge(
    priority: RecordPriority,
    modifier: Modifier = Modifier
) {
    val accent = priorityAccentColor(priority)
    Surface(
        color = accent.copy(alpha = 0.14f),
        shape = RoundedCornerShape(6.dp),
        modifier = modifier
    ) {
        Text(
            text = priority.label,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun PageTreeRow(
    page: FolioPage,
    depth: Int,
    hasChildren: Boolean,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onOpen: () -> Unit,
    onAddChild: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMoveToTrash: () -> Unit,
    modifier: Modifier = Modifier
) {
    val indent = (depth * 18).dp
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .padding(start = indent)
            .clickable(onClick = onOpen)
            .testTag("page_row_${page.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
        ) {
            if (hasChildren) {
                IconButton(onClick = onToggleExpand) {
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandMore else Icons.Rounded.ChevronRight,
                        contentDescription = if (expanded) "Collapse sub-pages" else "Expand sub-pages",
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Spacer(Modifier.width(12.dp))
            }

            Text(
                text = page.icon.ifBlank { "📄" },
                fontSize = 20.sp,
                modifier = Modifier.padding(end = 10.dp)
            )

            Column(modifier = Modifier.weight(1f).padding(vertical = 6.dp)) {
                Text(
                    text = page.title.ifBlank { "Untitled" },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (page.snippet.isNotBlank()) {
                    Text(
                        text = page.snippet,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.testTag("favorite_page_${page.id}")
            ) {
                Icon(
                    imageVector = if (page.favorite) Icons.Rounded.Star else Icons.Outlined.StarBorder,
                    contentDescription = if (page.favorite) "Remove favorite" else "Add favorite",
                    modifier = Modifier.size(20.dp),
                    tint = if (page.favorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onAddChild,
                modifier = Modifier.testTag("add_subpage_${page.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Add sub-page",
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onMoveToTrash,
                modifier = Modifier.testTag("trash_page_${page.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = "Move to Trash",
                    modifier = Modifier.size(19.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun EmptyStatePanel(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(18.dp))
                Button(onClick = onAction) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmojiPickerSheet(
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
            Text(
                text = "Choose Page Icon",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(16.dp))
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 52.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.height(260.dp)
            ) {
                items(WorkspaceTemplates.curatedEmojis) { emoji ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .size(52.dp)
                            .clickable {
                                onSelect(emoji)
                                onDismiss()
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(emoji, fontSize = 24.sp)
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoverPickerSheet(
    currentKey: String,
    onSelectPreset: (String) -> Unit,
    onPickCustomPhoto: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Page Cover",
                    style = MaterialTheme.typography.titleLarge
                )
                OutlinedButton(
                    onClick = {
                        onPickCustomPhoto()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("pick_custom_cover_button")
                ) {
                    Icon(
                        Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Photo")
                }
            }
            Spacer(Modifier.height(16.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 28.dp)
            ) {
                items(WorkspaceTemplates.coverPresets) { preset ->
                    val selected = preset.key == currentKey
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .width(116.dp)
                                .height(72.dp)
                                .clickable {
                                    onSelectPreset(preset.key)
                                    onDismiss()
                                }
                        ) {
                            if (preset.key.isEmpty()) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    Icon(
                                        Icons.Outlined.Image,
                                        contentDescription = "No cover",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                CoverBanner(coverKey = preset.key, height = 72.dp)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = preset.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplatePickerSheet(
    onSelectTemplate: (WorkspaceTemplate) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
            Text(
                text = "Open-Source Templates",
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = "Free starter pages ready for your notes and workflows.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(14.dp))
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(bottom = 24.dp)
            ) {
                WorkspaceTemplates.allTemplates.forEach { tpl ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelectTemplate(tpl)
                                onDismiss()
                            }
                            .testTag("template_${tpl.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                            ) {
                                Text(tpl.icon, fontSize = 22.sp)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tpl.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = tpl.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = tpl.category,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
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
fun CreateDatabaseDialog(
    onCreate: (title: String, icon: String, description: String, viewType: DatabaseViewType) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var icon by remember { mutableStateOf("🗂️") }
    var viewType by remember { mutableStateOf(DatabaseViewType.BOARD) }
    val dbIcons = listOf("🗂️", "📋", "🎯", "📚", "🐞", "🚀")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Database", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(dbIcons) { em ->
                        Surface(
                            color = if (icon == em) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.dp,
                                if (icon == em) MaterialTheme.colorScheme.primary else Color.Transparent
                            ),
                            modifier = Modifier
                                .size(48.dp)
                                .clickable { icon = em }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(em, fontSize = 20.sp)
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(120) },
                    label = { Text("Database name") },
                    placeholder = { Text("e.g., Content Calendar") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_db_title_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(500) },
                    label = { Text("Description (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Default View", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DatabaseViewType.entries.forEach { vt ->
                        FilterChip(
                            selected = viewType == vt,
                            onClick = { viewType = vt },
                            label = { Text(vt.label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onCreate(title.ifBlank { "Untitled Database" }, icon, description, viewType)
                    onDismiss()
                },
                modifier = Modifier.testTag("confirm_create_db_button")
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
