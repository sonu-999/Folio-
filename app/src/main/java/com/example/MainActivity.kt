package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.isFirebaseInitialized
import com.example.auth.signOut
import com.example.data.FolioRepository
import com.example.data.ThemeMode
import com.example.data.UiState
import com.example.ui.FolioViewModel
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DatabaseDetailScreen
import com.example.ui.screens.DatabasesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PageEditorScreen
import com.example.ui.screens.PagesListScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.FolioTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class WorkspaceTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME("Home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    PAGES("Pages", Icons.Rounded.Description, Icons.Outlined.Description, "nav_pages"),
    DATABASES("Boards", Icons.Rounded.TableChart, Icons.Outlined.TableChart, "nav_databases"),
    SEARCH("Search", Icons.Rounded.Search, Icons.Outlined.Search, "nav_search"),
    SETTINGS("Settings", Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings")
}

private sealed interface ActiveDetail {
    data object None : ActiveDetail
    data class Page(val pageId: String) : ActiveDetail
    data class Database(val dbId: String) : ActiveDetail
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppRoot()
        }
    }
}

@Composable
private fun AppRoot() {
    val context = LocalContext.current
    val firebaseReady = remember(context) { isFirebaseInitialized(context) }
    var currentUser by remember {
        mutableStateOf<FirebaseUser?>(if (firebaseReady) Firebase.auth.currentUser else null)
    }

    DisposableEffect(firebaseReady) {
        if (!firebaseReady) {
            return@DisposableEffect onDispose {}
        }
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val user = currentUser
    if (user == null) {
        FolioTheme(themeMode = ThemeMode.SYSTEM) {
            AuthScreen(
                onAuthSuccess = {
                    currentUser = if (firebaseReady) Firebase.auth.currentUser else null
                }
            )
        }
    } else {
        key(user.uid) {
            AuthenticatedWorkspace(
                currentUserId = user.uid,
                userEmail = user.email,
                userDisplayName = user.displayName,
                onSignedOut = { currentUser = null }
            )
        }
    }
}

@Composable
private fun AuthenticatedWorkspace(
    currentUserId: String,
    userEmail: String?,
    userDisplayName: String?,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: FolioViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                FolioViewModel(
                    repository = FolioRepository(db),
                    currentUserId = currentUserId,
                    userDisplayName = userDisplayName
                )
            }
        }
    )

    val workspaceMeta by viewModel.workspaceMeta.collectAsStateWithLifecycle()
    val pagesState by viewModel.pagesState.collectAsStateWithLifecycle()
    val activeBlocksState by viewModel.activeBlocksState.collectAsStateWithLifecycle()
    val databasesState by viewModel.databasesState.collectAsStateWithLifecycle()
    val activeRecordsState by viewModel.activeRecordsState.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()

    val themeMode = ThemeMode.fromRaw(workspaceMeta?.themeMode)
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    var currentTab by remember { mutableStateOf(WorkspaceTab.HOME) }
    var activeDetail by remember { mutableStateOf<ActiveDetail>(ActiveDetail.None) }

    val allPages = remember(pagesState) { (pagesState as? UiState.Success)?.data.orEmpty() }
    val allDatabases = remember(databasesState) { (databasesState as? UiState.Success)?.data.orEmpty() }

    val openPage: (String) -> Unit = { pageId ->
        viewModel.selectPage(pageId)
        activeDetail = ActiveDetail.Page(pageId)
    }
    val openDatabase: (String) -> Unit = { dbId ->
        viewModel.selectDatabase(dbId)
        activeDetail = ActiveDetail.Database(dbId)
    }

    FolioTheme(themeMode = themeMode) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useRail && activeDetail is ActiveDetail.None) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            WorkspaceTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail && activeDetail is ActiveDetail.None) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                        ) {
                            WorkspaceTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        when (val detail = activeDetail) {
                            is ActiveDetail.Page -> {
                                val targetPage = allPages.firstOrNull { it.id == detail.pageId }
                                PageEditorScreen(
                                    page = targetPage,
                                    allPages = allPages,
                                    blocksState = activeBlocksState,
                                    syncStatus = syncStatus,
                                    onBack = {
                                        viewModel.selectPage(null)
                                        activeDetail = ActiveDetail.None
                                    },
                                    onOpenPage = openPage,
                                    onUpdateTitle = viewModel::updatePageTitle,
                                    onUpdateIcon = viewModel::updatePageIcon,
                                    onUpdateCover = viewModel::updatePageCover,
                                    onUpdateFontStyle = viewModel::updatePageFontStyle,
                                    onUpdateFullWidth = viewModel::updatePageFullWidth,
                                    onUpdateSmallText = viewModel::updatePageSmallText,
                                    onUpdateTags = viewModel::updatePageTags,
                                    onToggleFavorite = viewModel::toggleFavoritePage,
                                    onDuplicatePage = { pg, blks ->
                                        viewModel.duplicatePage(pg, blks) { newId ->
                                            openPage(newId)
                                        }
                                    },
                                    onMoveToTrash = { pg ->
                                        viewModel.movePageToTrash(pg) {
                                            activeDetail = ActiveDetail.None
                                        }
                                    },
                                    onAddBlock = viewModel::addBlock,
                                    onUpdateBlockContent = viewModel::updateBlockContent,
                                    onUpdateBlockSecondary = viewModel::updateBlockSecondary,
                                    onUpdateBlockColorTag = viewModel::updateBlockColorTag,
                                    onToggleBlockChecked = viewModel::toggleBlockChecked,
                                    onToggleBlockExpanded = viewModel::toggleBlockExpanded,
                                    onConvertBlockType = viewModel::convertBlockType,
                                    onDuplicateBlock = viewModel::duplicateBlock,
                                    onDeleteBlock = viewModel::deleteBlock,
                                    onMoveBlockUp = viewModel::moveBlockUp,
                                    onMoveBlockDown = viewModel::moveBlockDown,
                                    onExportMarkdown = viewModel::buildPageMarkdown,
                                    onNotify = viewModel::notifyMessage
                                )
                            }

                            is ActiveDetail.Database -> {
                                val targetDb = allDatabases.firstOrNull { it.id == detail.dbId }
                                DatabaseDetailScreen(
                                    database = targetDb,
                                    recordsState = activeRecordsState,
                                    onBack = {
                                        viewModel.selectDatabase(null)
                                        activeDetail = ActiveDetail.None
                                    },
                                    onChangeView = viewModel::updateDatabaseView,
                                    onCreateRecord = viewModel::createRecord,
                                    onUpdateRecord = viewModel::updateRecord,
                                    onMoveRecordStatus = viewModel::moveRecordStatus,
                                    onDeleteRecord = viewModel::deleteRecord
                                )
                            }

                            ActiveDetail.None -> {
                                when (currentTab) {
                                    WorkspaceTab.HOME -> HomeScreen(
                                        workspaceName = workspaceMeta?.workspaceName ?: "My Folio",
                                        pagesState = pagesState,
                                        databasesState = databasesState,
                                        onOpenPage = openPage,
                                        onCreatePage = { parentId ->
                                            viewModel.createNewPage(parentPageId = parentId) { newId ->
                                                openPage(newId)
                                            }
                                        },
                                        onToggleFavoritePage = viewModel::toggleFavoritePage,
                                        onMovePageToTrash = { pg -> viewModel.movePageToTrash(pg) },
                                        onApplyTemplate = { tpl ->
                                            viewModel.createFromTemplate(tpl) { newId ->
                                                openPage(newId)
                                            }
                                        },
                                        onOpenDatabase = openDatabase,
                                        onCreateDatabase = { title, icon, desc, view ->
                                            viewModel.createDatabase(title, icon, desc, view) { dbId ->
                                                openDatabase(dbId)
                                            }
                                        },
                                        onOpenSearch = { currentTab = WorkspaceTab.SEARCH }
                                    )

                                    WorkspaceTab.PAGES -> PagesListScreen(
                                        pagesState = pagesState,
                                        onOpenPage = openPage,
                                        onCreatePage = { parentId ->
                                            viewModel.createNewPage(parentPageId = parentId) { newId ->
                                                openPage(newId)
                                            }
                                        },
                                        onToggleFavorite = viewModel::toggleFavoritePage,
                                        onMoveToTrash = { pg -> viewModel.movePageToTrash(pg) },
                                        onApplyTemplate = { tpl ->
                                            viewModel.createFromTemplate(tpl) { newId ->
                                                openPage(newId)
                                            }
                                        }
                                    )

                                    WorkspaceTab.DATABASES -> DatabasesScreen(
                                        databasesState = databasesState,
                                        onOpenDatabase = openDatabase,
                                        onCreateDatabase = { title, icon, desc, view ->
                                            viewModel.createDatabase(title, icon, desc, view) { dbId ->
                                                openDatabase(dbId)
                                            }
                                        },
                                        onToggleFavorite = viewModel::toggleFavoriteDatabase,
                                        onDeleteDatabase = { dbId -> viewModel.deleteDatabase(dbId) }
                                    )

                                    WorkspaceTab.SEARCH -> SearchScreen(
                                        pagesState = pagesState,
                                        databasesState = databasesState,
                                        onOpenPage = openPage,
                                        onOpenDatabase = openDatabase
                                    )

                                    WorkspaceTab.SETTINGS -> SettingsScreen(
                                        userEmail = userEmail,
                                        userDisplayName = userDisplayName,
                                        themeMode = themeMode,
                                        pages = allPages,
                                        databases = allDatabases,
                                        onChangeTheme = viewModel::setThemeMode,
                                        onRestorePage = viewModel::restorePageFromTrash,
                                        onDeletePageForever = viewModel::deletePageForever,
                                        onEmptyTrash = viewModel::emptyTrash,
                                        onExportWorkspace = viewModel::buildWorkspaceMarkdown,
                                        onSignOut = {
                                            signOut(
                                                credentialManager = credentialManager,
                                                scope = scope,
                                                onSignOutComplete = onSignedOut
                                            )
                                        }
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
