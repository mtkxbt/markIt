import { useCallback, useEffect, useMemo, useRef, useState, type RefObject } from 'react';
import { Copy, MoreVertical, Pencil, Star, Trash2 } from 'lucide-react';
import { useEscapeKey } from '../hooks/useEscapeKey.ts';
import { useOutsideClick } from '../hooks/useOutsideClick.ts';
import { formatShortDateTime, getSafeExternalUrl } from '../lib/urlUtils.ts';
import type { Bookmark, Category } from '../types/bookmark.ts';

const NON_COLLAPSING_TARGET_SELECTOR =
  'article, button, a, input, textarea, select, [role="menu"], [role="dialog"], [role="listbox"]';

const CARD_INTERACTIVE_SELECTOR = 'button, a, [role="menu"]';

function getColumnCount(): number {
  if (typeof window === 'undefined' || !window.matchMedia) return 1;
  if (window.matchMedia('(min-width: 1024px)').matches) return 3;
  if (window.matchMedia('(min-width: 768px)').matches) return 2;
  return 1;
}

function useColumnCount(): number {
  const [count, setCount] = useState<number>(getColumnCount);

  useEffect(() => {
    if (typeof window === 'undefined' || !window.matchMedia) return;
    const mdQuery = window.matchMedia('(min-width: 768px)');
    const lgQuery = window.matchMedia('(min-width: 1024px)');
    const update = () => setCount(getColumnCount());

    mdQuery.addEventListener('change', update);
    lgQuery.addEventListener('change', update);
    return () => {
      mdQuery.removeEventListener('change', update);
      lgQuery.removeEventListener('change', update);
    };
  }, []);

  return count;
}

function hasActiveTextSelection(): boolean {
  return typeof window !== 'undefined' && Boolean(window.getSelection()?.toString());
}

interface BookmarkCardProps {
  bookmark: Bookmark;
  category?: Category;
  isExpanded: boolean;
  isMenuOpen: boolean;
  openMenuRef: RefObject<HTMLDivElement | null>;
  onToggleExpand: (id: string) => void;
  onToggleMenu: (id: string) => void;
  onCloseMenu: () => void;
  onSelectCategory: (categoryId: string) => void;
  onToggleFavorite: (bookmark: Bookmark) => void;
  onCopyLink: (bookmark: Bookmark) => void;
  onEdit: (bookmark: Bookmark) => void;
  onDelete: (bookmark: Bookmark) => void;
}

function BookmarkCard({
  bookmark,
  category,
  isExpanded,
  isMenuOpen,
  openMenuRef,
  onToggleExpand,
  onToggleMenu,
  onCloseMenu,
  onSelectCategory,
  onToggleFavorite,
  onCopyLink,
  onEdit,
  onDelete,
}: BookmarkCardProps) {
  const safeUrl = getSafeExternalUrl(bookmark.url);

  return (
    <article
      onClick={(e) => {
        const target = e.target;
        if (target instanceof Element && target.closest(CARD_INTERACTIVE_SELECTOR)) {
          return;
        }
        if (hasActiveTextSelection()) {
          return;
        }
        onToggleExpand(bookmark.id);
      }}
      className={`group cursor-pointer rounded-[18px] border border-[var(--color-border-hairline)] bg-[var(--color-surface)] p-6 flex flex-col ${
        isExpanded ? 'gap-3.5' : ''
      } ${isMenuOpen ? 'relative z-20' : ''}`}
    >
      <div className="space-y-2.5">
        <div className="flex items-center justify-between gap-3">
          <h3 className="min-w-0 text-[17px] font-semibold leading-snug tracking-[-0.022em] text-[var(--color-ink)] line-clamp-2">
            {bookmark.title}
          </h3>

          <div className="flex items-center gap-0.5 -mr-1.5 shrink-0">
            <button
              type="button"
              onClick={() => onToggleFavorite(bookmark)}
              aria-label={bookmark.is_favorite ? 'Remove from favorites' : 'Add to favorites'}
              className={`flex h-9 w-9 items-center justify-center rounded-lg transition-colors active:scale-95 ${
                bookmark.is_favorite
                  ? 'text-[var(--color-accent-ink)] hover:bg-[var(--color-surface-subtle)]'
                  : 'text-[var(--color-ink-muted)] hover:bg-[var(--color-surface-subtle)] hover:text-[var(--color-ink)]'
              }`}
            >
              <Star
                className="w-4 h-4"
                fill={bookmark.is_favorite ? 'currentColor' : 'none'}
                aria-hidden="true"
              />
            </button>

            <div ref={isMenuOpen ? openMenuRef : null} className="relative">
              <button
                type="button"
                aria-haspopup="menu"
                aria-expanded={isMenuOpen}
                aria-label={`Actions for ${bookmark.title}`}
                onClick={() => onToggleMenu(bookmark.id)}
                className="flex h-9 w-9 items-center justify-center rounded-lg text-[var(--color-ink-muted)] hover:bg-[var(--color-surface-subtle)] hover:text-[var(--color-ink)] transition-colors active:scale-95"
              >
                <MoreVertical className="w-4 h-4" aria-hidden="true" />
              </button>

              {isMenuOpen && (
                <div
                  role="menu"
                  aria-label={`Actions for ${bookmark.title}`}
                  className="animate-form-in absolute right-0 top-full z-20 mt-1.5 flex items-center gap-0.5 rounded-[14px] border border-[var(--color-border-hairline)] bg-[var(--color-surface)] p-1 shadow-md"
                >
                  <button
                    type="button"
                    role="menuitem"
                    aria-label={`Copy link for ${bookmark.title}`}
                    title="Copy link"
                    onClick={() => {
                      onCloseMenu();
                      onCopyLink(bookmark);
                    }}
                    className="flex h-9 w-9 items-center justify-center rounded-lg text-[var(--color-ink-muted)] hover:bg-[var(--color-surface-subtle)] hover:text-[var(--color-ink)] transition-colors active:scale-95"
                  >
                    <Copy className="w-4 h-4" aria-hidden="true" />
                  </button>

                  <button
                    type="button"
                    role="menuitem"
                    aria-label={`Edit ${bookmark.title}`}
                    title="Edit"
                    onClick={() => {
                      onCloseMenu();
                      onEdit(bookmark);
                    }}
                    className="flex h-9 w-9 items-center justify-center rounded-lg text-[var(--color-ink-muted)] hover:bg-[var(--color-surface-subtle)] hover:text-[var(--color-ink)] transition-colors active:scale-95"
                  >
                    <Pencil className="w-4 h-4" aria-hidden="true" />
                  </button>

                  <button
                    type="button"
                    role="menuitem"
                    aria-label={`Delete ${bookmark.title}`}
                    title="Delete"
                    onClick={() => {
                      onCloseMenu();
                      onDelete(bookmark);
                    }}
                    className="flex h-9 w-9 items-center justify-center rounded-lg text-[var(--color-ink-muted)] hover:bg-[var(--color-danger-soft)] hover:text-[var(--color-danger)] transition-colors active:scale-95"
                  >
                    <Trash2 className="w-4 h-4" aria-hidden="true" />
                  </button>
                </div>
              )}
            </div>
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-x-2 gap-y-0.5 text-xs text-[var(--color-ink-muted)]">
          {category ? (
            <button
              type="button"
              onClick={() => onSelectCategory(category.id)}
              className="font-medium text-[var(--color-ink-muted)] hover:text-[var(--color-accent-ink)] transition-colors active:scale-95"
            >
              {category.name}
            </button>
          ) : (
            <span className="opacity-75">Uncategorized</span>
          )}
          {safeUrl && (
            <>
              <span aria-hidden="true">·</span>
              <a
                href={safeUrl}
                target="_blank"
                rel="noopener noreferrer"
                aria-label={`Open ${bookmark.title}`}
                className="font-semibold text-[var(--color-accent-ink)] hover:text-[var(--color-forest-hover)] transition-colors"
              >
                Open
              </a>
            </>
          )}
        </div>
      </div>

      {isExpanded && bookmark.note && (
        <div className="animate-form-in">
          <p className="text-[14px] font-normal leading-relaxed text-[var(--color-ink-muted)] break-words">
            {bookmark.note}
          </p>
        </div>
      )}

      {isExpanded && (
        <div className="animate-form-in">
          <p className="font-mono text-xs tabular-nums text-[var(--color-ink-muted)]">
            {formatShortDateTime(bookmark.created_at)}
          </p>
        </div>
      )}
    </article>
  );
}

interface BookmarkViewsProps {
  bookmarks: Bookmark[];
  categoriesById: Map<string, Category>;
  onSelectCategory: (categoryId: string) => void;
  onToggleFavorite: (bookmark: Bookmark) => void;
  onCopyLink: (bookmark: Bookmark) => void;
  onEdit: (bookmark: Bookmark) => void;
  onDelete: (bookmark: Bookmark) => void;
}

export function BookmarkViews({
  bookmarks,
  categoriesById,
  onSelectCategory,
  onToggleFavorite,
  onCopyLink,
  onEdit,
  onDelete,
}: BookmarkViewsProps) {
  const [openMenuId, setOpenMenuId] = useState<string | null>(null);
  const [expandedId, setExpandedId] = useState<string | null>(null);
  const openMenuRef = useRef<HTMLDivElement | null>(null);
  const outsideRefs = useMemo(() => [openMenuRef], []);

  const closeMenu = useCallback(() => setOpenMenuId(null), []);
  useEscapeKey(Boolean(openMenuId), closeMenu);
  useOutsideClick(Boolean(openMenuId), outsideRefs, closeMenu);

  const toggleExpanded = useCallback((id: string) => {
    setExpandedId((prev) => (prev === id ? null : id));
  }, []);

  const toggleMenu = useCallback((id: string) => {
    setOpenMenuId((prev) => (prev === id ? null : id));
  }, []);

  useEffect(() => {
    if (!expandedId) return;

    const handleBlankSpaceClick = (e: MouseEvent) => {
      const target = e.target;
      if (!(target instanceof Element) || !target.isConnected) return;
      if (target.closest(NON_COLLAPSING_TARGET_SELECTOR)) return;
      if (hasActiveTextSelection()) return;
      setExpandedId(null);
    };

    document.addEventListener('click', handleBlankSpaceClick);
    return () => document.removeEventListener('click', handleBlankSpaceClick);
  }, [expandedId]);

  const columnCount = useColumnCount();

  const columns = useMemo(() => {
    const cols: Bookmark[][] = Array.from({ length: columnCount }, () => []);
    bookmarks.forEach((bookmark, index) => {
      cols[index % columnCount].push(bookmark);
    });
    return cols;
  }, [bookmarks, columnCount]);

  return (
    <div className="flex items-start gap-5">
      {columns.map((columnBookmarks, colIndex) => (
        <div key={colIndex} className="flex-1 min-w-0 flex flex-col gap-5">
          {columnBookmarks.map((bookmark) => (
            <BookmarkCard
              key={bookmark.id}
              bookmark={bookmark}
              category={bookmark.category_id ? categoriesById.get(bookmark.category_id) : undefined}
              isExpanded={expandedId === bookmark.id}
              isMenuOpen={openMenuId === bookmark.id}
              openMenuRef={openMenuRef}
              onToggleExpand={toggleExpanded}
              onToggleMenu={toggleMenu}
              onCloseMenu={closeMenu}
              onSelectCategory={onSelectCategory}
              onToggleFavorite={onToggleFavorite}
              onCopyLink={onCopyLink}
              onEdit={onEdit}
              onDelete={onDelete}
            />
          ))}
        </div>
      ))}
    </div>
  );
}
