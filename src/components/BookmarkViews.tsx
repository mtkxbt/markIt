import { useState } from 'react';
import { ChevronDown, Pencil, Star, Trash2 } from 'lucide-react';
import { formatShortDateTime, getSafeExternalUrl } from '../lib/urlUtils.ts';
import type { Bookmark, Category } from '../types/bookmark.ts';

interface BookmarkViewsProps {
  bookmarks: Bookmark[];
  categoriesById: Map<string, Category>;
  onSelectCategory: (categoryId: string) => void;
  onToggleFavorite: (bookmark: Bookmark) => void;
  onEdit: (bookmark: Bookmark) => void;
  onDelete: (bookmark: Bookmark) => void;
}

export function BookmarkViews({
  bookmarks,
  categoriesById,
  onSelectCategory,
  onToggleFavorite,
  onEdit,
  onDelete,
}: BookmarkViewsProps) {
  const [openMoreId, setOpenMoreId] = useState<string | null>(null);

  return (
    <div className="grid grid-cols-1 items-start gap-5 md:grid-cols-2 lg:grid-cols-3">
      {bookmarks.map((bookmark) => {
        const category = bookmark.category_id
          ? categoriesById.get(bookmark.category_id)
          : undefined;
        const safeUrl = getSafeExternalUrl(bookmark.url);
        const isMoreOpen = openMoreId === bookmark.id;

        return (
          <article
            key={bookmark.id}
            className="group rounded-[18px] border border-[var(--color-border-hairline)] bg-[var(--color-surface)] p-6 flex flex-col justify-between gap-4"
          >
            <div className="space-y-2.5">
              {/* Lead directly with primary title + favorite control */}
              <div className="flex items-start justify-between gap-3">
                <h3 className="text-[17px] font-semibold leading-snug tracking-[-0.022em] text-[var(--color-ink)] line-clamp-2">
                  {bookmark.title}
                </h3>
                <div className="flex items-center gap-0.5 -mr-1.5 -mt-1 shrink-0">
                  <button
                    type="button"
                    onClick={() => onToggleFavorite(bookmark)}
                    aria-label={
                      bookmark.is_favorite ? 'Remove from favorites' : 'Add to favorites'
                    }
                    className={`flex h-9 w-9 items-center justify-center rounded-lg transition-colors active:scale-95 ${
                      bookmark.is_favorite
                        ? 'text-[var(--color-accent-ink)] bg-[var(--color-forest-soft)]'
                        : 'text-[var(--color-ink-muted)] hover:bg-[var(--color-surface-subtle)] hover:text-[var(--color-ink)]'
                    }`}
                  >
                    <Star
                      className="w-4 h-4"
                      fill={bookmark.is_favorite ? 'currentColor' : 'none'}
                    />
                  </button>
                  <button
                    type="button"
                    onClick={() => onEdit(bookmark)}
                    aria-label={`Edit ${bookmark.title}`}
                    className="flex h-9 w-9 items-center justify-center rounded-lg text-[var(--color-ink-muted)] hover:bg-[var(--color-surface-subtle)] hover:text-[var(--color-ink)] transition-colors active:scale-95"
                  >
                    <Pencil className="w-4 h-4" />
                  </button>
                  <button
                    type="button"
                    onClick={() => onDelete(bookmark)}
                    aria-label={`Delete ${bookmark.title}`}
                    className="flex h-9 w-9 items-center justify-center rounded-lg text-[var(--color-ink-muted)] hover:bg-[var(--color-danger-soft)] hover:text-[var(--color-danger)] transition-colors active:scale-95"
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                </div>
              </div>

              {/* Domain + Category + Open metadata row */}
              <div className="flex flex-wrap items-center gap-x-2 gap-y-0.5 text-xs text-[var(--color-ink-muted)]">
                <span className="font-mono truncate max-w-[180px]">{bookmark.domain}</span>
                <span aria-hidden="true">·</span>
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

            <div className="pt-3 border-t border-[var(--color-border-hairline)]">
              <button
                type="button"
                aria-expanded={isMoreOpen}
                aria-controls={`bookmark-more-${bookmark.id}`}
                onClick={() =>
                  setOpenMoreId((prev) => (prev === bookmark.id ? null : bookmark.id))
                }
                className="flex min-h-[36px] w-full items-center justify-between rounded-lg px-1 text-xs font-medium text-[var(--color-ink-muted)] hover:text-[var(--color-ink)] transition-colors"
              >
                <span>More</span>
                <ChevronDown
                  className={`h-4 w-4 transition-transform duration-150 ${
                    isMoreOpen ? 'rotate-180' : ''
                  }`}
                  aria-hidden="true"
                />
              </button>

              {isMoreOpen && (
                <div
                  id={`bookmark-more-${bookmark.id}`}
                  className="mt-2.5 space-y-2 px-1"
                >
                  <p className="font-mono text-xs tabular-nums text-[var(--color-ink-muted)]">
                    {formatShortDateTime(bookmark.created_at)}
                  </p>

                  {bookmark.note && (
                    <p className="text-xs font-normal leading-relaxed text-[var(--color-ink-muted)] break-words">
                      {bookmark.note}
                    </p>
                  )}
                </div>
              )}
            </div>
          </article>
        );
      })}
    </div>
  );
}
