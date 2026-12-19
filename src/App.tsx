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
import {
  AuthLoadingSkeleton,
  BookmarkGridSkeleton,
  VaultWorkspaceSkeleton,
} from './components/VaultSkeletons.tsx';
import { useEscapeKey } from './hooks/useEscapeKey.ts';
import { useTheme } from './hooks/useTheme.ts';
import { useToasts } from './hooks/useToasts.ts';
import { useVaultLibrary } from './hooks/useVaultLibrary.ts';
import { useVaultShortcuts } from './hooks/useVaultShortcuts.ts';
import { copyTextToClipboard } from './lib/clipboard.ts';
import { RLS_FIX_SQL } from './lib/schemaSql.ts';
import { hasStoredSupabaseSession } from './lib/supabase.ts';
import { getSafeExternalUrl } from './lib/urlUtils.ts';
import {
  computeVaultCounts,
  filterVaultBookmarks,
  getEmptyVaultMessage,
} from './lib/vaultFilters.ts';
import type { Bookmark, ScopeFilter } from './types/bookmark.ts';

export default function App() {
  const { theme, toggleTheme } = useTheme();
  const { toasts, pushToast, dismissToast } = useToasts();
  const [hasStoredSession] = useState(hasStoredSupabaseSession);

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

  const activeCategory = selectedCategoryId ? categoriesById.get(selectedCategoryId) : undefined;

  const { categoryCounts, favoritesCount, uncategorizedCount } = useMemo(
    () => computeVaultCounts(bookmarks),
    [bookmarks],
  );

  const filteredBookmarks = useMemo(
    () =>
      filterVaultBookmarks(
        bookmarks,
        scope,
        selectedCategoryId,
        searchQuery,
        categoriesById,
      ),
    [bookmarks, scope, selectedCategoryId, searchQuery, categoriesById],
  );

  const emptyMessage = useMemo(
    () => getEmptyVaultMessage(searchQuery, scope, selectedCategoryId),
    [searchQuery, scope, selectedCategoryId],
  );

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
    return hasStoredSession ? (
      <VaultWorkspaceSkeleton theme={theme} onToggleTheme={toggleTheme} />
    ) : (
      <AuthLoadingSkeleton />
    );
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
    errorMessage !== null &&
    (errorMessage.includes('42501') || errorMessage.toLowerCase().includes('permission denied'));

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

          {activeCategory && !schemaMissing && !isVaultPending && (
            <div className="flex items-center">
              <div className="inline-flex max-w-full items-center gap-1.5 rounded-full bg-[var(--color-forest-soft)] pl-3 pr-1.5 py-1 text-[13px] font-medium text-[var(--color-accent-ink)]">
                <span className="truncate">{activeCategory.name}</span>
                <button
                  type="button"
                  onClick={() => {
                    setScope('all');
                    setSelectedCategoryId(null);
                  }}
                  aria-label={`Clear ${activeCategory.name} filter`}
                  title="Back to Bookmarks"
                  className="flex h-5 w-5 shrink-0 items-center justify-center rounded-full text-[var(--color-accent-ink)] hover:bg-[var(--color-forest)]/15 transition-colors active:scale-95"
                >
                  <X className="h-3.5 w-3.5" aria-hidden="true" />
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
