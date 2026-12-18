import { useEffect } from 'react';

interface UseVaultShortcutsOptions {
  enabled: boolean;
  onFocusSearch: () => void;
  onAddBookmark: () => void;
}

function isEditableElement(target: EventTarget | null): boolean {
  if (!(target instanceof HTMLElement)) return false;
  if (target.isContentEditable) return true;
  const tag = target.tagName;
  return tag === 'INPUT' || tag === 'TEXTAREA' || tag === 'SELECT';
}

export function useVaultShortcuts({
  enabled,
  onFocusSearch,
  onAddBookmark,
}: UseVaultShortcutsOptions) {
  useEffect(() => {
    if (!enabled) return;

    const handleKeyDown = (e: globalThis.KeyboardEvent) => {
      if (e.defaultPrevented || e.repeat) return;
      if (e.ctrlKey || e.metaKey || e.altKey) return;
      if (isEditableElement(e.target) || isEditableElement(document.activeElement)) return;

      if (e.key === '/') {
        e.preventDefault();
        onFocusSearch();
      } else if (e.key === 'n' && !e.shiftKey) {
        e.preventDefault();
        onAddBookmark();
      }
    };

    window.addEventListener('keydown', handleKeyDown);
    return () => window.removeEventListener('keydown', handleKeyDown);
  }, [enabled, onFocusSearch, onAddBookmark]);
}
