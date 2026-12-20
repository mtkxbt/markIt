import { useRef, type RefObject } from 'react';
import { Plus, Search, X } from 'lucide-react';
import { Tooltip } from './Tooltip.tsx';

interface SearchAddBarProps {
  query: string;
  onQueryChange: (value: string) => void;
  onAddClick: () => void;
  searchInputRef?: RefObject<HTMLInputElement | null>;
}

export function SearchAddBar({
  query,
  onQueryChange,
  onAddClick,
  searchInputRef,
}: SearchAddBarProps) {
  const internalRef = useRef<HTMLInputElement>(null);
  const inputRef = searchInputRef ?? internalRef;

  return (
    <div className="flex items-center justify-end gap-3">
      <div className="relative flex-1 sm:flex-none sm:w-80 md:w-96">
        <Search
          className="w-4 h-4 text-[var(--color-ink-muted)] absolute left-3.5 top-1/2 -translate-y-1/2 pointer-events-none"
          aria-hidden="true"
        />
        <label htmlFor="bookmark-search" className="sr-only">
          Search
        </label>
        <input
          ref={inputRef}
          id="bookmark-search"
          type="text"
          role="searchbox"
          title="Search (/)"
          value={query}
          onChange={(e) => onQueryChange(e.target.value)}
          onKeyDown={(e) => {
            if (e.key === 'Escape') {
              e.preventDefault();
              if (query) {
                onQueryChange('');
              } else {
                inputRef.current?.blur();
              }
            }
          }}
          placeholder="Search"
          className={`w-full h-11 pl-10 ${query ? 'pr-11' : 'pr-4'} text-[15px] font-normal tracking-[-0.014em] bg-[var(--color-surface)] border border-[var(--color-border-hairline)] rounded-full text-[var(--color-ink)] placeholder:text-[var(--color-ink-muted)]/70 focus:outline-none focus:border-[var(--color-focus-ring)]`}
        />
        {query && (
          <button
            type="button"
            onClick={() => {
              onQueryChange('');
              inputRef.current?.focus();
            }}
            aria-label="Clear search"
            className="absolute right-1.5 top-1/2 -translate-y-1/2 flex h-8 w-8 items-center justify-center rounded-full text-[var(--color-ink-muted)] hover:bg-[var(--color-surface-subtle)] hover:text-[var(--color-ink)] transition-colors active:scale-95"
          >
            <X className="w-4 h-4" aria-hidden="true" />
          </button>
        )}
      </div>

      <Tooltip label="Add bookmark (N)" align="right" className="shrink-0">
        <button
          type="button"
          onClick={onAddClick}
          aria-label="Add Bookmark"
          className="flex h-11 w-11 items-center justify-center text-[var(--color-on-forest)] bg-[var(--color-forest)] hover:bg-[var(--color-forest-hover)] border border-[var(--color-forest-border)] rounded-full transition-colors active:scale-95"
        >
          <Plus className="w-5 h-5" aria-hidden="true" />
        </button>
      </Tooltip>
    </div>
  );
}
