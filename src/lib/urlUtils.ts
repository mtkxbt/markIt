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
