package me.mytkyaw.markit.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import me.mytkyaw.markit.model.Bookmark
import me.mytkyaw.markit.model.BookmarkInput
import me.mytkyaw.markit.model.BookmarkUpsertPayload
import me.mytkyaw.markit.model.Category
import me.mytkyaw.markit.model.CategoryRenamePayload
import me.mytkyaw.markit.model.CategoryUpsertPayload
import me.mytkyaw.markit.model.PendingEntityType
import me.mytkyaw.markit.model.PendingFavoritePayload
import me.mytkyaw.markit.model.PendingOp
import me.mytkyaw.markit.model.PendingOpType
import java.time.Instant

class LocalVaultStore(context: Context) {
    private val dbHelper = VaultDatabaseHelper(context.applicationContext)
    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
        explicitNulls = true
    }

    suspend fun getLastUserId(): String? = withContext(Dispatchers.IO) {
        readMeta(KEY_LAST_USER_ID)
    }

    suspend fun setLastUserId(userId: String?) = withContext(Dispatchers.IO) {
        val db = dbHelper.writableDatabase
        if (userId.isNullOrBlank()) {
            db.delete(TABLE_META, "key = ?", arrayOf(KEY_LAST_USER_ID))
        } else {
            writeMeta(db, KEY_LAST_USER_ID, userId)
        }
    }

    suspend fun hasSyncedBefore(userId: String): Boolean = withContext(Dispatchers.IO) {
        readMeta(lastSyncedKey(userId)) != null
    }

    suspend fun loadSnapshot(userId: String): LibrarySnapshot = withContext(Dispatchers.IO) {
        readSnapshot(dbHelper.readableDatabase, userId)
    }

    suspend fun getPendingOps(userId: String): List<PendingOp> = withContext(Dispatchers.IO) {
        val db = dbHelper.readableDatabase
        val ops = mutableListOf<PendingOp>()
        db.query(
            TABLE_PENDING_OPS,
            arrayOf("seq", "user_id", "entity_type", "entity_id", "op_type", "payload_json", "created_at_ms"),
            "user_id = ?",
            arrayOf(userId),
            null,
            null,
            "seq ASC",
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val entityType = runCatching { PendingEntityType.valueOf(cursor.getString(2)) }.getOrNull()
                    ?: continue
                val opType = runCatching { PendingOpType.valueOf(cursor.getString(4)) }.getOrNull()
                    ?: continue
                ops.add(
                    PendingOp(
                        seq = cursor.getLong(0),
                        userId = cursor.getString(1),
                        entityType = entityType,
                        entityId = cursor.getString(3),
                        opType = opType,
                        payloadJson = cursor.getString(5),
                        createdAtMs = cursor.getLong(6),
                    ),
                )
            }
        }
        ops
    }

    suspend fun deletePendingOp(seq: Long) = withContext(Dispatchers.IO) {
        dbHelper.writableDatabase.delete(TABLE_PENDING_OPS, "seq = ?", arrayOf(seq.toString()))
    }

    suspend fun categoryExistsLocally(userId: String, categoryId: String): Boolean =
        withContext(Dispatchers.IO) {
            dbHelper.readableDatabase.rawQuery(
                "SELECT 1 FROM $TABLE_CATEGORIES WHERE id = ? AND user_id = ? LIMIT 1",
                arrayOf(categoryId, userId),
            ).use { cursor -> cursor.moveToFirst() }
        }

    suspend fun createBookmarkLocal(
        userId: String,
        id: String,
        input: BookmarkInput,
    ): Bookmark = withContext(Dispatchers.IO) {
        val now = Instant.now().toString()
        val bookmark = Bookmark(
            id = id,
            user_id = userId,
            category_id = input.category_id,
            url = input.url,
            domain = input.domain,
            title = input.title,
            note = input.note,
            tags = input.tags,
            is_favorite = input.is_favorite,
            created_at = now,
            updated_at = now,
        )
        val payload = BookmarkUpsertPayload(
            id = bookmark.id,
            user_id = bookmark.user_id,
            category_id = bookmark.category_id,
            url = bookmark.url,
            domain = bookmark.domain,
            title = bookmark.title,
            note = bookmark.note,
            tags = bookmark.tags,
            is_favorite = bookmark.is_favorite,
        )
        inTransaction { db ->
            upsertBookmarkRow(db, bookmark)
            enqueueOp(
                db = db,
                userId = userId,
                entityType = PendingEntityType.BOOKMARK,
                entityId = bookmark.id,
                opType = PendingOpType.CREATE,
                payloadJson = json.encodeToString(payload),
            )
            writeMeta(db, KEY_LAST_USER_ID, userId)
        }
        bookmark
    }

    suspend fun updateBookmarkLocal(
        userId: String,
        id: String,
        input: BookmarkInput,
    ): Bookmark = withContext(Dispatchers.IO) {
        val now = Instant.now().toString()
        lateinit var updated: Bookmark
        inTransaction { db ->
            val existing = readBookmarkById(db, userId, id)
            updated = Bookmark(
                id = id,
                user_id = userId,
                category_id = input.category_id,
                url = input.url,
                domain = input.domain,
                title = input.title,
                note = input.note,
                tags = input.tags,
                is_favorite = input.is_favorite,
                created_at = existing?.created_at ?: now,
                updated_at = now,
            )
            upsertBookmarkRow(db, updated)

            val hasPendingCreate = hasPendingOp(db, userId, PendingEntityType.BOOKMARK, id, PendingOpType.CREATE)
            val payload = BookmarkUpsertPayload(
                id = updated.id,
                user_id = updated.user_id,
                category_id = updated.category_id,
                url = updated.url,
                domain = updated.domain,
                title = updated.title,
                note = updated.note,
                tags = updated.tags,
                is_favorite = updated.is_favorite,
            )
            val payloadJson = json.encodeToString(payload)
            if (hasPendingCreate) {
                db.delete(
                    TABLE_PENDING_OPS,
                    "user_id = ? AND entity_type = ? AND entity_id = ? AND op_type IN (?, ?)",
                    arrayOf(
                        userId,
                        PendingEntityType.BOOKMARK.name,
                        id,
                        PendingOpType.UPDATE.name,
                        PendingOpType.FAVORITE.name,
                    ),
                )
                updatePendingCreatePayload(db, userId, PendingEntityType.BOOKMARK, id, payloadJson)
            } else {
                db.delete(
                    TABLE_PENDING_OPS,
                    "user_id = ? AND entity_type = ? AND entity_id = ? AND op_type IN (?, ?)",
                    arrayOf(
                        userId,
                        PendingEntityType.BOOKMARK.name,
                        id,
                        PendingOpType.UPDATE.name,
                        PendingOpType.FAVORITE.name,
                    ),
                )
                enqueueOp(db, userId, PendingEntityType.BOOKMARK, id, PendingOpType.UPDATE, payloadJson)
            }
        }
        updated
    }

    suspend fun setBookmarkFavoriteLocal(
        userId: String,
        id: String,
        isFavorite: Boolean,
    ): Bookmark? = withContext(Dispatchers.IO) {
        val now = Instant.now().toString()
        var updated: Bookmark? = null
        inTransaction { db ->
            val existing = readBookmarkById(db, userId, id) ?: return@inTransaction
            val next = existing.copy(is_favorite = isFavorite, updated_at = now)
            upsertBookmarkRow(db, next)
            updated = next

            val hasPendingCreate = hasPendingOp(db, userId, PendingEntityType.BOOKMARK, id, PendingOpType.CREATE)
            if (hasPendingCreate) {
                val payload = BookmarkUpsertPayload(
                    id = next.id,
                    user_id = next.user_id,
                    category_id = next.category_id,
                    url = next.url,
                    domain = next.domain,
                    title = next.title,
                    note = next.note,
                    tags = next.tags,
                    is_favorite = next.is_favorite,
                )
                updatePendingCreatePayload(
                    db,
                    userId,
                    PendingEntityType.BOOKMARK,
                    id,
                    json.encodeToString(payload),
                )
            } else {
                db.delete(
                    TABLE_PENDING_OPS,
                    "user_id = ? AND entity_type = ? AND entity_id = ? AND op_type = ?",
                    arrayOf(
                        userId,
                        PendingEntityType.BOOKMARK.name,
                        id,
                        PendingOpType.FAVORITE.name,
                    ),
                )
                enqueueOp(
                    db = db,
                    userId = userId,
                    entityType = PendingEntityType.BOOKMARK,
                    entityId = id,
                    opType = PendingOpType.FAVORITE,
                    payloadJson = json.encodeToString(PendingFavoritePayload(is_favorite = isFavorite)),
                )
            }
        }
        updated
    }

    suspend fun deleteBookmarkLocal(userId: String, id: String) = withContext(Dispatchers.IO) {
        inTransaction { db ->
            val hasPendingCreate = hasPendingOp(db, userId, PendingEntityType.BOOKMARK, id, PendingOpType.CREATE)
            db.delete(TABLE_BOOKMARKS, "id = ? AND user_id = ?", arrayOf(id, userId))
            db.delete(
                TABLE_PENDING_OPS,
                "user_id = ? AND entity_type = ? AND entity_id = ?",
                arrayOf(userId, PendingEntityType.BOOKMARK.name, id),
            )
            if (!hasPendingCreate) {
                enqueueOp(db, userId, PendingEntityType.BOOKMARK, id, PendingOpType.DELETE, "{}")
            }
        }
    }

    suspend fun createCategoryLocal(
        userId: String,
        id: String,
        rawName: String,
    ): Category = withContext(Dispatchers.IO) {
        val cleanName = rawName.trim().take(40)
        require(cleanName.isNotEmpty()) { "Category name cannot be empty." }
        val now = Instant.now().toString()
        val category = Category(
            id = id,
            user_id = userId,
            name = cleanName,
            created_at = now,
            updated_at = now,
        )
        inTransaction { db ->
            if (categoryNameExists(db, userId, cleanName, excludeId = null)) {
                throw IllegalArgumentException("A category with this name already exists.")
            }
            upsertCategoryRow(db, category)
            enqueueOp(
                db = db,
                userId = userId,
                entityType = PendingEntityType.CATEGORY,
                entityId = category.id,
                opType = PendingOpType.CREATE,
                payloadJson = json.encodeToString(
                    CategoryUpsertPayload(id = category.id, user_id = userId, name = cleanName),
                ),
            )
            writeMeta(db, KEY_LAST_USER_ID, userId)
        }
        category
    }

    suspend fun renameCategoryLocal(
        userId: String,
        categoryId: String,
        rawName: String,
    ): Category = withContext(Dispatchers.IO) {
        val cleanName = rawName.trim().take(40)
        require(cleanName.isNotEmpty()) { "Category name cannot be empty." }
        val now = Instant.now().toString()
        lateinit var updated: Category
        inTransaction { db ->
            if (categoryNameExists(db, userId, cleanName, excludeId = categoryId)) {
                throw IllegalArgumentException("A category with this name already exists.")
            }
            val existing = readCategoryById(db, userId, categoryId)
            updated = Category(
                id = categoryId,
                user_id = userId,
                name = cleanName,
                created_at = existing?.created_at ?: now,
                updated_at = now,
            )
            upsertCategoryRow(db, updated)

            val hasPendingCreate = hasPendingOp(db, userId, PendingEntityType.CATEGORY, categoryId, PendingOpType.CREATE)
            if (hasPendingCreate) {
                updatePendingCreatePayload(
                    db,
                    userId,
                    PendingEntityType.CATEGORY,
                    categoryId,
                    json.encodeToString(CategoryUpsertPayload(id = categoryId, user_id = userId, name = cleanName)),
                )
            } else {
                db.delete(
                    TABLE_PENDING_OPS,
                    "user_id = ? AND entity_type = ? AND entity_id = ? AND op_type = ?",
                    arrayOf(userId, PendingEntityType.CATEGORY.name, categoryId, PendingOpType.UPDATE.name),
                )
                enqueueOp(
                    db = db,
                    userId = userId,
                    entityType = PendingEntityType.CATEGORY,
                    entityId = categoryId,
                    opType = PendingOpType.UPDATE,
                    payloadJson = json.encodeToString(CategoryRenamePayload(name = cleanName)),
                )
            }
        }
        updated
    }

    suspend fun deleteCategoryLocal(userId: String, categoryId: String) = withContext(Dispatchers.IO) {
        inTransaction { db ->
            val hasPendingCreate = hasPendingOp(db, userId, PendingEntityType.CATEGORY, categoryId, PendingOpType.CREATE)
            db.delete(TABLE_CATEGORIES, "id = ? AND user_id = ?", arrayOf(categoryId, userId))

            val clearCategoryValues = ContentValues().apply {
                putNull("category_id")
            }
            db.update(
                TABLE_BOOKMARKS,
                clearCategoryValues,
                "user_id = ? AND category_id = ?",
                arrayOf(userId, categoryId),
            )

            db.delete(
                TABLE_PENDING_OPS,
                "user_id = ? AND entity_type = ? AND entity_id = ?",
                arrayOf(userId, PendingEntityType.CATEGORY.name, categoryId),
            )
            if (!hasPendingCreate) {
                enqueueOp(db, userId, PendingEntityType.CATEGORY, categoryId, PendingOpType.DELETE, "{}")
            }
        }
    }

    /**
     * Remaps a locally created category UUID to an existing server category UUID when a
     * case-insensitive name collision happens during offline sync.
     */
    suspend fun remapCategoryId(
        userId: String,
        oldId: String,
        serverCategory: Category,
    ) = withContext(Dispatchers.IO) {
        if (oldId == serverCategory.id) return@withContext
        inTransaction { db ->
            db.delete(TABLE_CATEGORIES, "id = ? AND user_id = ?", arrayOf(oldId, userId))
            upsertCategoryRow(db, serverCategory)

            val remapValues = ContentValues().apply {
                put("category_id", serverCategory.id)
            }
            db.update(
                TABLE_BOOKMARKS,
                remapValues,
                "user_id = ? AND category_id = ?",
                arrayOf(userId, oldId),
            )

            val bookmarkOps = mutableListOf<Pair<Long, BookmarkUpsertPayload>>()
            db.query(
                TABLE_PENDING_OPS,
                arrayOf("seq", "payload_json"),
                "user_id = ? AND entity_type = ? AND op_type IN (?, ?)",
                arrayOf(userId, PendingEntityType.BOOKMARK.name, PendingOpType.CREATE.name, PendingOpType.UPDATE.name),
                null,
                null,
                "seq ASC",
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val seq = cursor.getLong(0)
                    val payload = runCatching {
                        json.decodeFromString<BookmarkUpsertPayload>(cursor.getString(1))
                    }.getOrNull() ?: continue
                    if (payload.category_id == oldId) {
                        bookmarkOps.add(seq to payload.copy(category_id = serverCategory.id))
                    }
                }
            }
            bookmarkOps.forEach { (seq, updatedPayload) ->
                val cv = ContentValues().apply {
                    put("payload_json", json.encodeToString(updatedPayload))
                }
                db.update(TABLE_PENDING_OPS, cv, "seq = ?", arrayOf(seq.toString()))
            }
        }
    }

    /**
     * Merges an authoritative server snapshot into SQLite while preserving any local rows
     * that still have pending queued operations (so in-flight edits or deletes never flicker).
     */
    suspend fun mergeServerSnapshot(
        userId: String,
        serverSnapshot: LibrarySnapshot,
    ): LibrarySnapshot = withContext(Dispatchers.IO) {
        lateinit var merged: LibrarySnapshot
        inTransaction { db ->
            val pendingCategoryIds = mutableSetOf<String>()
            val pendingDeletedCategoryIds = mutableSetOf<String>()
            val pendingBookmarkIds = mutableSetOf<String>()
            val pendingDeletedBookmarkIds = mutableSetOf<String>()

            db.query(
                TABLE_PENDING_OPS,
                arrayOf("entity_type", "entity_id", "op_type"),
                "user_id = ?",
                arrayOf(userId),
                null,
                null,
                null,
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val entityType = cursor.getString(0)
                    val entityId = cursor.getString(1)
                    val opType = cursor.getString(2)
                    if (entityType == PendingEntityType.CATEGORY.name) {
                        pendingCategoryIds.add(entityId)
                        if (opType == PendingOpType.DELETE.name) {
                            pendingDeletedCategoryIds.add(entityId)
                        }
                    } else if (entityType == PendingEntityType.BOOKMARK.name) {
                        pendingBookmarkIds.add(entityId)
                        if (opType == PendingOpType.DELETE.name) {
                            pendingDeletedBookmarkIds.add(entityId)
                        }
                    }
                }
            }

            val existingCategoriesById = readCategories(db, userId).associateBy { it.id }
            val existingBookmarksById = readBookmarks(db, userId).associateBy { it.id }

            db.delete(TABLE_CATEGORIES, "user_id = ?", arrayOf(userId))
            db.delete(TABLE_BOOKMARKS, "user_id = ?", arrayOf(userId))

            val finalCategories = mutableMapOf<String, Category>()
            serverSnapshot.categories.forEach { cat ->
                if (cat.id !in pendingDeletedCategoryIds) {
                    val chosen = if (cat.id in pendingCategoryIds) {
                        existingCategoriesById[cat.id] ?: cat
                    } else {
                        cat
                    }
                    finalCategories[chosen.id] = chosen
                }
            }
            pendingCategoryIds.forEach { pendingId ->
                if (pendingId !in pendingDeletedCategoryIds && pendingId !in finalCategories) {
                    existingCategoriesById[pendingId]?.let { finalCategories[it.id] = it }
                }
            }
            finalCategories.values.forEach { upsertCategoryRow(db, it) }

            val finalBookmarks = mutableMapOf<String, Bookmark>()
            serverSnapshot.bookmarks.forEach { bm ->
                if (bm.id !in pendingDeletedBookmarkIds) {
                    val chosen = if (bm.id in pendingBookmarkIds) {
                        existingBookmarksById[bm.id] ?: bm
                    } else {
                        bm
                    }
                    finalBookmarks[chosen.id] = chosen
                }
            }
            pendingBookmarkIds.forEach { pendingId ->
                if (pendingId !in pendingDeletedBookmarkIds && pendingId !in finalBookmarks) {
                    existingBookmarksById[pendingId]?.let { finalBookmarks[it.id] = it }
                }
            }
            finalBookmarks.values.forEach { upsertBookmarkRow(db, it) }

            writeMeta(db, KEY_LAST_USER_ID, userId)
            writeMeta(db, lastSyncedKey(userId), Instant.now().toString())

            merged = LibrarySnapshot(
                categories = SupabaseVaultRepository.sortCategories(finalCategories.values.toList()),
                bookmarks = SupabaseVaultRepository.sortBookmarks(finalBookmarks.values.toList()),
            )
        }
        merged
    }

    suspend fun clearUserData(userId: String) = withContext(Dispatchers.IO) {
        inTransaction { db ->
            db.delete(TABLE_BOOKMARKS, "user_id = ?", arrayOf(userId))
            db.delete(TABLE_CATEGORIES, "user_id = ?", arrayOf(userId))
            db.delete(TABLE_PENDING_OPS, "user_id = ?", arrayOf(userId))
            db.delete(TABLE_META, "key = ?", arrayOf(lastSyncedKey(userId)))
            if (readMetaFromDb(db, KEY_LAST_USER_ID) == userId) {
                db.delete(TABLE_META, "key = ?", arrayOf(KEY_LAST_USER_ID))
            }
        }
    }

    suspend fun clearAll() = withContext(Dispatchers.IO) {
        inTransaction { db ->
            db.delete(TABLE_BOOKMARKS, null, null)
            db.delete(TABLE_CATEGORIES, null, null)
            db.delete(TABLE_PENDING_OPS, null, null)
            db.delete(TABLE_META, null, null)
        }
    }

    private fun inTransaction(block: (SQLiteDatabase) -> Unit) {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            block(db)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private fun readSnapshot(db: SQLiteDatabase, userId: String): LibrarySnapshot {
        return LibrarySnapshot(
            categories = SupabaseVaultRepository.sortCategories(readCategories(db, userId)),
            bookmarks = SupabaseVaultRepository.sortBookmarks(readBookmarks(db, userId)),
        )
    }

    private fun readCategories(db: SQLiteDatabase, userId: String): List<Category> {
        val result = mutableListOf<Category>()
        db.query(
            TABLE_CATEGORIES,
            arrayOf("id", "user_id", "name", "created_at", "updated_at"),
            "user_id = ?",
            arrayOf(userId),
            null,
            null,
            null,
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result.add(
                    Category(
                        id = cursor.getString(0),
                        user_id = cursor.getString(1),
                        name = cursor.getString(2),
                        created_at = cursor.getString(3),
                        updated_at = cursor.getString(4),
                    ),
                )
            }
        }
        return result
    }

    private fun readBookmarks(db: SQLiteDatabase, userId: String): List<Bookmark> {
        val result = mutableListOf<Bookmark>()
        db.query(
            TABLE_BOOKMARKS,
            arrayOf("id", "user_id", "category_id", "url", "domain", "title", "note", "tags_json", "is_favorite", "created_at", "updated_at"),
            "user_id = ?",
            arrayOf(userId),
            null,
            null,
            null,
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val tags = runCatching {
                    json.decodeFromString<List<String>>(cursor.getString(7))
                }.getOrDefault(emptyList())
                result.add(
                    Bookmark(
                        id = cursor.getString(0),
                        user_id = cursor.getString(1),
                        category_id = if (cursor.isNull(2)) null else cursor.getString(2),
                        url = cursor.getString(3),
                        domain = cursor.getString(4),
                        title = cursor.getString(5),
                        note = cursor.getString(6),
                        tags = tags,
                        is_favorite = cursor.getInt(8) != 0,
                        created_at = cursor.getString(9),
                        updated_at = cursor.getString(10),
                    ),
                )
            }
        }
        return result
    }

    private fun readBookmarkById(db: SQLiteDatabase, userId: String, id: String): Bookmark? {
        db.query(
            TABLE_BOOKMARKS,
            arrayOf("id", "user_id", "category_id", "url", "domain", "title", "note", "tags_json", "is_favorite", "created_at", "updated_at"),
            "id = ? AND user_id = ?",
            arrayOf(id, userId),
            null,
            null,
            null,
        ).use { cursor ->
            if (!cursor.moveToFirst()) return null
            val tags = runCatching {
                json.decodeFromString<List<String>>(cursor.getString(7))
            }.getOrDefault(emptyList())
            return Bookmark(
                id = cursor.getString(0),
                user_id = cursor.getString(1),
                category_id = if (cursor.isNull(2)) null else cursor.getString(2),
                url = cursor.getString(3),
                domain = cursor.getString(4),
                title = cursor.getString(5),
                note = cursor.getString(6),
                tags = tags,
                is_favorite = cursor.getInt(8) != 0,
                created_at = cursor.getString(9),
                updated_at = cursor.getString(10),
            )
        }
    }

    private fun readCategoryById(db: SQLiteDatabase, userId: String, id: String): Category? {
        db.query(
            TABLE_CATEGORIES,
            arrayOf("id", "user_id", "name", "created_at", "updated_at"),
            "id = ? AND user_id = ?",
            arrayOf(id, userId),
            null,
            null,
            null,
        ).use { cursor ->
            if (!cursor.moveToFirst()) return null
            return Category(
                id = cursor.getString(0),
                user_id = cursor.getString(1),
                name = cursor.getString(2),
                created_at = cursor.getString(3),
                updated_at = cursor.getString(4),
            )
        }
    }

    private fun categoryNameExists(
        db: SQLiteDatabase,
        userId: String,
        name: String,
        excludeId: String?,
    ): Boolean {
        val sql = if (excludeId == null) {
            "SELECT 1 FROM $TABLE_CATEGORIES WHERE user_id = ? AND LOWER(name) = LOWER(?) LIMIT 1"
        } else {
            "SELECT 1 FROM $TABLE_CATEGORIES WHERE user_id = ? AND LOWER(name) = LOWER(?) AND id != ? LIMIT 1"
        }
        val args = if (excludeId == null) {
            arrayOf(userId, name)
        } else {
            arrayOf(userId, name, excludeId)
        }
        return db.rawQuery(sql, args).use { it.moveToFirst() }
    }

    private fun upsertCategoryRow(db: SQLiteDatabase, category: Category) {
        val cv = ContentValues().apply {
            put("id", category.id)
            put("user_id", category.user_id)
            put("name", category.name)
            put("created_at", category.created_at)
            put("updated_at", category.updated_at)
        }
        db.insertWithOnConflict(TABLE_CATEGORIES, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    private fun upsertBookmarkRow(db: SQLiteDatabase, bookmark: Bookmark) {
        val cv = ContentValues().apply {
            put("id", bookmark.id)
            put("user_id", bookmark.user_id)
            if (bookmark.category_id != null) {
                put("category_id", bookmark.category_id)
            } else {
                putNull("category_id")
            }
            put("url", bookmark.url)
            put("domain", bookmark.domain)
            put("title", bookmark.title)
            put("note", bookmark.note)
            put("tags_json", json.encodeToString(bookmark.tags))
            put("is_favorite", if (bookmark.is_favorite) 1 else 0)
            put("created_at", bookmark.created_at)
            put("updated_at", bookmark.updated_at)
        }
        db.insertWithOnConflict(TABLE_BOOKMARKS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    private fun enqueueOp(
        db: SQLiteDatabase,
        userId: String,
        entityType: PendingEntityType,
        entityId: String,
        opType: PendingOpType,
        payloadJson: String,
    ) {
        val cv = ContentValues().apply {
            put("user_id", userId)
            put("entity_type", entityType.name)
            put("entity_id", entityId)
            put("op_type", opType.name)
            put("payload_json", payloadJson)
            put("created_at_ms", System.currentTimeMillis())
        }
        db.insert(TABLE_PENDING_OPS, null, cv)
    }

    private fun hasPendingOp(
        db: SQLiteDatabase,
        userId: String,
        entityType: PendingEntityType,
        entityId: String,
        opType: PendingOpType,
    ): Boolean {
        return db.rawQuery(
            "SELECT 1 FROM $TABLE_PENDING_OPS WHERE user_id = ? AND entity_type = ? AND entity_id = ? AND op_type = ? LIMIT 1",
            arrayOf(userId, entityType.name, entityId, opType.name),
        ).use { it.moveToFirst() }
    }

    private fun updatePendingCreatePayload(
        db: SQLiteDatabase,
        userId: String,
        entityType: PendingEntityType,
        entityId: String,
        payloadJson: String,
    ) {
        val cv = ContentValues().apply {
            put("payload_json", payloadJson)
        }
        db.update(
            TABLE_PENDING_OPS,
            cv,
            "user_id = ? AND entity_type = ? AND entity_id = ? AND op_type = ?",
            arrayOf(userId, entityType.name, entityId, PendingOpType.CREATE.name),
        )
    }

    private fun readMeta(key: String): String? = readMetaFromDb(dbHelper.readableDatabase, key)

    private fun readMetaFromDb(db: SQLiteDatabase, key: String): String? {
        return db.query(
            TABLE_META,
            arrayOf("value"),
            "key = ?",
            arrayOf(key),
            null,
            null,
            null,
        ).use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }

    private fun writeMeta(db: SQLiteDatabase, key: String, value: String) {
        val cv = ContentValues().apply {
            put("key", key)
            put("value", value)
        }
        db.insertWithOnConflict(TABLE_META, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    private fun lastSyncedKey(userId: String): String = "last_synced_at_$userId"

    private class VaultDatabaseHelper(context: Context) :
        SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {
        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE $TABLE_CATEGORIES (
                    id TEXT PRIMARY KEY NOT NULL,
                    user_id TEXT NOT NULL,
                    name TEXT NOT NULL,
                    created_at TEXT NOT NULL,
                    updated_at TEXT NOT NULL
                )
                """.trimIndent(),
            )
            db.execSQL("CREATE INDEX idx_categories_user_id ON $TABLE_CATEGORIES (user_id)")

            db.execSQL(
                """
                CREATE TABLE $TABLE_BOOKMARKS (
                    id TEXT PRIMARY KEY NOT NULL,
                    user_id TEXT NOT NULL,
                    category_id TEXT,
                    url TEXT NOT NULL,
                    domain TEXT NOT NULL,
                    title TEXT NOT NULL,
                    note TEXT NOT NULL,
                    tags_json TEXT NOT NULL,
                    is_favorite INTEGER NOT NULL,
                    created_at TEXT NOT NULL,
                    updated_at TEXT NOT NULL
                )
                """.trimIndent(),
            )
            db.execSQL("CREATE INDEX idx_bookmarks_user_id ON $TABLE_BOOKMARKS (user_id)")

            db.execSQL(
                """
                CREATE TABLE $TABLE_PENDING_OPS (
                    seq INTEGER PRIMARY KEY AUTOINCREMENT,
                    user_id TEXT NOT NULL,
                    entity_type TEXT NOT NULL,
                    entity_id TEXT NOT NULL,
                    op_type TEXT NOT NULL,
                    payload_json TEXT NOT NULL,
                    created_at_ms INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            db.execSQL("CREATE INDEX idx_pending_ops_user_seq ON $TABLE_PENDING_OPS (user_id, seq)")

            db.execSQL(
                """
                CREATE TABLE $TABLE_META (
                    key TEXT PRIMARY KEY NOT NULL,
                    value TEXT NOT NULL
                )
                """.trimIndent(),
            )
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
            // Initial schema v1
        }
    }

    private companion object {
        const val DB_NAME = "markit_offline_vault.db"
        const val DB_VERSION = 1
        const val TABLE_CATEGORIES = "categories"
        const val TABLE_BOOKMARKS = "bookmarks"
        const val TABLE_PENDING_OPS = "pending_ops"
        const val TABLE_META = "meta"
        const val KEY_LAST_USER_ID = "last_user_id"
    }
}
