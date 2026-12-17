import { useEscapeKey } from '../hooks/useEscapeKey.ts';

interface ConfirmDialogProps {
  isOpen: boolean;
  title: string;
  confirmLabel?: string;
  onCancel: () => void;
  onConfirm: () => void;
}

export function ConfirmDialog({
  isOpen,
  title,
  confirmLabel = 'Delete',
  onCancel,
  onConfirm,
}: ConfirmDialogProps) {
  useEscapeKey(isOpen, onCancel);

  if (!isOpen) return null;

  return (
    <div
      className="animate-modal-backdrop fixed inset-0 z-50 flex items-center justify-center bg-[var(--color-backdrop)] px-4"
      onMouseDown={(e) => {
        if (e.target === e.currentTarget) onCancel();
      }}
    >
      <div
        role="alertdialog"
        aria-modal="true"
        aria-labelledby="delete-dialog-title"
        className="animate-modal-panel w-full max-w-sm rounded-[18px] border border-[var(--color-border-hairline)] bg-[var(--color-surface)] p-6 text-center shadow-md"
      >
        <h2
          id="delete-dialog-title"
          className="text-[17px] font-semibold tracking-[-0.022em] text-[var(--color-ink)]"
        >
          {title}
        </h2>
        <div className="mt-5 grid grid-cols-2 gap-2.5">
          <button
            type="button"
            onClick={onCancel}
            className="w-full inline-flex items-center justify-center min-h-[40px] px-4 text-[14px] font-semibold text-[var(--color-ink-muted)] hover:text-[var(--color-ink)] bg-[var(--color-pearl)] border border-[var(--color-border-hairline)] rounded-full transition-colors active:scale-95"
          >
            Cancel
          </button>
          <button
            type="button"
            onClick={onConfirm}
            className="w-full inline-flex items-center justify-center min-h-[40px] rounded-full bg-[var(--color-danger-fill)] px-5 text-[14px] font-semibold text-white transition-all hover:opacity-90 active:scale-95"
          >
            {confirmLabel}
          </button>
        </div>
      </div>
    </div>
  );
}
