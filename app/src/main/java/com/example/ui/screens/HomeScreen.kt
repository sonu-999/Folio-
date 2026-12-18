package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesomeMosaic
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.FolioDatabase
import com.example.data.FolioPage
import com.example.data.UiState
import com.example.data.WorkspaceTemplate
import com.example.data.WorkspaceTemplates
import com.example.ui.components.CoverBanner
import com.example.ui.components.CreateDatabaseDialog
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.PageTreeRow
import com.example.ui.components.TemplatePickerSheet

@Composable
fun HomeScreen(
    workspaceName: String,
    pagesState: UiState<List<FolioPage>>,
    databasesState: UiState<List<FolioDatabase>>,
    onOpenPage: (String) -> Unit,
    onCreatePage: (parentPageId: String) -> Unit,
    onToggleFavoritePage: (FolioPage) -> Unit,
    onMovePageToTrash: (FolioPage) -> Unit,
    onApplyTemplate: (WorkspaceTemplate) -> Unit,
    onOpenDatabase: (String) -> Unit,
    onCreateDatabase: (String, String, String, com.example.data.DatabaseViewType) -> Unit,
    onOpenSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showTemplates by remember { mutableStateOf(false) }
    var showCreateDb by remember { mutableStateOf(false) }
    val expandedNodes = remember { mutableStateMapOf<String, Boolean>() }

    val allActivePages = remember(pagesState) {
        (pagesState as? UiState.Success)?.data?.filter { !it.trashed }.orEmpty()
    }
    val activeDatabases = remember(databasesState) {
        (databasesState as? UiState.Success)?.data?.filter { !it.trashed }.orEmpty()
    }
    val favoritePages = remember(allActivePages) {
        allActivePages.filter { it.favorite }
    }
    val recentPages = remember(allActivePages) {
        allActivePages.sortedByDescending { it.updatedAt?.seconds ?: 0L }.take(6)
    }
    val rootPages = remember(allActivePages) {
        val ids = allActivePages.map { it.id }.toSet()
        allActivePages.filter { it.parentPageId.isBlank() || it.parentPageId !in ids }
    }
    val childrenByParent = remember(allActivePages) {
        allActivePages.filter { it.parentPageId.isNotBlank() }.groupBy { it.parentPageId }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Header
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_folio_icon_1797612881093),
                        contentDescription = "Folio workspace",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = workspaceName.ifBlank { "My Folio" },
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${allActivePages.size} pages · ${activeDatabases.size} databases",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onOpenSearch,
                    modifier = Modifier.testTag("home_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = "Search workspace",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Quick Actions Strip
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Button(
                        onClick = { onCreatePage("") },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("quick_new_page_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("New Page")
                    }
                }
                item {
                    FilledTonalButton(
                        onClick = { showCreateDb = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("quick_new_db_button")
                    ) {
                        Icon(Icons.Outlined.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Database")
                    }
                }
                item {
                    FilledTonalButton(
                        onClick = { showTemplates = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("quick_templates_button")
                    ) {
                        Icon(Icons.Outlined.AutoAwesomeMosaic, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Templates")
                    }
                }
            }
        }

        // Loading / Error States
        if (pagesState is UiState.Loading) {
            item {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp)
                ) {
                    CircularProgressIndicator()
                }
            }
        } else if (pagesState is UiState.Error) {
            item {
                Box(Modifier.padding(horizontal = 20.dp)) {
                    EmptyStatePanel(
                        icon = Icons.Outlined.Description,
                        title = "Couldn't load workspace",
                        subtitle = pagesState.message
                    )
                }
            }
        } else {
            // Jump Back In / Recent Cards
            if (recentPages.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Jump back in",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(recentPages, key = { it.id }) { page ->
                                RecentPageCard(
                                    page = page,
                                    onClick = { onOpenPage(page.id) }
                                )
                            }
                        }
                    }
                }
            }

            // Favorites
            if (favoritePages.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Favorites",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(favoritePages, key = { "fav_${it.id}" }) { page ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .clickable { onOpenPage(page.id) }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 14.dp)
                                    ) {
                                        Text(page.icon.ifBlank { "📄" }, fontSize = 16.sp)
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = page.title.ifBlank { "Untitled" },
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Active Databases preview
            if (activeDatabases.isNotEmpty()) {
                item {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(horizontal = 20.dp)
                    ) {
                        Text(
                            text = "Databases",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        activeDatabases.take(3).forEach { db ->
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenDatabase(db.id) }
                                    .testTag("home_db_card_${db.id}")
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
                                            .background(MaterialTheme.colorScheme.tertiaryContainer)
                                    ) {
                                        Text(db.icon.ifBlank { "🗂️" }, fontSize = 22.sp)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = db.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = db.description.ifBlank { "${db.resolvedView.label} view" },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = db.resolvedView.label,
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

            // Hierarchical Pages Tree
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    Text(
                        text = "Private Pages",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    TextButton(onClick = { onCreatePage("") }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add")
                    }
                }
            }

            if (rootPages.isEmpty()) {
                item {
                    Box(Modifier.padding(horizontal = 20.dp)) {
                        EmptyStatePanel(
                            icon = Icons.Outlined.Description,
                            title = "Your workspace is ready",
                            subtitle = "Create a blank page or pick an open-source template to get started.",
                            actionLabel = "Create First Page",
                            onAction = { onCreatePage("") }
                        )
                    }
                }
            } else {
                val flatTree = mutableListOf<Pair<FolioPage, Int>>()
                fun walk(page: FolioPage, depth: Int) {
                    flatTree.add(page to depth)
                    val isExp = expandedNodes[page.id] ?: (depth == 0)
                    if (isExp) {
                        childrenByParent[page.id].orEmpty().forEach { child ->
                            if (depth < 4) walk(child, depth + 1)
                        }
                    }
                }
                rootPages.forEach { walk(it, 0) }

                items(flatTree, key = { "tree_${it.first.id}" }) { (page, depth) ->
                    val hasChildren = !childrenByParent[page.id].isNullOrEmpty()
                    val isExp = expandedNodes[page.id] ?: (depth == 0)
                    Box(Modifier.padding(horizontal = 20.dp)) {
                        PageTreeRow(
                            page = page,
                            depth = depth,
                            hasChildren = hasChildren,
                            expanded = isExp,
                            onToggleExpand = { expandedNodes[page.id] = !isExp },
                            onOpen = { onOpenPage(page.id) },
                            onAddChild = {
                                expandedNodes[page.id] = true
                                onCreatePage(page.id)
                            },
                            onToggleFavorite = { onToggleFavoritePage(page) },
                            onMoveToTrash = { onMovePageToTrash(page) }
                        )
                    }
                }
            }

            // Starter Templates Shelf
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                    ) {
                        Text(
                            text = "Templates",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        TextButton(onClick = { showTemplates = true }) {
                            Text("See all")
                        }
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(WorkspaceTemplates.allTemplates.take(4), key = { it.id }) { tpl ->
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .width(172.dp)
                                    .clickable { onApplyTemplate(tpl) }
                            ) {
                                Column(Modifier.padding(14.dp)) {
                                    Text(tpl.icon, fontSize = 24.sp)
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = tpl.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = tpl.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTemplates) {
        TemplatePickerSheet(
            onSelectTemplate = onApplyTemplate,
            onDismiss = { showTemplates = false }
        )
    }

    if (showCreateDb) {
        CreateDatabaseDialog(
            onCreate = onCreateDatabase,
            onDismiss = { showCreateDb = false }
        )
    }
}

@Composable
private fun RecentPageCard(
    page: FolioPage,
    onClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = Modifier
            .width(164.dp)
            .clickable(onClick = onClick)
            .testTag("recent_page_${page.id}")
    ) {
        Column {
            if (page.coverKey.isNotBlank() || page.coverUri.isNotBlank()) {
                CoverBanner(
                    coverKey = page.coverKey,
                    coverUri = page.coverUri,
                    height = 68.dp
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp)
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                )
            }
            Column(Modifier.padding(12.dp)) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Text(page.icon.ifBlank { "📄" }, fontSize = 18.sp)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = page.title.ifBlank { "Untitled" },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                AnimatedVisibility(visible = page.snippet.isNotBlank()) {
                    Text(
                        text = page.snippet,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        }
    }
}
