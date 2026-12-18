import { useEffect, useMemo, useState, type FormEvent } from 'react';
import { AlertTriangle, Star } from 'lucide-react';
import { formatSupabaseError } from '../lib/bookmarkService.ts';
import {
  buildUrlDuplicateIndex,
  findDuplicateBookmark,
  normalizeBookmarkUrl,
} from '../lib/urlUtils.ts';
import type { Bookmark, BookmarkInput, Category } from '../types/bookmark.ts';
import { SelectDropdown, type SelectOption } from './SelectDropdown.tsx';
import { VaultModalShell } from './VaultModalShell.tsx';

interface BookmarkModalProps {
  isOpen: boolean;
  editingBookmark: Bookmark | null;
  existingBookmarks: Bookmark[];
  categories: Category[];
  defaultCategoryId: string | null;
  onClose: () => void;
  onEditExisting?: (bookmark: Bookmark) => void;
  onSave: (input: BookmarkInput, editingId?: string) => Promise<void>;
}

export function BookmarkModal({
  isOpen,
  editingBookmark,
  existingBookmarks,
  categories,
  defaultCategoryId,
  onClose,
  onEditExisting,
  onSave,
}: BookmarkModalProps) {
  const [urlInput, setUrlInput] = useState('');
  const [title, setTitle] = useState('');
  const [note, setNote] = useState('');
  const [categoryId, setCategoryId] = useState<string>('');
  const [isFavorite, setIsFavorite] = useState(false);

  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!isOpen) return;
    if (editingBookmark) {
      setUrlInput(editingBookmark.url);
      setTitle(editingBookmark.title);
      setNote(editingBookmark.note);
      setCategoryId(editingBookmark.category_id ?? '');
      setIsFavorite(editingBookmark.is_favorite);
    } else {
      setUrlInput('');
      setTitle('');
      setNote('');
      setCategoryId(defaultCategoryId ?? '');
      setIsFavorite(false);
    }
    setError(null);
  }, [isOpen, editingBookmark, defaultCategoryId]);

  const categoryOptions = useMemo<SelectOption[]>(
    () => categories.map((cat) => ({ value: cat.id, label: cat.name })),
    [categories],
  );

  const duplicateIndex = useMemo(
    () => buildUrlDuplicateIndex(existingBookmarks),
    [existingBookmarks],
  );

  const duplicateBookmark = useMemo(
    () => findDuplicateBookmark(urlInput, duplicateIndex, editingBookmark?.id),
    [urlInput, duplicateIndex, editingBookmark?.id],
  );

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);

    const parsed = normalizeBookmarkUrl(urlInput);
    if (!parsed.valid) {
      setError(parsed.error ?? 'Please enter a valid URL.');
      return;
    }

    const cleanTitle = title.trim();
    if (!cleanTitle) {
      setError('Please enter a title for this bookmark.');
      return;
    }

    setSaving(true);
    try {
      await onSave(
        {
          url: parsed.url,
          domain: parsed.domain,
          title: cleanTitle.slice(0, 160),
          note: note.trim().slice(0, 500),
          category_id: categoryId || null,
          tags: editingBookmark?.tags ?? [],
          is_favorite: isFavorite,
        },
        editingBookmark?.id,
      );
      onClose();
    } catch (err) {
      setError(formatSupabaseError(err, 'Failed to save bookmark.'));
    } finally {
      setSaving(false);
    }
  };

  return (
    <VaultModalShell
      isOpen={isOpen}
      titleId="bookmark-modal-title"
      title={editingBookmark ? 'Edit Bookmark' : 'Add Bookmark'}
      onClose={onClose}
      onSubmit={handleSubmit}
      error={error}
      saving={saving}
      submitLabel={editingBookmark ? 'Save Changes' : 'Save'}
      headerActions={
        <button
          type="button"
          onClick={() => setIsFavorite((v) => !v)}
          aria-label={isFavorite ? 'Remove from favorites' : 'Mark as favorite'}
          title={isFavorite ? 'Remove from favorites' : 'Mark as favorite'}
          className={`flex h-9 w-9 items-center justify-center rounded-lg transition-colors active:scale-95 ${
            isFavorite
              ? 'bg-[var(--color-forest-soft)] text-[var(--color-accent-ink)]'
              : 'text-[var(--color-ink-muted)] hover:bg-[var(--color-surface-subtle)] hover:text-[var(--color-ink)]'
          }`}
        >
          <Star className="w-4 h-4" fill={isFavorite ? 'currentColor' : 'none'} aria-hidden="true" />
        </button>
      }
    >
      <div className="space-y-2">
        <input
          id="bm-url"
          type="text"
          aria-label="URL"
          required
          autoFocus
          value={urlInput}
          onChange={(e) => setUrlInput(e.target.value)}
          placeholder="URL"
          className="w-full h-11 px-3.5 text-[14px] font-mono bg-[var(--color-canvas)]/45 border border-[var(--color-border-hairline)] rounded-[11px] text-[var(--color-ink)] placeholder:font-sans placeholder:text-[15px] placeholder:text-[var(--color-ink-muted)]/70 focus:outline-none focus:border-[var(--color-focus-ring)]"
        />

        {duplicateBookmark && (
          <div
            role="status"
            className="animate-form-in flex items-center justify-between gap-2.5 rounded-[11px] border border-[var(--color-border-hairline)] bg-[var(--color-surface-subtle)] px-3 py-2 text-xs text-[var(--color-ink-muted)]"
          >
            <div className="min-w-0 flex items-center gap-2">
              <AlertTriangle
                className="h-3.5 w-3.5 shrink-0 text-[var(--color-accent-ink)]"
                aria-hidden="true"
              />
              <span className="truncate">
                Already saved as{' '}
                <span className="font-medium text-[var(--color-ink)]">
                  “{duplicateBookmark.title}”
                </span>
              </span>
            </div>
            {onEditExisting && (
              <button
                type="button"
                onClick={() => onEditExisting(duplicateBookmark)}
                className="shrink-0 font-semibold text-[var(--color-accent-ink)] hover:text-[var(--color-forest-hover)] transition-colors active:scale-95 whitespace-nowrap"
              >
                Edit existing
              </button>
            )}
          </div>
        )}
      </div>

      <input
        id="bm-title"
        type="text"
        aria-label="Title"
        required
        maxLength={160}
        value={title}
        onChange={(e) => setTitle(e.target.value)}
        placeholder="Title"
        className="w-full h-11 px-3.5 text-[15px] bg-[var(--color-canvas)]/45 border border-[var(--color-border-hairline)] rounded-[11px] text-[var(--color-ink)] placeholder:text-[var(--color-ink-muted)]/70 focus:outline-none focus:border-[var(--color-focus-ring)]"
      />

      <SelectDropdown
        id="bm-category"
        ariaLabel="Category"
        value={categoryId}
        options={categoryOptions}
        placeholder="Category"
        showPlaceholderWhenEmpty
        onChange={setCategoryId}
        buttonClassName="h-11 bg-[var(--color-canvas)]/45 text-[15px]"
      />

      <textarea
        id="bm-note"
        aria-label="Note (Optional)"
        rows={2}
        maxLength={500}
        value={note}
        onChange={(e) => setNote(e.target.value)}
        placeholder="Note (Optional)"
        className="w-full px-3.5 py-2.5 text-[15px] bg-[var(--color-canvas)]/45 border border-[var(--color-border-hairline)] rounded-[11px] text-[var(--color-ink)] placeholder:text-[var(--color-ink-muted)]/70 focus:outline-none focus:border-[var(--color-focus-ring)] resize-none"
      />
    </VaultModalShell>
  );
}
