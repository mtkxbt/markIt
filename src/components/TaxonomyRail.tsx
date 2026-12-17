import { LogOut, Plus } from 'lucide-react';
import type { Category, ScopeFilter } from '../types/bookmark.ts';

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
        <section className="pt-4 border-t border-[var(--color-border-hairline)]">
          {categories.length === 0 ? (
            <button
              type="button"
              onClick={onOpenCategoryManager}
              className="w-full flex items-center gap-2 px-3 py-2 text-[14px] font-medium text-[var(--color-ink-muted)] hover:text-[var(--color-accent-ink)] border border-dashed border-[var(--color-border-hairline)] rounded-[11px] transition-colors active:scale-95"
            >
              <Plus className="w-3.5 h-3.5 shrink-0" aria-hidden="true" />
              <span>Create category</span>
            </button>
          ) : (
            <div className="space-y-1">
              {categories.map((cat) => {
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
