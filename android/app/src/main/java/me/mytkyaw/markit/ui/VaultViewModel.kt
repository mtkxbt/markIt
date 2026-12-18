package me.mytkyaw.markit.ui

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.realtime.RealtimeChannel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import me.mytkyaw.markit.data.GitHubUpdater
import me.mytkyaw.markit.data.InstallLaunchResult
import me.mytkyaw.markit.data.SupabaseVaultRepository
import me.mytkyaw.markit.model.Bookmark
import me.mytkyaw.markit.model.BookmarkInput
import me.mytkyaw.markit.model.Category
import me.mytkyaw.markit.model.ReleaseUpdateInfo
import me.mytkyaw.markit.model.ScopeFilter
import me.mytkyaw.markit.model.ToastMessage
import me.mytkyaw.markit.model.ToastTone
import java.io.File
import java.util.UUID

data class VaultUiState(
    val isSupabaseConfigured: Boolean = true,
    val authReady: Boolean = false,
    val userId: String? = null,
    val recoveryMode: Boolean = false,
    val categories: List<Category> = emptyList(),
    val bookmarks: List<Bookmark> = emptyList(),
    val isVaultPending: Boolean = false,
    val schemaMissing: Boolean = false,
    val errorMessage: String? = null,
    val scope: ScopeFilter = ScopeFilter.ALL,
    val selectedCategoryId: String? = null,
    val searchQuery: String = "",
    val toasts: List<ToastMessage> = emptyList(),
    val availableUpdate: ReleaseUpdateInfo? = null,
    val updateDismissed: Boolean = false,
    val isDownloadingUpdate: Boolean = false,
    val downloadProgress: Float? = null,
    val downloadedApkFile: File? = null,
    val pendingSharedUrl: String? = null,
    val pendingSharedSeq: Long = 0L,
)

class VaultViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = SupabaseVaultRepository(application)

    private val _uiState = MutableStateFlow(
        VaultUiState(
            isSupabaseConfigured = repository.isConfigured,
            authReady = !repository.isConfigured,
        ),
    )
    val uiState: StateFlow<VaultUiState> = _uiState.asStateFlow()

    private var loadSeq: Long = 0L
    private var realtimeJob: Job? = null
    private var activeRealtimeChannel: RealtimeChannel? = null

    init {
        observeAuthSession()
        checkForAppUpdate()
    }

    fun onIncomingIntent(intent: Intent?) {
        if (intent == null) return

        if (intent.action == Intent.ACTION_SEND && intent.type?.startsWith("text/") == true) {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
                ?: intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString()
            val extractedUrl = me.mytkyaw.markit.data.UrlUtils.extractSharedUrl(sharedText)
            if (extractedUrl != null) {
                _uiState.update {
                    it.copy(
                        pendingSharedUrl = extractedUrl,
                        pendingSharedSeq = it.pendingSharedSeq + 1L,
                    )
                }
            } else if (!sharedText.isNullOrBlank()) {
                pushToast("No valid web link found in shared text.", ToastTone.ERROR)
            }
            return
        }

        val dataString = intent.dataString.orEmpty()
        if (dataString.contains("type=recovery", ignoreCase = true)) {
            _uiState.update { it.copy(recoveryMode = true) }
        }
        repository.handleDeepLink(intent)
    }

    private fun observeAuthSession() {
        val statusFlow = repository.sessionStatusFlow ?: return
        viewModelScope.launch {
            statusFlow.collectLatest { status ->
                when (status) {
                    is SessionStatus.Initializing -> {
                        _uiState.update { it.copy(authReady = false) }
                    }

                    is SessionStatus.Authenticated -> {
                        val userId = status.session.user?.id ?: repository.currentUserId()
                        val previousUserId = _uiState.value.userId
                        _uiState.update {
                            it.copy(
                                authReady = true,
                                userId = userId,
                            )
                        }
                        if (userId != null && (userId != previousUserId || itNeedsInitialLoad())) {
                            startLibrarySession(userId)
                        } else if (userId == null) {
                            clearLibrarySession()
                        }
                    }

                    is SessionStatus.NotAuthenticated,
                    is SessionStatus.RefreshFailure -> {
                        clearLibrarySession()
                        _uiState.update {
                            it.copy(
                                authReady = true,
                                userId = null,
                                recoveryMode = false,
                            )
                        }
                    }
                }
            }
        }
    }

    private fun itNeedsInitialLoad(): Boolean =
        realtimeJob == null && _uiState.value.categories.isEmpty() && _uiState.value.bookmarks.isEmpty()

    private fun startLibrarySession(userId: String) {
        loadLibrary(userId, showSkeleton = true)
        subscribeRealtime(userId)
    }

    private fun clearLibrarySession() {
        loadSeq++
        realtimeJob?.cancel()
        realtimeJob = null
        val channelToClose = activeRealtimeChannel
        activeRealtimeChannel = null
        if (channelToClose != null) {
            viewModelScope.launch { repository.closeRealtimeChannel(channelToClose) }
        }
        _uiState.update {
            it.copy(
                categories = emptyList(),
                bookmarks = emptyList(),
                isVaultPending = false,
                schemaMissing = false,
                errorMessage = null,
                scope = ScopeFilter.ALL,
                selectedCategoryId = null,
                searchQuery = "",
            )
        }
    }

    @OptIn(kotlinx.coroutines.FlowPreview::class)
    private fun subscribeRealtime(userId: String) {
        realtimeJob?.cancel()
        val prevChannel = activeRealtimeChannel
        activeRealtimeChannel = null

        realtimeJob = viewModelScope.launch {
            if (prevChannel != null) {
                repository.closeRealtimeChannel(prevChannel)
            }
            try {
                val (channel, flow) = repository.openRealtimeChannel(userId) ?: return@launch
                activeRealtimeChannel = channel
                flow.debounce(150L).collect {
                    if (_uiState.value.userId == userId) {
                        loadLibrary(userId, showSkeleton = false)
                    }
                }
            } catch (_: Exception) {
                // Silent fallback; manual actions & retry continue working
            }
        }
    }

    fun reloadLibrary() {
        val userId = _uiState.value.userId ?: return
        loadLibrary(userId, showSkeleton = true)
    }

    private fun loadLibrary(userId: String, showSkeleton: Boolean) {
        val seq = ++loadSeq
        if (showSkeleton) {
            _uiState.update { it.copy(isVaultPending = true, errorMessage = null) }
        }

        viewModelScope.launch {
            try {
                val snapshot = repository.fetchLibraryData(userId)
                if (seq != loadSeq || _uiState.value.userId != userId) return@launch

                _uiState.update { state ->
                    val categoryStillExists = state.selectedCategoryId == null ||
                        snapshot.categories.any { it.id == state.selectedCategoryId }
                    state.copy(
                        categories = snapshot.categories,
                        bookmarks = snapshot.bookmarks,
                        selectedCategoryId = if (categoryStillExists) state.selectedCategoryId else null,
                        schemaMissing = false,
                        errorMessage = null,
                        isVaultPending = false,
                    )
                }
            } catch (err: Exception) {
                if (seq != loadSeq || _uiState.value.userId != userId) return@launch
                val missing = SupabaseVaultRepository.isSchemaMissingError(err)
                _uiState.update {
                    it.copy(
                        schemaMissing = missing,
                        errorMessage = if (missing) {
                            null
                        } else {
                            SupabaseVaultRepository.formatSupabaseError(err, "Unable to load your bookmarks.")
                        },
                        isVaultPending = false,
                    )
                }
            }
        }
    }

    fun setScope(scope: ScopeFilter) {
        _uiState.update { it.copy(scope = scope) }
    }

    fun selectCategory(categoryId: String?) {
        _uiState.update { it.copy(selectedCategoryId = categoryId) }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun resetFilters() {
        _uiState.update {
            it.copy(
                scope = ScopeFilter.ALL,
                selectedCategoryId = null,
                searchQuery = "",
            )
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun consumePendingSharedUrl() {
        _uiState.update { it.copy(pendingSharedUrl = null) }
    }

    fun pushToast(text: String, tone: ToastTone = ToastTone.SUCCESS) {
        val id = UUID.randomUUID().toString()
        _uiState.update { state ->
            state.copy(toasts = (state.toasts + ToastMessage(id, text, tone)).takeLast(3))
        }
        viewModelScope.launch {
            delay(3200L)
            dismissToast(id)
        }
    }

    fun dismissToast(id: String) {
        _uiState.update { state ->
            state.copy(toasts = state.toasts.filterNot { it.id == id })
        }
    }

    suspend fun signIn(email: String, password: String) {
        repository.signIn(email, password)
    }

    suspend fun signUp(email: String, password: String): Boolean {
        return repository.signUp(email, password)
    }

    suspend fun resetPassword(email: String) {
        repository.resetPassword(email)
    }

    suspend fun updatePassword(newPassword: String) {
        repository.updatePassword(newPassword)
    }

    fun completeRecovery() {
        _uiState.update { it.copy(recoveryMode = false) }
        pushToast("Password changed.")
    }

    fun cancelRecovery() {
        _uiState.update { it.copy(recoveryMode = false) }
        signOut()
    }

    fun signOut() {
        viewModelScope.launch {
            repository.signOut()
        }
    }

    suspend fun saveBookmark(input: BookmarkInput, editingId: String?) {
        val userId = _uiState.value.userId
            ?: throw IllegalStateException("Please sign in again to save bookmarks.")

        if (editingId != null) {
            val updated = repository.updateBookmark(userId, editingId, input)
            _uiState.update { state ->
                state.copy(
                    bookmarks = SupabaseVaultRepository.sortBookmarks(
                        state.bookmarks.map { if (it.id == editingId) updated else it },
                    ),
                )
            }
            pushToast("Bookmark updated.")
        } else {
            val created = repository.createBookmark(userId, input)
            _uiState.update { state ->
                val deduped = listOf(created) + state.bookmarks.filterNot { it.id == created.id }
                state.copy(bookmarks = SupabaseVaultRepository.sortBookmarks(deduped))
            }
            pushToast("Bookmark saved.")
        }
    }

    fun toggleFavorite(bookmark: Bookmark) {
        val userId = _uiState.value.userId ?: return
        val nextFavorite = !bookmark.is_favorite

        _uiState.update { state ->
            state.copy(
                bookmarks = state.bookmarks.map {
                    if (it.id == bookmark.id) it.copy(is_favorite = nextFavorite) else it
                },
            )
        }

        viewModelScope.launch {
            try {
                val updated = repository.setBookmarkFavorite(userId, bookmark.id, nextFavorite)
                _uiState.update { state ->
                    state.copy(
                        bookmarks = state.bookmarks.map { if (it.id == updated.id) updated else it },
                    )
                }
            } catch (err: Exception) {
                _uiState.update { state ->
                    state.copy(
                        bookmarks = state.bookmarks.map {
                            if (it.id == bookmark.id) it.copy(is_favorite = bookmark.is_favorite) else it
                        },
                    )
                }
                pushToast(
                    SupabaseVaultRepository.formatSupabaseError(err, "Failed to update favorite."),
                    ToastTone.ERROR,
                )
            }
        }
    }

    fun deleteBookmark(bookmark: Bookmark) {
        val userId = _uiState.value.userId ?: return
        val previous = _uiState.value.bookmarks
        _uiState.update { state ->
            state.copy(bookmarks = state.bookmarks.filterNot { it.id == bookmark.id })
        }

        viewModelScope.launch {
            try {
                repository.deleteBookmark(userId, bookmark.id)
                pushToast("Bookmark deleted.")
            } catch (err: Exception) {
                _uiState.update { it.copy(bookmarks = previous) }
                pushToast(
                    SupabaseVaultRepository.formatSupabaseError(err, "Failed to delete bookmark."),
                    ToastTone.ERROR,
                )
            }
        }
    }

    suspend fun createCategory(name: String): Category {
        val userId = _uiState.value.userId
            ?: throw IllegalStateException("Please sign in again.")
        val created = repository.createCategory(userId, name)
        _uiState.update { state ->
            val next = SupabaseVaultRepository.sortCategories(
                state.categories.filterNot { it.id == created.id } + created,
            )
            state.copy(categories = next)
        }
        pushToast("Category created.")
        return created
    }

    suspend fun renameCategory(categoryId: String, name: String) {
        val userId = _uiState.value.userId
            ?: throw IllegalStateException("Please sign in again.")
        val updated = repository.renameCategory(userId, categoryId, name)
        _uiState.update { state ->
            val next = SupabaseVaultRepository.sortCategories(
                state.categories.map { if (it.id == categoryId) updated else it },
            )
            state.copy(categories = next)
        }
        pushToast("Category renamed.")
    }

    suspend fun deleteCategory(categoryId: String) {
        val userId = _uiState.value.userId
            ?: throw IllegalStateException("Please sign in again.")
        repository.deleteCategory(userId, categoryId)
        _uiState.update { state ->
            state.copy(
                categories = state.categories.filterNot { it.id == categoryId },
                selectedCategoryId = if (state.selectedCategoryId == categoryId) null else state.selectedCategoryId,
                bookmarks = state.bookmarks.map {
                    if (it.category_id == categoryId) it.copy(category_id = null) else it
                },
            )
        }
        pushToast("Category deleted.")
    }

    private fun checkForAppUpdate() {
        viewModelScope.launch {
            val update = GitHubUpdater.checkForUpdate()
            if (update != null) {
                _uiState.update { it.copy(availableUpdate = update, updateDismissed = false) }
            } else {
                GitHubUpdater.cleanupStaleUpdates(getApplication())
            }
        }
    }

    fun dismissUpdatePrompt() {
        _uiState.update { it.copy(updateDismissed = true) }
    }

    fun startUpdateDownloadAndInstall() {
        val release = _uiState.value.availableUpdate ?: return
        val existingApk = _uiState.value.downloadedApkFile
        if (existingApk != null && existingApk.exists()) {
            triggerInstaller(existingApk)
            return
        }
        if (_uiState.value.isDownloadingUpdate) return

        viewModelScope.launch {
            _uiState.update { it.copy(isDownloadingUpdate = true, downloadProgress = 0f) }
            try {
                val apkFile = GitHubUpdater.downloadAndPrepareApk(
                    context = getApplication(),
                    release = release,
                    onProgress = { progress ->
                        _uiState.update { it.copy(downloadProgress = progress) }
                    },
                )
                _uiState.update {
                    it.copy(
                        isDownloadingUpdate = false,
                        downloadProgress = 1f,
                        downloadedApkFile = apkFile,
                    )
                }
                triggerInstaller(apkFile)
            } catch (err: Exception) {
                _uiState.update {
                    it.copy(
                        isDownloadingUpdate = false,
                        downloadProgress = null,
                    )
                }
                pushToast(err.message ?: "Update download failed.", ToastTone.ERROR)
            }
        }
    }

    private fun triggerInstaller(apkFile: File) {
        when (val result = GitHubUpdater.launchApkInstaller(getApplication(), apkFile)) {
            InstallLaunchResult.InstallerOpened -> {
                _uiState.update { it.copy(updateDismissed = true) }
            }

            InstallLaunchResult.PermissionRequired -> {
                pushToast("Allow unknown app installs, then tap Update again.")
            }

            is InstallLaunchResult.Failed -> {
                pushToast(result.message, ToastTone.ERROR)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        realtimeJob?.cancel()
    }
}
