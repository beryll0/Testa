import { createContext, useContext, useEffect, useMemo, useState, useCallback, ReactNode } from 'react';
import { Link } from 'react-router-dom';
import { config } from './config';

const CAN: Record<string, string[]> = {
  manage: ['Project Manager'], execute: ['Project Manager', 'Developer', 'QA Analyst'], author: ['Project Manager', 'QA Analyst'],
};

type CsrfToken = { headerName: string; token: string };
let csrfToken: CsrfToken | null = null;
const apiRoot = `${config.apiBaseUrl.replace(/\/$/, '')}/api/v1`;

async function getCsrfToken() {
  if (csrfToken) return csrfToken;
  const response = await fetch(`${apiRoot}/auth/csrf`, { credentials: 'include' });
  if (!response.ok) throw new Error('Could not get a CSRF token from the backend.');
  csrfToken = await response.json() as CsrfToken;
  return csrfToken;
}

export async function api(path: string, _uid: number | null, method = 'GET', body?: any) {
  const verb = method.toUpperCase();
  const headers = new Headers();
  if (body !== undefined) headers.set('Content-Type', 'application/json');
  if (!['GET', 'HEAD', 'OPTIONS'].includes(verb)) {
    const csrf = await getCsrfToken();
    headers.set(csrf.headerName, csrf.token);
  }
  const response = await fetch(`${apiRoot}${path.startsWith('/') ? path : `/${path}`}`, {
    method: verb, headers, credentials: 'include',
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  const raw = await response.text();
  let payload: any = null;
  if (raw) { try { payload = JSON.parse(raw); } catch { payload = raw; } }
  if (!response.ok) {
    if (response.status === 403) csrfToken = null;
    throw Object.assign(new Error(payload?.message || payload?.error || `Backend request failed (${response.status})`), { status: response.status });
  }
  if (path === '/auth/logout') csrfToken = null;
  return payload;
}

// ---- Derived statistics: the single place where statuses are computed from steps ----
const grp = (a: any[], k: string) => {
  const m = new Map<number, any[]>();
  a.forEach(x => { if (!m.has(x[k])) m.set(x[k], []); m.get(x[k])!.push(x); });
  return m;
};
export function derive(m: any) {
  const steps = grp(m.steps ?? [], 'test_case_id'), tcs = grp((m.tcs ?? []).filter((t: any) => t.requirement_id), 'requirement_id');
  const scenarios = grp(m.testScenarios ?? [], 'requirementId');
  // Hierarchy: Epic -> Requirement -> Sprint. A requirement belongs to one epic and may be planned into one sprint.
  const reqs = grp(m.reqs ?? [], 'epic_id'), sprintReqs = grp((m.reqs ?? []).filter((r: any) => r.sprint_id), 'sprint_id');
  const epicById = new Map<number, any>((m.epics ?? []).map((e: any) => [e.id, e]));
  const g = (mp: Map<number, any[]>, id: number) => mp.get(id) || [];
  const countTests = (tests: any[]) => {
    const counts = { passed: 0, failed: 0, waiting: 0 };
    tests.forEach(test => { const status = test.status || 'waiting'; if (status in counts) counts[status as keyof typeof counts]++; });
    return counts;
  };
  const D: any = {
    stepsOf: (t: any) => g(steps, t.id),
    tcsOf: (r: any) => g(tcs, r.id), reqsOf: (e: any) => g(reqs, e.id), reqsInSprint: (s: any) => g(sprintReqs, s.id),
    // Epics that deliver requirements in this sprint, and sprints that deliver requirements of this epic.
    epicsOf: (s: any) => [...new Set(g(sprintReqs, s.id).map((r: any) => r.epic_id))].map(id => epicById.get(id)).filter(Boolean),
    sprintsOf: (e: any) => (m.sprints ?? []).filter((s: any) => g(reqs, e.id).some((r: any) => r.sprint_id === s.id)),
    scenariosOf: (r: any) => g(scenarios, r.id),
    unitTestsOf: (r: any) => g(scenarios, r.id).flatMap((scenario: any) => scenario.unitTests ?? []),
    tcSt: (t: any) => { const s = g(steps, t.id); return s.some(x => x.status === 'failed') ? 'failed' : s.length && s.every(x => x.status === 'passed') ? 'passed' : 'waiting'; },
    reqSt: (r: any) => { const tests = D.unitTestsOf(r); return tests.some((t: any) => t.status === 'failed') ? 'failed' : tests.length && tests.every((t: any) => t.status === 'passed') ? 'verified' : 'waiting'; },
    stat: (list: any[]) => countTests(list),
  };
  D.statReqs = (rs: any[]) => countTests(rs.flatMap(r => D.unitTestsOf(r)));
  D.statEpic = (e: any) => D.statReqs(D.reqsOf(e));
  D.statSprint = (s: any) => D.statReqs(D.reqsInSprint(s));
  D.statAll = () => countTests(m.unitTests ?? []);
  return D;
}

const Ctx = createContext<any>(null);
export const useApp = () => useContext(Ctx);

export function Provider({ children }: { children: ReactNode }) {
  const [uid, setUid] = useState<number | null>(null);
  const [pid, setPid] = useState<number | null>(() => Number(localStorage.getItem('testa.pid')) || null);
  const [users, setUsers] = useState<any[]>([]);
  const [projects, setProjects] = useState<any[]>([]);
  const [projectsLoaded, setProjectsLoaded] = useState(false);
  const [model, setModel] = useState<any>(null);
  const [toasts, setToasts] = useState<any[]>([]);
  const [exp, setExp] = useState<Set<string> | null>(null); // tree expansion survives navigation
  const [fatal, setFatal] = useState('');

  const toast = (msg: string, err = false) => {
    const id = Math.random(); setToasts(t => [...t, { id, msg, err }]);
    setTimeout(() => setToasts(t => t.filter(x => x.id !== id)), 3500);
  };
  const [authReady, setAuthReady] = useState(false);
  useEffect(() => {
    localStorage.removeItem('testa.uid');
    api('/auth/me', null).then((me: any) => setUid(me.id)).catch(() => setUid(null)).finally(() => setAuthReady(true));
  }, []);
  const loadUsers = useCallback(() => uid
    ? api('/users', uid).then(setUsers).catch(e => setFatal(e.message))
    : Promise.resolve(setUsers([])), [uid]);
  useEffect(() => { loadUsers(); }, [loadUsers]);
  useEffect(() => { if (pid) localStorage.setItem('testa.pid', String(pid)); }, [pid]);
  const loadProjects = useCallback(() => {
    if (!uid) { setProjects([]); setProjectsLoaded(false); return Promise.resolve(); }
    return api('/me/projects', uid).then(p => { setProjects(p); setProjectsLoaded(true); setPid((cur: number | null) => (p.find((x: any) => x.id === cur) ? cur : p[0]?.id ?? null)); }).catch(() => setUid(null));
  }, [uid]);
  useEffect(() => { loadProjects(); }, [loadProjects]);
  const load = useCallback(() => (pid && uid ? api(`/projects/${pid}/model`, uid).then(setModel).catch(e => toast(e.message, true)) : Promise.resolve()), [pid, uid]);
  useEffect(() => { setModel(null); setExp(null); load(); }, [load]);

  const project = projects.find(p => p.id === pid);
  const role = project?.role;
  // The backend decides; this only hides controls. A Project Manager of any project may manage users.
  const isAdmin = users.some((user: any) => user.id === uid && user.admin);
  const d = useMemo(() => (model ? derive(model) : null), [model]);
  const act = async (fn: () => Promise<any>, msg: string) => {
    try { const r = await fn(); await Promise.all([load(), loadProjects(), loadUsers()]); toast(msg); return r; } catch (e: any) { toast(e.message, true); }
  };
  const logout = async () => { try { await api('/auth/logout', uid, 'POST'); } catch { /* The local session may already have expired. */ } setUid(null); setModel(null); setProjects([]); setPid(null); };
  const value = { uid, setUid, logout, users, projects, projectsLoaded, authReady, isAdmin, pid, setPid, project, role, model, d, act, refreshModel: load, exp, setExp, toast, can: (a: string) => CAN[a].includes(role), fatal };
  return (
    <Ctx.Provider value={value}>
      {children}
      <div className="fixed bottom-4 right-4 flex flex-col gap-2 z-50" role="status">
        {toasts.map(t => <div key={t.id} className={`rounded-lg px-4 py-2 text-sm text-white ${t.err ? 'bg-[#EF4444]' : 'bg-brand'}`}>{t.msg}</div>)}
      </div>
    </Ctx.Provider>
  );
}

// ---- Presentational helpers ----
export const Logo = ({ icon }: { icon?: boolean }) => (
  <span className="inline-flex items-center gap-2">
    {/* Same file as the browser tab icon, so the two can never drift apart. */}
    <img src="/favicon.svg" width={30} height={30} alt="" aria-hidden />
    {!icon && <span className="text-xl font-semibold tracking-tight text-slate-800">testa</span>}
  </span>
);
const BADGE: any = {
  verified: ['Verified', '#10B981'], passed: ['Passed', '#10B981'], failed: ['Failed', '#EF4444'], waiting: ['Waiting for Tests', '#F59E0B'],
  active: ['Active', '#059669'], on_hold: ['On hold', '#F59E0B'], archived: ['Archived', '#64748B'], inactive: ['Deactivated', '#64748B'], completed: ['Completed', '#64748B'], planned: ['Planned', '#64748B'],
};
export const PROJECT_STATUS: Record<string, string> = { active: 'Active', on_hold: 'On hold', archived: 'Archived' };
export const Badge = ({ s }: { s: string }) => {
  const [t, c] = BADGE[s] || [s, '#64748B'];
  return <span className="inline-flex items-center gap-1.5 rounded-full px-2 py-0.5 text-xs font-medium" style={{ background: c + '1A', color: c }}><i className="w-1.5 h-1.5 rounded-full" style={{ background: c }} />{t}</span>;
};
export const Bar = ({ c }: { c: any }) => {
  const t = c.passed + c.failed + c.waiting || 1;
  return <div className="flex h-1.5 rounded-full overflow-hidden bg-slate-100" title={`${c.passed} passed, ${c.failed} failed, ${c.waiting} waiting`}>
    <i style={{ width: `${c.passed / t * 100}%`, background: '#10B981' }} /><i style={{ width: `${c.failed / t * 100}%`, background: '#EF4444' }} /><i style={{ width: `${c.waiting / t * 100}%`, background: '#F59E0B' }} /></div>;
};
// The counts come from the registered unit tests, so with none a row of zeros would only look like a fault.
export const Counts = ({ c }: { c: any }) => c.passed + c.failed + c.waiting === 0
  ? <span className="text-xs text-mute">No unit tests yet</span>
  : <span className="text-xs text-mute"><b className="text-[#10B981]">{c.passed}</b> passed · <b className="text-[#EF4444]">{c.failed}</b> failed · <b className="text-[#F59E0B]">{c.waiting}</b> waiting</span>;
export const pct = (c: any) => { const t = c.passed + c.failed + c.waiting; return t ? Math.round(c.passed / t * 100) : 0; };
export const Empty = ({ children }: { children: ReactNode }) => <div className="card p-8 text-center text-sm text-mute">{children}</div>;

export function Page({ crumbs, title, badge, actions, children }: any) {
  return (
    <div className="max-w-6xl mx-auto px-6 py-6">
      <nav aria-label="Breadcrumb" className="text-sm text-mute mb-3 flex flex-wrap gap-1">
        {crumbs.map(([l, to]: any, i: number) => <span key={i}>{i > 0 && <span className="mx-1">/</span>}{to ? <Link className="hover:text-brand" to={to}>{l}</Link> : <span className="text-ink">{l}</span>}</span>)}
      </nav>
      <div className="flex items-center justify-between mb-5 gap-3">
        <div className="flex items-center gap-3"><h1 className="text-2xl font-semibold">{title}</h1>{badge}</div>
        <div className="flex gap-2">{actions}</div>
      </div>
      {children}
    </div>
  );
}

// Minimal form: fields = [{name,label,type,options,defaultValue,required,wide}]
export function Form({ fields, submit, label }: any) {
  return (
    <form className="grid gap-3 sm:grid-cols-2" onSubmit={e => {
      e.preventDefault(); const el = e.currentTarget; const f = Object.fromEntries(new FormData(el));
      Promise.resolve(submit(f)).then(() => el.reset());
    }}>
      {fields.map((f: any) => (
        <label key={f.name} className={`text-sm ${f.wide || f.type === 'textarea' ? 'sm:col-span-2' : ''}`}>
          <span className="text-mute">{f.label}</span>
          {f.type === 'textarea' ? <textarea name={f.name} defaultValue={f.defaultValue} required={f.required} rows={3} placeholder={f.placeholder} className="input mt-1" />
            : f.type === 'select' ? <select name={f.name} defaultValue={f.defaultValue} required={f.required} className="input mt-1">{f.options.map((o: any) => <option key={o[0]} value={o[0]}>{o[1]}</option>)}</select>
            : <input name={f.name} type={f.type || 'text'} defaultValue={f.defaultValue} required={f.required} className="input mt-1" />}
        </label>
      ))}
      <div className="sm:col-span-2"><button className="btn btn-primary">{label}</button></div>
    </form>
  );
}
