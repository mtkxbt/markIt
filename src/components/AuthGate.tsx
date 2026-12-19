import { useEffect, useMemo, useRef, useState, type FormEvent } from 'react';
import { Check, Copy, Eye, EyeOff, Loader2, Moon, Sun } from 'lucide-react';
import { copyTextToClipboard } from '../lib/clipboard.ts';
import { isSupabaseConfigured, supabase } from '../lib/supabase.ts';

type AuthMode = 'signin' | 'signup' | 'forgot' | 'recovery';

interface AuthGateProps {
  theme: 'light' | 'dark';
  onToggleTheme: () => void;
  recoveryMode?: boolean;
  onRecoveryComplete?: () => void;
  onCancelRecovery?: () => void;
}

const ENV_SNIPPET = `VITE_SUPABASE_URL=https://YOUR_PROJECT_REF.supabase.co
VITE_SUPABASE_PUBLISHABLE_KEY=YOUR_SUPABASE_PUBLISHABLE_OR_ANON_KEY`;

interface PasswordRule {
  label: string;
  met: boolean;
}

function PasswordRuleList({ rules }: { rules: PasswordRule[] }) {
  return (
    <ul className="space-y-1.5 pt-0.5">
      {rules.map((rule) => (
        <li
          key={rule.label}
          className={`flex items-center gap-2 text-xs ${
            rule.met ? 'text-[var(--color-ink)]' : 'text-[var(--color-ink-muted)]'
          }`}
        >
          <span
            className={`flex h-3.5 w-3.5 shrink-0 items-center justify-center rounded-full transition-colors ${
              rule.met
                ? 'bg-[var(--color-forest)] text-[var(--color-on-forest)]'
                : 'border border-[var(--color-border-hairline)] bg-[var(--color-surface-subtle)] text-transparent'
            }`}
            aria-hidden="true"
          >
            <Check className="h-2.5 w-2.5" strokeWidth={3} />
          </span>
          <span>{rule.label}</span>
        </li>
      ))}
    </ul>
  );
}

export function AuthGate({
  theme,
  onToggleTheme,
  recoveryMode = false,
  onRecoveryComplete,
  onCancelRecovery,
}: AuthGateProps) {
  const [mode, setMode] = useState<AuthMode>(recoveryMode ? 'recovery' : 'signin');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [copiedEnv, setCopiedEnv] = useState(false);
  const copiedTimerRef = useRef<number | null>(null);

  useEffect(() => {
    return () => {
      if (copiedTimerRef.current !== null) {
        window.clearTimeout(copiedTimerRef.current);
      }
    };
  }, []);

  const activeMode: AuthMode = recoveryMode ? 'recovery' : mode;

  const passwordRules = useMemo(() => {
    const hasMinLength = password.length >= 8;
    const hasUpperLower = /[a-z]/.test(password) && /[A-Z]/.test(password);
    const hasNumber = /\d/.test(password);
    const matchesConfirm = password.length > 0 && password === confirmPassword;
    return [
      { label: 'At least 8 characters', met: hasMinLength },
      { label: 'Uppercase & lowercase letters', met: hasUpperLower },
      { label: 'At least one number', met: hasNumber },
      { label: 'Passwords match', met: matchesConfirm },
    ];
  }, [password, confirmPassword]);

  const isAuthFormReady = useMemo(() => {
    if (activeMode === 'forgot') {
      return email.trim().length > 0;
    }
    if (activeMode === 'signin') {
      return email.trim().length > 0 && password.length > 0;
    }
    if (activeMode === 'signup') {
      return email.trim().length > 0 && passwordRules.every((rule) => rule.met);
    }
    return passwordRules.every((rule) => rule.met);
  }, [activeMode, email, password, passwordRules]);

  const switchMode = (nextMode: AuthMode) => {
    setMode(nextMode);
    setError(null);
    setNotice(null);
    setPassword('');
    setConfirmPassword('');
    setShowPassword(false);
  };

  const handleCopyEnv = async () => {
    const ok = await copyTextToClipboard(ENV_SNIPPET);
    if (!ok) {
      setError('Could not copy automatically. Copy the keys manually above.');
      return;
    }
    setCopiedEnv(true);
    if (copiedTimerRef.current !== null) {
      window.clearTimeout(copiedTimerRef.current);
    }
    copiedTimerRef.current = window.setTimeout(() => {
      copiedTimerRef.current = null;
      setCopiedEnv(false);
    }, 2400);
  };

  const handleSubmit = async (event: FormEvent) => {
    event.preventDefault();
    if (!supabase || !isAuthFormReady) return;

    setError(null);
    setNotice(null);
    setSubmitting(true);

    try {
      if (activeMode === 'signin') {
        const { error: signInError } = await supabase.auth.signInWithPassword({
          email: email.trim(),
          password,
        });
        if (signInError) {
          if (signInError.message.toLowerCase().includes('invalid login credentials')) {
            throw new Error('Invalid email or password.');
          }
          throw signInError;
        }
      } else if (activeMode === 'signup') {
        const { data, error: signUpError } = await supabase.auth.signUp({
          email: email.trim(),
          password,
        });
        if (signUpError) {
          if (signUpError.message.toLowerCase().includes('already registered')) {
            throw new Error('Account already registered.');
          }
          throw signUpError;
        }
        if (data.user && Array.isArray(data.user.identities) && data.user.identities.length === 0) {
          throw new Error('Account already registered.');
        }
        if (!data.session) {
          setNotice(
            'Account created. Check your inbox to confirm your email, or disable email confirmation in Supabase to sign in immediately.',
          );
        }
      } else if (activeMode === 'forgot') {
        const { error: resetError } = await supabase.auth.resetPasswordForEmail(email.trim(), {
          redirectTo: window.location.origin,
        });
        if (resetError) throw resetError;
        setNotice('Check email');
      } else if (activeMode === 'recovery') {
        const { error: updateError } = await supabase.auth.updateUser({ password });
        if (updateError) {
          if (updateError.message.toLowerCase().includes('should be different from the old password')) {
            throw new Error('New one should be different from old.');
          }
          throw updateError;
        }
        setPassword('');
        setConfirmPassword('');
        setMode('signin');
        onRecoveryComplete?.();
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Authentication failed. Please try again.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <main className="relative flex min-h-screen min-h-dvh w-full flex-col items-center justify-center bg-[var(--color-canvas)] px-4 py-12">
      {/* Top-right Theme Switch */}
      <div className="fixed right-4 top-4 z-20">
        <button
          type="button"
          onClick={onToggleTheme}
          aria-label={theme === 'dark' ? 'Switch to light mode' : 'Switch to dark mode'}
          className="flex h-10 w-10 items-center justify-center rounded-lg border border-[var(--color-border-hairline)] bg-[var(--color-surface)] text-[var(--color-ink-muted)] shadow-sm transition-colors hover:bg-[var(--color-surface-subtle)] hover:text-[var(--color-ink)] active:scale-95"
        >
          {theme === 'dark' ? (
            <Sun className="h-[18px] w-[18px]" aria-hidden="true" />
          ) : (
            <Moon className="h-[18px] w-[18px]" aria-hidden="true" />
          )}
        </button>
      </div>

      {/* Centered Card */}
      <div className="animate-modal-panel my-auto w-full max-w-sm rounded-[18px] border border-[var(--color-border-hairline)] bg-[var(--color-surface)] p-7 sm:p-8">
        <div className="mb-6 text-center">
          <h1 className="font-logo text-[21px] font-semibold tracking-[-0.02em] text-[var(--color-ink)]">
            markIt
          </h1>
        </div>

        {!isSupabaseConfigured ? (
          <div className="space-y-4">
            <ol className="space-y-2 text-xs leading-relaxed text-[var(--color-ink-muted)] list-decimal list-inside">
              <li>Create or open a Supabase project in your dashboard.</li>
              <li>
                Add{' '}
                <code className="font-mono text-[var(--color-ink)]">VITE_SUPABASE_URL</code> and{' '}
                <code className="font-mono text-[var(--color-ink)]">
                  VITE_SUPABASE_PUBLISHABLE_KEY
                </code>{' '}
                to your environment secrets.
              </li>
              <li>
                Run <code className="font-mono text-[var(--color-ink)]">supabase/schema.sql</code>{' '}
                in SQL Editor and reload this page.
              </li>
            </ol>

            <pre className="rounded-[11px] border border-[var(--color-border-hairline)] bg-[var(--color-surface-subtle)] p-3.5 font-mono text-xs text-[var(--color-ink)] overflow-x-auto">
              {ENV_SNIPPET}
            </pre>

            <button
              type="button"
              onClick={handleCopyEnv}
              className="w-full min-h-[44px] inline-flex items-center justify-center gap-2 rounded-full bg-[var(--color-forest)] hover:bg-[var(--color-forest-hover)] border border-[var(--color-forest-border)] px-5 text-[15px] font-semibold text-[var(--color-on-forest)] transition-colors active:scale-95"
            >
              {copiedEnv ? (
                <>
                  <Check className="h-4 w-4" aria-hidden="true" />
                  <span>.env Snippet Copied</span>
                </>
              ) : (
                <>
                  <Copy className="h-4 w-4" aria-hidden="true" />
                  <span>Copy .env Snippet</span>
                </>
              )}
            </button>
          </div>
        ) : (
          <>
            {error && (
              <div
                role="alert"
                className="mb-4 rounded-[11px] bg-[var(--color-danger-soft)] px-3.5 py-2.5 text-center text-xs leading-relaxed text-[var(--color-danger)]"
              >
                {error}
              </div>
            )}

            {notice && (
              <div
                role="status"
                className="mb-4 rounded-[11px] bg-[var(--color-forest-soft)] px-3.5 py-2.5 text-center text-xs leading-relaxed text-[var(--color-ink)]"
              >
                {notice}
              </div>
            )}

            <form key={activeMode} onSubmit={handleSubmit} className="animate-form-in space-y-4">
              {activeMode !== 'recovery' && (
                <input
                  id="auth-email"
                  type="email"
                  aria-label="Email"
                  required
                  autoComplete="email"
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  placeholder="Email"
                  className="w-full h-11 rounded-[11px] border border-[var(--color-border-hairline)] bg-[var(--color-canvas)]/45 px-3.5 text-[15px] text-[var(--color-ink)] placeholder:text-[var(--color-ink-muted)]/70 focus:border-[var(--color-focus-ring)] focus:outline-none"
                />
              )}

              {activeMode !== 'forgot' && (
                <div className="space-y-2">
                  <div className="relative">
                    <input
                      id="auth-password"
                      type={showPassword ? 'text' : 'password'}
                      aria-label={activeMode === 'recovery' ? 'New password' : 'Password'}
                      required
                      autoComplete={activeMode === 'signin' ? 'current-password' : 'new-password'}
                      value={password}
                      onChange={(e) => setPassword(e.target.value)}
                      placeholder={activeMode === 'recovery' ? 'New password' : 'Password'}
                      className="w-full h-11 rounded-[11px] border border-[var(--color-border-hairline)] bg-[var(--color-canvas)]/45 px-3.5 pr-10 text-[15px] text-[var(--color-ink)] placeholder:text-[var(--color-ink-muted)]/70 focus:border-[var(--color-focus-ring)] focus:outline-none"
                    />
                    <button
                      type="button"
                      onClick={() => setShowPassword((v) => !v)}
                      aria-label={showPassword ? 'Hide password' : 'Show password'}
                      className="absolute right-1.5 top-1/2 flex h-8 w-8 -translate-y-1/2 items-center justify-center rounded-md text-[var(--color-ink-muted)] transition-colors hover:text-[var(--color-ink)]"
                    >
                      {showPassword ? (
                        <EyeOff className="h-4 w-4" aria-hidden="true" />
                      ) : (
                        <Eye className="h-4 w-4" aria-hidden="true" />
                      )}
                    </button>
                  </div>

                  {(activeMode === 'signup' || activeMode === 'recovery') && (
                    <PasswordRuleList rules={passwordRules.slice(0, 3)} />
                  )}
                </div>
              )}

              {(activeMode === 'signup' || activeMode === 'recovery') && (
                <div className="space-y-2">
                  <input
                    id="auth-confirm-password"
                    type={showPassword ? 'text' : 'password'}
                    aria-label="Confirm password"
                    required
                    autoComplete="new-password"
                    value={confirmPassword}
                    onChange={(e) => setConfirmPassword(e.target.value)}
                    placeholder="Confirm password"
                    className="w-full h-11 rounded-[11px] border border-[var(--color-border-hairline)] bg-[var(--color-canvas)]/45 px-3.5 text-[15px] text-[var(--color-ink)] placeholder:text-[var(--color-ink-muted)]/70 focus:border-[var(--color-focus-ring)] focus:outline-none"
                  />

                  <PasswordRuleList rules={passwordRules.slice(3)} />
                </div>
              )}

              <button
                type="submit"
                disabled={submitting || !isAuthFormReady}
                className="mt-2 w-full min-h-[44px] inline-flex items-center justify-center rounded-full bg-[var(--color-forest)] hover:bg-[var(--color-forest-hover)] border border-[var(--color-forest-border)] px-5 text-[15px] font-semibold text-[var(--color-on-forest)] transition-all active:scale-95 disabled:opacity-60"
              >
                {submitting ? (
                  <Loader2 className="h-[18px] w-[18px] animate-spin" aria-hidden="true" />
                ) : activeMode === 'signin' ? (
                  'Sign in'
                ) : activeMode === 'signup' ? (
                  'Create account'
                ) : activeMode === 'forgot' ? (
                  'Reset'
                ) : (
                  'Update'
                )}
              </button>
            </form>

            <div
              className={`mt-5 flex items-center gap-3 border-t border-[var(--color-border-hairline)] pt-4 text-xs text-[var(--color-ink-muted)] ${
                activeMode === 'signin' ? 'justify-between' : 'justify-center'
              }`}
            >
              {activeMode === 'signin' && (
                <button
                  type="button"
                  onClick={() => switchMode('forgot')}
                  className="min-h-[36px] font-medium text-[var(--color-ink-muted)] transition-colors hover:text-[var(--color-ink)] active:scale-95"
                >
                  Forgot password?
                </button>
              )}
              <button
                type="button"
                onClick={() => {
                  if (activeMode === 'recovery') {
                    onCancelRecovery?.();
                  }
                  switchMode(activeMode === 'signin' ? 'signup' : 'signin');
                }}
                className="min-h-[36px] font-semibold text-[var(--color-accent-ink)] transition-colors hover:text-[var(--color-forest-hover)] active:scale-95"
              >
                {activeMode === 'signin' ? 'Create an account' : 'Back to sign in'}
              </button>
            </div>
          </>
        )}
      </div>
    </main>
  );
}
