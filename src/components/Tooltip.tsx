import { useState, type ReactNode } from 'react';

type TooltipAlign = 'center' | 'right' | 'left';
type TooltipSide = 'top' | 'bottom';

interface TooltipProps {
  label: string;
  side?: TooltipSide;
  align?: TooltipAlign;
  className?: string;
  children: ReactNode;
}

const SIDE_CLASSES: Record<TooltipSide, string> = {
  top: 'bottom-full mb-2',
  bottom: 'top-full mt-2',
};

const ALIGN_CLASSES: Record<TooltipAlign, string> = {
  center: 'left-1/2 -translate-x-1/2',
  right: 'right-0',
  left: 'left-0',
};

export function Tooltip({
  label,
  side = 'bottom',
  align = 'center',
  className = '',
  children,
}: TooltipProps) {
  const [dismissed, setDismissed] = useState(false);

  return (
    <span
      className={`group/tooltip relative inline-flex ${className}`}
      onPointerDownCapture={() => setDismissed(true)}
      onClickCapture={() => setDismissed(true)}
      onPointerLeave={() => setDismissed(false)}
    >
      {children}
      <span
        role="tooltip"
        className={`pointer-events-none absolute z-50 ${SIDE_CLASSES[side]} ${ALIGN_CLASSES[align]} whitespace-nowrap rounded-[8px] border border-[var(--color-border-hairline)] bg-[var(--color-surface)] px-2.5 py-1 text-[11px] font-medium leading-none text-[var(--color-ink)] shadow-sm opacity-0 scale-95 transition-all duration-150 ease-out ${
          dismissed
            ? ''
            : '[@media(hover:hover)_and_(pointer:fine)]:group-hover/tooltip:opacity-100 [@media(hover:hover)_and_(pointer:fine)]:group-hover/tooltip:scale-100'
        }`}
      >
        {label}
      </span>
    </span>
  );
}
