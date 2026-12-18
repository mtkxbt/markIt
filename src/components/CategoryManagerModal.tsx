import { useEffect, useState, type FormEvent } from 'react';
import { Check, Pencil, Trash2, X } from 'lucide-react';
import { formatSupabaseError } from '../lib/bookmarkService.ts';
import type { Category } from '../types/bookmark.ts';
import { VaultModalShell } from './VaultModalShell.tsx';

interface CategoryManagerModalProps {
  isOpen: boolean;
  categories: Category[];
  categoryCounts: Map<string, number>;
  onClose: () => void;
  onCreate: (name: string) => Promise<Category>;
  onRename: (categoryId: string, name: string) => Promise<void>;
  onDelete: (categoryId: string) => Promise<void>;
}

export function CategoryManagerModal({
  isOpen,
  categories,
  categoryCounts,
  onClose,
  onCreate,
  onRename,
  onDelete,
}: CategoryManagerModalProps) {
  const [newName, setNewName] = useState('');
  const [editingId, setEditingId] = useState<string | null>(null);
  const [editingName, setEditingName] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!isOpen) return;
    setError(null);
    setEditingId(null);
    setEditingName('');
    setNewName('');
  }, [isOpen]);

  const handleCreate = async (e: FormEvent) => {
    e.preventDefault();
    if (!newName.trim()) return;
    setError(null);
    setBusy(true);
    try {
      await onCreate(newName.trim());
      setNewName('');
    } catch (err) {
      setError(formatSupabaseError(err, 'Failed to create category.'));
    } finally {
      setBusy(false);
    }
  };

  const handleRenameSubmit = async (categoryId: string) => {
    if (!editingName.trim()) return;
    setError(null);
    setBusy(true);
    try {
      await onRename(categoryId, editingName.trim());
      setEditingId(null);
      setEditingName('');
    } catch (err) {
      setError(formatSupabaseError(err, 'Failed to rename category.'));
    } finally {
      setBusy(false);
    }
  };

  const handleDelete = async (categoryId: string) => {
    setError(null);
    setBusy(true);
    try {
      await onDelete(categoryId);
    } catch (err) {
      setError(formatSupabaseError(err, 'Failed to delete category.'));
    } finally {
      setBusy(false);
    }
  };

  return (
    <VaultModalShell
      isOpen={isOpen}
      titleId="category-modal-title"
      title="Manage Categories"
      closeLabel="Close category manager"
      onClose={onClose}
      error={error}
      maxWidthClass="max-w-lg"
      hideFooter
    >
      <form onSubmit={handleCreate} className="flex flex-col gap-2 sm:flex-row sm:items-center">
        <input
          type="text"
          maxLength={40}
          value={newName}
          onChange={(e) => setNewName(e.target.value)}
          placeholder="New category"
          className="w-full sm:flex-1 h-11 px-3.5 text-[15px] bg-[var(--color-canvas)]/45 border border-[var(--color-border-hairline)] rounded-[11px] text-[var(--color-ink)] placeholder:text-[var(--color-ink-muted)]/70 focus:outline-none focus:border-[var(--color-focus-ring)]"
        />
        <button
          type="submit"
          disabled={busy || !newName.trim()}
          className="w-full sm:w-auto inline-flex items-center justify-center min-h-[44px] px-5 text-[14px] font-semibold text-[var(--color-on-forest)] bg-[var(--color-forest)] hover:bg-[var(--color-forest-hover)] border border-[var(--color-forest-border)] disabled:opacity-50 rounded-full transition-colors active:scale-95 whitespace-nowrap shrink-0"
        >
          <span>Add</span>
        </button>
      </form>

      {categories.length === 0 ? (
        <p className="text-[14px] text-[var(--color-ink-muted)] py-5 text-center border border-dashed border-[var(--color-border-hairline)] rounded-[11px]">
          No categories yet.
        </p>
      ) : (
        <ul className="divide-y divide-[var(--color-border-hairline)] border border-[var(--color-border-hairline)] rounded-[11px] overflow-hidden">
          {categories.map((cat) => {
            const count = categoryCounts.get(cat.id) ?? 0;
            const isEditing = editingId === cat.id;

            return (
              <li key={cat.id} className="px-4 py-3 flex items-center justify-between gap-3">
                {isEditing ? (
                  <div className="flex-1 flex items-center gap-2">
                    <input
                      type="text"
                      maxLength={40}
                      autoFocus
                      value={editingName}
                      onChange={(e) => setEditingName(e.target.value)}
                      onKeyDown={(e) => {
                        if (e.key === 'Enter') {
                          e.preventDefault();
                          void handleRenameSubmit(cat.id);
                        } else if (e.key === 'Escape') {
                          e.preventDefault();
                          e.stopPropagation();
                          setEditingId(null);
                        }
                      }}
                      className="flex-1 px-2.5 py-1.5 text-[14px] bg-[var(--color-canvas)]/45 border border-[var(--color-focus-ring)] rounded-lg text-[var(--color-ink)] focus:outline-none"
                    />
                    <button
                      type="button"
                      disabled={busy}
                      onClick={() => void handleRenameSubmit(cat.id)}
                      aria-label="Save category name"
                      className="flex h-8 w-8 items-center justify-center rounded-lg text-[var(--color-accent-ink)] hover:bg-[var(--color-forest-soft)] transition-colors active:scale-95"
                    >
                      <Check className="w-4 h-4" />
                    </button>
                    <button
                      type="button"
                      onClick={() => setEditingId(null)}
                      aria-label="Cancel rename"
                      className="flex h-8 w-8 items-center justify-center rounded-lg text-[var(--color-ink-muted)] hover:bg-[var(--color-surface-subtle)] hover:text-[var(--color-ink)] transition-colors active:scale-95"
                    >
                      <X className="w-4 h-4" />
                    </button>
                  </div>
                ) : (
                  <>
                    <div className="min-w-0 flex items-center gap-2">
                      <span className="text-[14px] leading-5 font-medium text-[var(--color-ink)] truncate">
                        {cat.name}
                      </span>
                      <span className="font-mono text-[11px] tabular-nums px-2 py-0.5 rounded-full bg-[var(--color-forest-soft)] text-[var(--color-accent-ink)] shrink-0">
                        {count}
                      </span>
                    </div>
                    <div className="flex items-center gap-1 shrink-0">
                      <button
                        type="button"
                        onClick={() => {
                          setEditingId(cat.id);
                          setEditingName(cat.name);
                        }}
                        aria-label={`Rename ${cat.name}`}
                        className="flex h-8 w-8 items-center justify-center rounded-lg text-[var(--color-ink-muted)] hover:bg-[var(--color-surface-subtle)] hover:text-[var(--color-ink)] transition-colors active:scale-95"
                      >
                        <Pencil className="w-4 h-4" />
                      </button>
                      <button
                        type="button"
                        disabled={busy}
                        onClick={() => void handleDelete(cat.id)}
                        aria-label={`Delete ${cat.name}`}
                        className="flex h-8 w-8 items-center justify-center rounded-lg text-[var(--color-ink-muted)] hover:bg-[var(--color-danger-soft)] hover:text-[var(--color-danger)] transition-colors active:scale-95"
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>
                    </div>
                  </>
                )}
              </li>
            );
          })}
        </ul>
      )}
    </VaultModalShell>
  );
}
