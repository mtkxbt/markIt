import { createClient, type SupabaseClient } from '@supabase/supabase-js';

const supabaseUrl = (import.meta.env.VITE_SUPABASE_URL as string | undefined)?.trim() ?? '';
const supabaseAnonKey = (
  (import.meta.env.VITE_SUPABASE_PUBLISHABLE_KEY as string | undefined) ||
  (import.meta.env.VITE_SUPABASE_ANON_KEY as string | undefined) ||
  ''
).trim();

export const isSupabaseConfigured = Boolean(
  supabaseUrl &&
    supabaseAnonKey &&
    !supabaseUrl.includes('YOUR_PROJECT_REF') &&
    !supabaseAnonKey.includes('YOUR_SUPABASE_'),
);

export const supabase: SupabaseClient | null = isSupabaseConfigured
  ? createClient(supabaseUrl, supabaseAnonKey, {
      auth: {
        persistSession: true,
        autoRefreshToken: true,
        detectSessionInUrl: true,
      },
    })
  : null;

export function hasStoredSupabaseSession(): boolean {
  if (!isSupabaseConfigured || typeof window === 'undefined') return false;
  try {
    const projectRef = new URL(supabaseUrl).hostname.split('.')[0];
    if (!projectRef) return false;
    const raw = window.localStorage.getItem(`sb-${projectRef}-auth-token`);
    if (!raw) return false;
    const parsed = JSON.parse(raw) as { access_token?: unknown; refresh_token?: unknown } | null;
    return Boolean(
      parsed &&
        ((typeof parsed.access_token === 'string' && parsed.access_token.length > 0) ||
          (typeof parsed.refresh_token === 'string' && parsed.refresh_token.length > 0)),
    );
  } catch {
    return false;
  }
}
