import { useCallback, useEffect, useRef, useState } from 'react';
import type { User } from '@supabase/supabase-js';
import {
  createBookmark,
  createCategory,
  deleteBookmark,
  deleteCategory,
  fetchLibraryData,
  formatSupabaseError,
  isSchemaMissingError,
  renameCategory,
  updateBookmark,
} from '../lib/bookmarkService.ts';
import { isSupabaseConfigured, supabase } from '../lib/supabase.ts';
import { sortBookmarksByDate } from '../lib/vaultFilters.ts';
import type { Bookmark, BookmarkInput, Category } from '../types/bookmark.ts';

interface UseVaultLibraryOptions {
  onToast: (message: string, tone?: 'success' | 'error') => void;
  onCategoryRemoved: (categoryId: string) => void;
}

function sortCategoriesByName(list: Category[]): Category[] {
  return [...list].sort((a, b) => {
    const cmp = a.name.localeCompare(b.name, undefined, {
      sensitivity: 'base',
      numeric: true,
    });
    return cmp !== 0 ? cmp : a.name.localeCompare(b.name);
  });
}

export function useVaultLibrary({ onToast, onCategoryRemoved }: UseVaultLibraryOptions) {
  const [authReady, setAuthReady] = useState(!isSupabaseConfigured);
  const [user, setUser] = useState<User | null>(null);
  const [recoveryMode, setRecoveryMode] = useState(false);

  const [categories, setCategories] = useState<Category[]>([]);
  const [bookmarks, setBookmarks] = useState<Bookmark[]>([]);
  const [loadingData, setLoadingData] = useState(false);
  const [hasLoadedVault, setHasLoadedVault] = useState(false);
  const [schemaMissing, setSchemaMissing] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  const loadSeqRef = useRef(0);

  useEffect(() => {
    if (!supabase) {
      setAuthReady(true);
      return;
    }

    let active = true;
    supabase.auth.getSession().then(({ data, error }) => {
      if (!active) return;
      if (error) {
        setErrorMessage(error.message);
      }
      setUser(data.session?.user ?? null);
      setAuthReady(true);
    });

    const {
      data: { subscription },
    } = supabase.auth.onAuthStateChange((event, session) => {
      if (!active) return;
      if (event === 'PASSWORD_RECOVERY') {
        setRecoveryMode(true);
      } else if (event === 'SIGNED_OUT') {
        setRecoveryMode(false);
      }
      setUser(session?.user ?? null);
      setAuthReady(true);
      if (!session?.user) {
        loadSeqRef.current += 1;
        setCategories([]);
        setBookmarks([]);
        setLoadingData(false);
        setHasLoadedVault(false);
        setSchemaMissing(false);
      }
    });

    return () => {
      active = false;
      subscription.unsubscribe();
    };
  }, []);

  const loadLibrary = useCallback(async (userId: string) => {
    const seq = ++loadSeqRef.current;
    setLoadingData(true);
    setErrorMessage(null);
    setSchemaMissing(false);
    try {
      const data = await fetchLibraryData(userId);
      if (seq !== loadSeqRef.current) return;
      setCategories(sortCategoriesByName(data.categories));
      setBookmarks(data.bookmarks);
    } catch (err) {
      if (seq !== loadSeqRef.current) return;
      if (isSchemaMissingError(err)) {
        setSchemaMissing(true);
      } else {
        setErrorMessage(
          formatSupabaseError(err, 'Unable to load your bookmark library.'),
        );
      }
    } finally {
      if (seq === loadSeqRef.current) {
        setLoadingData(false);
        setHasLoadedVault(true);
      }
    }
  }, []);

  useEffect(() => {
    const client = supabase;
    const userId = user?.id;
    if (!client || !userId) return;

    void loadLibrary(userId);

    const channel = client
      .channel(`markit-sync-${userId}`)
      .on(
        'postgres_changes',
        {
          event: '*',
          schema: 'public',
          table: 'categories',
          filter: `user_id=eq.${userId}`,
        },
        (payload) => {
          if (payload.eventType === 'INSERT') {
            const added = payload.new as Category;
            setCategories((prev) =>
              prev.some((c) => c.id === added.id) ? prev : sortCategoriesByName([...prev, added]),
            );
          } else if (payload.eventType === 'UPDATE') {
            const updated = payload.new as Category;
            setCategories((prev) =>
              sortCategoriesByName(prev.map((c) => (c.id === updated.id ? updated : c))),
            );
          } else if (payload.eventType === 'DELETE') {
            const deletedId = (payload.old as { id?: string }).id;
            if (deletedId) {
              setCategories((prev) => prev.filter((c) => c.id !== deletedId));
              onCategoryRemoved(deletedId);
              setBookmarks((prev) =>
                prev.map((b) =>
                  b.category_id === deletedId ? { ...b, category_id: null } : b,
                ),
              );
            }
          }
        },
      )
      .on(
        'postgres_changes',
        {
          event: '*',
          schema: 'public',
          table: 'bookmarks',
          filter: `user_id=eq.${userId}`,
        },
        (payload) => {
          if (payload.eventType === 'INSERT') {
            const added = payload.new as Bookmark;
            setBookmarks((prev) =>
              prev.some((b) => b.id === added.id) ? prev : [added, ...prev],
            );
          } else if (payload.eventType === 'UPDATE') {
            const updated = payload.new as Bookmark;
            setBookmarks((prev) => prev.map((b) => (b.id === updated.id ? updated : b)));
          } else if (payload.eventType === 'DELETE') {
            const deletedId = (payload.old as { id?: string }).id;
            if (deletedId) {
              setBookmarks((prev) => prev.filter((b) => b.id !== deletedId));
            }
          }
        },
      )
      .subscribe();

    return () => {
      void client.removeChannel(channel);
    };
  }, [user?.id, loadLibrary, onCategoryRemoved]);

  const saveBookmark = useCallback(
    async (input: BookmarkInput, editingId?: string) => {
      if (!user) return;
      setErrorMessage(null);
      if (editingId) {
        const updated = await updateBookmark(user.id, editingId, input);
        setBookmarks((prev) => prev.map((b) => (b.id === updated.id ? updated : b)));
        onToast('Bookmark edited.');
      } else {
        const created = await createBookmark(user.id, input);
        setBookmarks((prev) =>
          prev.some((b) => b.id === created.id) ? prev : [created, ...prev],
        );
        onToast('Bookmark saved.');
      }
    },
    [user, onToast],
  );

  const toggleFavorite = useCallback(
    async (bookmark: Bookmark) => {
      if (!user) return;
      const nextFav = !bookmark.is_favorite;
      setBookmarks((prev) =>
        prev.map((b) => (b.id === bookmark.id ? { ...b, is_favorite: nextFav } : b)),
      );
      try {
        const updated = await updateBookmark(user.id, bookmark.id, { is_favorite: nextFav });
        setBookmarks((prev) => prev.map((b) => (b.id === updated.id ? updated : b)));
      } catch (err) {
        setBookmarks((prev) =>
          prev.map((b) => (b.id === bookmark.id ? bookmark : b)),
        );
        const message = formatSupabaseError(err, 'Failed to update favorite state.');
        setErrorMessage(message);
        onToast(message, 'error');
      }
    },
    [user, onToast],
  );

  const removeBookmark = useCallback(
    async (target: Bookmark) => {
      if (!user) return;
      setBookmarks((prev) => prev.filter((b) => b.id !== target.id));
      try {
        await deleteBookmark(user.id, target.id);
        onToast('Bookmark deleted.');
      } catch (err) {
        setBookmarks((prev) =>
          sortBookmarksByDate(prev.some((b) => b.id === target.id) ? prev : [target, ...prev]),
        );
        const message = formatSupabaseError(err, 'Failed to delete bookmark.');
        setErrorMessage(message);
        onToast(message, 'error');
      }
    },
    [user, onToast],
  );

  const createCategoryItem = useCallback(
    async (name: string): Promise<Category> => {
      if (!user) throw new Error('You must be signed in.');
      const created = await createCategory(user.id, name);
      setCategories((prev) =>
        prev.some((c) => c.id === created.id) ? prev : sortCategoriesByName([...prev, created]),
      );
      onToast(`Category "${created.name}" created.`);
      return created;
    },
    [user, onToast],
  );

  const renameCategoryItem = useCallback(
    async (categoryId: string, name: string) => {
      if (!user) throw new Error('You must be signed in.');
      const updated = await renameCategory(user.id, categoryId, name);
      setCategories((prev) =>
        sortCategoriesByName(prev.map((c) => (c.id === updated.id ? updated : c))),
      );
      onToast('Category renamed.');
    },
    [user, onToast],
  );

  const removeCategoryItem = useCallback(
    async (categoryId: string) => {
      if (!user) throw new Error('You must be signed in.');
      await deleteCategory(user.id, categoryId);
      setCategories((prev) => prev.filter((c) => c.id !== categoryId));
      onCategoryRemoved(categoryId);
      setBookmarks((prev) =>
        prev.map((b) => (b.category_id === categoryId ? { ...b, category_id: null } : b)),
      );
      onToast('Category deleted.');
    },
    [user, onCategoryRemoved, onToast],
  );

  const signOut = useCallback(async () => {
    if (!supabase) return;
    await supabase.auth.signOut({ scope: 'local' });
  }, []);

  const reloadLibrary = useCallback(() => {
    if (user) void loadLibrary(user.id);
  }, [user, loadLibrary]);

  return {
    authReady,
    user,
    recoveryMode,
    clearRecoveryMode: () => setRecoveryMode(false),
    categories,
    bookmarks,
    isVaultPending: loadingData || !hasLoadedVault,
    schemaMissing,
    errorMessage,
    clearError: () => setErrorMessage(null),
    reloadLibrary,
    saveBookmark,
    toggleFavorite,
    removeBookmark,
    createCategoryItem,
    renameCategoryItem,
    removeCategoryItem,
    signOut,
  };
}
