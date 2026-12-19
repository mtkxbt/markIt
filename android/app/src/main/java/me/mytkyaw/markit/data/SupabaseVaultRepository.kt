package me.mytkyaw.markit.data

import android.content.Context
import android.content.Intent
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.FlowType
import io.github.jan.supabase.auth.SignOutScope
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.handleDeeplinks
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.query.filter.FilterOperator
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import io.github.jan.supabase.serializer.KotlinXSerializer
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.serialization.json.Json
import me.mytkyaw.markit.BuildConfig
import me.mytkyaw.markit.model.Bookmark
import me.mytkyaw.markit.model.BookmarkInput
import me.mytkyaw.markit.model.BookmarkUpdatePayload
import me.mytkyaw.markit.model.BookmarkUpsertPayload
import me.mytkyaw.markit.model.Category
import me.mytkyaw.markit.model.CategoryRenamePayload
import me.mytkyaw.markit.model.CategoryUpsertPayload
import me.mytkyaw.markit.model.FavoriteTogglePayload
import java.text.Collator
import java.time.Instant
import java.time.OffsetDateTime
import java.util.Locale

data class LibrarySnapshot(
    val categories: List<Category>,
    val bookmarks: List<Bookmark>,
)

class SupabaseVaultRepository(context: Context) {
    private val appContext = context.applicationContext

    val isConfigured: Boolean = run {
        val url = BuildConfig.SUPABASE_URL.trim()
        val key = BuildConfig.SUPABASE_PUBLISHABLE_KEY.trim()
        url.isNotEmpty() &&
            key.isNotEmpty() &&
            !url.contains("YOUR_PROJECT_REF", ignoreCase = true) &&
            !key.contains("YOUR_SUPABASE", ignoreCase = true)
    }

    private val sessionManager = KeystoreSessionManager(appContext)

    private val client: SupabaseClient? = if (isConfigured) {
        createSupabaseClient(
            supabaseUrl = BuildConfig.SUPABASE_URL.trim(),
            supabaseKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY.trim(),
        ) {
            httpEngine = OkHttp.create()
            defaultSerializer = KotlinXSerializer(
                Json {
                    ignoreUnknownKeys = true
                    isLenient = true
                    encodeDefaults = true
                    explicitNulls = true
                },
            )
            install(Auth) {
                scheme = "markit"
                host = "auth-callback"
                flowType = FlowType.PKCE
                sessionManager = this@SupabaseVaultRepository.sessionManager
            }
            install(Postgrest)
            install(Realtime)
        }
    } else {
        null
    }

    val hasStoredSession: Boolean
        get() = isConfigured && KeystoreSessionManager.hasStoredSession(appContext)

    val sessionStatusFlow: StateFlow<SessionStatus>?
        get() = client?.auth?.sessionStatus

    fun currentUserId(): String? = client?.auth?.currentUserOrNull()?.id

    suspend fun loadCachedSessionUserId(): String? {
        if (!isConfigured) return null
        return try {
            sessionManager.loadSession()?.user?.id
        } catch (_: Exception) {
            null
        }
    }

    fun handleDeepLink(intent: Intent?) {
        val supabase = client ?: return
        if (intent?.data == null) return
        try {
            supabase.handleDeeplinks(intent)
        } catch (_: Exception) {
            // Ignore malformed external intents cleanly
        }
    }

    suspend fun signIn(email: String, password: String) {
        val supabase = requireClient()
        try {
            supabase.auth.signInWith(Email) {
                this.email = email.trim()
                this.password = password
            }
        } catch (err: Exception) {
            val msg = err.message.orEmpty()
            if (msg.contains("invalid login credentials", ignoreCase = true)) {
                throw IllegalStateException("Invalid email or password.")
            }
            throw err
        }
    }

    /**
     * Returns true when an active session is immediately available, false if email confirmation is required.
     */
    suspend fun signUp(email: String, password: String): Boolean {
        val supabase = requireClient()
        try {
            val userInfo = supabase.auth.signUpWith(Email) {
                this.email = email.trim()
                this.password = password
            }
            if (userInfo != null && userInfo.identities?.isEmpty() == true) {
                throw IllegalStateException("Account already registered.")
            }
            return supabase.auth.currentSessionOrNull() != null
        } catch (err: Exception) {
            val msg = err.message.orEmpty()
            if (msg.contains("already registered", ignoreCase = true)) {
                throw IllegalStateException("Account already registered.")
            }
            throw err
        }
    }

    suspend fun resetPassword(email: String) {
        val supabase = requireClient()
        supabase.auth.resetPasswordForEmail(
            email = email.trim(),
            redirectUrl = "markit://auth-callback",
        )
    }

    suspend fun updatePassword(newPassword: String) {
        val supabase = requireClient()
        try {
            supabase.auth.updateUser {
                password = newPassword
            }
        } catch (err: Exception) {
            val msg = err.message.orEmpty()
            if (msg.contains("should be different from the old password", ignoreCase = true)) {
                throw IllegalStateException("New one should be different from old.")
            }
            throw err
        }
    }

    suspend fun signOut() {
        val supabase = client ?: return
        try {
            supabase.auth.signOut(SignOutScope.LOCAL)
        } catch (_: Exception) {
        }
        try {
            if (supabase.auth.currentSessionOrNull() == null) {
                supabase.realtime.disconnect()
            }
        } catch (_: Exception) {
        }
    }

    suspend fun fetchLibraryData(userId: String): LibrarySnapshot = coroutineScope {
        val supabase = requireClient()
        val categoriesDeferred = async {
            supabase.from("categories")
                .select {
                    filter { eq("user_id", userId) }
                    order("name", Order.ASCENDING)
                }
                .decodeList<Category>()
        }
        val bookmarksDeferred = async {
            supabase.from("bookmarks")
                .select {
                    filter { eq("user_id", userId) }
                    order("created_at", Order.DESCENDING)
                }
                .decodeList<Bookmark>()
        }
        LibrarySnapshot(
            categories = sortCategories(categoriesDeferred.await()),
            bookmarks = sortBookmarks(bookmarksDeferred.await()),
        )
    }

    suspend fun upsertCategory(payload: CategoryUpsertPayload): Category {
        val supabase = requireClient()
        val cleanName = payload.name.trim().take(40)
        require(cleanName.isNotEmpty()) { "Category name cannot be empty." }
        return supabase.from("categories")
            .upsert(payload.copy(name = cleanName)) {
                onConflict = "id"
                select()
            }
            .decodeSingle<Category>()
    }

    suspend fun findCategoryByNameIgnoreCase(userId: String, name: String): Category? {
        val supabase = requireClient()
        val target = name.trim()
        return supabase.from("categories")
            .select {
                filter { eq("user_id", userId) }
            }
            .decodeList<Category>()
            .firstOrNull { it.name.equals(target, ignoreCase = true) }
    }

    suspend fun renameCategoryOrNull(userId: String, categoryId: String, rawName: String): Category? {
        val supabase = requireClient()
        val cleanName = rawName.trim().take(40)
        require(cleanName.isNotEmpty()) { "Category name cannot be empty." }
        return supabase.from("categories")
            .update(CategoryRenamePayload(name = cleanName)) {
                filter {
                    eq("id", categoryId)
                    eq("user_id", userId)
                }
                select()
            }
            .decodeSingleOrNull<Category>()
    }

    suspend fun deleteCategory(userId: String, categoryId: String) {
        val supabase = requireClient()
        supabase.from("categories")
            .delete {
                filter {
                    eq("id", categoryId)
                    eq("user_id", userId)
                }
            }
    }

    suspend fun upsertBookmark(payload: BookmarkUpsertPayload): Bookmark {
        val supabase = requireClient()
        return supabase.from("bookmarks")
            .upsert(payload) {
                onConflict = "id"
                select()
            }
            .decodeSingle<Bookmark>()
    }

    suspend fun updateBookmarkOrNull(userId: String, id: String, input: BookmarkInput): Bookmark? {
        val supabase = requireClient()
        return supabase.from("bookmarks")
            .update(
                BookmarkUpdatePayload(
                    category_id = input.category_id,
                    url = input.url,
                    domain = input.domain,
                    title = input.title,
                    note = input.note,
                    tags = input.tags,
                    is_favorite = input.is_favorite,
                ),
            ) {
                filter {
                    eq("id", id)
                    eq("user_id", userId)
                }
                select()
            }
            .decodeSingleOrNull<Bookmark>()
    }

    suspend fun setBookmarkFavoriteOrNull(userId: String, id: String, isFavorite: Boolean): Bookmark? {
        val supabase = requireClient()
        return supabase.from("bookmarks")
            .update(FavoriteTogglePayload(is_favorite = isFavorite)) {
                filter {
                    eq("id", id)
                    eq("user_id", userId)
                }
                select()
            }
            .decodeSingleOrNull<Bookmark>()
    }

    suspend fun deleteBookmark(userId: String, id: String) {
        val supabase = requireClient()
        supabase.from("bookmarks")
            .delete {
                filter {
                    eq("id", id)
                    eq("user_id", userId)
                }
            }
    }

    suspend fun openRealtimeChannel(userId: String): Pair<io.github.jan.supabase.realtime.RealtimeChannel, Flow<Unit>>? {
        val supabase = client ?: return null
        val channel = supabase.channel("vault-${userId.take(8)}-${System.currentTimeMillis()}")
        val categoriesFlow = channel.postgresChangeFlow<PostgresAction>(schema = "public") {
            table = "categories"
            filter("user_id", FilterOperator.EQ, userId)
        }.map { Unit }
        val bookmarksFlow = channel.postgresChangeFlow<PostgresAction>(schema = "public") {
            table = "bookmarks"
            filter("user_id", FilterOperator.EQ, userId)
        }.map { Unit }
        channel.subscribe(blockUntilSubscribed = false)
        return channel to merge(categoriesFlow, bookmarksFlow)
    }

    suspend fun closeRealtimeChannel(channel: io.github.jan.supabase.realtime.RealtimeChannel?) {
        if (channel == null) return
        try {
            channel.unsubscribe()
            client?.realtime?.removeChannel(channel)
        } catch (_: Exception) {
        }
    }

    private fun requireClient(): SupabaseClient =
        client ?: throw IllegalStateException("Supabase environment variables are not configured.")

    companion object {
        private val collator: Collator = Collator.getInstance(Locale.US).apply {
            strength = Collator.PRIMARY
            decomposition = Collator.CANONICAL_DECOMPOSITION
        }
        private val digitSplitRegex = Regex("(?<=\\D)(?=\\d)|(?<=\\d)(?=\\D)")

        fun sortCategories(items: List<Category>): List<Category> {
            return items.sortedWith { a, b -> compareNatural(a.name, b.name) }
        }

        fun sortBookmarks(items: List<Bookmark>): List<Bookmark> {
            return items.sortedWith { a, b ->
                val timeCmp = parseIsoMillis(b.created_at).compareTo(parseIsoMillis(a.created_at))
                if (timeCmp != 0) timeCmp else b.created_at.compareTo(a.created_at)
            }
        }

        private fun parseIsoMillis(iso: String): Long {
            return try {
                Instant.parse(iso).toEpochMilli()
            } catch (_: Exception) {
                try {
                    OffsetDateTime.parse(iso).toInstant().toEpochMilli()
                } catch (_: Exception) {
                    0L
                }
            }
        }

        private fun compareNatural(left: String, right: String): Int {
            val aParts = digitSplitRegex.split(left)
            val bParts = digitSplitRegex.split(right)
            val count = minOf(aParts.size, bParts.size)
            for (i in 0 until count) {
                val aPart = aParts[i]
                val bPart = bParts[i]
                val aNum = aPart.toLongOrNull()
                val bNum = bPart.toLongOrNull()
                val cmp = if (aNum != null && bNum != null) {
                    aNum.compareTo(bNum)
                } else {
                    collator.compare(aPart, bPart)
                }
                if (cmp != 0) return cmp
            }
            return aParts.size.compareTo(bParts.size)
        }

        fun isSchemaMissingError(error: Throwable): Boolean {
            val msg = collectErrorText(error)
            return msg.contains("PGRST205") ||
                msg.contains("42P01") ||
                msg.contains("does not exist", ignoreCase = true) ||
                msg.contains("Could not find the table", ignoreCase = true)
        }

        fun formatSupabaseError(error: Throwable, fallback: String): String {
            val raw = collectErrorText(error)
            val clean = error.message
                ?.lineSequence()
                ?.firstOrNull()
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?: fallback

            if (raw.contains("23505") || raw.contains("duplicate key", ignoreCase = true)) {
                return if (raw.contains("categories", ignoreCase = true)) {
                    "A category with this name already exists."
                } else {
                    "This entry already exists."
                }
            }
            if (raw.contains("23514")) {
                return "Please check this bookmark link and try again."
            }
            if (raw.contains("42501") || raw.contains("permission denied", ignoreCase = true)) {
                return "Permission denied (42501). Ensure Row Level Security policies and grants are enabled."
            }
            if (raw.contains("Invalid login credentials", ignoreCase = true)) {
                return "Invalid login credentials."
            }
            if (raw.contains("Unable to resolve host", ignoreCase = true) ||
                raw.contains("Failed to connect", ignoreCase = true) ||
                raw.contains("timeout", ignoreCase = true)
            ) {
                return "Network error. Please check your connection and try again."
            }
            return clean.take(180)
        }

        private fun collectErrorText(error: Throwable): String {
            val sb = StringBuilder()
            var current: Throwable? = error
            var depth = 0
            while (current != null && depth < 5) {
                sb.append(current.message ?: "").append(' ')
                current = current.cause
                depth++
            }
            return sb.toString()
        }
    }
}
