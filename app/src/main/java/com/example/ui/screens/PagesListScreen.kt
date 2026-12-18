package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesomeMosaic
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.FolioPage
import com.example.data.UiState
import com.example.data.WorkspaceTemplate
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.PageTreeRow
import com.example.ui.components.TemplatePickerSheet

private enum class PageFilter(val label: String) {
    ALL("All"),
    FAVORITES("Favorites"),
    ROOT("Top Level")
}

@Composable
fun PagesListScreen(
    pagesState: UiState<List<FolioPage>>,
    onOpenPage: (String) -> Unit,
    onCreatePage: (parentPageId: String) -> Unit,
    onToggleFavorite: (FolioPage) -> Unit,
    onMoveToTrash: (FolioPage) -> Unit,
    onApplyTemplate: (WorkspaceTemplate) -> Unit,
    modifier: Modifier = Modifier
) {
    var filter by remember { mutableStateOf(PageFilter.ALL) }
    var showTemplates by remember { mutableStateOf(false) }
    val expandedNodes = remember { mutableStateMapOf<String, Boolean>() }

    val activePages = remember(pagesState) {
        (pagesState as? UiState.Success)?.data?.filter { !it.trashed }.orEmpty()
    }
    val childrenByParent = remember(activePages) {
        activePages.filter { it.parentPageId.isNotBlank() }.groupBy { it.parentPageId }
    }
    val allIds = remember(activePages) { activePages.map { it.id }.toSet() }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Column {
                Text(
                    text = "Pages",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Organize docs and nested sub-pages",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row {
                IconButton(
                    onClick = { showTemplates = true },
                    modifier = Modifier.testTag("pages_templates_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesomeMosaic,
                        contentDescription = "Open templates",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(
                    onClick = { onCreatePage("") },
                    modifier = Modifier.testTag("pages_new_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Create new page",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 20.dp)
        ) {
            PageFilter.entries.forEach { pf ->
                FilterChip(
                    selected = filter == pf,
                    onClick = { filter = pf },
                    label = { Text(pf.label) }
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        when (pagesState) {
            is UiState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Box(Modifier.padding(20.dp)) {
                    EmptyStatePanel(
                        icon = Icons.Outlined.Description,
                        title = "Unable to load pages",
                        subtitle = pagesState.message
                    )
                }
            }
            is UiState.Success -> {
                val flatList: List<Pair<FolioPage, Int>> = remember(activePages, filter, expandedNodes.toMap()) {
                    when (filter) {
                        PageFilter.FAVORITES -> activePages.filter { it.favorite }.map { it to 0 }
                        PageFilter.ROOT -> activePages.filter { it.parentPageId.isBlank() || it.parentPageId !in allIds }.map { it to 0 }
                        PageFilter.ALL -> {
                            val out = mutableListOf<Pair<FolioPage, Int>>()
                            fun walk(page: FolioPage, depth: Int) {
                                out.add(page to depth)
                                val isExp = expandedNodes[page.id] ?: true
                                if (isExp) {
                                    childrenByParent[page.id].orEmpty().forEach { child ->
                                        if (depth < 5) walk(child, depth + 1)
                                    }
                                }
                            }
                            activePages
                                .filter { it.parentPageId.isBlank() || it.parentPageId !in allIds }
                                .forEach { walk(it, 0) }
                            out
                        }
                    }
                }

                if (flatList.isEmpty()) {
                    Box(Modifier.padding(20.dp)) {
                        EmptyStatePanel(
                            icon = Icons.Outlined.Description,
                            title = if (filter == PageFilter.FAVORITES) "No favorites yet" else "No pages here",
                            subtitle = if (filter == PageFilter.FAVORITES) {
                                "Tap the star on any page to pin it here for quick access."
                            } else {
                                "Create your first page or pick a template."
                            },
                            actionLabel = "New Page",
                            onAction = { onCreatePage("") }
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(flatList, key = { it.first.id }) { (page, depth) ->
                            val hasKids = !childrenByParent[page.id].isNullOrEmpty()
                            val isExp = expandedNodes[page.id] ?: true
                            PageTreeRow(
                                page = page,
                                depth = depth,
                                hasChildren = filter == PageFilter.ALL && hasKids,
                                expanded = isExp,
                                onToggleExpand = { expandedNodes[page.id] = !isExp },
                                onOpen = { onOpenPage(page.id) },
                                onAddChild = {
                                    expandedNodes[page.id] = true
                                    onCreatePage(page.id)
                                },
                                onToggleFavorite = { onToggleFavorite(page) },
                                onMoveToTrash = { onMoveToTrash(page) }
                            )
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
}
