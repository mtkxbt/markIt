import { useMemo, useState } from 'react';
import { LogOut, Plus, Search, X } from 'lucide-react';
import type { Category, ScopeFilter } from '../types/bookmark.ts';
import { Tooltip } from './Tooltip.tsx';

interface TaxonomyRailProps {
  totalCount: number;
  favoritesCount: number;
  uncategorizedCount: number;
  categories: Category[];
  categoryCounts: Map<string, number>;
  activeScope: ScopeFilter;
  selectedCategoryId: string | null;
  onSelectScope: (scope: ScopeFilter) => void;
  onSelectCategory: (categoryId: string | null) => void;
  onOpenCategoryManager: () => void;
  onSignOut: () => void;
  onCloseMobile?: () => void;
}

export function TaxonomyRail({
  totalCount,
  favoritesCount,
  uncategorizedCount,
  categories,
  categoryCounts,
  activeScope,
  selectedCategoryId,
  onSelectScope,
  onSelectCategory,
  onOpenCategoryManager,
  onSignOut,
  onCloseMobile,
}: TaxonomyRailProps) {
  const [categoryQuery, setCategoryQuery] = useState('');

  const filteredCategories = useMemo(() => {
    const q = categoryQuery.trim().toLowerCase();
    if (!q) return categories;
    return categories.filter((cat) => cat.name.toLowerCase().includes(q));
  }, [categories, categoryQuery]);

  return (
    <div className="flex flex-col h-full bg-[var(--color-surface)] text-[var(--color-ink)]">
      {onCloseMobile && (
        <div className="flex items-center h-16 px-5 border-b border-[var(--color-border-hairline)] lg:hidden">
          <span className="font-logo text-[19px] font-semibold tracking-[-0.02em] text-[var(--color-ink)]">
            markIt
          </span>
        </div>
      )}

      <div className="flex-1 overflow-y-auto px-4 py-5 space-y-4">
        {/* Library Views */}
        <section>
          <div className="space-y-1">
            {(
              [
                { id: 'all', label: 'Bookmarks', count: totalCount },
                { id: 'favorites', label: 'Favorites', count: favoritesCount },
                { id: 'uncategorized', label: 'Uncategorized', count: uncategorizedCount },
              ] as const
            ).map((item) => {
              const isSelected =
                item.id === 'all'
                  ? activeScope === 'all' && selectedCategoryId === null
                  : activeScope === item.id;

              return (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => {
                    onSelectScope(item.id);
                    onSelectCategory(null);
                    onCloseMobile?.();
                  }}
                  className={`w-full flex items-center justify-between px-3 py-2 text-[14px] rounded-[11px] transition-colors active:scale-95 ${
                    isSelected
                      ? 'bg-[var(--color-forest-soft)] text-[var(--color-accent-ink)] font-semibold'
                      : 'font-medium text-[var(--color-ink-muted)] hover:text-[var(--color-ink)] hover:bg-[var(--color-surface-subtle)]'
                  }`}
                >
                  <span>{item.label}</span>
                  <span
                    className={`font-mono text-[11px] tabular-nums px-2 py-0.5 rounded-full ${
                      isSelected
                        ? 'bg-[var(--color-forest-soft)] text-[var(--color-accent-ink)]'
                        : 'text-[var(--color-ink-muted)]'
                    }`}
                  >
                    {item.count}
                  </span>
                </button>
              );
            })}
          </div>
        </section>

        {/* Categories */}
        <section className="pt-4 border-t border-[var(--color-border-hairline)] space-y-2.5">
          <div className="flex items-center gap-2">
            <div className="relative flex-1 min-w-0">
              <Search
                className="w-3.5 h-3.5 text-[var(--color-ink-muted)] absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none"
                aria-hidden="true"
              />
              <input
                type="text"
                role="searchbox"
                aria-label="Search Category"
                value={categoryQuery}
                onChange={(e) => setCategoryQuery(e.target.value)}
                onKeyDown={(e) => {
                  if (e.key === 'Escape' && categoryQuery) {
                    e.preventDefault();
                    e.stopPropagation();
                    setCategoryQuery('');
                  }
                }}
                placeholder="Search Category"
                className={`w-full h-9 pl-8 ${categoryQuery ? 'pr-7' : 'pr-3'} text-[13px] bg-[var(--color-canvas)]/45 border border-[var(--color-border-hairline)] rounded-full text-[var(--color-ink)] placeholder:text-[var(--color-ink-muted)]/70 focus:outline-none focus:border-[var(--color-focus-ring)]`}
              />
              {categoryQuery && (
                <button
                  type="button"
                  onClick={() => setCategoryQuery('')}
                  aria-label="Clear category search"
                  className="absolute right-1.5 top-1/2 -translate-y-1/2 flex h-6 w-6 items-center justify-center rounded-full text-[var(--color-ink-muted)] hover:bg-[var(--color-surface-subtle)] hover:text-[var(--color-ink)] transition-colors active:scale-95"
                >
                  <X className="w-3.5 h-3.5" aria-hidden="true" />
                </button>
              )}
            </div>

            <Tooltip label="Create category" align="right" className="shrink-0">
              <button
                type="button"
                onClick={onOpenCategoryManager}
                aria-label="Create category"
                className="flex h-9 w-9 items-center justify-center rounded-full border border-dashed border-[var(--color-border-hairline)] text-[var(--color-ink-muted)] hover:border-[var(--color-focus-ring)] hover:text-[var(--color-accent-ink)] transition-colors active:scale-95"
              >
                <Plus className="w-4 h-4" aria-hidden="true" />
              </button>
            </Tooltip>
          </div>

          {categories.length > 0 && filteredCategories.length === 0 ? (
            <p className="px-3 py-2 text-xs text-[var(--color-ink-muted)]">
              No matching categories
            </p>
          ) : (
            filteredCategories.length > 0 && (
              <div className="space-y-1">
                {filteredCategories.map((cat) => {
                  const isSelected = selectedCategoryId === cat.id;
                  const count = categoryCounts.get(cat.id) ?? 0;
                  return (
                    <button
                      key={cat.id}
                      type="button"
                      onClick={() => {
                        onSelectScope('all');
                        onSelectCategory(isSelected ? null : cat.id);
                        onCloseMobile?.();
                      }}
                      className={`w-full flex items-center justify-between gap-2 px-3 py-2 text-[14px] rounded-[11px] transition-colors active:scale-95 ${
                        isSelected
                          ? 'bg-[var(--color-forest-soft)] text-[var(--color-accent-ink)] font-semibold'
                          : 'font-medium text-[var(--color-ink-muted)] hover:text-[var(--color-ink)] hover:bg-[var(--color-surface-subtle)]'
                      }`}
                    >
                      <span className="truncate">{cat.name}</span>
                      <span
                        className={`font-mono text-[11px] tabular-nums px-2 py-0.5 rounded-full shrink-0 ${
                          isSelected
                            ? 'bg-[var(--color-forest-soft)] text-[var(--color-accent-ink)]'
                            : 'text-[var(--color-ink-muted)]'
                        }`}
                      >
                        {count}
                      </span>
                    </button>
                  );
                })}
              </div>
            )
          )}
        </section>
      </div>

      {/* Sign Out Footer */}
      <div className="px-4 py-4 border-t border-[var(--color-border-hairline)] bg-[var(--color-surface)]">
        <button
          type="button"
          onClick={onSignOut}
          className="w-full min-h-[40px] inline-flex items-center justify-center gap-2 px-3 py-2 text-[14px] font-medium text-[var(--color-ink-muted)] hover:text-[var(--color-ink)] bg-[var(--color-pearl)] border border-[var(--color-border-hairline)] hover:bg-[var(--color-surface-subtle)] rounded-[11px] transition-colors active:scale-95 whitespace-nowrap"
        >
          <LogOut className="w-4 h-4" aria-hidden="true" />
          <span>Sign out</span>
        </button>
      </div>
    </div>
  );
}
