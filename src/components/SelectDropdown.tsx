import { useCallback, useEffect, useId, useLayoutEffect, useRef, useState } from 'react';
import { createPortal } from 'react-dom';
import { Check, ChevronDown } from 'lucide-react';

export interface SelectOption<T extends string = string> {
  value: T;
  label: string;
  description?: string;
  disabled?: boolean;
}

interface SelectDropdownProps<T extends string = string> {
  id: string;
  ariaLabel: string;
  value: T;
  options: readonly SelectOption<T>[];
  placeholder?: string;
  onChange: (value: T) => void;
  wrapperClassName?: string;
  buttonClassName?: string;
  menuClassName?: string;
  showPlaceholderWhenEmpty?: boolean;
}

interface MenuCoords {
  top: number;
  left: number;
  width: number;
  openUpward: boolean;
}

export function SelectDropdown<T extends string = string>({
  id,
  ariaLabel,
  value,
  options,
  placeholder = 'Select',
  onChange,
  wrapperClassName = 'w-full',
  buttonClassName = 'h-11 bg-[var(--color-canvas)]/45',
  menuClassName = '',
  showPlaceholderWhenEmpty = false,
}: SelectDropdownProps<T>) {
  const [open, setOpen] = useState(false);
  const [coords, setCoords] = useState<MenuCoords | null>(null);
  const containerRef = useRef<HTMLDivElement>(null);
  const triggerRef = useRef<HTMLButtonElement>(null);
  const menuRef = useRef<HTMLUListElement>(null);
  const listboxId = useId();

  const selectedOption = options.find((opt) => opt.value === value);
  const displayAsPlaceholder = showPlaceholderWhenEmpty && !value;

  const close = useCallback(() => setOpen(false), []);

  const updatePosition = useCallback(() => {
    const trigger = triggerRef.current;
    if (!trigger) return;
    const rect = trigger.getBoundingClientRect();
    const estimatedMenuHeight = Math.min(224, Math.max(44, options.length * 40 + 10));
    const spaceBelow = window.innerHeight - rect.bottom - 8;
    const spaceAbove = rect.top - 8;
    const openUpward = spaceBelow < estimatedMenuHeight && spaceAbove > spaceBelow;

    setCoords({
      top: openUpward ? rect.top - 6 : rect.bottom + 6,
      left: rect.left,
      width: rect.width,
      openUpward,
    });
  }, [options.length]);

  useLayoutEffect(() => {
    if (!open) {
      setCoords(null);
      return;
    }
    updatePosition();
  }, [open, updatePosition]);

  useEffect(() => {
    if (!open) return;

    const handleOutside = (e: MouseEvent | TouchEvent) => {
      const target = e.target as Node;
      if (
        containerRef.current &&
        !containerRef.current.contains(target) &&
        (!menuRef.current || !menuRef.current.contains(target))
      ) {
        close();
      }
    };

    const handleKeyDown = (e: globalThis.KeyboardEvent) => {
      if (e.key === 'Escape') {
        e.preventDefault();
        e.stopPropagation();
        close();
      }
    };

    const handleReposition = () => updatePosition();

    document.addEventListener('mousedown', handleOutside);
    document.addEventListener('touchstart', handleOutside);
    window.addEventListener('keydown', handleKeyDown, true);
    window.addEventListener('resize', handleReposition);
    window.addEventListener('scroll', handleReposition, true);

    return () => {
      document.removeEventListener('mousedown', handleOutside);
      document.removeEventListener('touchstart', handleOutside);
      window.removeEventListener('keydown', handleKeyDown, true);
      window.removeEventListener('resize', handleReposition);
      window.removeEventListener('scroll', handleReposition, true);
    };
  }, [open, close, updatePosition]);

  return (
    <div ref={containerRef} className={`relative ${wrapperClassName}`}>
      <button
        ref={triggerRef}
        id={id}
        type="button"
        aria-label={ariaLabel}
        aria-haspopup="listbox"
        aria-expanded={open}
        aria-controls={listboxId}
        onClick={() => setOpen((prev) => !prev)}
        onKeyDown={(e) => {
          if (e.key === 'ArrowDown' || e.key === 'ArrowUp') {
            e.preventDefault();
            if (!open) {
              setOpen(true);
              return;
            }
            const enabled = options.filter((opt) => !opt.disabled);
            if (enabled.length === 0) return;
            const currentIndex = enabled.findIndex((opt) => opt.value === value);
            const nextIndex =
              e.key === 'ArrowDown'
                ? (currentIndex + 1) % enabled.length
                : (currentIndex - 1 + enabled.length) % enabled.length;
            onChange(enabled[nextIndex].value);
          }
        }}
        className={`flex w-full items-center justify-between gap-2 rounded-[11px] border px-3.5 text-left text-[15px] font-normal transition-colors focus:outline-none whitespace-nowrap ${
          open
            ? 'border-[var(--color-focus-ring)]'
            : 'border-[var(--color-border-hairline)] hover:border-[var(--color-ink-muted)]/50 focus:border-[var(--color-focus-ring)]'
        } ${buttonClassName}`}
      >
        <span
          className={`truncate ${
            !displayAsPlaceholder && selectedOption && !selectedOption.disabled
              ? 'text-[var(--color-ink)]'
              : 'text-[var(--color-ink-muted)]/70'
          }`}
        >
          {!displayAsPlaceholder && selectedOption ? selectedOption.label : placeholder}
        </span>
        <ChevronDown
          className={`h-4 w-4 shrink-0 text-[var(--color-ink-muted)] transition-transform duration-150 ${
            open ? 'rotate-180' : ''
          }`}
          aria-hidden="true"
        />
      </button>

      {open &&
        coords &&
        createPortal(
          <ul
            ref={menuRef}
            id={listboxId}
            role="listbox"
            aria-label={ariaLabel}
            style={{
              position: 'fixed',
              left: coords.left,
              width: coords.width,
              top: coords.top,
              transform: coords.openUpward ? 'translateY(-100%)' : undefined,
            }}
            className={`z-[60] max-h-56 overflow-y-auto rounded-[14px] border border-[var(--color-border-hairline)] bg-[var(--color-surface)] p-1 shadow-sm ${menuClassName}`}
          >
            {options.length === 0 ? (
              <li className="px-2.5 py-2 text-[13px] text-[var(--color-ink-muted)]">
                No categories yet
              </li>
            ) : (
              options.map((opt) => {
                const isDisabled = Boolean(opt.disabled);
                const isSelected = !isDisabled && opt.value === value;
                return (
                  <li
                    key={opt.value}
                    role="option"
                    aria-selected={isSelected}
                    aria-disabled={isDisabled || undefined}
                  >
                    <button
                      type="button"
                      disabled={isDisabled}
                      onClick={() => {
                        if (isDisabled) return;
                        onChange(opt.value);
                        setOpen(false);
                      }}
                      className={`flex w-full items-center justify-between gap-2 rounded-[10px] px-2.5 py-2 text-left text-[14px] transition-colors whitespace-nowrap ${
                        isDisabled
                          ? 'cursor-not-allowed text-[var(--color-ink-muted)]/60'
                          : isSelected
                            ? 'bg-[var(--color-forest-soft)] font-semibold text-[var(--color-accent-ink)]'
                            : 'font-medium text-[var(--color-ink)] hover:bg-[var(--color-surface-subtle)]'
                      }`}
                    >
                      <div className="min-w-0 flex-1">
                        <span className="block truncate">{opt.label}</span>
                        {opt.description && (
                          <span className="mt-0.5 block truncate font-mono text-[11px] font-normal text-[var(--color-ink-muted)] tabular-nums">
                            {opt.description}
                          </span>
                        )}
                      </div>
                      {isSelected && (
                        <Check
                          className="h-3.5 w-3.5 shrink-0 text-[var(--color-accent-ink)]"
                          aria-hidden="true"
                        />
                      )}
                    </button>
                  </li>
                );
              })
            )}
          </ul>,
          document.body,
        )}
    </div>
  );
}
