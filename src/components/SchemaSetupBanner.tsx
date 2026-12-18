import { useEffect, useRef, useState } from 'react';
import { Check, Copy, RefreshCw } from 'lucide-react';
import { copyTextToClipboard } from '../lib/clipboard.ts';
import { SUPABASE_SCHEMA_SQL } from '../lib/schemaSql.ts';

interface SchemaSetupBannerProps {
  onRetry: () => void;
}

export function SchemaSetupBanner({ onRetry }: SchemaSetupBannerProps) {
  const [copied, setCopied] = useState(false);
  const copiedTimerRef = useRef<number | null>(null);

  useEffect(() => {
    return () => {
      if (copiedTimerRef.current !== null) {
        window.clearTimeout(copiedTimerRef.current);
      }
    };
  }, []);

  const handleCopy = async () => {
    const ok = await copyTextToClipboard(SUPABASE_SCHEMA_SQL);
    if (!ok) return;
    setCopied(true);
    if (copiedTimerRef.current !== null) {
      window.clearTimeout(copiedTimerRef.current);
    }
    copiedTimerRef.current = window.setTimeout(() => {
      copiedTimerRef.current = null;
      setCopied(false);
    }, 2400);
  };

  return (
    <div className="rounded-[18px] border border-[var(--color-border-hairline)] bg-[var(--color-surface)] p-6 space-y-4">
      <div className="space-y-1.5">
        <h2 className="text-[17px] font-semibold tracking-[-0.022em] text-[var(--color-ink)]">
          Database tables not initialized yet
        </h2>
        <p className="text-[14px] text-[var(--color-ink-muted)] leading-relaxed">
          You are signed in, and Supabase is connected—now run the schema in your Supabase SQL
          Editor to create the{' '}
          <code className="font-mono text-xs bg-[var(--color-surface-subtle)] px-1.5 py-0.5 rounded text-[var(--color-ink)]">
            categories
          </code>{' '}
          and{' '}
          <code className="font-mono text-xs bg-[var(--color-surface-subtle)] px-1.5 py-0.5 rounded text-[var(--color-ink)]">
            bookmarks
          </code>{' '}
          tables with Row Level Security and Realtime sync.
        </p>
      </div>
      <div className="flex flex-wrap items-center gap-3">
        <button
          type="button"
          onClick={handleCopy}
          className="inline-flex items-center gap-2 min-h-[40px] px-5 text-[14px] font-semibold text-[var(--color-on-forest)] bg-[var(--color-forest)] hover:bg-[var(--color-forest-hover)] border border-[var(--color-forest-border)] rounded-full transition-colors active:scale-95 whitespace-nowrap shrink-0"
        >
          {copied ? (
            <>
              <Check className="w-4 h-4" aria-hidden="true" />
              <span>SQL Copied</span>
            </>
          ) : (
            <>
              <Copy className="w-4 h-4" aria-hidden="true" />
              <span>Copy SQL Schema</span>
            </>
          )}
        </button>
        <button
          type="button"
          onClick={onRetry}
          className="inline-flex items-center gap-2 min-h-[40px] px-4 text-[14px] font-medium text-[var(--color-ink)] bg-[var(--color-pearl)] border border-[var(--color-border-hairline)] hover:bg-[var(--color-surface-subtle)] rounded-full transition-colors active:scale-95 whitespace-nowrap shrink-0"
        >
          <RefreshCw className="w-4 h-4" aria-hidden="true" />
          <span>I’ve Run the SQL — Retry</span>
        </button>
      </div>
    </div>
  );
}
