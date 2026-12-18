import type { Bookmark } from '../types/bookmark.ts';

export interface NormalizedUrlResult {
  valid: boolean;
  url: string;
  domain: string;
  error?: string;
}

export function normalizeBookmarkUrl(rawInput: string): NormalizedUrlResult {
  const trimmed = rawInput.trim();
  if (!trimmed) {
    return { valid: false, url: '', domain: '', error: 'Please enter a URL.' };
  }

  const candidate = /^[a-zA-Z][a-zA-Z\d+\-.]*:\/\//.test(trimmed)
    ? trimmed
    : `https://${trimmed}`;

  try {
    const parsed = new URL(candidate);
    if (parsed.protocol !== 'http:' && parsed.protocol !== 'https:') {
      return {
        valid: false,
        url: '',
        domain: '',
        error: 'Only http:// and https:// links are supported.',
      };
    }

    if (!parsed.hostname || !parsed.hostname.includes('.')) {
      return {
        valid: false,
        url: '',
        domain: '',
        error: 'Please enter a valid domain name (for example, example.com).',
      };
    }

    const cleanDomain = parsed.hostname.replace(/^www\./i, '').toLowerCase();
    const finalUrl = parsed.toString();

    if (finalUrl.length > 2048) {
      return {
        valid: false,
        url: '',
        domain: '',
        error: 'URL must be 2,048 characters or fewer.',
      };
    }

    return {
      valid: true,
      url: finalUrl,
      domain: cleanDomain.slice(0, 255),
    };
  } catch {
    return {
      valid: false,
      url: '',
      domain: '',
      error: 'Please enter a valid web address.',
    };
  }
}

export function getUrlComparisonKey(rawInput: string): string | null {
  const normalized = normalizeBookmarkUrl(rawInput);
  if (!normalized.valid) return null;

  try {
    const parsed = new URL(normalized.url);
    const host = parsed.hostname.replace(/^www\./i, '').toLowerCase();
    const port = parsed.port ? `:${parsed.port}` : '';
    const pathname = parsed.pathname.replace(/\/+$/, '');
    return `${host}${port}${pathname}${parsed.search}`;
  } catch {
    return null;
  }
}

export function buildUrlDuplicateIndex(bookmarks: Bookmark[]): Map<string, Bookmark> {
  const index = new Map<string, Bookmark>();
  for (const bookmark of bookmarks) {
    const key = getUrlComparisonKey(bookmark.url);
    if (key && !index.has(key)) {
      index.set(key, bookmark);
    }
  }
  return index;
}

export function findDuplicateBookmark(
  rawInput: string,
  duplicateIndex: Map<string, Bookmark>,
  excludeId?: string,
): Bookmark | null {
  const targetKey = getUrlComparisonKey(rawInput);
  if (!targetKey) return null;

  const match = duplicateIndex.get(targetKey);
  if (!match || (excludeId && match.id === excludeId)) {
    return null;
  }
  return match;
}

export function getSafeExternalUrl(rawUrl: string): string | null {
  try {
    const parsed = new URL(rawUrl);
    if (parsed.protocol === 'http:' || parsed.protocol === 'https:') {
      return parsed.toString();
    }
    return null;
  } catch {
    return null;
  }
}

export function formatShortDateTime(isoString: string): string {
  const date = new Date(isoString);
  if (Number.isNaN(date.getTime())) return '';
  return new Intl.DateTimeFormat('en-US', {
    month: 'short',
    day: 'numeric',
    year: 'numeric',
    hour: 'numeric',
    minute: '2-digit',
  }).format(date);
}
