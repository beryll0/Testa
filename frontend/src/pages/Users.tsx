import { FormEvent, useCallback, useEffect, useState } from 'react';
import { Plus, UserCheck, UserX } from 'lucide-react';
import { api, Badge, Empty, Page, useApp } from '../lib';

type AdminUser = { id: number; name: string; email: string; active: boolean; systemAccount: boolean; projects: { id: number; name: string; role: string }[] };

const initials = (name: string) => name.split(' ').map(part => part[0]).join('').slice(0, 2).toUpperCase();

/** User administration: create accounts and deactivate or reactivate them. Project Managers only. */
export default function Users() {
  const { uid, isAdmin, act, projects, pid } = useApp();
  const [rows, setRows] = useState<AdminUser[] | null>(null);
  const [f, setF] = useState({ q: '', status: '' });
  const [creating, setCreating] = useState(false);
  const [draft, setDraft] = useState({ name: '', email: '', password: '', project_id: '', project_role: 'Developer' });
  const [error, setError] = useState('');

  // Default new accounts to the currently selected project when it becomes available.
  useEffect(() => {
    if (!draft.project_id && pid) setDraft(current => ({ ...current, project_id: String(pid) }));
  }, [draft.project_id, pid]);

  const refresh = useCallback(() => api('/admin/users', uid).then(setRows).catch(() => setRows([])), [uid]);
  useEffect(() => { if (isAdmin) refresh(); }, [isAdmin, refresh]);

  const crumbs: [string, string?][] = [['Overview', '/'], ['Users']];
  if (!isAdmin) return <Page crumbs={crumbs} title="Users"><Empty>Only Project Managers can manage users.</Empty></Page>;

  const visible = (rows ?? []).filter(user =>
    `${user.name} ${user.email}`.toLowerCase().includes(f.q.toLowerCase()) && (!f.status || (f.status === 'active') === user.active));

  const create = async (event: FormEvent) => {
    event.preventDefault(); setError('');
    if (!draft.name.trim()) return setError('Enter a name.');
    if (!draft.email.trim()) return setError('Enter an email address.');
    if (draft.password.length < 8) return setError('Password must contain at least 8 characters.');
    if (!draft.project_id) return setError('Select a project.');
    try {
      await api('/admin/users', uid, 'POST', {
        name: draft.name.trim(), email: draft.email.trim(), password: draft.password,
        project_id: Number(draft.project_id), project_role: draft.project_role,
      });
    } catch (e: any) { return setError(e.message); }
    await act(async () => undefined, `${draft.name.trim()} was created`);
    setDraft({ name: '', email: '', password: '', project_id: String(pid ?? ''), project_role: 'Developer' }); setCreating(false); refresh();
  };

  const toggle = async (user: AdminUser) => {
    const verb = user.active ? 'deactivate' : 'activate';
    const warning = user.active ? `${user.name} will no longer be able to sign in. Their project memberships and test history are kept.` : `${user.name} will be able to sign in again.`;
    if (!confirm(`${user.active ? 'Deactivate' : 'Reactivate'} ${user.name}? ${warning}`)) return;
    if (await act(() => api(`/users/${user.id}/${verb}`, uid, 'POST'), user.active ? 'User deactivated' : 'User reactivated')) refresh();
  };

  return (
    <Page crumbs={crumbs} title="Users"
      actions={!creating && <button className="btn btn-primary" onClick={() => setCreating(true)}><Plus size={14} />New user</button>}>
      {creating && <section className="card mb-6 p-5">
        <h2 className="mb-3 font-semibold">New user</h2>
        <form className="grid gap-3 sm:grid-cols-2" onSubmit={create} noValidate>
          <label className="text-sm"><span className="text-mute">Full name</span>
            <input className="input mt-1" value={draft.name} onChange={e => setDraft({ ...draft, name: e.target.value })} autoFocus /></label>
          <label className="text-sm"><span className="text-mute">Email</span>
            <input className="input mt-1" type="email" value={draft.email} onChange={e => setDraft({ ...draft, email: e.target.value })} /></label>
          {error && <p role="alert" className="text-sm text-[#EF4444] sm:col-span-2">{error}</p>}
          <label className="text-sm"><span className="text-mute">Initial password (at least 8 characters)</span>
            <input className="input mt-1" type="password" autoComplete="new-password" value={draft.password} onChange={e => setDraft({ ...draft, password: e.target.value })} /></label>
          <label className="text-sm"><span className="text-mute">Project</span>
            <select className="input mt-1" value={draft.project_id} onChange={e => setDraft({ ...draft, project_id: e.target.value })} required>
              <option value="">Select a project</option>
              {projects.map((project: any) => <option key={project.id} value={project.id}>{project.name}</option>)}
            </select>
          </label>
          <label className="text-sm"><span className="text-mute">Project role</span>
            <select className="input mt-1" value={draft.project_role} onChange={e => setDraft({ ...draft, project_role: e.target.value })} required>
              <option value="Project Manager">Project Manager</option>
              <option value="Developer">Developer</option>
              <option value="QA Analyst">QA Analyst</option>
            </select>
          </label>
          {projects.length === 0 && <p className="text-sm text-[#EF4444] sm:col-span-2">You need to belong to a project before creating a project user.</p>}
          <p className="text-xs text-mute sm:col-span-2">The account will be added to the selected project with this role. Share the initial password securely.</p>
          <div className="flex gap-2 sm:col-span-2">
            <button className="btn btn-primary" disabled={!projects.length}>Create user</button>
            <button type="button" className="btn" onClick={() => { setCreating(false); setError(''); setDraft({ name: '', email: '', password: '', project_id: String(pid ?? ''), project_role: 'Developer' }); }}>Cancel</button>
          </div>
        </form>
      </section>}

      <div className="mb-4 flex flex-wrap gap-3">
        <input className="input max-w-xs" placeholder="Search name or email" aria-label="Search users" value={f.q} onChange={e => setF({ ...f, q: e.target.value })} />
        <select className="input max-w-[11rem]" aria-label="Filter by status" value={f.status} onChange={e => setF({ ...f, status: e.target.value })}>
          <option value="">All statuses</option><option value="active">Active</option><option value="inactive">Deactivated</option>
        </select>
      </div>

      {rows === null ? <Empty>Loading users…</Empty> : !visible.length ? <Empty>No users match these filters.</Empty> : (
        <div className="card divide-y divide-line">
          {visible.map(user => (
            <div key={user.id} className={`flex flex-wrap items-center gap-4 px-4 py-3 text-sm ${user.active ? '' : 'bg-slate-50'}`}>
              <span className="grid h-9 w-9 shrink-0 place-items-center rounded-full bg-mint text-xs font-semibold text-brand">{initials(user.name)}</span>
              <div className="min-w-0 flex-1">
                <div className={`font-medium ${user.active ? '' : 'text-mute'}`}>{user.name}{user.id === uid && <span className="ml-2 text-xs text-mute">(you)</span>}</div>
                <div className="truncate text-xs text-mute">{user.email}</div>
              </div>
              <div className="hidden w-72 shrink-0 text-xs text-mute md:block">
                {user.projects.length ? user.projects.map(p => `${p.name} · ${p.role}`).join(', ') : 'No projects'}
              </div>
              <Badge s={user.active ? 'active' : 'inactive'} />
              <button type="button" disabled={user.id === uid || user.systemAccount} title={user.systemAccount ? 'The system account cannot be deactivated' : user.id === uid ? 'You cannot deactivate your own account' : undefined}
                aria-label={`${user.active ? 'Deactivate' : 'Reactivate'} ${user.name}`} onClick={() => toggle(user)}
                className={`btn disabled:cursor-not-allowed disabled:opacity-40 ${user.active ? 'text-[#EF4444]' : ''}`}>
                {user.active ? <UserX size={14} /> : <UserCheck size={14} />}{user.active ? 'Deactivate' : 'Reactivate'}
              </button>
            </div>
          ))}
        </div>
      )}
    </Page>
  );
}
