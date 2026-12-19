package me.mytkyaw.markit.model

import kotlinx.serialization.Serializable

@Serializable
data class Category(
    val id: String,
    val user_id: String,
    val name: String,
    val created_at: String,
    val updated_at: String,
)

@Serializable
data class Bookmark(
    val id: String,
    val user_id: String,
    val category_id: String? = null,
    val url: String,
    val domain: String,
    val title: String,
    val note: String = "",
    val tags: List<String> = emptyList(),
    val is_favorite: Boolean = false,
    val created_at: String,
    val updated_at: String,
)

data class BookmarkInput(
    val url: String,
    val domain: String,
    val title: String,
    val note: String,
    val category_id: String?,
    val tags: List<String> = emptyList(),
    val is_favorite: Boolean,
)

@Serializable
data class CategoryInsertPayload(
    val user_id: String,
    val name: String,
)

@Serializable
data class CategoryRenamePayload(
    val name: String,
)

@Serializable
data class BookmarkInsertPayload(
    val user_id: String,
    val category_id: String?,
    val url: String,
    val domain: String,
    val title: String,
    val note: String,
    val tags: List<String>,
    val is_favorite: Boolean,
)

@Serializable
data class BookmarkUpdatePayload(
    val category_id: String?,
    val url: String,
    val domain: String,
    val title: String,
    val note: String,
    val tags: List<String>,
    val is_favorite: Boolean,
)

@Serializable
data class FavoriteTogglePayload(
    val is_favorite: Boolean,
)

@Serializable
data class CategoryUpsertPayload(
    val id: String,
    val user_id: String,
    val name: String,
)

@Serializable
data class BookmarkUpsertPayload(
    val id: String,
    val user_id: String,
    val category_id: String?,
    val url: String,
    val domain: String,
    val title: String,
    val note: String,
    val tags: List<String>,
    val is_favorite: Boolean,
)

@Serializable
data class PendingFavoritePayload(
    val is_favorite: Boolean,
)

enum class PendingEntityType {
    CATEGORY,
    BOOKMARK,
}

enum class PendingOpType {
    CREATE,
    UPDATE,
    FAVORITE,
    DELETE,
}

data class PendingOp(
    val seq: Long,
    val userId: String,
    val entityType: PendingEntityType,
    val entityId: String,
    val opType: PendingOpType,
    val payloadJson: String,
    val createdAtMs: Long,
)

enum class ScopeFilter {
    ALL,
    FAVORITES,
    UNCATEGORIZED,
}

enum class ToastTone {
    SUCCESS,
    ERROR,
}

data class ToastMessage(
    val id: String,
    val text: String,
    val tone: ToastTone = ToastTone.SUCCESS,
)

data class ReleaseUpdateInfo(
    val versionName: String,
    val releaseTitle: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val htmlUrl: String,
    val apkSizeBytes: Long,
)
