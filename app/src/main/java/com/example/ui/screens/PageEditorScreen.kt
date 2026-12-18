package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BlockType
import com.example.data.FolioPage
import com.example.data.PageBlock
import com.example.data.PageFontStyle
import com.example.data.UiState
import com.example.ui.SyncStatus
import com.example.ui.components.CoverBanner
import com.example.ui.components.CoverPickerSheet
import com.example.ui.components.EmojiPickerSheet
import com.example.ui.components.blockTypeIcon
import com.example.ui.components.calloutSurfaceColor
import com.example.ui.theme.CodeBgDark
import com.example.ui.theme.CodeBgLight
import com.example.ui.theme.CodeTextLight
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.pageFontFamily
import com.example.ui.theme.pageHeadingFontFamily
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PageEditorScreen(
    page: FolioPage?,
    allPages: List<FolioPage>,
    blocksState: UiState<List<PageBlock>>,
    syncStatus: SyncStatus,
    onBack: () -> Unit,
    onOpenPage: (String) -> Unit,
    onUpdateTitle: (String, String) -> Unit,
    onUpdateIcon: (String, String) -> Unit,
    onUpdateCover: (String, String, String) -> Unit,
    onUpdateFontStyle: (String, PageFontStyle) -> Unit,
    onUpdateFullWidth: (String, Boolean) -> Unit,
    onUpdateSmallText: (String, Boolean) -> Unit,
    onUpdateTags: (String, List<String>) -> Unit,
    onToggleFavorite: (FolioPage) -> Unit,
    onDuplicatePage: (FolioPage, List<PageBlock>) -> Unit,
    onMoveToTrash: (FolioPage) -> Unit,
    onAddBlock: (String, BlockType, Long) -> Unit,
    onUpdateBlockContent: (String, String, String, Boolean) -> Unit,
    onUpdateBlockSecondary: (String, String, String) -> Unit,
    onUpdateBlockColorTag: (String, String, String) -> Unit,
    onToggleBlockChecked: (String, PageBlock) -> Unit,
    onToggleBlockExpanded: (String, PageBlock) -> Unit,
    onConvertBlockType: (String, PageBlock, BlockType) -> Unit,
    onDuplicateBlock: (String, PageBlock) -> Unit,
    onDeleteBlock: (String, String) -> Unit,
    onMoveBlockUp: (String, List<PageBlock>, Int) -> Unit,
    onMoveBlockDown: (String, List<PageBlock>, Int) -> Unit,
    onExportMarkdown: (FolioPage, List<PageBlock>) -> String,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var showEmojiPicker by remember { mutableStateOf(false) }
    var showCoverPicker by remember { mutableStateOf(false) }
    var showPageOptions by remember { mutableStateOf(false) }
    var showAddBlockSheet by remember { mutableStateOf(false) }
    var activeBlockForMenu by remember { mutableStateOf<Pair<PageBlock, Int>?>(null) }
    var showTurnIntoPicker by remember { mutableStateOf<PageBlock?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && page != null) {
            onUpdateCover(page.id, "custom", uri.toString())
        }
    }

    if (page == null) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier.fillMaxSize()
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Page not found", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                TextButton(onClick = onBack) { Text("Go back") }
            }
        }
        return
    }

    val blocks = remember(blocksState) {
        (blocksState as? UiState.Success)?.data.orEmpty()
    }
    val parentPage = remember(page.parentPageId, allPages) {
        if (page.parentPageId.isBlank()) null else allPages.firstOrNull { it.id == page.parentPageId }
    }
    val childPages = remember(page.id, allPages) {
        allPages.filter { it.parentPageId == page.id && !it.trashed }
    }

    var localTitle by remember(page.id) { mutableStateOf(page.title) }
    LaunchedEffect(page.title) {
        if (localTitle != page.title && localTitle.isEmpty()) localTitle = page.title
    }
    LaunchedEffect(localTitle, page.id) {
        if (localTitle != page.title) {
            delay(450)
            onUpdateTitle(page.id, localTitle)
        }
    }

    val bodyFont = pageFontFamily(page.resolvedFontStyle)
    val headingFont = pageHeadingFontFamily(page.resolvedFontStyle)
    val baseBodySp = if (page.smallText) 14.sp else 16.sp
    val horizontalPad = if (page.fullWidth) 12.dp else 20.dp

    val wordCount = remember(localTitle, blocks) {
        val text = buildString {
            append(localTitle)
            append(" ")
            blocks.forEach {
                append(it.content).append(" ").append(it.secondaryContent).append(" ")
            }
        }
        text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    }

    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top App Toolbar
            Surface(
                color = MaterialTheme.colorScheme.background,
                tonalElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("editor_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState())
                        ) {
                            if (parentPage != null) {
                                TextButton(
                                    onClick = { onOpenPage(parentPage.id) },
                                    contentPadding = PaddingValues(horizontal = 6.dp)
                                ) {
                                    Text(
                                        text = "${parentPage.icon} ${parentPage.title.ifBlank { "Untitled" }}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text("/", color = MaterialTheme.colorScheme.outline)
                            }
                            Text(
                                text = "${page.icon} ${localTitle.ifBlank { "Untitled" }}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = syncStatus.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = when (syncStatus) {
                                    SyncStatus.SYNCED -> MaterialTheme.colorScheme.secondary
                                    SyncStatus.SAVING -> MaterialTheme.colorScheme.primary
                                    SyncStatus.ERROR -> MaterialTheme.colorScheme.error
                                },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        IconButton(
                            onClick = { onToggleFavorite(page) },
                            modifier = Modifier.testTag("editor_favorite_button")
                        ) {
                            Icon(
                                imageVector = if (page.favorite) Icons.Rounded.Star else Icons.Outlined.StarBorder,
                                contentDescription = if (page.favorite) "Remove favorite" else "Favorite page",
                                tint = if (page.favorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { showPageOptions = true },
                            modifier = Modifier.testTag("editor_options_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = "Page style and options"
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }

            // Editor Scroll Body
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .align(Alignment.CenterHorizontally)
                    .widthIn(max = if (page.fullWidth) 1200.dp else 740.dp),
                contentPadding = PaddingValues(bottom = 112.dp)
            ) {
                // Optional Cover Banner
                if (page.coverKey.isNotBlank() || page.coverUri.isNotBlank()) {
                    item(key = "cover") {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            CoverBanner(
                                coverKey = page.coverKey,
                                coverUri = page.coverUri,
                                height = 160.dp,
                                modifier = Modifier.clickable { showCoverPicker = true }
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(12.dp)
                                    .clickable { showCoverPicker = true }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.Image,
                                        contentDescription = "Change cover",
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("Cover", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }

                // Icon, Quick Controls & Page Title
                item(key = "header") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontalPad)
                    ) {
                        val hasCover = page.coverKey.isNotBlank() || page.coverUri.isNotBlank()
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .padding(top = if (hasCover) 0.dp else 16.dp)
                                .offset(y = if (hasCover) (-24).dp else 0.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                shadowElevation = if (hasCover) 2.dp else 0.dp,
                                modifier = Modifier
                                    .size(58.dp)
                                    .clickable { showEmojiPicker = true }
                                    .testTag("editor_icon_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(page.icon.ifBlank { "📄" }, fontSize = 30.sp)
                                }
                            }
                            if (!hasCover) {
                                TextButton(
                                    onClick = { showCoverPicker = true },
                                    modifier = Modifier.testTag("add_cover_button")
                                ) {
                                    Icon(
                                        Icons.Outlined.Image,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("Add cover")
                                }
                            }
                        }

                        if (page.tags.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(bottom = 8.dp)
                            ) {
                                page.tags.forEach { tag ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = "#$tag",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }

                        BasicTextField(
                            value = localTitle,
                            onValueChange = { localTitle = it.take(200) },
                            textStyle = TextStyle(
                                fontFamily = headingFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 30.sp,
                                lineHeight = 36.sp,
                                color = MaterialTheme.colorScheme.onBackground
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            decorationBox = { inner ->
                                if (localTitle.isEmpty()) {
                                    Text(
                                        text = "Untitled Page",
                                        style = TextStyle(
                                            fontFamily = headingFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 30.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                        )
                                    )
                                }
                                inner()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .testTag("editor_title_input")
                        )

                        Spacer(Modifier.height(12.dp))
                    }
                }

                // Blocks Loading / List
                if (blocksState is UiState.Loading) {
                    item {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxWidth().padding(32.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp))
                        }
                    }
                } else {
                    var runningNumber = 0
                    val numberedIndices = blocks.map { block ->
                        if (block.resolvedType == BlockType.NUMBERED) {
                            runningNumber += 1
                            runningNumber
                        } else {
                            runningNumber = 0
                            0
                        }
                    }

                    itemsIndexed(blocks, key = { _, b -> b.id }) { idx, block ->
                        val isFirstText = blocks.firstOrNull { it.resolvedType == BlockType.PARAGRAPH || it.resolvedType == BlockType.HEADING_2 }?.id == block.id
                        BlockRowEditor(
                            block = block,
                            numberIndex = numberedIndices[idx],
                            bodyFont = bodyFont,
                            headingFont = headingFont,
                            baseBodySp = baseBodySp,
                            horizontalPad = horizontalPad,
                            onUpdateContent = { newText ->
                                if (newText.trim() == "/") {
                                    showAddBlockSheet = true
                                } else {
                                    onUpdateBlockContent(page.id, block.id, newText, isFirstText)
                                }
                            },
                            onUpdateSecondary = { sec ->
                                onUpdateBlockSecondary(page.id, block.id, sec)
                            },
                            onToggleChecked = { onToggleBlockChecked(page.id, block) },
                            onToggleExpanded = { onToggleBlockExpanded(page.id, block) },
                            onOpenLinkedPage = { linkedId ->
                                if (linkedId.isNotBlank()) onOpenPage(linkedId)
                            },
                            onCopyCode = { code ->
                                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cb.setPrimaryClip(ClipData.newPlainText("Folio Code", code))
                                onNotify("Code copied to clipboard")
                            },
                            onOpenMenu = { activeBlockForMenu = block to idx }
                        )
                    }

                    // Inline child sub-pages created from Home/Tree
                    val unlinkedChildren = childPages.filter { child ->
                        blocks.none { it.linkedPageId == child.id }
                    }
                    if (unlinkedChildren.isNotEmpty()) {
                        item(key = "subpages_section") {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = horizontalPad, vertical = 14.dp)
                            ) {
                                Text(
                                    text = "Sub-pages",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                unlinkedChildren.forEach { child ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onOpenPage(child.id) }
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                        ) {
                                            Text(child.icon.ifBlank { "📄" }, fontSize = 18.sp)
                                            Spacer(Modifier.width(10.dp))
                                            Text(
                                                text = child.title.ifBlank { "Untitled" },
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Icon(
                                                Icons.Rounded.ChevronRight,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Quick inline "+ Add block" prompt at bottom
                    item(key = "add_block_footer") {
                        TextButton(
                            onClick = { showAddBlockSheet = true },
                            modifier = Modifier
                                .padding(horizontal = horizontalPad, vertical = 12.dp)
                                .testTag("editor_inline_add_block")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add block or type / for commands")
                        }
                    }
                }
            }
        }

        // Floating Slash Command / Add Block FAB
        FloatingActionButton(
            onClick = { showAddBlockSheet = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("editor_add_block_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Add block")
        }
    }

    // Emoji Picker
    if (showEmojiPicker) {
        EmojiPickerSheet(
            onSelect = { onUpdateIcon(page.id, it) },
            onDismiss = { showEmojiPicker = false }
        )
    }

    // Cover Picker (with zero-permission Android Photo Picker)
    if (showCoverPicker) {
        CoverPickerSheet(
            currentKey = page.coverKey,
            onSelectPreset = { key -> onUpdateCover(page.id, key, "") },
            onPickCustomPhoto = {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onDismiss = { showCoverPicker = false }
        )
    }

    // Slash Command / Add Block Sheet
    if (showAddBlockSheet) {
        BlockTypePickerSheet(
            title = "Insert Block",
            onSelect = { type ->
                val nextPos = (blocks.maxOfOrNull { it.position } ?: -1L) + 1L
                onAddBlock(page.id, type, nextPos)
            },
            onDismiss = { showAddBlockSheet = false }
        )
    }

    // Turn Into Block Sheet
    val turnIntoTarget = showTurnIntoPicker
    if (turnIntoTarget != null) {
        BlockTypePickerSheet(
            title = "Turn into...",
            onSelect = { newType ->
                if (newType != BlockType.SUBPAGE) {
                    onConvertBlockType(page.id, turnIntoTarget, newType)
                }
            },
            onDismiss = { showTurnIntoPicker = null }
        )
    }

    // Block Action Menu Sheet
    val blockMenu = activeBlockForMenu
    if (blockMenu != null) {
        val (block, idx) = blockMenu
        ModalBottomSheet(onDismissRequest = { activeBlockForMenu = null }) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                Text(
                    text = block.resolvedType.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(12.dp))

                if (block.resolvedType == BlockType.CALLOUT) {
                    Text("Callout Tint", style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("warm", "sage", "slate", "amber", "rose").forEach { tag ->
                            Surface(
                                color = calloutSurfaceColor(tag),
                                shape = CircleShape,
                                border = BorderStroke(
                                    if (block.colorTag == tag) 2.dp else 1.dp,
                                    if (block.colorTag == tag) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .size(48.dp)
                                    .clickable {
                                        onUpdateBlockColorTag(page.id, block.id, tag)
                                        activeBlockForMenu = null
                                    }
                            ) {
                                if (block.colorTag == tag) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Check, contentDescription = "Selected", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }

                SheetActionItem(Icons.Outlined.ArrowUpward, "Move up", enabled = idx > 0) {
                    onMoveBlockUp(page.id, blocks, idx)
                    activeBlockForMenu = null
                }
                SheetActionItem(Icons.Outlined.ArrowDownward, "Move down", enabled = idx < blocks.lastIndex) {
                    onMoveBlockDown(page.id, blocks, idx)
                    activeBlockForMenu = null
                }
                SheetActionItem(Icons.Outlined.SwapHoriz, "Turn into...") {
                    activeBlockForMenu = null
                    showTurnIntoPicker = block
                }
                SheetActionItem(Icons.Outlined.ContentCopy, "Duplicate block") {
                    onDuplicateBlock(page.id, block)
                    activeBlockForMenu = null
                }
                SheetActionItem(
                    Icons.Outlined.Delete,
                    "Delete block",
                    tint = MaterialTheme.colorScheme.error
                ) {
                    onDeleteBlock(page.id, block.id)
                    activeBlockForMenu = null
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    // Page Style & Options Sheet
    if (showPageOptions) {
        var tagInput by remember(page.id) { mutableStateOf(page.tags.joinToString(", ")) }
        ModalBottomSheet(onDismissRequest = { showPageOptions = false }) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Text("Page Style & Options", style = MaterialTheme.typography.titleLarge)

                // Font Style Selector (Sans / Serif / Mono)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PageFontStyle.entries.forEach { fs ->
                        FilterChip(
                            selected = page.resolvedFontStyle == fs,
                            onClick = { onUpdateFontStyle(page.id, fs) },
                            label = {
                                Text(
                                    text = fs.label,
                                    fontFamily = pageFontFamily(fs)
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Switches
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Small text", style = MaterialTheme.typography.bodyLarge)
                    Switch(
                        checked = page.smallText,
                        onCheckedChange = { onUpdateSmallText(page.id, it) }
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Full width", style = MaterialTheme.typography.bodyLarge)
                    Switch(
                        checked = page.fullWidth,
                        onCheckedChange = { onUpdateFullWidth(page.id, it) }
                    )
                }

                // Tags
                OutlinedTextField(
                    value = tagInput,
                    onValueChange = { tagInput = it },
                    label = { Text("Tags (comma separated)") },
                    singleLine = true,
                    trailingIcon = {
                        TextButton(onClick = {
                            val parsed = tagInput.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                            onUpdateTags(page.id, parsed)
                            onNotify("Tags updated")
                        }) {
                            Text("Save")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text("${blocks.size} blocks", style = MaterialTheme.typography.labelMedium)
                        Text("$wordCount words", style = MaterialTheme.typography.labelMedium)
                        Text("${(wordCount / 200).coerceAtLeast(1)} min read", style = MaterialTheme.typography.labelMedium)
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                SheetActionItem(Icons.Outlined.Share, "Export & share Markdown") {
                    val md = onExportMarkdown(page, blocks)
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/markdown"
                        putExtra(Intent.EXTRA_SUBJECT, page.title.ifBlank { "Folio Note" })
                        putExtra(Intent.EXTRA_TEXT, md)
                    }
                    context.startActivity(Intent.createChooser(sendIntent, "Share Markdown"))
                    showPageOptions = false
                }
                SheetActionItem(Icons.Outlined.ContentCopy, "Copy Markdown") {
                    val md = onExportMarkdown(page, blocks)
                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cb.setPrimaryClip(ClipData.newPlainText("Markdown", md))
                    onNotify("Markdown copied to clipboard")
                    showPageOptions = false
                }
                SheetActionItem(Icons.Outlined.Description, "Duplicate page") {
                    onDuplicatePage(page, blocks)
                    showPageOptions = false
                }
                SheetActionItem(Icons.Outlined.Delete, "Move to Trash", tint = MaterialTheme.colorScheme.error) {
                    showPageOptions = false
                    onMoveToTrash(page)
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun BlockRowEditor(
    block: PageBlock,
    numberIndex: Int,
    bodyFont: androidx.compose.ui.text.font.FontFamily,
    headingFont: androidx.compose.ui.text.font.FontFamily,
    baseBodySp: androidx.compose.ui.unit.TextUnit,
    horizontalPad: androidx.compose.ui.unit.Dp,
    onUpdateContent: (String) -> Unit,
    onUpdateSecondary: (String) -> Unit,
    onToggleChecked: () -> Unit,
    onToggleExpanded: () -> Unit,
    onOpenLinkedPage: (String) -> Unit,
    onCopyCode: (String) -> Unit,
    onOpenMenu: () -> Unit
) {
    val type = block.resolvedType
    var localContent by remember(block.id) { mutableStateOf(block.content) }
    var localSecondary by remember(block.id) { mutableStateOf(block.secondaryContent) }

    LaunchedEffect(localContent, block.id) {
        if (localContent != block.content) {
            delay(450)
            onUpdateContent(localContent)
        }
    }
    LaunchedEffect(localSecondary, block.id) {
        if (localSecondary != block.secondaryContent) {
            delay(450)
            onUpdateSecondary(localSecondary)
        }
    }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = horizontalPad, end = 4.dp, top = 3.dp, bottom = 3.dp)
    ) {
        Box(modifier = Modifier.weight(1f)) {
            when (type) {
                BlockType.DIVIDER -> {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                }
                BlockType.SUBPAGE -> {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable { onOpenLinkedPage(block.linkedPageId) }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Text(block.secondaryContent.ifBlank { "📄" }, fontSize = 18.sp)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = localContent.ifBlank { "Sub-page" },
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                textDecoration = TextDecoration.Underline,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                Icons.Rounded.ChevronRight,
                                contentDescription = "Open sub-page",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                BlockType.HEADING_1, BlockType.HEADING_2, BlockType.HEADING_3 -> {
                    val size = when (type) {
                        BlockType.HEADING_1 -> 24.sp
                        BlockType.HEADING_2 -> 20.sp
                        else -> 17.sp
                    }
                    BasicTextField(
                        value = localContent,
                        onValueChange = { localContent = it },
                        textStyle = TextStyle(
                            fontFamily = headingFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = size,
                            lineHeight = size * 1.25f,
                            color = MaterialTheme.colorScheme.onBackground
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        decorationBox = { inner ->
                            if (localContent.isEmpty()) {
                                Text(
                                    text = type.label,
                                    style = TextStyle(
                                        fontFamily = headingFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = size,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                    )
                                )
                            }
                            inner()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp, bottom = 4.dp)
                    )
                }
                BlockType.TODO -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = block.checked,
                            onCheckedChange = { onToggleChecked() },
                            modifier = Modifier.testTag("todo_checkbox_${block.id}")
                        )
                        BasicTextField(
                            value = localContent,
                            onValueChange = { localContent = it },
                            textStyle = TextStyle(
                                fontFamily = bodyFont,
                                fontSize = baseBodySp,
                                lineHeight = baseBodySp * 1.45f,
                                textDecoration = if (block.checked) TextDecoration.LineThrough else TextDecoration.None,
                                color = if (block.checked) {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                } else {
                                    MaterialTheme.colorScheme.onBackground
                                }
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            decorationBox = { inner ->
                                if (localContent.isEmpty()) {
                                    Text(
                                        "To-do item",
                                        style = TextStyle(
                                            fontFamily = bodyFont,
                                            fontSize = baseBodySp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                        )
                                    )
                                }
                                inner()
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                BlockType.BULLET -> {
                    Row(
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        Text(
                            text = "•",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 6.dp, end = 12.dp)
                        )
                        PlainBlockField(localContent, { localContent = it }, bodyFont, baseBodySp, "List item", Modifier.weight(1f))
                    }
                }
                BlockType.NUMBERED -> {
                    Row(
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        Text(
                            text = "$numberIndex.",
                            fontSize = baseBodySp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.width(28.dp)
                        )
                        PlainBlockField(localContent, { localContent = it }, bodyFont, baseBodySp, "List item", Modifier.weight(1f))
                    }
                }
                BlockType.QUOTE -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.5.dp)
                                .height(40.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Spacer(Modifier.width(12.dp))
                        BasicTextField(
                            value = localContent,
                            onValueChange = { localContent = it },
                            textStyle = TextStyle(
                                fontFamily = bodyFont,
                                fontSize = baseBodySp,
                                lineHeight = baseBodySp * 1.5f,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            decorationBox = { inner ->
                                if (localContent.isEmpty()) {
                                    Text(
                                        "Quote...",
                                        style = TextStyle(
                                            fontFamily = bodyFont,
                                            fontSize = baseBodySp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                        )
                                    )
                                }
                                inner()
                            },
                            modifier = Modifier.weight(1f).padding(vertical = 4.dp)
                        )
                    }
                }
                BlockType.CALLOUT -> {
                    Surface(
                        color = calloutSurfaceColor(block.colorTag),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Text(
                                text = localSecondary.ifBlank { "💡" },
                                fontSize = 20.sp,
                                modifier = Modifier.padding(end = 10.dp)
                            )
                            PlainBlockField(localContent, { localContent = it }, bodyFont, baseBodySp, "Callout note...", Modifier.weight(1f))
                        }
                    }
                }
                BlockType.TOGGLE -> {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Column(Modifier.padding(vertical = 4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = onToggleExpanded) {
                                    Icon(
                                        imageVector = if (block.expanded) Icons.Rounded.ExpandMore else Icons.Rounded.ChevronRight,
                                        contentDescription = if (block.expanded) "Collapse" else "Expand",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                PlainBlockField(
                                    localContent,
                                    { localContent = it },
                                    headingFont,
                                    baseBodySp,
                                    "Toggle heading...",
                                    Modifier.weight(1f),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            AnimatedVisibility(visible = block.expanded) {
                                PlainBlockField(
                                    localSecondary,
                                    { localSecondary = it },
                                    bodyFont,
                                    baseBodySp,
                                    "Hidden details inside toggle...",
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(start = 44.dp, end = 14.dp, bottom = 12.dp)
                                )
                            }
                        }
                    }
                }
                BlockType.CODE -> {
                    Surface(
                        color = if (isDark) CodeBgDark else CodeBgLight,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                BasicTextField(
                                    value = localSecondary,
                                    onValueChange = { localSecondary = it.take(24) },
                                    textStyle = TextStyle(
                                        fontFamily = JetBrainsMonoFont,
                                        fontSize = 11.sp,
                                        color = CodeTextLight.copy(alpha = 0.65f)
                                    ),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { onCopyCode(localContent) }) {
                                    Icon(
                                        Icons.Outlined.ContentCopy,
                                        contentDescription = "Copy code",
                                        tint = CodeTextLight.copy(alpha = 0.8f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            BasicTextField(
                                value = localContent,
                                onValueChange = { localContent = it },
                                textStyle = TextStyle(
                                    fontFamily = JetBrainsMonoFont,
                                    fontSize = 13.sp,
                                    lineHeight = 20.sp,
                                    color = CodeTextLight
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                decorationBox = { inner ->
                                    if (localContent.isEmpty()) {
                                        Text(
                                            "// Write code here",
                                            style = TextStyle(
                                                fontFamily = JetBrainsMonoFont,
                                                fontSize = 13.sp,
                                                color = CodeTextLight.copy(alpha = 0.4f)
                                            )
                                        )
                                    }
                                    inner()
                                },
                                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
                            )
                        }
                    }
                }
                BlockType.PARAGRAPH -> {
                    PlainBlockField(
                        localContent,
                        { localContent = it },
                        bodyFont,
                        baseBodySp,
                        "Type something or '/' for blocks...",
                        Modifier.fillMaxWidth().padding(vertical = 6.dp)
                    )
                }
            }
        }

        // Block options trigger (48dp touch target)
        IconButton(onClick = onOpenMenu) {
            Icon(
                imageVector = Icons.Outlined.MoreHoriz,
                contentDescription = "Block options",
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun PlainBlockField(
    value: String,
    onValueChange: (String) -> Unit,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    fontSize: androidx.compose.ui.unit.TextUnit,
    placeholder: String,
    modifier: Modifier = Modifier,
    fontWeight: FontWeight = FontWeight.Normal
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        textStyle = TextStyle(
            fontFamily = fontFamily,
            fontWeight = fontWeight,
            fontSize = fontSize,
            lineHeight = fontSize * 1.5f,
            color = MaterialTheme.colorScheme.onBackground
        ),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        decorationBox = { inner ->
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = TextStyle(
                        fontFamily = fontFamily,
                        fontWeight = fontWeight,
                        fontSize = fontSize,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                    )
                )
            }
            inner()
        },
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BlockTypePickerSheet(
    title: String,
    onSelect: (BlockType) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query) {
        if (query.isBlank()) BlockType.entries
        else BlockType.entries.filter {
            it.label.contains(query, true) ||
                it.slashKey.contains(query, true) ||
                it.subtitle.contains(query, true)
        }
    }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 20.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Filter blocks (e.g., h2, todo, code)...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("block_picker_search")
            )
            Spacer(Modifier.height(10.dp))
            LazyColumn(
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.height(340.dp)
            ) {
                items(filtered) { type ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelect(type)
                                onDismiss()
                            }
                            .testTag("insert_block_${type.slashKey}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                            ) {
                                Icon(
                                    imageVector = blockTypeIcon(type),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(type.label, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    type.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "/${type.slashKey}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFont,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetActionItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean = true,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Surface(
        color = Color.Transparent,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 13.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) tint else tint.copy(alpha = 0.35f),
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(14.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = if (enabled) tint else tint.copy(alpha = 0.35f)
            )
        }
    }
}
