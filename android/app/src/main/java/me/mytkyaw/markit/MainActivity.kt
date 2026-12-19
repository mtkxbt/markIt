package me.mytkyaw.markit

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import me.mytkyaw.markit.data.SchemaSql
import me.mytkyaw.markit.data.UrlUtils
import me.mytkyaw.markit.data.VaultFilters
import me.mytkyaw.markit.model.Bookmark
import me.mytkyaw.markit.model.ToastTone
import me.mytkyaw.markit.ui.VaultViewModel
import me.mytkyaw.markit.ui.components.AuthGateScreen
import me.mytkyaw.markit.ui.components.AuthLoadingSkeleton
import me.mytkyaw.markit.ui.components.BookmarkModal
import me.mytkyaw.markit.ui.components.CategoryManagerModal
import me.mytkyaw.markit.ui.components.ConfirmDeleteDialog
import me.mytkyaw.markit.ui.components.ToastStackOverlay
import me.mytkyaw.markit.ui.components.UpdateAvailableDialog
import me.mytkyaw.markit.ui.components.VaultLoadingSkeleton
import me.mytkyaw.markit.ui.components.VaultScreen
import me.mytkyaw.markit.ui.theme.MarkItTheme
import me.mytkyaw.markit.ui.theme.ThemeMode
import me.mytkyaw.markit.ui.theme.ThemePreferenceStore

class MainActivity : ComponentActivity() {
    private val viewModel: VaultViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            viewModel.onIncomingIntent(intent)
        }

        setContent {
            MarkItApp(viewModel = viewModel)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        viewModel.onIncomingIntent(intent)
    }
}

@Composable
private fun MarkItApp(viewModel: VaultViewModel) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val uiState by viewModel.uiState.collectAsState()
    val systemDark = isSystemInDarkTheme()

    var themeMode by remember(context) {
        mutableStateOf(ThemePreferenceStore.load(context, systemDark))
    }

    var bookmarkModalOpen by remember { mutableStateOf(false) }
    var editingBookmark by remember { mutableStateOf<Bookmark?>(null) }
    var modalInitialUrl by remember { mutableStateOf<String?>(null) }
    var categoryModalOpen by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<Bookmark?>(null) }

    LaunchedEffect(
        uiState.isSupabaseConfigured,
        uiState.authReady,
        uiState.userId,
        uiState.recoveryMode,
        uiState.pendingSharedUrl,
        uiState.pendingSharedSeq,
    ) {
        val sharedUrl = uiState.pendingSharedUrl
        if (
            sharedUrl != null &&
            uiState.isSupabaseConfigured &&
            uiState.authReady &&
            uiState.userId != null &&
            !uiState.recoveryMode
        ) {
            editingBookmark = null
            modalInitialUrl = sharedUrl
            categoryModalOpen = false
            pendingDelete = null
            bookmarkModalOpen = true
            viewModel.consumePendingSharedUrl()
        }
    }

    val toggleTheme = {
        val next = if (themeMode == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK
        themeMode = next
        ThemePreferenceStore.save(context, next)
    }

    MarkItTheme(themeMode = themeMode) {
        Box(modifier = Modifier.fillMaxSize()) {
            when {
                !uiState.isSupabaseConfigured -> {
                    AuthGateScreen(
                        themeMode = themeMode,
                        isSupabaseConfigured = false,
                        recoveryMode = false,
                        onToggleTheme = toggleTheme,
                        onSignIn = { _, _ -> },
                        onSignUp = { _, _ -> false },
                        onResetPassword = {},
                        onUpdatePassword = {},
                        onRecoveryComplete = {},
                        onCancelRecovery = {},
                    )
                }

                !uiState.authReady -> {
                    if (uiState.hasStoredSession) {
                        VaultLoadingSkeleton(
                            themeMode = themeMode,
                            onToggleTheme = toggleTheme,
                        )
                    } else {
                        AuthLoadingSkeleton()
                    }
                }

                uiState.userId == null || uiState.recoveryMode -> {
                    AuthGateScreen(
                        themeMode = themeMode,
                        isSupabaseConfigured = true,
                        recoveryMode = uiState.recoveryMode,
                        onToggleTheme = toggleTheme,
                        onSignIn = { email, password -> viewModel.signIn(email, password) },
                        onSignUp = { email, password -> viewModel.signUp(email, password) },
                        onResetPassword = { email -> viewModel.resetPassword(email) },
                        onUpdatePassword = { newPassword -> viewModel.updatePassword(newPassword) },
                        onRecoveryComplete = { viewModel.completeRecovery() },
                        onCancelRecovery = { viewModel.cancelRecovery() },
                    )
                }

                else -> {
                    VaultScreen(
                        uiState = uiState,
                        themeMode = themeMode,
                        onToggleTheme = toggleTheme,
                        onResetFilters = { viewModel.resetFilters() },
                        onSelectScope = { viewModel.setScope(it) },
                        onSelectCategory = { viewModel.selectCategory(it) },
                        onSearchQueryChange = { viewModel.setSearchQuery(it) },
                        onOpenAddBookmark = {
                            editingBookmark = null
                            modalInitialUrl = null
                            bookmarkModalOpen = true
                        },
                        onEditBookmark = { bm ->
                            editingBookmark = bm
                            modalInitialUrl = null
                            bookmarkModalOpen = true
                        },
                        onDeleteBookmarkRequest = { bm -> pendingDelete = bm },
                        onToggleFavorite = { bm -> viewModel.toggleFavorite(bm) },
                        onCopyLink = { bm ->
                            val link = UrlUtils.getSafeExternalUrl(bm.url) ?: bm.url
                            clipboard.setText(AnnotatedString(link))
                            viewModel.pushToast("Link copied.", ToastTone.SUCCESS)
                        },
                        onCopyFixSql = {
                            clipboard.setText(AnnotatedString(SchemaSql.RLS_FIX_SQL))
                            viewModel.pushToast("Fix SQL copied to clipboard.", ToastTone.SUCCESS)
                        },
                        onCopySchemaSql = {
                            viewModel.pushToast("SQL copied to clipboard.", ToastTone.SUCCESS)
                        },
                        onRetryLoad = { viewModel.reloadLibrary() },
                        onClearError = { viewModel.clearError() },
                        onOpenCategoryManager = { categoryModalOpen = true },
                        onSignOut = { viewModel.signOut() },
                    )
                }
            }

            if (bookmarkModalOpen) {
                BookmarkModal(
                    editingBookmark = editingBookmark,
                    initialUrl = modalInitialUrl,
                    existingBookmarks = uiState.bookmarks,
                    categories = uiState.categories,
                    defaultCategoryId = uiState.selectedCategoryId,
                    onDismiss = {
                        bookmarkModalOpen = false
                        editingBookmark = null
                        modalInitialUrl = null
                    },
                    onEditExisting = { existing ->
                        editingBookmark = existing
                        modalInitialUrl = null
                    },
                    onSave = { input, editingId -> viewModel.saveBookmark(input, editingId) },
                )
            }

            if (categoryModalOpen) {
                val categoryCounts = remember(uiState.bookmarks) {
                    VaultFilters.computeCounts(uiState.bookmarks).categoryCounts
                }
                CategoryManagerModal(
                    categories = uiState.categories,
                    categoryCounts = categoryCounts,
                    onDismiss = { categoryModalOpen = false },
                    onCreate = { name -> viewModel.createCategory(name) },
                    onRename = { id, name -> viewModel.renameCategory(id, name) },
                    onDelete = { id -> viewModel.deleteCategory(id) },
                )
            }

            pendingDelete?.let { target ->
                ConfirmDeleteDialog(
                    title = "Delete bookmark?",
                    onCancel = { pendingDelete = null },
                    onConfirm = {
                        pendingDelete = null
                        viewModel.deleteBookmark(target)
                    },
                )
            }

            val updateRelease = uiState.availableUpdate
            if (updateRelease != null && !uiState.updateDismissed) {
                UpdateAvailableDialog(
                    release = updateRelease,
                    isDownloading = uiState.isDownloadingUpdate,
                    progress = uiState.downloadProgress,
                    onLater = { viewModel.dismissUpdatePrompt() },
                    onUpdate = { viewModel.startUpdateDownloadAndInstall() },
                )
            }

            ToastStackOverlay(
                toasts = uiState.toasts,
                onDismiss = { viewModel.dismissToast(it) },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 16.dp, bottom = 16.dp),
            )
        }
    }
}
