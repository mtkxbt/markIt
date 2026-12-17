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
          className="rounded-[18px] border border-[var(--color-border-hairline)] bg-[var(--color-surface)] p-6 space-y-4"
        >
          <div className="space-y-2.5">
            <div className="flex items-start justify-between gap-3">
              <div className="h-5 w-3/4 bg-[var(--color-surface-subtle)] rounded-md animate-pulse" />
              <div className="flex items-center gap-0.5 -mr-1.5 -mt-1 shrink-0">
                <div className="h-9 w-9 bg-[var(--color-surface-subtle)] rounded-lg animate-pulse" />
                <div className="h-9 w-9 bg-[var(--color-surface-subtle)] rounded-lg animate-pulse" />
                <div className="h-9 w-9 bg-[var(--color-surface-subtle)] rounded-lg animate-pulse" />
              </div>
            </div>
            <div className="h-3.5 w-1/2 bg-[var(--color-surface-subtle)] rounded-md animate-pulse" />
          </div>
          <div className="pt-3 border-t border-[var(--color-border-hairline)] flex items-center justify-between gap-3">
            <div className="h-4 w-12 bg-[var(--color-surface-subtle)] rounded-md animate-pulse" />
            <div className="h-4 w-4 bg-[var(--color-surface-subtle)] rounded-md animate-pulse" />
          </div>
        </div>
      ))}
    </div>
  );
}
