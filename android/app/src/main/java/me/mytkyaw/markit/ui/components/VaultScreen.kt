package me.mytkyaw.markit.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.mytkyaw.markit.data.SchemaSql
import me.mytkyaw.markit.data.UrlUtils
import me.mytkyaw.markit.model.Bookmark
import me.mytkyaw.markit.model.Category
import me.mytkyaw.markit.model.ScopeFilter
import me.mytkyaw.markit.ui.VaultUiState
import me.mytkyaw.markit.ui.theme.InterFontFamily
import me.mytkyaw.markit.ui.theme.JetBrainsMonoFontFamily
import me.mytkyaw.markit.ui.theme.LocalMarkItColors
import me.mytkyaw.markit.ui.theme.ThemeMode

@Composable
fun AuthLoadingSkeleton() {
    val palette = LocalMarkItColors.current
    val pulse = rememberPulseAlpha()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 384.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.borderHairline),
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .width(84.dp)
                        .height(22.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(palette.surfaceSubtle.copy(alpha = pulse)),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(palette.surfaceSubtle.copy(alpha = pulse)),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(palette.surfaceSubtle.copy(alpha = pulse)),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(CircleShape)
                        .background(palette.surfaceSubtle.copy(alpha = pulse)),
                )
            }
        }
    }
}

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

    val categoryCounts = remember(uiState.bookmarks) {
        val counts = HashMap<String, Int>()
        uiState.bookmarks.forEach { bm ->
            bm.category_id?.let { catId ->
                counts[catId] = (counts[catId] ?: 0) + 1
            }
        }
        counts
    }

    val favoritesCount = remember(uiState.bookmarks) {
        uiState.bookmarks.count { it.is_favorite }
    }
    val uncategorizedCount = remember(uiState.bookmarks) {
        uiState.bookmarks.count { it.category_id == null }
    }

    val filteredBookmarks = remember(
        uiState.bookmarks,
        uiState.scope,
        uiState.selectedCategoryId,
        uiState.searchQuery,
        categoriesById,
    ) {
        val q = uiState.searchQuery.trim().lowercase()
        uiState.bookmarks.filter { bm ->
            if (uiState.scope == ScopeFilter.FAVORITES && !bm.is_favorite) return@filter false
            if (uiState.scope == ScopeFilter.UNCATEGORIZED && bm.category_id != null) return@filter false
            if (uiState.selectedCategoryId != null && bm.category_id != uiState.selectedCategoryId) {
                return@filter false
            }

            if (q.isNotEmpty()) {
                val catName = bm.category_id?.let { categoriesById[it]?.name?.lowercase() }.orEmpty()
                val matches = bm.title.lowercase().contains(q) ||
                    bm.domain.lowercase().contains(q) ||
                    bm.url.lowercase().contains(q) ||
                    bm.note.lowercase().contains(q) ||
                    catName.contains(q)
                if (!matches) return@filter false
            }
            true
        }
    }

    val emptyMessage = remember(uiState.searchQuery, uiState.scope, uiState.selectedCategoryId) {
        when {
            uiState.searchQuery.trim().isNotEmpty() -> "No matching bookmarks"
            uiState.scope == ScopeFilter.FAVORITES -> "No favorites yet"
            uiState.scope == ScopeFilter.UNCATEGORIZED -> "No uncategorized bookmarks yet"
            uiState.selectedCategoryId != null -> "No bookmarks in this category yet"
            else -> "Your bookmark is empty yet."
        }
    }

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
                    Box(
                        modifier = Modifier
                            .width(264.dp)
                            .fillMaxHeight()
                            .border(
                                width = 0.dp,
                                color = Color.Transparent,
                            ),
                    ) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                TaxonomyRailContent(
                                    showDrawerHeader = false,
                                    totalCount = uiState.bookmarks.size,
                                    favoritesCount = favoritesCount,
                                    uncategorizedCount = uncategorizedCount,
                                    categories = uiState.categories,
                                    categoryCounts = categoryCounts,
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
                    }

                    VaultMainWorkspace(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        gridColumns = gridColumns,
                        uiState = uiState,
                        filteredBookmarks = filteredBookmarks,
                        categoriesById = categoriesById,
                        emptyMessage = emptyMessage,
                        onSearchQueryChange = onSearchQueryChange,
                        onOpenAddBookmark = onOpenAddBookmark,
                        onSelectCategory = { catId ->
                            onSelectScope(ScopeFilter.ALL)
                            onSelectCategory(catId)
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
                                    favoritesCount = favoritesCount,
                                    uncategorizedCount = uncategorizedCount,
                                    categories = uiState.categories,
                                    categoryCounts = categoryCounts,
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

                    VaultMainWorkspace(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        gridColumns = gridColumns,
                        uiState = uiState,
                        filteredBookmarks = filteredBookmarks,
                        categoriesById = categoriesById,
                        emptyMessage = emptyMessage,
                        onSearchQueryChange = onSearchQueryChange,
                        onOpenAddBookmark = onOpenAddBookmark,
                        onSelectCategory = { catId ->
                            onSelectScope(ScopeFilter.ALL)
                            onSelectCategory(catId)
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
            }
        }
    }
}

@Composable
private fun VaultTopBar(
    themeMode: ThemeMode,
    showDrawerButton: Boolean,
    onToggleTheme: () -> Unit,
    onOpenLibrary: () -> Unit,
    onSelectAll: () -> Unit,
) {
    val palette = LocalMarkItColors.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surface)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "markIt",
                fontFamily = InterFontFamily,
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.38).sp,
                color = palette.ink,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { onSelectAll() }
                    .padding(vertical = 6.dp, horizontal = 2.dp),
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (showDrawerButton) {
                    IconButton(
                        onClick = onOpenLibrary,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(8.dp)),
                    ) {
                        Icon(
                            imageVector = PanelLeftVector,
                            contentDescription = "Open library",
                            tint = palette.inkMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                IconButton(
                    onClick = onToggleTheme,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(8.dp)),
                ) {
                    Icon(
                        imageVector = if (themeMode == ThemeMode.DARK) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                        contentDescription = if (themeMode == ThemeMode.DARK) "Switch to light mode" else "Switch to dark mode",
                        tint = palette.inkMuted,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        HorizontalDivider(color = palette.borderHairline, thickness = 1.dp)
    }
}

@Composable
private fun TaxonomyRailContent(
    showDrawerHeader: Boolean,
    totalCount: Int,
    favoritesCount: Int,
    uncategorizedCount: Int,
    categories: List<Category>,
    categoryCounts: Map<String, Int>,
    activeScope: ScopeFilter,
    selectedCategoryId: String?,
    onSelectScope: (ScopeFilter) -> Unit,
    onSelectCategory: (String?) -> Unit,
    onOpenCategoryManager: () -> Unit,
    onSignOut: () -> Unit,
) {
    val palette = LocalMarkItColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.surface)
            .navigationBarsPadding(),
    ) {
        if (showDrawerHeader) {
            Column(modifier = Modifier.statusBarsPadding()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        text = "markIt",
                        fontFamily = InterFontFamily,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.38).sp,
                        color = palette.ink,
                    )
                }
                HorizontalDivider(color = palette.borderHairline, thickness = 1.dp)
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Library Views
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ScopeItemRow(
                    label = "Bookmarks",
                    count = totalCount,
                    selected = activeScope == ScopeFilter.ALL && selectedCategoryId == null,
                    onClick = {
                        onSelectScope(ScopeFilter.ALL)
                        onSelectCategory(null)
                    },
                )
                ScopeItemRow(
                    label = "Favorites",
                    count = favoritesCount,
                    selected = activeScope == ScopeFilter.FAVORITES,
                    onClick = {
                        onSelectScope(ScopeFilter.FAVORITES)
                        onSelectCategory(null)
                    },
                )
                ScopeItemRow(
                    label = "Uncategorized",
                    count = uncategorizedCount,
                    selected = activeScope == ScopeFilter.UNCATEGORIZED,
                    onClick = {
                        onSelectScope(ScopeFilter.UNCATEGORIZED)
                        onSelectCategory(null)
                    },
                )
            }

            HorizontalDivider(color = palette.borderHairline, thickness = 1.dp)

            // Categories Section
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val dashColor = palette.borderHairline
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .drawBehind {
                            drawRoundRect(
                                color = dashColor,
                                cornerRadius = CornerRadius(11.dp.toPx(), 11.dp.toPx()),
                                style = Stroke(
                                    width = 1.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                                ),
                            )
                        }
                        .clickable { onOpenCategoryManager() }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = palette.inkMuted,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = "Create category",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.inkMuted,
                    )
                }

                if (categories.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        categories.forEach { cat ->
                            val isSelected = selectedCategoryId == cat.id
                            ScopeItemRow(
                                label = cat.name,
                                count = categoryCounts[cat.id] ?: 0,
                                selected = isSelected,
                                onClick = {
                                    onSelectScope(ScopeFilter.ALL)
                                    onSelectCategory(if (isSelected) null else cat.id)
                                },
                            )
                        }
                    }
                }
            }
        }

        // Sign Out Footer
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(color = palette.borderHairline, thickness = 1.dp)
            Box(modifier = Modifier.padding(16.dp)) {
                Surface(
                    onClick = onSignOut,
                    modifier = Modifier.fillMaxWidth().height(40.dp),
                    shape = RoundedCornerShape(11.dp),
                    color = palette.pearl,
                    border = BorderStroke(1.dp, palette.borderHairline),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Logout,
                            contentDescription = null,
                            tint = palette.inkMuted,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Sign out",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.inkMuted,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScopeItemRow(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalMarkItColors.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .background(if (selected) palette.accentSoft else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) palette.accent else palette.inkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(end = 8.dp),
        )

        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(if (selected) palette.accentSoft else Color.Transparent)
                .padding(horizontal = 8.dp, vertical = 2.dp),
        ) {
            Text(
                text = count.toString(),
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                style = TextStyle(fontFeatureSettings = "tnum"),
                color = if (selected) palette.accent else palette.inkMuted,
            )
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
    onSearchQueryChange: (String) -> Unit,
    onOpenAddBookmark: () -> Unit,
    onSelectCategory: (String) -> Unit,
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
    var openMenuBookmarkId by remember { mutableStateOf<String?>(null) }

    val showBackToTop by remember {
        derivedStateOf { gridState.firstVisibleItemIndex > 2 }
    }

    val isPermissionError = uiState.errorMessage?.let { msg ->
        msg.contains("42501") || msg.contains("permission denied", ignoreCase = true)
    } == true

    Box(modifier = modifier.navigationBarsPadding()) {
        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Fixed(gridColumns),
            state = gridState,
            modifier = Modifier.fillMaxSize(),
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
                            isMenuOpen = openMenuBookmarkId == bookmark.id,
                            onToggleMenu = {
                                openMenuBookmarkId = if (openMenuBookmarkId == bookmark.id) null else bookmark.id
                            },
                            onDismissMenu = { openMenuBookmarkId = null },
                            onSelectCategory = { catId -> onSelectCategory(catId) },
                            onOpenUrl = { url -> openExternalBrowser(context, url) },
                            onToggleFavorite = { onToggleFavorite(bookmark) },
                            onCopyLink = {
                                openMenuBookmarkId = null
                                onCopyLink(bookmark)
                            },
                            onEdit = {
                                openMenuBookmarkId = null
                                onEditBookmark(bookmark)
                            },
                            onDelete = {
                                openMenuBookmarkId = null
                                onDeleteBookmarkRequest(bookmark)
                            },
                        )
                    }
                }
            }
        }

        // Floating Back-to-top button matching BackToTopButton.tsx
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

@Composable
private fun SearchAddBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onAddClick: () -> Unit,
) {
    val palette = LocalMarkItColors.current
    var focused by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
    ) {
        Row(
            modifier = Modifier
                .weight(1f, fill = true)
                .widthIn(max = 384.dp)
                .height(44.dp)
                .clip(CircleShape)
                .background(palette.surface)
                .border(
                    1.dp,
                    if (focused) palette.focusRing else palette.borderHairline,
                    CircleShape,
                )
                .padding(start = 14.dp, end = if (query.isNotEmpty()) 6.dp else 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = palette.inkMuted,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = "Search",
                        fontFamily = InterFontFamily,
                        fontSize = 15.sp,
                        letterSpacing = (-0.21).sp,
                        color = palette.inkMuted.copy(alpha = 0.7f),
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = InterFontFamily,
                        fontSize = 15.sp,
                        letterSpacing = (-0.21).sp,
                        color = palette.ink,
                    ),
                    cursorBrush = SolidColor(palette.accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focused = it.isFocused },
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = palette.inkMuted,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        Surface(
            onClick = onAddClick,
            modifier = Modifier.size(44.dp),
            shape = CircleShape,
            color = palette.accent,
            border = if (palette.isDark) BorderStroke(1.dp, palette.accentBorder) else null,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Add Bookmark",
                    tint = palette.onAccent,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun ErrorAlertBanner(
    message: String,
    isPermissionError: Boolean,
    onCopyFixSql: () -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalMarkItColors.current

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.dangerSoft,
        border = BorderStroke(1.dp, palette.borderHairline),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = message,
                    fontSize = 14.sp,
                    color = palette.danger,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dismiss error",
                        tint = palette.danger,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isPermissionError) {
                    Surface(
                        onClick = onCopyFixSql,
                        shape = CircleShape,
                        color = palette.accent,
                        border = if (palette.isDark) BorderStroke(1.dp, palette.accentBorder) else null,
                    ) {
                        Text(
                            text = "Copy Fix SQL",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.onAccent,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        )
                    }
                }

                Surface(
                    onClick = onRetry,
                    shape = CircleShape,
                    color = palette.pearl,
                    border = BorderStroke(1.dp, palette.borderHairline),
                ) {
                    Text(
                        text = "Retry",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.ink,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SchemaSetupCard(
    onCopySchemaSql: () -> Unit,
    onRetry: () -> Unit,
) {
    val palette = LocalMarkItColors.current
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    androidx.compose.runtime.LaunchedEffect(copied) {
        if (copied) {
            delay(2400)
            copied = false
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.borderHairline),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Database tables not initialized yet",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.ink,
                )
                Text(
                    text = "You are signed in, and Supabase is connected—now run the schema in your Supabase SQL Editor to create the categories and bookmarks tables with Row Level Security and Realtime sync.",
                    fontSize = 14.sp,
                    lineHeight = 21.sp,
                    color = palette.inkMuted,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = {
                        clipboard.setText(AnnotatedString(SchemaSql.SUPABASE_SCHEMA_SQL))
                        copied = true
                        onCopySchemaSql()
                    },
                    modifier = Modifier.height(40.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent,
                    ),
                    border = if (palette.isDark) BorderStroke(1.dp, palette.accentBorder) else null,
                    contentPadding = PaddingValues(horizontal = 18.dp),
                ) {
                    Icon(
                        imageVector = if (copied) Icons.Rounded.Check else Icons.Outlined.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (copied) "SQL Copied" else "Copy SQL Schema",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Surface(
                    onClick = onRetry,
                    modifier = Modifier.height(40.dp),
                    shape = CircleShape,
                    color = palette.pearl,
                    border = BorderStroke(1.dp, palette.borderHairline),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = null,
                            tint = palette.ink,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "I’ve Run the SQL — Retry",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.ink,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BookmarkCard(
    bookmark: Bookmark,
    category: Category?,
    isMenuOpen: Boolean,
    onToggleMenu: () -> Unit,
    onDismissMenu: () -> Unit,
    onSelectCategory: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onToggleFavorite: () -> Unit,
    onCopyLink: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val palette = LocalMarkItColors.current
    val safeUrl = remember(bookmark.url) { UrlUtils.getSafeExternalUrl(bookmark.url) }
    val formattedDate = remember(bookmark.created_at) { UrlUtils.formatShortDateTime(bookmark.created_at) }
    val density = LocalDensity.current

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.borderHairline),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header + Metadata above hairline divider with equal spacing (14dp) above & below
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = bookmark.title,
                        fontFamily = InterFontFamily,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 23.4.sp,
                        letterSpacing = (-0.37).sp,
                        color = palette.ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(end = 12.dp),
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(
                                imageVector = if (bookmark.is_favorite) Icons.Rounded.Star else Icons.Outlined.StarBorder,
                                contentDescription = if (bookmark.is_favorite) "Remove from favorites" else "Add to favorites",
                                tint = if (bookmark.is_favorite) palette.accent else palette.inkMuted,
                                modifier = Modifier.size(16.dp),
                            )
                        }

                        Box {
                            IconButton(
                                onClick = onToggleMenu,
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MoreVert,
                                    contentDescription = "Actions for ${bookmark.title}",
                                    tint = palette.inkMuted,
                                    modifier = Modifier.size(16.dp),
                                )
                            }

                            if (isMenuOpen) {
                                Popup(
                                    alignment = Alignment.TopEnd,
                                    offset = IntOffset(0, with(density) { 40.dp.roundToPx() }),
                                    onDismissRequest = onDismissMenu,
                                    properties = PopupProperties(focusable = true),
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = palette.surface,
                                        border = BorderStroke(1.dp, palette.borderHairline),
                                        shadowElevation = 6.dp,
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(4.dp),
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            IconButton(
                                                onClick = onCopyLink,
                                                modifier = Modifier.size(36.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.ContentCopy,
                                                    contentDescription = "Copy link",
                                                    tint = palette.inkMuted,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                            IconButton(
                                                onClick = onEdit,
                                                modifier = Modifier.size(36.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Edit,
                                                    contentDescription = "Edit",
                                                    tint = palette.inkMuted,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                            IconButton(
                                                onClick = onDelete,
                                                modifier = Modifier.size(36.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Delete,
                                                    contentDescription = "Delete",
                                                    tint = palette.inkMuted,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Category · Open (domain intentionally omitted to match web card)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (category != null) {
                        Text(
                            text = category.name,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.inkMuted,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .clickable { onSelectCategory(category.id) },
                        )
                    } else {
                        Text(
                            text = "Uncategorized",
                            fontSize = 12.sp,
                            color = palette.inkMuted.copy(alpha = 0.75f),
                        )
                    }

                    if (safeUrl != null) {
                        Text(
                            text = "·",
                            fontSize = 12.sp,
                            color = palette.inkMuted,
                        )
                        Text(
                            text = "Open",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.accent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .clickable { onOpenUrl(safeUrl) },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                HorizontalDivider(color = palette.borderHairline, thickness = 1.dp)
            }

            if (bookmark.note.isNotEmpty()) {
                Text(
                    text = bookmark.note,
                    fontFamily = InterFontFamily,
                    fontSize = 14.sp,
                    lineHeight = 22.75.sp,
                    color = palette.inkMuted,
                )
            }

            Text(
                text = formattedDate,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 12.sp,
                style = TextStyle(fontFeatureSettings = "tnum"),
                color = palette.inkMuted,
            )
        }
    }
}

@Composable
private fun BookmarkSkeletonCard() {
    val palette = LocalMarkItColors.current
    val pulse = rememberPulseAlpha()

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.borderHairline),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.7f)
                    .height(20.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(palette.surfaceSubtle.copy(alpha = pulse)),
            )
            Box(
                modifier = Modifier
                    .width(120.dp)
                    .height(14.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(palette.surfaceSubtle.copy(alpha = pulse)),
            )
            HorizontalDivider(color = palette.borderHairline, thickness = 1.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .height(16.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(palette.surfaceSubtle.copy(alpha = pulse)),
            )
            Box(
                modifier = Modifier
                    .width(140.dp)
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(palette.surfaceSubtle.copy(alpha = pulse)),
            )
        }
    }
}

@Composable
private fun rememberPulseAlpha(): Float {
    val transition = rememberInfiniteTransition(label = "skeleton_pulse")
    val alpha by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_alpha",
    )
    return alpha
}

private val PanelLeftVector: ImageVector by lazy {
    ImageVector.Builder(
        name = "PanelLeft",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            fill = null,
            fillAlpha = 1f,
            stroke = SolidColor(Color.Black),
            strokeAlpha = 1f,
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathFillType = PathFillType.NonZero,
        ) {
            moveTo(5f, 3f)
            lineTo(19f, 3f)
            arcTo(2f, 2f, 0f, false, true, 21f, 5f)
            lineTo(21f, 19f)
            arcTo(2f, 2f, 0f, false, true, 19f, 21f)
            lineTo(5f, 21f)
            arcTo(2f, 2f, 0f, false, true, 3f, 19f)
            lineTo(3f, 5f)
            arcTo(2f, 2f, 0f, false, true, 5f, 3f)
            close()
            moveTo(9f, 3f)
            lineTo(9f, 21f)
        }
    }.build()
}

private fun openExternalBrowser(context: Context, safeUrl: String) {
    try {
        CustomTabsIntent.Builder()
            .setShowTitle(true)
            .build()
            .launchUrl(context, Uri.parse(safeUrl))
    } catch (_: Exception) {
        try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                },
            )
        } catch (_: Exception) {
        }
    }
}
