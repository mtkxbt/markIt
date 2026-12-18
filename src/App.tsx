import { useCallback, useMemo, useRef, useState } from 'react';
import { X } from 'lucide-react';
import { AuthGate } from './components/AuthGate.tsx';
import { BackToTopButton } from './components/BackToTopButton.tsx';
import { BookmarkModal } from './components/BookmarkModal.tsx';
import { BookmarkViews } from './components/BookmarkViews.tsx';
import { CategoryManagerModal } from './components/CategoryManagerModal.tsx';
import { ConfirmDialog } from './components/ConfirmDialog.tsx';
import { SchemaSetupBanner } from './components/SchemaSetupBanner.tsx';
import { SearchAddBar } from './components/SearchAddBar.tsx';
import { TaxonomyRail } from './components/TaxonomyRail.tsx';
import { ToastStack } from './components/ToastStack.tsx';
import { TopBar } from './components/TopBar.tsx';
import { AuthLoadingSkeleton, BookmarkGridSkeleton } from './components/VaultSkeletons.tsx';
import { useEscapeKey } from './hooks/useEscapeKey.ts';
import { useTheme } from './hooks/useTheme.ts';
import { useToasts } from './hooks/useToasts.ts';
import { useVaultLibrary } from './hooks/useVaultLibrary.ts';
import { useVaultShortcuts } from './hooks/useVaultShortcuts.ts';
import { copyTextToClipboard } from './lib/clipboard.ts';
import { RLS_FIX_SQL } from './lib/schemaSql.ts';
import { getSafeExternalUrl } from './lib/urlUtils.ts';
import type { Bookmark, ScopeFilter } from './types/bookmark.ts';

export default function App() {
  const { theme, toggleTheme } = useTheme();
  const { toasts, pushToast, dismissToast } = useToasts();

  const [scope, setScope] = useState<ScopeFilter>('all');
  const [selectedCategoryId, setSelectedCategoryId] = useState<string | null>(null);
  const [searchQuery, setSearchQuery] = useState('');

  const [mobileRailOpen, setMobileRailOpen] = useState(false);
  const [bookmarkModalOpen, setBookmarkModalOpen] = useState(false);
  const [editingBookmark, setEditingBookmark] = useState<Bookmark | null>(null);
  const [categoryModalOpen, setCategoryModalOpen] = useState(false);
  const [pendingDelete, setPendingDelete] = useState<Bookmark | null>(null);
  const searchInputRef = useRef<HTMLInputElement>(null);

  const handleCategoryRemoved = useCallback((deletedId: string) => {
    setSelectedCategoryId((prev) => (prev === deletedId ? null : prev));
  }, []);

  const {
    authReady,
    user,
    recoveryMode,
    clearRecoveryMode,
    categories,
    bookmarks,
    isVaultPending,
    schemaMissing,
    errorMessage,
    clearError,
    reloadLibrary,
    saveBookmark,
    toggleFavorite,
    removeBookmark,
    createCategoryItem,
    renameCategoryItem,
    removeCategoryItem,
    signOut,
  } = useVaultLibrary({
    onToast: pushToast,
    onCategoryRemoved: handleCategoryRemoved,
  });

  useEscapeKey(mobileRailOpen, () => setMobileRailOpen(false));

  const shortcutsEnabled = Boolean(
    authReady &&
      user &&
      !recoveryMode &&
      !schemaMissing &&
      !bookmarkModalOpen &&
      !categoryModalOpen &&
      !pendingDelete &&
      !mobileRailOpen,
  );

  const handleFocusSearch = useCallback(() => {
    searchInputRef.current?.focus();
    searchInputRef.current?.select();
  }, []);

  const handleOpenAddBookmark = useCallback(() => {
    setEditingBookmark(null);
    setBookmarkModalOpen(true);
  }, []);

  useVaultShortcuts({
    enabled: shortcutsEnabled,
    onFocusSearch: handleFocusSearch,
    onAddBookmark: handleOpenAddBookmark,
  });

  const categoriesById = useMemo(
    () => new Map(categories.map((c) => [c.id, c])),
    [categories],
  );

  const categoryCounts = useMemo(() => {
    const counts = new Map<string, number>();
    for (const bm of bookmarks) {
      if (bm.category_id) {
        counts.set(bm.category_id, (counts.get(bm.category_id) ?? 0) + 1);
      }
    }
    return counts;
  }, [bookmarks]);

  const favoritesCount = useMemo(
    () => bookmarks.filter((b) => b.is_favorite).length,
    [bookmarks],
  );

  const uncategorizedCount = useMemo(
    () => bookmarks.filter((b) => !b.category_id).length,
    [bookmarks],
  );

  const filteredBookmarks = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();

    const filtered = bookmarks.filter((bm) => {
      if (scope === 'favorites' && !bm.is_favorite) return false;
      if (scope === 'uncategorized' && bm.category_id !== null) return false;
      if (selectedCategoryId && bm.category_id !== selectedCategoryId) return false;

      if (q) {
        const catName = bm.category_id
          ? (categoriesById.get(bm.category_id)?.name.toLowerCase() ?? '')
          : '';
        const matches =
          bm.title.toLowerCase().includes(q) ||
          bm.domain.toLowerCase().includes(q) ||
          bm.url.toLowerCase().includes(q) ||
          bm.note.toLowerCase().includes(q) ||
          catName.includes(q);
        if (!matches) return false;
      }

      return true;
    });

    return [...filtered].sort((a, b) => {
      const aTime = Date.parse(a.created_at);
      const bTime = Date.parse(b.created_at);
      if (!Number.isNaN(aTime) && !Number.isNaN(bTime) && bTime !== aTime) {
        return bTime - aTime;
      }
      return b.created_at.localeCompare(a.created_at);
    });
  }, [bookmarks, scope, selectedCategoryId, searchQuery, categoriesById]);

  const emptyMessage = useMemo(() => {
    if (searchQuery.trim()) return 'No matching bookmarks';
    if (scope === 'favorites') return 'No favorites yet';
    if (scope === 'uncategorized') return 'No uncategorized bookmarks yet';
    if (selectedCategoryId) return 'No bookmarks in this category yet';
    return 'Your bookmark is empty yet.';
  }, [searchQuery, scope, selectedCategoryId]);

  const handleResetFilters = () => {
    setScope('all');
    setSelectedCategoryId(null);
    setSearchQuery('');
  };

  const handleConfirmDelete = async () => {
    if (!pendingDelete) return;
    const target = pendingDelete;
    setPendingDelete(null);
    await removeBookmark(target);
  };

  const handleCopyLink = useCallback(
    async (bookmark: Bookmark) => {
      const link = getSafeExternalUrl(bookmark.url) ?? bookmark.url;
      const ok = await copyTextToClipboard(link);
      pushToast(ok ? 'Link copied.' : 'Could not copy link.', ok ? 'success' : 'error');
    },
    [pushToast],
  );

  if (!authReady) {
    return <AuthLoadingSkeleton />;
  }

  if (!user || recoveryMode) {
    return (
      <AuthGate
        theme={theme}
        onToggleTheme={toggleTheme}
        recoveryMode={recoveryMode}
        onRecoveryComplete={() => {
          clearRecoveryMode();
          pushToast('Password changed.');
        }}
        onCancelRecovery={() => {
          clearRecoveryMode();
          void signOut();
        }}
      />
    );
  }

  const isPermissionError =
    Boolean(errorMessage) &&
    (errorMessage!.includes('42501') || errorMessage!.toLowerCase().includes('permission denied'));

  return (
    <div className="min-h-screen bg-[var(--color-canvas)] text-[var(--color-ink)] flex flex-col">
      <TopBar
        theme={theme}
        onToggleTheme={toggleTheme}
        onOpenLibrary={() => setMobileRailOpen(true)}
        onSelectAll={handleResetFilters}
      />

      <div className="flex-1 w-full flex">
        {/* Desktop Left Taxonomy Rail */}
        <aside className="hidden lg:block w-[264px] shrink-0 border-r border-[var(--color-border-hairline)]">
          <div className="sticky top-16 h-[calc(100vh-4rem)]">
            <TaxonomyRail
              totalCount={bookmarks.length}
              favoritesCount={favoritesCount}
              uncategorizedCount={uncategorizedCount}
              categories={categories}
              categoryCounts={categoryCounts}
              activeScope={scope}
              selectedCategoryId={selectedCategoryId}
              onSelectScope={setScope}
              onSelectCategory={setSelectedCategoryId}
              onOpenCategoryManager={() => setCategoryModalOpen(true)}
              onSignOut={() => void signOut()}
            />
          </div>
        </aside>

        {/* Mobile Drawer */}
        <div
          aria-hidden={!mobileRailOpen}
          className={`fixed inset-0 z-40 lg:hidden flex bg-[var(--color-backdrop)] transition-opacity duration-200 ${
            mobileRailOpen
              ? 'visible opacity-100'
              : 'invisible opacity-0 pointer-events-none'
          }`}
          onMouseDown={(e) => {
            if (e.target === e.currentTarget) setMobileRailOpen(false);
          }}
        >
          <div
            className={`w-[280px] max-w-[85vw] h-full border-r border-[var(--color-border-hairline)] transition-transform duration-200 ease-out ${
              mobileRailOpen ? 'translate-x-0' : '-translate-x-full'
            }`}
          >
            <TaxonomyRail
              totalCount={bookmarks.length}
              favoritesCount={favoritesCount}
              uncategorizedCount={uncategorizedCount}
              categories={categories}
              categoryCounts={categoryCounts}
              activeScope={scope}
              selectedCategoryId={selectedCategoryId}
              onSelectScope={setScope}
              onSelectCategory={setSelectedCategoryId}
              onOpenCategoryManager={() => {
                setMobileRailOpen(false);
                setCategoryModalOpen(true);
              }}
              onSignOut={() => void signOut()}
              onCloseMobile={() => setMobileRailOpen(false)}
            />
          </div>
        </div>

        {/* Main Workspace Viewport */}
        <main className="flex-1 min-w-0 flex flex-col px-4 pt-6 pb-16 sm:px-6 lg:px-8 space-y-6">
          <SearchAddBar
            query={searchQuery}
            onQueryChange={setSearchQuery}
            onAddClick={handleOpenAddBookmark}
            searchInputRef={searchInputRef}
          />

          {/* Inline Error Alert */}
          {errorMessage && (
            <div
              role="alert"
              className="p-4 rounded-[14px] border border-[var(--color-border-hairline)] bg-[var(--color-danger-soft)] flex flex-wrap items-center justify-between gap-4 text-[14px] text-[var(--color-danger)]"
            >
              <span className="min-w-0 flex-1">{errorMessage}</span>
              <div className="flex items-center gap-2 shrink-0">
                {isPermissionError && (
                  <button
                    type="button"
                    onClick={() => {
                      void copyTextToClipboard(RLS_FIX_SQL).then((ok) =>
                        pushToast(
                          ok ? 'Fix SQL copied to clipboard.' : 'Could not copy SQL automatically.',
                          ok ? 'success' : 'error',
                        ),
                      );
                    }}
                    className="px-3.5 py-1.5 text-xs font-semibold bg-[var(--color-forest)] text-[var(--color-on-forest)] hover:bg-[var(--color-forest-hover)] border border-[var(--color-forest-border)] rounded-full transition-colors active:scale-95 whitespace-nowrap"
                  >
                    Copy Fix SQL
                  </button>
                )}
                <button
                  type="button"
                  onClick={reloadLibrary}
                  className="px-3.5 py-1.5 text-xs font-medium bg-[var(--color-pearl)] border border-[var(--color-border-hairline)] rounded-full text-[var(--color-ink)] hover:bg-[var(--color-surface-subtle)] transition-colors active:scale-95"
                >
                  Retry
                </button>
                <button
                  type="button"
                  onClick={clearError}
                  aria-label="Dismiss error"
                  className="flex h-8 w-8 items-center justify-center rounded-lg hover:bg-[var(--color-surface)]/40 transition-colors active:scale-95"
                >
                  <X className="w-4 h-4" />
                </button>
              </div>
            </div>
          )}

          {schemaMissing ? (
            <SchemaSetupBanner onRetry={reloadLibrary} />
          ) : isVaultPending ? (
            <BookmarkGridSkeleton />
          ) : filteredBookmarks.length === 0 ? (
            <p className="flex-1 flex items-center justify-center text-center text-[14px] text-[var(--color-ink-muted)]">
              {emptyMessage}
            </p>
          ) : (
            <BookmarkViews
              bookmarks={filteredBookmarks}
              categoriesById={categoriesById}
              onSelectCategory={(catId) => {
                setScope('all');
                setSelectedCategoryId(catId);
              }}
              onToggleFavorite={(bm) => void toggleFavorite(bm)}
              onCopyLink={(bm) => void handleCopyLink(bm)}
              onEdit={(bm) => {
                setEditingBookmark(bm);
                setBookmarkModalOpen(true);
              }}
              onDelete={(bm) => setPendingDelete(bm)}
            />
          )}
        </main>
      </div>

      {/* Add / Edit Bookmark Modal */}
      <BookmarkModal
        isOpen={bookmarkModalOpen}
        editingBookmark={editingBookmark}
        existingBookmarks={bookmarks}
        categories={categories}
        defaultCategoryId={selectedCategoryId}
        onClose={() => {
          setBookmarkModalOpen(false);
          setEditingBookmark(null);
        }}
        onEditExisting={(existing) => setEditingBookmark(existing)}
        onSave={saveBookmark}
      />

      {/* Manage Categories Modal */}
      <CategoryManagerModal
        isOpen={categoryModalOpen}
        categories={categories}
        categoryCounts={categoryCounts}
        onClose={() => setCategoryModalOpen(false)}
        onCreate={createCategoryItem}
        onRename={renameCategoryItem}
        onDelete={removeCategoryItem}
      />

      {/* Delete Confirmation Modal */}
      <ConfirmDialog
        isOpen={Boolean(pendingDelete)}
        title="Delete bookmark?"
        onCancel={() => setPendingDelete(null)}
        onConfirm={() => void handleConfirmDelete()}
      />

      <BackToTopButton />
      <ToastStack toasts={toasts} onDismiss={dismissToast} />
    </div>
  );
}
