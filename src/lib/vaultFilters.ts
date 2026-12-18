import type { Bookmark, Category, ScopeFilter } from '../types/bookmark.ts';

export interface VaultCounts {
  categoryCounts: Map<string, number>;
  favoritesCount: number;
  uncategorizedCount: number;
}

export function sortBookmarksByDate(bookmarks: readonly Bookmark[]): Bookmark[] {
  return [...bookmarks].sort((a, b) => {
    const aTime = Date.parse(a.created_at);
    const bTime = Date.parse(b.created_at);
    if (!Number.isNaN(aTime) && !Number.isNaN(bTime) && bTime !== aTime) {
      return bTime - aTime;
    }
    return b.created_at.localeCompare(a.created_at);
  });
}

export function computeVaultCounts(bookmarks: readonly Bookmark[]): VaultCounts {
  const categoryCounts = new Map<string, number>();
  let favoritesCount = 0;
  let uncategorizedCount = 0;

  for (const bm of bookmarks) {
    if (bm.is_favorite) favoritesCount += 1;
    if (bm.category_id) {
      categoryCounts.set(bm.category_id, (categoryCounts.get(bm.category_id) ?? 0) + 1);
    } else {
      uncategorizedCount += 1;
    }
  }

  return { categoryCounts, favoritesCount, uncategorizedCount };
}

export function filterVaultBookmarks(
  bookmarks: readonly Bookmark[],
  scope: ScopeFilter,
  selectedCategoryId: string | null,
  searchQuery: string,
  categoriesById: ReadonlyMap<string, Category>,
): Bookmark[] {
  const q = searchQuery.trim().toLowerCase();

  const filtered = bookmarks.filter((bm) => {
    if (scope === 'favorites' && !bm.is_favorite) return false;
    if (scope === 'uncategorized' && bm.category_id !== null) return false;
    if (selectedCategoryId && bm.category_id !== selectedCategoryId) return false;

    if (q) {
      const catName = bm.category_id
        ? (categoriesById.get(bm.category_id)?.name.toLowerCase() ?? '')
        : '';
      return (
        bm.title.toLowerCase().includes(q) ||
        bm.domain.toLowerCase().includes(q) ||
        bm.url.toLowerCase().includes(q) ||
        bm.note.toLowerCase().includes(q) ||
        catName.includes(q)
      );
    }

    return true;
  });

  return sortBookmarksByDate(filtered);
}

export function getEmptyVaultMessage(
  searchQuery: string,
  scope: ScopeFilter,
  selectedCategoryId: string | null,
): string {
  if (searchQuery.trim()) return 'No matching bookmarks';
  if (scope === 'favorites') return 'No favorites yet';
  if (scope === 'uncategorized') return 'No uncategorized bookmarks yet';
  if (selectedCategoryId) return 'No bookmarks in this category yet';
  return 'Your bookmark is empty yet.';
}
