package me.mytkyaw.markit.ui

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.jan.supabase.auth.status.RefreshFailureCause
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
import me.mytkyaw.markit.data.SyncOutcome
import me.mytkyaw.markit.data.UrlUtils
import me.mytkyaw.markit.data.VaultSyncEvent
import me.mytkyaw.markit.data.VaultSyncManager
import me.mytkyaw.markit.data.VaultSyncScheduler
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
    val hasStoredSession: Boolean = false,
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
    private val syncManager = VaultSyncManager.getInstance(application)
    private val repository = syncManager.repository
    private val localStore = syncManager.localStore

    private val _uiState = MutableStateFlow(
        VaultUiState(
            isSupabaseConfigured = repository.isConfigured,
            authReady = !repository.isConfigured,
            hasStoredSession = repository.hasStoredSession,
        ),
    )
    val uiState: StateFlow<VaultUiState> = _uiState.asStateFlow()

    private var realtimeJob: Job? = null
    private var activeRealtimeChannel: RealtimeChannel? = null
    private var signingOut: Boolean = false

    init {
        observeSyncEvents()
        bootstrapOfflineCache()
        observeAuthSession()
        observeConnectivity()
        checkForAppUpdate()
    }

    fun onIncomingIntent(intent: Intent?) {
        if (intent == null) return

        if (intent.action == Intent.ACTION_SEND && intent.type?.startsWith("text/") == true) {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
                ?: intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString()
            val extractedUrl = UrlUtils.extractSharedUrl(sharedText)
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

    private fun bootstrapOfflineCache() {
        if (!repository.isConfigured || !repository.hasStoredSession) return
        viewModelScope.launch {
            val cachedUserId = localStore.getLastUserId() ?: repository.loadCachedSessionUserId()
            if (cachedUserId == null || _uiState.value.userId != null) return@launch
            val cachedSnapshot = localStore.loadSnapshot(cachedUserId)
            val hasSynced = localStore.hasSyncedBefore(cachedUserId)
            _uiState.update { state ->
                if (state.userId != null) {
                    state
                } else {
                    state.copy(
                        authReady = true,
                        hasStoredSession = true,
                        userId = cachedUserId,
                        categories = cachedSnapshot.categories,
                        bookmarks = cachedSnapshot.bookmarks,
                        isVaultPending = !hasSynced && cachedSnapshot.bookmarks.isEmpty() && cachedSnapshot.categories.isEmpty(),
                    )
                }
            }
        }
    }

    private fun observeSyncEvents() {
        viewModelScope.launch {
            syncManager.syncEvents.collect { event ->
                when (event) {
                    is VaultSyncEvent.DataUpdated -> {
                        if (_uiState.value.userId == event.userId) {
                            _uiState.update { state ->
                                val categoryStillExists = state.selectedCategoryId == null ||
                                    event.snapshot.categories.any { it.id == state.selectedCategoryId }
                                state.copy(
                                    categories = event.snapshot.categories,
                                    bookmarks = event.snapshot.bookmarks,
                                    selectedCategoryId = if (categoryStillExists) state.selectedCategoryId else null,
                                    schemaMissing = false,
                                    errorMessage = null,
                                    isVaultPending = false,
                                )
                            }
                        }
                    }

                    is VaultSyncEvent.OpFailed -> {
                        if (_uiState.value.userId == event.userId) {
                            pushToast(event.message, ToastTone.ERROR)
                        }
                    }
                }
            }
        }
    }

    private fun observeConnectivity() {
        if (!repository.isConfigured) return
        viewModelScope.launch {
            VaultSyncScheduler.observeConnectivity(getApplication()).collect { online ->
                if (!online) return@collect
                val userId = _uiState.value.userId ?: return@collect
                triggerSync(userId, showSkeletonIfEmpty = false)
                if (realtimeJob == null) {
                    subscribeRealtime(userId)
                }
            }
        }
    }

    private fun observeAuthSession() {
        val statusFlow = repository.sessionStatusFlow ?: return
        viewModelScope.launch {
            statusFlow.collectLatest { status ->
                when (status) {
                    is SessionStatus.Initializing -> {
                        // Keep offline-hydrated vault visible when a cached session already loaded.
                        if (_uiState.value.userId == null) {
                            _uiState.update { it.copy(authReady = false) }
                        }
                    }

                    is SessionStatus.Authenticated -> {
                        signingOut = false
                        val userId = status.session.user?.id ?: repository.currentUserId()
                        val previousUserId = _uiState.value.userId
                        _uiState.update {
                            it.copy(
                                authReady = true,
                                hasStoredSession = userId != null,
                                userId = userId,
                            )
                        }
                        if (userId != null) {
                            localStore.setLastUserId(userId)
                            if (userId != previousUserId || realtimeJob == null) {
                                startLibrarySession(userId)
                            }
                        } else {
                            clearLibrarySession(wipeLocalData = false, userIdToWipe = previousUserId)
                        }
                    }

                    is SessionStatus.RefreshFailure -> {
                        val isTransient = status.cause is RefreshFailureCause.NetworkError ||
                            status.cause is RefreshFailureCause.InternalServerError
                        val cachedUserId = _uiState.value.userId
                            ?: localStore.getLastUserId()
                            ?: repository.loadCachedSessionUserId()

                        if (isTransient && cachedUserId != null && !signingOut) {
                            val cachedSnapshot = localStore.loadSnapshot(cachedUserId)
                            _uiState.update { state ->
                                state.copy(
                                    authReady = true,
                                    hasStoredSession = true,
                                    userId = cachedUserId,
                                    categories = if (state.categories.isEmpty()) cachedSnapshot.categories else state.categories,
                                    bookmarks = if (state.bookmarks.isEmpty()) cachedSnapshot.bookmarks else state.bookmarks,
                                    isVaultPending = false,
                                )
                            }
                            VaultSyncScheduler.enqueueSync(getApplication())
                        } else {
                            clearLibrarySession(wipeLocalData = true, userIdToWipe = cachedUserId)
                            _uiState.update {
                                it.copy(
                                    authReady = true,
                                    hasStoredSession = false,
                                    userId = null,
                                    recoveryMode = false,
                                )
                            }
                        }
                    }

                    is SessionStatus.NotAuthenticated -> {
                        val alreadySigningOut = signingOut
                        signingOut = false
                        if (!alreadySigningOut) {
                            val previousUserId = _uiState.value.userId ?: localStore.getLastUserId()
                            clearLibrarySession(wipeLocalData = true, userIdToWipe = previousUserId)
                        }
                        _uiState.update {
                            it.copy(
                                authReady = true,
                                hasStoredSession = false,
                                userId = null,
                                recoveryMode = false,
                            )
                        }
                    }
                }
            }
        }
    }

    private fun startLibrarySession(userId: String) {
        viewModelScope.launch {
            val cachedSnapshot = localStore.loadSnapshot(userId)
            val hasSynced = localStore.hasSyncedBefore(userId)
            val showSkeleton = !hasSynced && cachedSnapshot.bookmarks.isEmpty() && cachedSnapshot.categories.isEmpty()
            _uiState.update { state ->
                state.copy(
                    categories = cachedSnapshot.categories,
                    bookmarks = cachedSnapshot.bookmarks,
                    isVaultPending = showSkeleton,
                )
            }
            triggerSync(userId, showSkeletonIfEmpty = showSkeleton)
            subscribeRealtime(userId)
        }
    }

    private fun clearLibrarySession(wipeLocalData: Boolean, userIdToWipe: String?) {
        realtimeJob?.cancel()
        realtimeJob = null
        val channelToClose = activeRealtimeChannel
        activeRealtimeChannel = null
        VaultSyncScheduler.cancelAll(getApplication())
        if (channelToClose != null) {
            viewModelScope.launch { repository.closeRealtimeChannel(channelToClose) }
        }
        if (wipeLocalData) {
            viewModelScope.launch {
                if (userIdToWipe != null) {
                    localStore.clearUserData(userIdToWipe)
                } else {
                    localStore.clearAll()
                }
            }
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
                        triggerSync(userId, showSkeletonIfEmpty = false)
                    }
                }
            } catch (_: Exception) {
                // Silent fallback; local cache & WorkManager retry continue working
            }
        }
    }

    fun reloadLibrary() {
        val userId = _uiState.value.userId ?: return
        val hasLocalData = _uiState.value.bookmarks.isNotEmpty() || _uiState.value.categories.isNotEmpty()
        triggerSync(userId, showSkeletonIfEmpty = !hasLocalData)
    }

    private fun triggerSync(userId: String, showSkeletonIfEmpty: Boolean) {
        if (showSkeletonIfEmpty) {
            _uiState.update { it.copy(isVaultPending = true, errorMessage = null) }
        }

        viewModelScope.launch {
            when (val outcome = syncManager.syncNow(userId)) {
                is SyncOutcome.Success -> {
                    if (_uiState.value.userId != userId) return@launch
                    _uiState.update { state ->
                        val categoryStillExists = state.selectedCategoryId == null ||
                            outcome.snapshot.categories.any { it.id == state.selectedCategoryId }
                        state.copy(
                            categories = outcome.snapshot.categories,
                            bookmarks = outcome.snapshot.bookmarks,
                            selectedCategoryId = if (categoryStillExists) state.selectedCategoryId else null,
                            schemaMissing = false,
                            errorMessage = null,
                            isVaultPending = false,
                        )
                    }
                }

                SyncOutcome.SchemaMissing -> {
                    if (_uiState.value.userId != userId) return@launch
                    val hasLocalData = _uiState.value.bookmarks.isNotEmpty() || _uiState.value.categories.isNotEmpty()
                    _uiState.update {
                        it.copy(
                            schemaMissing = !hasLocalData,
                            errorMessage = if (hasLocalData) {
                                "Database tables not found on server. Showing your saved bookmarks."
                            } else {
                                null
                            },
                            isVaultPending = false,
                        )
                    }
                }

                is SyncOutcome.RetryLater -> {
                    if (_uiState.value.userId != userId) return@launch
                    _uiState.update { it.copy(isVaultPending = false) }
                    VaultSyncScheduler.enqueueSync(getApplication())
                }

                is SyncOutcome.Error -> {
                    if (_uiState.value.userId != userId) return@launch
                    _uiState.update {
                        it.copy(
                            errorMessage = outcome.message,
                            isVaultPending = false,
                        )
                    }
                }
            }
        }
    }

    private fun scheduleOrSync(userId: String) {
        VaultSyncScheduler.enqueueSync(getApplication())
        if (VaultSyncScheduler.isOnline(getApplication())) {
            triggerSync(userId, showSkeletonIfEmpty = false)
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
        val userId = _uiState.value.userId
        signingOut = true
        clearLibrarySession(wipeLocalData = true, userIdToWipe = userId)
        _uiState.update {
            it.copy(
                authReady = true,
                hasStoredSession = false,
                userId = null,
                recoveryMode = false,
            )
        }
        viewModelScope.launch {
            repository.signOut()
        }
    }

    suspend fun saveBookmark(input: BookmarkInput, editingId: String?) {
        val userId = _uiState.value.userId
            ?: throw IllegalStateException("Please sign in again to save bookmarks.")

        if (editingId != null) {
            val updated = localStore.updateBookmarkLocal(userId, editingId, input)
            _uiState.update { state ->
                state.copy(
                    bookmarks = SupabaseVaultRepository.sortBookmarks(
                        state.bookmarks.map { if (it.id == editingId) updated else it },
                    ),
                )
            }
            pushToast("Bookmark updated.")
        } else {
            val created = localStore.createBookmarkLocal(userId, UUID.randomUUID().toString(), input)
            _uiState.update { state ->
                val deduped = listOf(created) + state.bookmarks.filterNot { it.id == created.id }
                state.copy(bookmarks = SupabaseVaultRepository.sortBookmarks(deduped))
            }
            pushToast("Bookmark saved.")
        }
        scheduleOrSync(userId)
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
            val updated = localStore.setBookmarkFavoriteLocal(userId, bookmark.id, nextFavorite)
            if (updated != null) {
                _uiState.update { state ->
                    state.copy(
                        bookmarks = state.bookmarks.map { if (it.id == updated.id) updated else it },
                    )
                }
                scheduleOrSync(userId)
            }
        }
    }

    fun deleteBookmark(bookmark: Bookmark) {
        val userId = _uiState.value.userId ?: return
        _uiState.update { state ->
            state.copy(bookmarks = state.bookmarks.filterNot { it.id == bookmark.id })
        }

        viewModelScope.launch {
            localStore.deleteBookmarkLocal(userId, bookmark.id)
            pushToast("Bookmark deleted.")
            scheduleOrSync(userId)
        }
    }

    suspend fun createCategory(name: String): Category {
        val userId = _uiState.value.userId
            ?: throw IllegalStateException("Please sign in again.")
        val created = localStore.createCategoryLocal(userId, UUID.randomUUID().toString(), name)
        _uiState.update { state ->
            val next = SupabaseVaultRepository.sortCategories(
                state.categories.filterNot { it.id == created.id } + created,
            )
            state.copy(categories = next)
        }
        pushToast("Category created.")
        scheduleOrSync(userId)
        return created
    }

    suspend fun renameCategory(categoryId: String, name: String) {
        val userId = _uiState.value.userId
            ?: throw IllegalStateException("Please sign in again.")
        val updated = localStore.renameCategoryLocal(userId, categoryId, name)
        _uiState.update { state ->
            val next = SupabaseVaultRepository.sortCategories(
                state.categories.map { if (it.id == categoryId) updated else it },
            )
            state.copy(categories = next)
        }
        pushToast("Category renamed.")
        scheduleOrSync(userId)
    }

    suspend fun deleteCategory(categoryId: String) {
        val userId = _uiState.value.userId
            ?: throw IllegalStateException("Please sign in again.")
        localStore.deleteCategoryLocal(userId, categoryId)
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
        scheduleOrSync(userId)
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
