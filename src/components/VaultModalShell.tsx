import { type FormEvent, type ReactNode } from 'react';
import { Loader2, X } from 'lucide-react';
import { useEscapeKey } from '../hooks/useEscapeKey.ts';

interface VaultModalShellProps {
  isOpen: boolean;
  titleId: string;
  title: string;
  closeLabel?: string;
  onClose: () => void;
  onSubmit?: (e: FormEvent) => void;
  error?: string | null;
  saving?: boolean;
  submitLabel?: string;
  maxWidthClass?: string;
  headerActions?: ReactNode;
  hideFooter?: boolean;
  children: ReactNode;
}

export function VaultModalShell({
  isOpen,
  titleId,
  title,
  closeLabel = 'Close modal',
  onClose,
  onSubmit,
  error,
  saving = false,
  submitLabel = 'Save',
  maxWidthClass = 'max-w-lg',
  headerActions,
  hideFooter = false,
  children,
}: VaultModalShellProps) {
  useEscapeKey(isOpen, onClose);

  if (!isOpen) return null;

  const content = (
    <>
      {error && (
        <div
          role="alert"
          className="rounded-[11px] bg-[var(--color-danger-soft)] px-3.5 py-2.5 text-xs font-semibold leading-relaxed text-[var(--color-danger)]"
        >
          {error}
        </div>
      )}
      {children}
      {!hideFooter && (
        <div className="grid grid-cols-2 gap-2.5">
          <button
            type="button"
            onClick={onClose}
            className="w-full min-h-[40px] px-4 text-[14px] font-semibold text-[var(--color-ink-muted)] hover:text-[var(--color-ink)] bg-[var(--color-pearl)] border border-[var(--color-border-hairline)] rounded-full transition-all active:scale-95"
          >
            Cancel
          </button>
          <button
            type="submit"
            disabled={saving}
            className="w-full inline-flex items-center justify-center gap-2 min-h-[40px] px-5 text-[14px] font-semibold text-[var(--color-on-forest)] bg-[var(--color-forest)] hover:bg-[var(--color-forest-hover)] border border-[var(--color-forest-border)] disabled:opacity-60 rounded-full transition-all active:scale-95"
          >
            {saving ? (
              <Loader2 className="h-[18px] w-[18px] animate-spin" aria-hidden="true" />
            ) : (
              submitLabel
            )}
          </button>
        </div>
      )}
    </>
  );

  return (
    <div
      className="animate-modal-backdrop fixed inset-0 z-50 flex items-center justify-center p-4 bg-[var(--color-backdrop)]"
      onMouseDown={(e) => {
        if (e.target === e.currentTarget) onClose();
      }}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-labelledby={titleId}
        className={`animate-modal-panel w-full ${maxWidthClass} max-h-[90vh] flex flex-col rounded-[18px] border border-[var(--color-border-hairline)] bg-[var(--color-surface)] shadow-md overflow-hidden`}
      >
        <div className="px-6 py-4 border-b border-[var(--color-border-hairline)] flex items-center justify-between gap-4 shrink-0">
          <h2
            id={titleId}
            className="text-[17px] font-semibold leading-snug tracking-[-0.022em] text-[var(--color-ink)]"
          >
            {title}
          </h2>
          <div className="flex items-center gap-1.5 shrink-0">
            {headerActions}
            <button
              type="button"
              onClick={onClose}
              aria-label={closeLabel}
              className="flex h-9 w-9 items-center justify-center rounded-lg text-[var(--color-ink-muted)] hover:bg-[var(--color-surface-subtle)] hover:text-[var(--color-ink)] transition-colors active:scale-95"
            >
              <X className="w-4 h-4" />
            </button>
          </div>
        </div>

        {onSubmit ? (
          <form onSubmit={onSubmit} noValidate className="p-6 space-y-3.5 overflow-y-auto">
            {content}
          </form>
        ) : (
          <div className="p-6 space-y-3.5 overflow-y-auto">{content}</div>
        )}
      </div>
    </div>
  );
}
