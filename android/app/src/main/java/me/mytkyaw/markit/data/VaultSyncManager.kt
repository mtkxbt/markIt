package me.mytkyaw.markit.data

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import me.mytkyaw.markit.model.BookmarkInput
import me.mytkyaw.markit.model.BookmarkUpsertPayload
import me.mytkyaw.markit.model.CategoryRenamePayload
import me.mytkyaw.markit.model.CategoryUpsertPayload
import me.mytkyaw.markit.model.PendingEntityType
import me.mytkyaw.markit.model.PendingFavoritePayload
import me.mytkyaw.markit.model.PendingOp
import me.mytkyaw.markit.model.PendingOpType
import java.io.IOException
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

sealed interface SyncOutcome {
    data class Success(val snapshot: LibrarySnapshot) : SyncOutcome
    data object SchemaMissing : SyncOutcome
    data class RetryLater(val message: String) : SyncOutcome
    data class Error(val message: String) : SyncOutcome
}

sealed interface VaultSyncEvent {
    data class DataUpdated(val userId: String, val snapshot: LibrarySnapshot) : VaultSyncEvent
    data class OpFailed(val userId: String, val message: String) : VaultSyncEvent
}

class VaultSyncManager private constructor(context: Context) {
    private val appContext = context.applicationContext
    val repository = SupabaseVaultRepository(appContext)
    val localStore = LocalVaultStore(appContext)

    private val syncMutex = Mutex()
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = true
    }

    private val _syncEvents = MutableSharedFlow<VaultSyncEvent>(extraBufferCapacity = 16)
    val syncEvents: SharedFlow<VaultSyncEvent> = _syncEvents.asSharedFlow()

    suspend fun syncNow(userId: String): SyncOutcome = syncMutex.withLock {
        if (!repository.isConfigured) {
            return@withLock SyncOutcome.Error("Supabase environment variables are not configured.")
        }

        val categoryIdMap = mutableMapOf<String, String>()
        val pendingOps = localStore.getPendingOps(userId)

        for (op in pendingOps) {
            try {
                pushSingleOp(userId, op, categoryIdMap)
                localStore.deletePendingOp(op.seq)
            } catch (ce: CancellationException) {
                throw ce
            } catch (err: Exception) {
                if (SupabaseVaultRepository.isSchemaMissingError(err)) {
                    return@withLock SyncOutcome.SchemaMissing
                }
                if (isTransientError(err)) {
                    return@withLock SyncOutcome.RetryLater(
                        SupabaseVaultRepository.formatSupabaseError(err, "Offline — changes will sync when back online."),
                    )
                }
                // Drop permanent failures so a single invalid queued change does not block the rest of the queue.
                localStore.deletePendingOp(op.seq)
                _syncEvents.tryEmit(
                    VaultSyncEvent.OpFailed(
                        userId = userId,
                        message = SupabaseVaultRepository.formatSupabaseError(err, "Could not sync a change."),
                    ),
                )
            }
        }

        try {
            val serverSnapshot = repository.fetchLibraryData(userId)
            val merged = localStore.mergeServerSnapshot(userId, serverSnapshot)
            _syncEvents.tryEmit(VaultSyncEvent.DataUpdated(userId, merged))
            SyncOutcome.Success(merged)
        } catch (ce: CancellationException) {
            throw ce
        } catch (err: Exception) {
            if (SupabaseVaultRepository.isSchemaMissingError(err)) {
                SyncOutcome.SchemaMissing
            } else if (isTransientError(err)) {
                SyncOutcome.RetryLater(
                    SupabaseVaultRepository.formatSupabaseError(err, "Offline — showing saved bookmarks."),
                )
            } else {
                SyncOutcome.Error(
                    SupabaseVaultRepository.formatSupabaseError(err, "Unable to sync your bookmarks."),
                )
            }
        }
    }

    private suspend fun pushSingleOp(
        userId: String,
        op: PendingOp,
        categoryIdMap: MutableMap<String, String>,
    ) {
        when (op.entityType) {
            PendingEntityType.CATEGORY -> pushCategoryOp(userId, op, categoryIdMap)
            PendingEntityType.BOOKMARK -> pushBookmarkOp(userId, op, categoryIdMap)
        }
    }

    private suspend fun pushCategoryOp(
        userId: String,
        op: PendingOp,
        categoryIdMap: MutableMap<String, String>,
    ) {
        when (op.opType) {
            PendingOpType.CREATE -> {
                val payload = json.decodeFromString<CategoryUpsertPayload>(op.payloadJson)
                    .copy(user_id = userId)
                try {
                    repository.upsertCategory(payload)
                } catch (err: Exception) {
                    if (isDuplicateKeyError(err)) {
                        val existing = repository.findCategoryByNameIgnoreCase(userId, payload.name)
                        if (existing != null) {
                            categoryIdMap[payload.id] = existing.id
                            localStore.remapCategoryId(userId, payload.id, existing)
                            return
                        }
                    }
                    throw err
                }
            }

            PendingOpType.UPDATE -> {
                val targetId = categoryIdMap[op.entityId] ?: op.entityId
                val payload = json.decodeFromString<CategoryRenamePayload>(op.payloadJson)
                repository.renameCategoryOrNull(userId, targetId, payload.name)
            }

            PendingOpType.DELETE -> {
                val targetId = categoryIdMap[op.entityId] ?: op.entityId
                repository.deleteCategory(userId, targetId)
            }

            PendingOpType.FAVORITE -> Unit
        }
    }

    private suspend fun pushBookmarkOp(
        userId: String,
        op: PendingOp,
        categoryIdMap: MutableMap<String, String>,
    ) {
        when (op.opType) {
            PendingOpType.CREATE -> {
                val raw = json.decodeFromString<BookmarkUpsertPayload>(op.payloadJson)
                val resolvedCategoryId = resolveCategoryId(userId, raw.category_id, categoryIdMap)
                val payload = raw.copy(user_id = userId, category_id = resolvedCategoryId)
                try {
                    repository.upsertBookmark(payload)
                } catch (err: Exception) {
                    if (isForeignKeyError(err) && payload.category_id != null) {
                        repository.upsertBookmark(payload.copy(category_id = null))
                    } else {
                        throw err
                    }
                }
            }

            PendingOpType.UPDATE -> {
                val raw = json.decodeFromString<BookmarkUpsertPayload>(op.payloadJson)
                val resolvedCategoryId = resolveCategoryId(userId, raw.category_id, categoryIdMap)
                val input = BookmarkInput(
                    url = raw.url,
                    domain = raw.domain,
                    title = raw.title,
                    note = raw.note,
                    category_id = resolvedCategoryId,
                    tags = raw.tags,
                    is_favorite = raw.is_favorite,
                )
                try {
                    repository.updateBookmarkOrNull(userId, op.entityId, input)
                } catch (err: Exception) {
                    if (isForeignKeyError(err) && input.category_id != null) {
                        repository.updateBookmarkOrNull(userId, op.entityId, input.copy(category_id = null))
                    } else {
                        throw err
                    }
                }
            }

            PendingOpType.FAVORITE -> {
                val payload = json.decodeFromString<PendingFavoritePayload>(op.payloadJson)
                repository.setBookmarkFavoriteOrNull(userId, op.entityId, payload.is_favorite)
            }

            PendingOpType.DELETE -> {
                repository.deleteBookmark(userId, op.entityId)
            }
        }
    }

    private suspend fun resolveCategoryId(
        userId: String,
        rawCategoryId: String?,
        categoryIdMap: Map<String, String>,
    ): String? {
        if (rawCategoryId.isNullOrBlank()) return null
        val mapped = categoryIdMap[rawCategoryId] ?: rawCategoryId
        return if (localStore.categoryExistsLocally(userId, mapped)) mapped else null
    }

    companion object {
        @Volatile
        private var instance: VaultSyncManager? = null

        fun getInstance(context: Context): VaultSyncManager {
            return instance ?: synchronized(this) {
                instance ?: VaultSyncManager(context.applicationContext).also { instance = it }
            }
        }

        fun isTransientError(error: Throwable): Boolean {
            var current: Throwable? = error
            var depth = 0
            while (current != null && depth < 6) {
                if (
                    current is UnknownHostException ||
                    current is ConnectException ||
                    current is SocketTimeoutException ||
                    current is InterruptedIOException ||
                    current is IOException
                ) {
                    return true
                }
                val msg = current.message.orEmpty()
                if (
                    msg.contains("Unable to resolve host", ignoreCase = true) ||
                    msg.contains("Failed to connect", ignoreCase = true) ||
                    msg.contains("timeout", ignoreCase = true) ||
                    msg.contains("connection reset", ignoreCase = true) ||
                    msg.contains("Network is unreachable", ignoreCase = true) ||
                    msg.contains("HTTP 5", ignoreCase = true) ||
                    msg.contains("status 5", ignoreCase = true) ||
                    msg.contains("429") ||
                    msg.contains("408")
                ) {
                    return true
                }
                current = current.cause
                depth++
            }
            return false
        }

        private fun isDuplicateKeyError(error: Throwable): Boolean =
            containsCode(error, "23505") || containsText(error, "duplicate key")

        private fun isForeignKeyError(error: Throwable): Boolean =
            containsCode(error, "23503") || containsText(error, "foreign key")

        private fun containsCode(error: Throwable, code: String): Boolean =
            containsText(error, code)

        private fun containsText(error: Throwable, needle: String): Boolean {
            var current: Throwable? = error
            var depth = 0
            while (current != null && depth < 5) {
                if (current.message?.contains(needle, ignoreCase = true) == true) {
                    return true
                }
                current = current.cause
                depth++
            }
            return false
        }
    }
}
