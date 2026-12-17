import { Moon, PanelLeft, Settings2, Sun } from 'lucide-react';

interface TopBarProps {
  theme: 'light' | 'dark';
  onToggleTheme: () => void;
  onOpenLibrary: () => void;
  onOpenCategoryManager: () => void;
  onSelectAll: () => void;
}

export function TopBar({
  theme,
  onToggleTheme,
  onOpenLibrary,
  onOpenCategoryManager,
  onSelectAll,
}: TopBarProps) {
  return (
    <header className="sticky top-0 z-30 border-b border-[var(--color-border-hairline)] bg-[var(--color-surface)]">
      <div className="flex h-16 w-full items-center justify-between gap-4 px-4 sm:px-6 lg:px-8">
        <button
          type="button"
          onClick={onSelectAll}
          className="font-logo text-[19px] font-semibold tracking-[-0.02em] text-[var(--color-ink)] whitespace-nowrap shrink-0 active:scale-95"
        >
          markIt
        </button>

        <div className="flex items-center gap-1.5 shrink-0">
          <button
            type="button"
            onClick={onOpenLibrary}
            aria-label="Open library"
            className="flex h-10 w-10 items-center justify-center rounded-lg bg-[var(--color-surface)] text-[var(--color-ink-muted)] hover:bg-[var(--color-surface-subtle)] hover:text-[var(--color-ink)] transition-colors active:scale-95 lg:hidden"
          >
            <PanelLeft className="h-[18px] w-[18px]" aria-hidden="true" />
          </button>

          <button
            type="button"
            onClick={onOpenCategoryManager}
            aria-label="Manage categories"
            title="Manage categories"
            className="flex h-10 w-10 items-center justify-center rounded-lg bg-[var(--color-surface)] text-[var(--color-ink-muted)] hover:bg-[var(--color-surface-subtle)] hover:text-[var(--color-ink)] transition-colors active:scale-95"
          >
            <Settings2 className="h-[18px] w-[18px]" aria-hidden="true" />
          </button>

          <button
            type="button"
            onClick={onToggleTheme}
            aria-label={theme === 'dark' ? 'Switch to light mode' : 'Switch to dark mode'}
            className="flex h-10 w-10 items-center justify-center rounded-lg bg-[var(--color-surface)] text-[var(--color-ink-muted)] hover:bg-[var(--color-surface-subtle)] hover:text-[var(--color-ink)] transition-colors active:scale-95"
          >
            {theme === 'dark' ? (
              <Sun className="h-[18px] w-[18px]" aria-hidden="true" />
            ) : (
              <Moon className="h-[18px] w-[18px]" aria-hidden="true" />
            )}
          </button>
        </div>
      </div>
    </header>
  );
}
