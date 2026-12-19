import { TopBar } from './TopBar.tsx';

export function AuthLoadingSkeleton() {
  return (
    <div className="min-h-screen bg-[var(--color-canvas)] flex items-center justify-center px-4">
      <div className="w-full max-w-sm rounded-[18px] border border-[var(--color-border-hairline)] bg-[var(--color-surface)] p-8 space-y-4">
        <div className="h-6 w-24 mx-auto bg-[var(--color-surface-subtle)] rounded-md animate-pulse" />
        <div className="h-11 w-full bg-[var(--color-surface-subtle)] rounded-[11px] animate-pulse" />
        <div className="h-11 w-full bg-[var(--color-surface-subtle)] rounded-[11px] animate-pulse" />
      </div>
    </div>
  );
}

export function BookmarkGridSkeleton() {
  return (
    <div className="grid grid-cols-1 items-start gap-5 md:grid-cols-2 lg:grid-cols-3">
      {[0, 1, 2, 3, 4, 5].map((n) => (
        <div
          key={n}
          className="rounded-[18px] border border-[var(--color-border-hairline)] bg-[var(--color-surface)] p-6 space-y-2.5"
        >
          <div className="flex items-center justify-between gap-3">
            <div className="h-5 w-3/4 bg-[var(--color-surface-subtle)] rounded-md animate-pulse" />
            <div className="flex items-center gap-0.5 -mr-1.5 shrink-0">
              <div className="h-9 w-9 bg-[var(--color-surface-subtle)] rounded-lg animate-pulse" />
              <div className="h-9 w-9 bg-[var(--color-surface-subtle)] rounded-lg animate-pulse" />
            </div>
          </div>
          <div className="h-3.5 w-1/3 bg-[var(--color-surface-subtle)] rounded-md animate-pulse" />
        </div>
      ))}
    </div>
  );
}

interface VaultWorkspaceSkeletonProps {
  theme: 'light' | 'dark';
  onToggleTheme: () => void;
}

export function VaultWorkspaceSkeleton({ theme, onToggleTheme }: VaultWorkspaceSkeletonProps) {
  return (
    <div className="min-h-screen bg-[var(--color-canvas)] text-[var(--color-ink)] flex flex-col">
      <TopBar
        theme={theme}
        onToggleTheme={onToggleTheme}
        onOpenLibrary={() => {}}
        onSelectAll={() => {}}
      />
      <div className="flex-1 w-full flex">
        <aside className="hidden lg:block w-[264px] shrink-0 border-r border-[var(--color-border-hairline)] bg-[var(--color-surface)] p-4 space-y-3">
          <div className="h-9 w-full rounded-[11px] bg-[var(--color-surface-subtle)] animate-pulse" />
          <div className="h-9 w-full rounded-[11px] bg-[var(--color-surface-subtle)] animate-pulse" />
          <div className="h-9 w-full rounded-[11px] bg-[var(--color-surface-subtle)] animate-pulse" />
        </aside>
        <main className="flex-1 min-w-0 flex flex-col px-4 pt-6 pb-16 sm:px-6 lg:px-8 space-y-6">
          <div className="flex items-center justify-end gap-3">
            <div className="h-11 w-full max-w-sm rounded-full bg-[var(--color-surface-subtle)] animate-pulse" />
            <div className="h-11 w-11 shrink-0 rounded-full bg-[var(--color-surface-subtle)] animate-pulse" />
          </div>
          <BookmarkGridSkeleton />
        </main>
      </div>
    </div>
  );
}
