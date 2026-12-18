import { useEffect, type RefObject } from 'react';

export function useOutsideClick(
  active: boolean,
  refs: readonly RefObject<HTMLElement | null>[],
  onOutsideClick: () => void,
) {
  useEffect(() => {
    if (!active) return;

    const handlePointerDown = (e: MouseEvent | TouchEvent) => {
      const target = e.target;
      if (!(target instanceof Node)) return;
      const isInside = refs.some((ref) => ref.current?.contains(target));
      if (!isInside) {
        onOutsideClick();
      }
    };

    document.addEventListener('mousedown', handlePointerDown);
    document.addEventListener('touchstart', handlePointerDown);
    return () => {
      document.removeEventListener('mousedown', handlePointerDown);
      document.removeEventListener('touchstart', handlePointerDown);
    };
  }, [active, refs, onOutsideClick]);
}
