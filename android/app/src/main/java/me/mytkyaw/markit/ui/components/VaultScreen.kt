package me.mytkyaw.markit.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import me.mytkyaw.markit.data.VaultFilters
import me.mytkyaw.markit.model.Bookmark
import me.mytkyaw.markit.model.Category
import me.mytkyaw.markit.model.ScopeFilter
import me.mytkyaw.markit.ui.VaultUiState
import me.mytkyaw.markit.ui.theme.LocalMarkItColors
import me.mytkyaw.markit.ui.theme.ThemeMode

@Composable
fun VaultScreen(
    uiState: VaultUiState,
    themeMode: ThemeMode,
    onToggleTheme: () -> Unit,
    onResetFilters: () -> Unit,
    onSelectScope: (ScopeFilter) -> Unit,
    onSelectCategory: (String?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onOpenAddBookmark: () -> Unit,
    onEditBookmark: (Bookmark) -> Unit,
    onDeleteBookmarkRequest: (Bookmark) -> Unit,
    onToggleFavorite: (Bookmark) -> Unit,
    onCopyLink: (Bookmark) -> Unit,
    onCopyFixSql: () -> Unit,
    onCopySchemaSql: () -> Unit,
    onRetryLoad: () -> Unit,
    onClearError: () -> Unit,
    onOpenCategoryManager: () -> Unit,
    onSignOut: () -> Unit,
) {
    val palette = LocalMarkItColors.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    val categoriesById = remember(uiState.categories) {
        uiState.categories.associateBy { it.id }
    }
    val counts = remember(uiState.bookmarks) {
        VaultFilters.computeCounts(uiState.bookmarks)
    }
    val filteredBookmarks = remember(
        uiState.bookmarks,
        uiState.scope,
        uiState.selectedCategoryId,
        uiState.searchQuery,
        categoriesById,
    ) {
        VaultFilters.filterBookmarks(
            bookmarks = uiState.bookmarks,
            scope = uiState.scope,
            selectedCategoryId = uiState.selectedCategoryId,
            searchQuery = uiState.searchQuery,
            categoriesById = categoriesById,
        )
    }
    val emptyMessage = remember(uiState.searchQuery, uiState.scope, uiState.selectedCategoryId) {
        VaultFilters.getEmptyMessage(
            searchQuery = uiState.searchQuery,
            scope = uiState.scope,
            selectedCategoryId = uiState.selectedCategoryId,
        )
    }

    var openMenuBookmarkId by remember { mutableStateOf<String?>(null) }
    var expandedBookmarkId by remember { mutableStateOf<String?>(null) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas),
    ) {
        val isWideTablet = maxWidth >= 840.dp
        val gridColumns = when {
            maxWidth >= 1100.dp -> 3
            maxWidth >= 680.dp -> 2
            else -> 1
        }

        @Composable
        fun WorkspacePane(paneModifier: Modifier) {
            VaultMainWorkspace(
                modifier = paneModifier,
                gridColumns = gridColumns,
                uiState = uiState,
                filteredBookmarks = filteredBookmarks,
                categoriesById = categoriesById,
                emptyMessage = emptyMessage,
                expandedBookmarkId = expandedBookmarkId,
                openMenuBookmarkId = openMenuBookmarkId,
                onExpandedBookmarkChange = { expandedBookmarkId = it },
                onOpenMenuBookmarkChange = { openMenuBookmarkId = it },
                onSearchQueryChange = onSearchQueryChange,
                onOpenAddBookmark = onOpenAddBookmark,
                onSelectCategory = { catId ->
                    onSelectScope(ScopeFilter.ALL)
                    onSelectCategory(catId)
                },
                onClearCategoryFilter = {
                    onSelectScope(ScopeFilter.ALL)
                    onSelectCategory(null)
                },
                onToggleFavorite = onToggleFavorite,
                onCopyLink = onCopyLink,
                onEditBookmark = onEditBookmark,
                onDeleteBookmarkRequest = onDeleteBookmarkRequest,
                onCopyFixSql = onCopyFixSql,
                onCopySchemaSql = onCopySchemaSql,
                onRetryLoad = onRetryLoad,
                onClearError = onClearError,
            )
        }

        if (isWideTablet) {
            Column(modifier = Modifier.fillMaxSize()) {
                VaultTopBar(
                    themeMode = themeMode,
                    showDrawerButton = false,
                    onToggleTheme = onToggleTheme,
                    onOpenLibrary = {},
                    onSelectAll = onResetFilters,
                )

                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    Row(modifier = Modifier.width(264.dp).fillMaxHeight()) {
                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            TaxonomyRailContent(
                                showDrawerHeader = false,
                                totalCount = uiState.bookmarks.size,
                                favoritesCount = counts.favoritesCount,
                                uncategorizedCount = counts.uncategorizedCount,
                                categories = uiState.categories,
                                categoryCounts = counts.categoryCounts,
                                activeScope = uiState.scope,
                                selectedCategoryId = uiState.selectedCategoryId,
                                onSelectScope = onSelectScope,
                                onSelectCategory = onSelectCategory,
                                onOpenCategoryManager = onOpenCategoryManager,
                                onSignOut = onSignOut,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .fillMaxHeight()
                                .background(palette.borderHairline),
                        )
                    }

                    WorkspacePane(paneModifier = Modifier.weight(1f).fillMaxHeight())
                }
            }
        } else {
            val drawerWidth = minOf(280.dp, this@BoxWithConstraints.maxWidth * 0.85f)
            ModalNavigationDrawer(
                drawerState = drawerState,
                scrimColor = palette.backdrop,
                drawerContent = {
                    ModalDrawerSheet(
                        modifier = Modifier
                            .width(drawerWidth)
                            .fillMaxHeight(),
                        drawerContainerColor = palette.surface,
                        drawerContentColor = palette.ink,
                        drawerShape = RoundedCornerShape(0.dp),
                        windowInsets = WindowInsets(0, 0, 0, 0),
                    ) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                TaxonomyRailContent(
                                    showDrawerHeader = true,
                                    totalCount = uiState.bookmarks.size,
                                    favoritesCount = counts.favoritesCount,
                                    uncategorizedCount = counts.uncategorizedCount,
                                    categories = uiState.categories,
                                    categoryCounts = counts.categoryCounts,
                                    activeScope = uiState.scope,
                                    selectedCategoryId = uiState.selectedCategoryId,
                                    onSelectScope = {
                                        onSelectScope(it)
                                        scope.launch { drawerState.close() }
                                    },
                                    onSelectCategory = {
                                        onSelectCategory(it)
                                        scope.launch { drawerState.close() }
                                    },
                                    onOpenCategoryManager = {
                                        scope.launch { drawerState.close() }
                                        onOpenCategoryManager()
                                    },
                                    onSignOut = {
                                        scope.launch { drawerState.close() }
                                        onSignOut()
                                    },
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .fillMaxHeight()
                                    .background(palette.borderHairline),
                            )
                        }
                    }
                },
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    VaultTopBar(
                        themeMode = themeMode,
                        showDrawerButton = true,
                        onToggleTheme = onToggleTheme,
                        onOpenLibrary = { scope.launch { drawerState.open() } },
                        onSelectAll = onResetFilters,
                    )

                    WorkspacePane(paneModifier = Modifier.weight(1f).fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun VaultMainWorkspace(
    modifier: Modifier,
    gridColumns: Int,
    uiState: VaultUiState,
    filteredBookmarks: List<Bookmark>,
    categoriesById: Map<String, Category>,
    emptyMessage: String,
    expandedBookmarkId: String?,
    openMenuBookmarkId: String?,
    onExpandedBookmarkChange: (String?) -> Unit,
    onOpenMenuBookmarkChange: (String?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onOpenAddBookmark: () -> Unit,
    onSelectCategory: (String) -> Unit,
    onClearCategoryFilter: () -> Unit,
    onToggleFavorite: (Bookmark) -> Unit,
    onCopyLink: (Bookmark) -> Unit,
    onEditBookmark: (Bookmark) -> Unit,
    onDeleteBookmarkRequest: (Bookmark) -> Unit,
    onCopyFixSql: () -> Unit,
    onCopySchemaSql: () -> Unit,
    onRetryLoad: () -> Unit,
    onClearError: () -> Unit,
) {
    val palette = LocalMarkItColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val gridState = rememberLazyStaggeredGridState()

    val showBackToTop by remember {
        derivedStateOf { gridState.firstVisibleItemIndex > 2 }
    }

    val isPermissionError = uiState.errorMessage?.let { msg ->
        msg.contains("42501") || msg.contains("permission denied", ignoreCase = true)
    } == true

    val activeCategory = uiState.selectedCategoryId?.let { categoriesById[it] }

    Box(modifier = modifier.navigationBarsPadding()) {
        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Fixed(gridColumns),
            state = gridState,
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    enabled = expandedBookmarkId != null,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { onExpandedBookmarkChange(null) },
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 24.dp,
                bottom = 72.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalItemSpacing = 20.dp,
        ) {
            item(span = StaggeredGridItemSpan.FullLine) {
                SearchAddBar(
                    query = uiState.searchQuery,
                    onQueryChange = onSearchQueryChange,
                    onAddClick = onOpenAddBookmark,
                )
            }

            if (uiState.errorMessage != null) {
                item(span = StaggeredGridItemSpan.FullLine) {
                    ErrorAlertBanner(
                        message = uiState.errorMessage,
                        isPermissionError = isPermissionError,
                        onCopyFixSql = onCopyFixSql,
                        onRetry = onRetryLoad,
                        onDismiss = onClearError,
                    )
                }
            }

            if (activeCategory != null && !uiState.schemaMissing && !uiState.isVaultPending) {
                item(span = StaggeredGridItemSpan.FullLine) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .background(palette.accentSoft, CircleShape)
                                .padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = activeCategory.name,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(palette.accentSoft)
                                    .clickable(onClick = onClearCategoryFilter),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear ${activeCategory.name} filter",
                                    tint = palette.accent,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                }
            }

            when {
                uiState.schemaMissing -> {
                    item(span = StaggeredGridItemSpan.FullLine) {
                        SchemaSetupCard(
                            onCopySchemaSql = onCopySchemaSql,
                            onRetry = onRetryLoad,
                        )
                    }
                }

                uiState.isVaultPending -> {
                    items(6) {
                        BookmarkSkeletonCard()
                    }
                }

                filteredBookmarks.isEmpty() -> {
                    item(span = StaggeredGridItemSpan.FullLine) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 110.dp, bottom = 80.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = emptyMessage,
                                fontSize = 14.sp,
                                color = palette.inkMuted,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }

                else -> {
                    items(
                        items = filteredBookmarks,
                        key = { it.id },
                    ) { bookmark ->
                        val category = bookmark.category_id?.let { categoriesById[it] }
                        BookmarkCard(
                            bookmark = bookmark,
                            category = category,
                            isExpanded = expandedBookmarkId == bookmark.id,
                            isMenuOpen = openMenuBookmarkId == bookmark.id,
                            onToggleExpand = {
                                onExpandedBookmarkChange(
                                    if (expandedBookmarkId == bookmark.id) null else bookmark.id,
                                )
                            },
                            onToggleMenu = {
                                onOpenMenuBookmarkChange(
                                    if (openMenuBookmarkId == bookmark.id) null else bookmark.id,
                                )
                            },
                            onDismissMenu = { onOpenMenuBookmarkChange(null) },
                            onSelectCategory = { catId -> onSelectCategory(catId) },
                            onOpenUrl = { url -> openExternalBrowser(context, url) },
                            onToggleFavorite = { onToggleFavorite(bookmark) },
                            onCopyLink = {
                                onOpenMenuBookmarkChange(null)
                                onCopyLink(bookmark)
                            },
                            onEdit = {
                                onOpenMenuBookmarkChange(null)
                                onEditBookmark(bookmark)
                            },
                            onDelete = {
                                onOpenMenuBookmarkChange(null)
                                onDeleteBookmarkRequest(bookmark)
                            },
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showBackToTop,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 20.dp),
        ) {
            Surface(
                onClick = { scope.launch { gridState.animateScrollToItem(0) } },
                modifier = Modifier.size(40.dp),
                shape = CircleShape,
                color = palette.surface,
                border = BorderStroke(1.dp, palette.borderHairline),
                shadowElevation = 4.dp,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = "Back to top",
                        tint = palette.inkMuted,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}
