import { FormEvent, useState } from 'react';
import { CheckCircle2, Eye, EyeOff, KeyRound, LockKeyhole, Mail } from 'lucide-react';
import { api, Page, useApp } from '../lib';

const MIN = 8;
const MAX = 72;

/** Password field with a show/hide toggle. */
function PasswordInput({ label, value, onChange, autoComplete, hint }: { label: string; value: string; onChange: (value: string) => void; autoComplete: string; hint?: string }) {
  const [shown, setShown] = useState(false);
  return (
    <label className="block text-sm font-medium text-slate-700">
      {label}
      <span className="relative mt-2 block">
        <LockKeyhole size={17} className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" />
        <input type={shown ? 'text' : 'password'} autoComplete={autoComplete} required value={value} onChange={event => onChange(event.target.value)} className="input h-11 pl-10 pr-11" />
        <button type="button" onClick={() => setShown(v => !v)} aria-label={shown ? `Hide ${label.toLowerCase()}` : `Show ${label.toLowerCase()}`} className="absolute right-3 top-1/2 -translate-y-1/2 text-slate-400 hover:text-slate-600">
          {shown ? <EyeOff size={17} /> : <Eye size={17} />}
        </button>
      </span>
      {hint && <span className="mt-1 block text-xs font-normal text-mute">{hint}</span>}
    </label>
  );
}

/** Lets the signed-in user replace the password an administrator assigned to the account. */
export default function ChangePassword() {
  const { uid, users } = useApp();
  const me = users.find((user: any) => user.id === uid);
  const [current, setCurrent] = useState('');
  const [next, setNext] = useState('');
  const [confirm, setConfirm] = useState('');
  const [error, setError] = useState('');
  const [done, setDone] = useState(false);
  const [saving, setSaving] = useState(false);

  const validate = () => {
    if (next.length < MIN) return `The new password must be at least ${MIN} characters.`;
    if (next.length > MAX) return `The new password can be at most ${MAX} characters.`;
    if (next === current) return 'The new password must be different from the current one.';
    if (next !== confirm) return 'The new passwords do not match.';
    return '';
  };

  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setDone(false);
    const problem = validate();
    setError(problem);
    if (problem) return;
    setSaving(true);
    try {
      await api('/auth/password', uid, 'PUT', { currentPassword: current, newPassword: next });
      setCurrent(''); setNext(''); setConfirm('');
      setDone(true);
    } catch (e: any) {
      // The backend sends no message text, so the HTTP status decides what to tell the user.
      if (e?.status === 401) setError('The current password is incorrect.');
      else if (e?.status === 400) setError('The new password was rejected. It must be different from the current one and 8–72 characters long.');
      else setError(e instanceof Error ? e.message : 'Could not change the password. Please try again.');
    } finally {
      setSaving(false);
    }
  };

  return (
    <Page crumbs={[['Overview', '/'], ['Change password']]} title="Change password">
      <div className="card mx-auto max-w-md p-6">
        <div className="mb-5 grid h-11 w-11 place-items-center rounded-xl bg-mint text-brand"><KeyRound size={21} /></div>
        <p className="mb-5 text-sm text-mute">Enter the password you were given, then choose a new one that only you know.</p>
        <form onSubmit={submit} className="space-y-5">
          <label className="block text-sm font-medium text-slate-700">
            Email address
            <span className="relative mt-2 block">
              <Mail size={17} className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" />
              <input type="email" value={me?.email ?? ''} readOnly autoComplete="username" className="input h-11 cursor-not-allowed bg-slate-50 pl-10 text-mute" />
            </span>
          </label>
          <PasswordInput label="Current password" value={current} onChange={setCurrent} autoComplete="current-password" />
          <PasswordInput label="New password" value={next} onChange={setNext} autoComplete="new-password" hint={`${MIN}–${MAX} characters.`} />
          <PasswordInput label="Confirm new password" value={confirm} onChange={setConfirm} autoComplete="new-password" />

          {error && <p role="alert" className="rounded-lg border border-red-200 bg-red-50 px-3 py-2.5 text-sm text-red-700">{error}</p>}
          {done && <p role="status" className="flex items-center gap-2 rounded-lg border border-emerald-200 bg-emerald-50 px-3 py-2.5 text-sm text-emerald-800"><CheckCircle2 size={16} />Your password has been changed.</p>}

          <button type="submit" disabled={saving} className="btn btn-primary flex h-11 w-full justify-center disabled:cursor-not-allowed disabled:opacity-60">
            {saving ? 'Saving…' : 'Change password'}
          </button>
        </form>
      </div>
    </Page>
  );
}
