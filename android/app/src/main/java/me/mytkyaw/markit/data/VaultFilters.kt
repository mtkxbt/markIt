package me.mytkyaw.markit.data

import me.mytkyaw.markit.model.Bookmark
import me.mytkyaw.markit.model.Category
import me.mytkyaw.markit.model.ScopeFilter

data class VaultCounts(
    val categoryCounts: Map<String, Int>,
    val favoritesCount: Int,
    val uncategorizedCount: Int,
)

object VaultFilters {
    fun computeCounts(bookmarks: List<Bookmark>): VaultCounts {
        val categoryCounts = HashMap<String, Int>()
        var favoritesCount = 0
        var uncategorizedCount = 0

        for (bm in bookmarks) {
            if (bm.is_favorite) favoritesCount++
            val catId = bm.category_id
            if (catId != null) {
                categoryCounts[catId] = (categoryCounts[catId] ?: 0) + 1
            } else {
                uncategorizedCount++
            }
        }

        return VaultCounts(
            categoryCounts = categoryCounts,
            favoritesCount = favoritesCount,
            uncategorizedCount = uncategorizedCount,
        )
    }

    fun filterBookmarks(
        bookmarks: List<Bookmark>,
        scope: ScopeFilter,
        selectedCategoryId: String?,
        searchQuery: String,
        categoriesById: Map<String, Category>,
    ): List<Bookmark> {
        val q = searchQuery.trim().lowercase()

        return bookmarks.filter { bm ->
            if (scope == ScopeFilter.FAVORITES && !bm.is_favorite) return@filter false
            if (scope == ScopeFilter.UNCATEGORIZED && bm.category_id != null) return@filter false
            if (selectedCategoryId != null && bm.category_id != selectedCategoryId) return@filter false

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

    fun getEmptyMessage(
        searchQuery: String,
        scope: ScopeFilter,
        selectedCategoryId: String?,
    ): String {
        return when {
            searchQuery.trim().isNotEmpty() -> "No matching bookmarks"
            scope == ScopeFilter.FAVORITES -> "No favorites yet"
            scope == ScopeFilter.UNCATEGORIZED -> "No uncategorized bookmarks yet"
            selectedCategoryId != null -> "No bookmarks in this category yet"
            else -> "Your bookmark is empty yet."
        }
    }
}
