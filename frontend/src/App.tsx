import { BrowserRouter, Routes, Route, Link, NavLink, Navigate, useParams, useNavigate } from 'react-router-dom';
import { ArrowRight, ChevronDown, Eye, EyeOff, KeyRound, LockKeyhole, Mail, Minus, Play, Plus, Trash2, Workflow, ZoomIn, ZoomOut, LogOut, Users as UsersIcon } from 'lucide-react';
import { FormEvent, useEffect, useMemo, useRef, useState, ReactNode } from 'react';
import AiInsights from './components/AiInsights';
import TestCaseForm from './components/TestCaseForm';
import UnitTests, { UnitTestDetail } from './pages/UnitTests';
import TestScenarios from './pages/TestScenarios';
import TestRuns, { TestRunDetail } from './pages/TestRuns';
import { requirementOptions } from './pages/TestCases';
import Users from './pages/Users';
import ChangePassword from './pages/ChangePassword';
import { Provider, useApp, api, PROJECT_STATUS, Logo, Badge, Bar, Counts, Page, Form, Empty, pct } from './lib';

const by = (a: any[], id: any) => a.find(x => x.id == id);
const NF = () => <Page crumbs={[['Overview', '/']]} title="Not found"><Empty>This item no longer exists. <Link className="text-brand" to="/">Back to overview</Link></Empty></Page>;
const dates = (s: any) => `${s.start_date} → ${s.end_date}`;
const lines = (t: string) => (t || '').split('\n').filter(Boolean);
/** An epic covers a sprint when the sprint's dates lie completely inside the epic's dates (ISO dates compare as text). */
const covers = (e: any, s: any) => !e.start_date || !e.end_date || (e.start_date <= s.start_date && s.end_date <= e.end_date);
/** The fields PUT /requirements/{id} needs, with the sprint replaced (null takes the requirement out of its sprint). */
const reqPayload = (r: any, sprintId: number | null) => ({ title: r.title, description: r.description, priority: r.priority, criteria: r.criteria, sprint_id: sprintId });
const sprintChoice = (v: any) => (v ? Number(v) : null);

function Login() {
  const { setUid, fatal } = useApp();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const signIn = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      const { id } = await api('/auth/login', null, 'POST', { email: email.trim(), password });
      setUid(id);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Unable to sign in. Please try again.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <main className="min-h-screen bg-slate-50 lg:grid lg:grid-cols-2">
      <section className="relative hidden min-h-screen overflow-hidden bg-[#102C28] px-12 py-10 text-white lg:flex lg:flex-col lg:justify-between xl:px-20">
        <div className="absolute -right-32 -top-32 h-96 w-96 rounded-full border border-white/10" />
        <div className="absolute -right-16 -top-16 h-64 w-64 rounded-full border border-white/10" />
        <div className="relative"><Logo /></div>
        <div className="relative max-w-lg py-16">
          <div className="mb-6 inline-flex items-center gap-2 rounded-full border border-white/15 bg-white/5 px-3 py-1.5 text-xs text-emerald-100">
            <Workflow size={15} /> Project clarity, from start to finish
          </div>
          <h1 className="text-4xl font-semibold leading-tight xl:text-5xl">Make every project milestone count.</h1>
          <p className="mt-5 max-w-md text-base leading-7 text-slate-300">Bring requirements, sprints, and test results together in one clear view.</p>
          <div className="mt-10 space-y-4 text-sm text-slate-200">
            {['Trace requirements through delivery', 'Keep your team aligned on progress', 'See quality signals as they happen'].map(item =>
              <div key={item} className="flex items-center gap-3"><span className="grid h-6 w-6 place-items-center rounded-full bg-emerald-400/15 text-emerald-300">✓</span>{item}</div>
            )}
          </div>
        </div>
        <p className="relative text-xs text-slate-400">A calmer way to build with confidence.</p>
      </section>

      <section className="flex min-h-screen flex-col px-5 py-7 sm:px-10 lg:px-12">
        <div className="lg:hidden"><Logo /></div>
        <div className="mx-auto my-auto w-full max-w-md py-10">
          <div className="mb-8">
            <div className="mb-5 hidden h-11 w-11 place-items-center rounded-xl bg-mint text-brand lg:grid"><LockKeyhole size={21} /></div>
            <p className="text-sm font-medium text-brand">Welcome to Testa</p>
            <h2 className="mt-2 text-3xl font-semibold tracking-tight text-ink">Welcome back</h2>
            <p className="mt-2 text-sm text-mute">Sign in to continue to your workspace.</p>
          </div>

          <form onSubmit={signIn} className="space-y-5">
            <label className="block text-sm font-medium text-slate-700">
              Email address
              <span className="relative mt-2 block">
                <Mail size={17} className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" />
                <input type="email" autoComplete="username" required value={email} onChange={event => setEmail(event.target.value)} placeholder="you@example.com" className="input h-11 pl-10" />
              </span>
            </label>
            <label className="block text-sm font-medium text-slate-700">
              Password
              <span className="relative mt-2 block">
                <LockKeyhole size={17} className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" />
                <input type={showPassword ? 'text' : 'password'} autoComplete="current-password" required value={password} onChange={event => setPassword(event.target.value)} placeholder="Enter your password" className="input h-11 pl-10 pr-11" />
                <button type="button" onClick={() => setShowPassword(value => !value)} aria-label={showPassword ? 'Hide password' : 'Show password'} className="absolute right-3 top-1/2 -translate-y-1/2 text-slate-400 hover:text-slate-600">
                  {showPassword ? <EyeOff size={17} /> : <Eye size={17} />}
                </button>
              </span>
            </label>

            {error && <p role="alert" className="rounded-lg border border-red-200 bg-red-50 px-3 py-2.5 text-sm text-red-700">{error}</p>}
            {fatal && <p role="alert" className="rounded-lg border border-red-200 bg-red-50 px-3 py-2.5 text-sm text-red-700">Unable to load the app: {fatal}</p>}

            <button type="submit" disabled={submitting} className="btn btn-primary flex h-11 w-full justify-center disabled:cursor-not-allowed disabled:opacity-60">
              {submitting ? 'Signing in…' : 'Sign in'} {!submitting && <ArrowRight size={16} />}
            </button>
          </form>

          <p className="mt-6 text-center text-xs text-mute">Use the local demo account listed in the project setup instructions.</p>
        </div>
      </section>
    </main>
  );
}

/** Avatar dropdown in the header: shows who is signed in and offers Change password and Log out. */
function UserMenu({ name, email, role, onLogout }: { name: string; email: string; role: string; onLogout: () => void }) {
  const [open, setOpen] = useState(false);
  const box = useRef<HTMLDivElement>(null);
  const nav = useNavigate();
  const initials = (name || '?').split(' ').map(part => part[0]).join('').slice(0, 2).toUpperCase();

  // Close on an outside click or Escape.
  useEffect(() => {
    if (!open) return;
    const outside = (event: MouseEvent) => { if (!box.current?.contains(event.target as Node)) setOpen(false); };
    const escape = (event: KeyboardEvent) => { if (event.key === 'Escape') setOpen(false); };
    document.addEventListener('mousedown', outside);
    document.addEventListener('keydown', escape);
    return () => { document.removeEventListener('mousedown', outside); document.removeEventListener('keydown', escape); };
  }, [open]);

  const item = 'flex w-full items-center gap-2 rounded-lg px-3 py-2 text-left text-sm hover:bg-slate-50';
  return (
    <div ref={box} className="relative">
      <button aria-haspopup="menu" aria-expanded={open} onClick={() => setOpen(v => !v)} className="flex items-center gap-1.5 rounded-full p-0.5 pr-1.5 hover:bg-slate-100">
        <span className="w-8 h-8 rounded-full bg-brand text-white text-xs font-semibold grid place-items-center">{initials}</span>
        <ChevronDown size={14} className={`text-mute transition-transform ${open ? 'rotate-180' : ''}`} />
      </button>
      {open && <div role="menu" className="absolute right-0 top-11 z-50 w-64 card p-2 shadow-lg">
        <div className="px-3 pb-2 pt-1">
          <p className="truncate text-sm font-semibold text-ink">{name}</p>
          <p className="truncate text-xs text-mute">{email}</p>
          <p className="mt-0.5 text-xs text-mute">{role}</p>
        </div>
        <div className="border-t border-line pt-1">
          <button role="menuitem" className={item} onClick={() => { setOpen(false); nav('/account/password'); }}><KeyRound size={15} className="text-mute" />Change password</button>
          <button role="menuitem" className={`${item} text-red-600`} onClick={() => { setOpen(false); nav('/'); onLogout(); }}><LogOut size={15} />Log out</button>
        </div>
      </div>}
    </div>
  );
}

function Shell({ children }: { children: ReactNode }) {
  const { projects, pid, setPid, project, role, logout, users, uid, act, isAdmin } = useApp();
  const [projectMenu, setProjectMenu] = useState(false);
  const [creatingProject, setCreatingProject] = useState(false);
  const me = by(users, uid);
  const link = ({ isActive }: any) => `whitespace-nowrap px-2 py-1.5 rounded-lg text-sm ${isActive ? 'bg-mint text-brand font-medium' : 'text-mute hover:text-ink'}`;
  return (
    <>
      <header className="bg-white border-b border-line sticky top-0 z-40">
        <div className="max-w-[1400px] mx-auto px-6 h-14 flex items-center gap-4">
          <Link to="/" aria-label="testa home"><Logo /></Link>
          <div className="relative">
            <button aria-haspopup="menu" aria-expanded={projectMenu} onClick={() => setProjectMenu(v => !v)} className="flex items-center gap-2 text-sm border border-line rounded-lg px-2 py-1.5 bg-white hover:border-brand">
              <i className="w-2 h-2 rounded-full bg-brand" />
              <span className="max-w-32 truncate xl:max-w-48">{project?.name ?? 'Select project'}</span>
              <span className="text-xs text-brand">{PROJECT_STATUS[project?.status] ?? ''}</span>
            </button>
            {projectMenu && <div role="menu" className="absolute left-0 top-11 z-50 w-72 card p-2 shadow-lg">
              {projects.map((p: any) => <button key={p.id} role="menuitem" onClick={() => { setPid(p.id); setProjectMenu(false); setCreatingProject(false); }} className={`w-full flex items-center gap-2 rounded-lg px-3 py-2 text-left text-sm ${p.id === pid ? 'bg-mint text-brand' : 'hover:bg-slate-50'}`}>
                <i className={`w-2 h-2 rounded-full ${p.id === pid ? 'bg-brand' : 'bg-slate-300'}`} /><span className="truncate">{p.name}</span></button>)}
              {!creatingProject && <button onClick={() => setCreatingProject(true)} className="w-full mt-1 border-t border-line px-3 pt-3 pb-2 text-left text-sm font-medium text-brand flex items-center gap-2"><Plus size={15} />Create a new project</button>}
              {creatingProject && <div className="mt-2 border-t border-line pt-3 px-1">
                <Form label="Create project" submit={async (v: any) => { const r = await act(() => api('/projects', uid, 'POST', v), 'Project created'); if (r?.id) { setPid(r.id); setCreatingProject(false); setProjectMenu(false); } }} fields={[
                  { name: 'name', label: 'Project name', required: true },
                  { name: 'description', label: 'Description', type: 'textarea' },
                  { name: 'status', label: 'Status', type: 'select', defaultValue: 'active', options: [['active', 'Active'], ['on_hold', 'On hold'], ['archived', 'Archived']] }]} />
              </div>}
            </div>}
          </div>
          <nav className="flex min-w-0 flex-1 gap-0.5 overflow-x-auto [&>*:first-child]:ml-auto [&>*:last-child]:mr-auto">
            <NavLink to="/" end className={link}>Overview</NavLink><NavLink to="/tree" className={link}>Traceability Tree</NavLink>
            <NavLink to="/epics" className={link}>Epics</NavLink><NavLink to="/sprints" className={link}>Sprints</NavLink><NavLink to="/requirements" className={link}>Requirements</NavLink><NavLink to="/test-scenarios" className={link}>Test Scenarios</NavLink><NavLink to="/test-cases" className={link}>Unit Tests</NavLink><NavLink to="/runs" className={link}>Test Runs</NavLink>
          </nav>
          {isAdmin && <NavLink to="/users" aria-label="Users" title="Manage users" className={({ isActive }: any) => `grid h-8 w-8 shrink-0 place-items-center rounded-full ${isActive ? 'bg-mint text-brand' : 'text-mute hover:bg-slate-100 hover:text-ink'}`}><UsersIcon size={16} /></NavLink>}
          <span className="hidden whitespace-nowrap text-sm text-mute 2xl:inline">Role: {role}</span>
          <UserMenu name={me?.name ?? ''} email={me?.email ?? ''} role={role} onLogout={logout} />
        </div>
      </header>
      {children}
    </>
  );
}

// ---------- Overview ----------
function Overview() {
  const { model: m, d, project } = useApp();
  const nav = useNavigate();
  const sp = m.sprints.find((s: any) => s.status === 'active');
  const all = d.statAll(); const total = all.passed + all.failed + all.waiting;
  const stages = [
    ['Project & Epics', `${m.epics.length} Epics`, '/project'], ['Functional Requirements', `${m.reqs.length} FRs`, '/requirements'],
    ['Active Sprint', sp?.name ?? 'None', sp ? `/s/${sp.id}` : '/sprints'], ['Unit Tests', `${m.unitTests.length} registered`, '/test-cases'],
    ['JUnit Results', 'Runner not connected', '/runs'], ['Test Status', all.failed ? 'Failures recorded' : all.waiting ? 'Awaiting execution' : 'No unit tests', '/tree'],
  ];
  const reqs = sp ? d.reqsInSprint(sp).slice(0, 4).map((r: any) => ({ r, e: by(m.epics, r.epic_id) })) : [];
  return (
    <Page crumbs={[['Overview']]} title={project.name} badge={<Badge s={project.status} />}>
      <div className="grid grid-cols-2 lg:grid-cols-6 gap-3 mb-8">
        {stages.map(([l, v, to], i) => <button key={l} onClick={() => nav(to)} className="card p-4 text-left hover:border-brand focus-visible:outline focus-visible:outline-2 focus-visible:outline-brand">
          <div className="text-xs text-mute">{i + 1}. {l}</div><div className="text-lg font-semibold mt-1">{v}</div></button>)}
      </div>
      <AiInsights />
      <h2 className="font-semibold mb-3">Active sprint traceability{sp && <span className="text-mute font-normal"> — {sp.name}, {total} tests</span>}</h2>
      {!reqs.length ? <Empty>No active sprint with requirements yet.</Empty> :
        <div className="card divide-y divide-line">{reqs.map(({ r, e }: any) => {
          const c = d.statReqs([r]);
          return <div key={r.id} className="p-4 grid grid-cols-12 gap-3 items-center">
            <Link to={`/r/${r.id}`} className="col-span-4 font-medium hover:text-brand">{r.code}: {r.title}</Link>
            <Link to={`/e/${e.id}`} className="col-span-2 text-sm text-mute hover:text-brand">{e.code}</Link>
            <div className="col-span-3"><Bar c={c} /><Counts c={c} /></div>
            <div className="col-span-2"><Badge s={d.reqSt(r)} /></div>
            <div className="col-span-1 text-right"><Link className="btn" to={`/r/${r.id}`}>Open</Link></div>
          </div>;
        })}</div>}
    </Page>
  );
}

// ---------- Traceability tree ----------
function Tree() {
  const { model: m, d, exp, setExp, project } = useApp();
  const [zoom, setZoom] = useState(1);
  // Sprints an epic shows: those inside its dates, plus any that already deliver one of its requirements.
  const sprintsIn = (e: any) => m.sprints.filter((x: any) => covers(e, x) || d.reqsOf(e).some((r: any) => r.sprint_id === x.id));
  // Open the project and its epics, and the active sprint inside each epic.
  const defaults = useMemo(() => {
    const s = new Set<string>(['p', ...m.epics.map((e: any) => 'e' + e.id)]); const sp = m.sprints.find((x: any) => x.status === 'active');
    if (sp) m.epics.forEach((e: any) => s.add(`e${e.id}-s${sp.id}`));
    return s;
  }, [m]);
  const cur: Set<string> = exp ?? defaults;
  const toggle = (id: string) => { const n = new Set(cur); n.has(id) ? n.delete(id) : n.add(id); setExp(n); };
  const everything = () => new Set<string>(['p', ...m.epics.map((x: any) => 'e' + x.id), ...m.epics.flatMap((e: any) => [`e${e.id}-b`, ...sprintsIn(e).map((x: any) => `e${e.id}-s${x.id}`)]), ...m.reqs.map((x: any) => 'r' + x.id), ...m.testScenarios.map((x: any) => 'c' + x.id)]);

  const N = (id: string, card: ReactNode, kids: () => ReactNode[]) => {
    const ks = kids(); const open = cur.has(id);
    return <div key={id} className="flex items-center">
      <div className="flex items-center gap-1 shrink-0">{card}
        {ks.length > 0 && <button onClick={() => toggle(id)} aria-expanded={open} aria-label={open ? 'Collapse' : 'Expand'} className="w-6 h-6 rounded-full border border-line bg-white grid place-items-center hover:border-brand">{open ? <Minus size={12} /> : <Plus size={12} />}</button>}
      </div>
      {open && ks.length > 0 && <div className="ml-4 pl-6 border-l border-slate-300 flex flex-col gap-3 py-1">
        {ks.map((k, i) => <div key={i} className="relative"><span className="absolute -left-6 top-1/2 w-6 border-t border-slate-300" />{k}</div>)}</div>}
    </div>;
  };
  const Card = ({ to, children, cls = '' }: any) => <Link to={to} className={`card block w-60 p-3 text-sm hover:border-brand ${cls}`}>{children}</Link>;
  const scenarios = (r: any) => d.scenariosOf(r).map((scenario: any) => N('c' + scenario.id,
    <Card to={`/test-scenarios#${scenario.id}`}><div className="font-medium">{scenario.title}</div><div className="text-xs text-mute">{scenario.unitTests.length} unit tests</div></Card>,
    () => scenario.unitTests.map((test: any) => <Card key={test.id} to={`/unit-tests/${test.id}`}><div className="font-medium">{test.title}</div><code className="block truncate text-xs text-mute">{test.junitId}</code><Badge s={test.status || 'waiting'} /></Card>)));
  // Epic -> the sprints inside its dates -> the requirements of that epic planned into the sprint -> scenarios -> unit tests.
  const reqs = (list: any[]) => list.map((r: any) => N('r' + r.id, <Card to={`/r/${r.id}`}><div className="font-medium">{r.code}: {r.title}</div><Badge s={d.reqSt(r)} /></Card>, () => scenarios(r)));
  const epic = (e: any) => { const all = d.reqsOf(e); const unplanned = all.filter((r: any) => !r.sprint_id);
    const sprintNode = (x: any) => { const list = all.filter((r: any) => r.sprint_id === x.id);
      return N(`e${e.id}-s${x.id}`, <Card to={`/s/${x.id}`} cls={x.status === 'active' ? 'border-brand' : ''}><div className="flex justify-between font-medium">{x.name}{x.status === 'active' && <Badge s="active" />}</div>
        <div className="text-xs text-mute">{dates(x)} · {list.length} requirements</div><Counts c={d.statReqs(list)} /></Card>, () => reqs(list)); };
    return N('e' + e.id, <Card to={`/e/${e.id}`}><div className="font-medium">{e.code}: {e.title}</div>
      <div className="text-xs text-mute">{dates(e)}</div><div className="text-xs text-mute">{all.length} requirements · {sprintsIn(e).length} sprints</div><Counts c={d.statReqs(all)} /></Card>,
      () => [...sprintsIn(e).map(sprintNode), ...(unplanned.length ? [N(`e${e.id}-b`, <div className="card block w-60 border-dashed p-3 text-sm text-mute">Not planned in a sprint yet · {unplanned.length} requirements</div>, () => reqs(unplanned))] : [])]); };
  const root = N('p', <Link to="/project" className="block w-64 rounded-xl bg-brand text-white p-4 font-semibold">{project.name}<div className="text-xs font-normal opacity-90">{PROJECT_STATUS[project.status]}</div></Link>,
    () => m.epics.map((e: any) => epic(e)));

  return (
    <Page crumbs={[['Overview', '/'], ['Traceability Tree']]} title="Traceability Tree"
      actions={<>
        <button className="btn" onClick={() => setExp(everything())}>Expand all</button><button className="btn" onClick={() => setExp(new Set(['p']))}>Collapse all</button>
        <button className="btn" aria-label="Zoom out" onClick={() => setZoom(z => Math.max(.4, z - .1))}><ZoomOut size={14} /></button>
        <button className="btn" aria-label="Zoom in" onClick={() => setZoom(z => Math.min(1.2, z + .1))}><ZoomIn size={14} /></button></>}>
      <div className="card p-6 overflow-auto" style={{ maxHeight: '70vh' }}><div style={{ zoom }} className="w-max">{root}</div></div>
      {m.unitTests.some((test: any) => test.scenarioId == null) && <section className="card mt-4 p-4">
        <h2 className="mb-2 font-semibold">Unit tests not in a scenario</h2>
        <div className="flex flex-wrap gap-2">{m.unitTests.filter((test: any) => test.scenarioId == null).map((test: any) => <Link key={test.id} to={`/unit-tests/${test.id}`} className="rounded-md border border-line px-3 py-2 text-sm hover:border-brand hover:text-brand">{test.title}</Link>)}</div>
      </section>}
    </Page>
  );
}

// ---------- Requirements ----------
const ST = [['', 'All statuses'], ['verified', 'Verified'], ['failed', 'Failed'], ['waiting', 'Waiting for Tests']];
function Requirements() {
  const { model: m, d, can, act, uid, pid } = useApp();
  const [f, setF] = useState<any>({ q: '', epic: '', sprint: '', priority: '', status: '' });
  const set = (k: string) => (e: any) => setF({ ...f, [k]: e.target.value });
  const rows = m.reqs.filter((r: any) => {
    const e = by(m.epics, r.epic_id);
    return (`${r.code} ${r.title}`.toLowerCase().includes(f.q.toLowerCase())) && (!f.epic || e.id == f.epic) && (!f.sprint || r.sprint_id == f.sprint)
      && (!f.priority || r.priority === f.priority) && (!f.status || d.reqSt(r) === f.status);
  });
  const sel = (k: string, opts: any[]) => <select aria-label={k} className="input w-auto" value={f[k]} onChange={set(k)}>{opts.map(o => <option key={o[0]} value={o[0]}>{o[1]}</option>)}</select>;
  return (
    <Page crumbs={[['Overview', '/'], ['Requirements']]} title="Requirements">
      <div className="flex flex-wrap gap-2 mb-4">
        <input aria-label="Search" placeholder="Search by ID or title" className="input w-64" value={f.q} onChange={set('q')} />
        {sel('epic', [['', 'All epics'], ...m.epics.map((e: any) => [e.id, e.code + ' ' + e.title])])}
        {sel('sprint', [['', 'All sprints'], ...m.sprints.map((s: any) => [s.id, s.name])])}
        {sel('priority', [['', 'All priorities'], ['High', 'High'], ['Medium', 'Medium'], ['Low', 'Low']])}{sel('status', ST)}
      </div>
      {!rows.length ? <Empty>No requirements match these filters.</Empty> :
        <div className="card divide-y divide-line mb-8">{rows.map((r: any) => { const e = by(m.epics, r.epic_id); return (
          <div key={r.id} className="p-3 grid grid-cols-12 gap-2 items-center text-sm">
            <Link to={`/r/${r.id}`} className="col-span-4 font-medium hover:text-brand">{r.code}: {r.title}</Link>
            <Link to={`/e/${e.id}`} className="col-span-2 text-mute hover:text-brand">{e.code}</Link>
            <span className="col-span-2 text-mute">{by(m.sprints, r.sprint_id)?.name ?? '—'}</span><span className="col-span-1">{r.priority}</span>
            <span className="col-span-2"><Badge s={d.reqSt(r)} /></span><span className="col-span-1 text-mute text-xs">{d.unitTestsOf(r).length} unit tests</span>
          </div>); })}</div>}
      {can('manage') && !m.epics.length && <Empty>Create an epic first. Every requirement belongs to an epic.</Empty>}
      {can('manage') && m.epics.length > 0 && <div className="card p-5"><h2 className="font-semibold mb-3">New requirement</h2>
        <Form label="Create requirement" submit={(v: any) => act(() => api(`/projects/${pid}/requirements`, uid, 'POST', { ...v, sprint_id: sprintChoice(v.sprint_id) }), 'Requirement created')} fields={[
          { name: 'title', label: 'Title', required: true }, { name: 'epic_id', label: 'Epic', type: 'select', required: true, options: m.epics.map((e: any) => [e.id, `${e.code} ${e.title} (${dates(e)})`]) },
          { name: 'sprint_id', label: 'Sprint (optional, must be inside the epic’s dates)', type: 'select', defaultValue: '', options: [['', 'Not planned yet'], ...m.sprints.map((x: any) => [x.id, `${x.name} (${dates(x)})`])] },
          { name: 'priority', label: 'Priority', type: 'select', defaultValue: 'Medium', options: ['High', 'Medium', 'Low'].map(x => [x, x]) },
          { name: 'description', label: 'Description', type: 'textarea' }, { name: 'criteria', label: 'Acceptance criteria (one per line)', type: 'textarea' }]} /></div>}
    </Page>
  );
}

// ---------- Detail pages ----------
const Section = ({ title, children }: any) => <section className="card p-5 mb-4"><h2 className="font-semibold mb-3">{title}</h2>{children}</section>;
const Meta = ({ k, v }: any) => <div><div className="text-xs text-mute">{k}</div><div className="text-sm">{v}</div></div>;

function ProjectD() {
  const nav = useNavigate();
  const { model: m, d, project, can, act, uid, pid, users } = useApp(); const all = d.statAll();
  const memberIds = new Set(m.members.map((member: any) => member.id));
  const availableUsers = users.filter((user: any) => user.active !== false && !memberIds.has(user.id));
  const managerCount = m.members.filter((member: any) => member.role === 'Project Manager').length;
  return <Page crumbs={[['Overview', '/'], [project.name]]} title={project.name} badge={<Badge s={project.status} />}
    actions={can('manage') && <button className="btn text-[#EF4444]" onClick={async () => {
      if (confirm(`Delete ${project.name}? This will delete its sprints, epics, requirements, test scenarios and registered unit tests.`) && await act(() => api(`/projects/${pid}`, uid, 'DELETE'), 'Project deleted')) nav('/');
    }}><Trash2 size={14} />Delete project</button>}>
    <Section title="Project overview"><p className="text-sm mb-4">{project.description}</p>
      <div className="grid grid-cols-4 gap-4"><Meta k="Your role" v={project.role} /><Meta k="Sprints" v={m.sprints.length} /><Meta k="Epics" v={m.epics.length} /><Meta k="Requirements" v={m.reqs.length} /></div>
      <div className="mt-4"><Bar c={all} /><Counts c={all} /></div></Section>
    <Section title={`Members (${m.members.length})`}>
      <div className="divide-y divide-line">
        {m.members.map((member: any) => <div key={member.id} className="flex items-center justify-between gap-3 py-2 text-sm">
          <div>{member.name} <span className="text-mute">— {member.role}</span>{member.active === false && <span className="ml-2 rounded bg-slate-100 px-1.5 py-0.5 text-xs text-mute">Deactivated</span>}</div>
          {can('manage') && <button type="button" disabled={member.id === uid || (member.role === 'Project Manager' && managerCount === 1)}
            aria-label={`Remove ${member.name}`} title={member.id === uid ? 'You cannot remove yourself' : member.role === 'Project Manager' && managerCount === 1 ? 'A project must have at least one Project Manager' : 'Remove member'}
            onClick={() => {
              if (confirm(`Remove ${member.name} from ${project.name}?`))
                act(() => api(`/projects/${pid}/members/${member.id}`, uid, 'DELETE'), 'Member removed');
            }} className="btn text-[#EF4444] disabled:cursor-not-allowed disabled:opacity-40"><Trash2 size={14} />Remove</button>}
        </div>)}
      </div>
      {can('manage') && <div className="mt-4 border-t border-line pt-4">
        <h3 className="mb-3 text-sm font-medium">Add a member</h3>
        {availableUsers.length
          ? <Form label="Add member" submit={(v: any) => act(() => api(`/projects/${pid}/members`, uid, 'POST', v), 'Member added')} fields={[
            { name: 'user_id', label: 'User', type: 'select', required: true, options: availableUsers.map((user: any) => [user.id, `${user.name} (${user.email})`]) },
            { name: 'role', label: 'Role', type: 'select', required: true, defaultValue: 'Developer', options: [['Project Manager', 'Project Manager'], ['Developer', 'Developer'], ['QA Analyst', 'QA Analyst']] },
          ]} />
          : <p className="text-sm text-mute">All available users are already members of this project.</p>}
      </div>}
    </Section>
    {can('manage') && <Section title="Edit project"><Form key={project.name + project.description + project.status} label="Save project" submit={(v: any) => act(() => api(`/projects/${pid}`, uid, 'PUT', v), 'Project saved')} fields={[
      { name: 'name', label: 'Name', required: true, defaultValue: project.name },
      { name: 'status', label: 'Status', type: 'select', defaultValue: project.status, options: Object.entries(PROJECT_STATUS) },
      { name: 'description', label: 'Description', type: 'textarea', defaultValue: project.description }]} /></Section>}
  </Page>;
}

function SprintD() {
  const { id } = useParams(); const nav = useNavigate(); const { model: m, d, can, act, uid } = useApp();
  const s = by(m.sprints, id); if (!s) return <NF />; const c = d.statSprint(s);
  const eps = d.epicsOf(s); const reqs = d.reqsInSprint(s);
  // Unplanned requirements whose epic dates cover this sprint can be added here.
  const candidates = m.reqs.filter((r: any) => !r.sprint_id && covers(by(m.epics, r.epic_id), s));
  const covering = m.epics.filter((e: any) => covers(e, s));
  return <Page crumbs={[['Overview', '/'], ['Sprints', '/sprints'], [s.name]]} title={s.name} badge={<Badge s={s.status} />}
    actions={can('manage') && <button className="btn text-[#EF4444] disabled:cursor-not-allowed disabled:opacity-40" disabled={reqs.length > 0} title={reqs.length ? 'Remove this sprint’s requirements from it first.' : undefined} onClick={async () => {
      if (confirm(`Delete ${s.name}? The sprint must have no requirements.`) && await act(() => api(`/sprints/${s.id}`, uid, 'DELETE'), 'Sprint deleted')) nav('/sprints');
    }}><Trash2 size={14} />Delete sprint</button>}>
    <Section title="Sprint information"><div className="grid grid-cols-4 gap-4 mb-4"><Meta k="Dates" v={dates(s)} /><Meta k="Epics involved" v={eps.length} /><Meta k="Requirements" v={reqs.length} /><Meta k="Progress" v={`${pct(c)}% passed`} /></div>
      <p className="text-sm mb-1"><b>Goal:</b> {s.goal || '—'}</p>
      <p className="text-sm mb-3"><b>Epics covering these dates:</b> {covering.length ? covering.map((e: any, i: number) => <span key={e.id}>{i > 0 && ', '}<Link className="text-brand" to={`/e/${e.id}`}>{e.code}</Link></span>) : <span className="text-mute">none — create or extend an epic that covers {dates(s)}</span>}</p>
      <Bar c={c} /><Counts c={c} /></Section>
    <Section title="Requirements in this sprint">{!reqs.length ? <p className="text-sm text-mute">No requirements are planned into this sprint.</p> : eps.map((e: any) => <div key={e.id} className="mb-3">
      <Link to={`/e/${e.id}`} className="font-medium hover:text-brand">{e.code}: {e.title}</Link>
      {reqs.filter((r: any) => r.epic_id === e.id).map((r: any) => <div key={r.id} className="flex items-center justify-between gap-3 text-sm pl-4 py-1"><Link to={`/r/${r.id}`} className="hover:text-brand">{r.code}: {r.title}</Link>
        <span className="flex items-center gap-2"><Badge s={d.reqSt(r)} />{can('manage') && <button className="btn" onClick={() => act(() => api(`/requirements/${r.id}`, uid, 'PUT', reqPayload(r, null)), 'Requirement removed from sprint')}>Remove</button>}</span></div>)}</div>)}</Section>
    {can('manage') && <>
      <Section title="Add a requirement to this sprint">{candidates.length
        ? <Form label="Add to sprint" submit={(v: any) => { const r = by(m.reqs, v.requirement_id); return act(() => api(`/requirements/${r.id}`, uid, 'PUT', reqPayload(r, s.id)), 'Requirement added to sprint'); }}
          fields={[{ name: 'requirement_id', label: 'Requirement', type: 'select', required: true, options: candidates.map((r: any) => [r.id, `${r.code}: ${r.title} (${by(m.epics, r.epic_id).code})`]) }]} />
        : <p className="text-sm text-mute">No unplanned requirements belong to an epic that covers this sprint’s dates.</p>}</Section>
      <Section title="Edit sprint"><Form key={s.start_date + s.end_date + s.name} label="Save sprint" submit={(v: any) => act(() => api(`/sprints/${s.id}`, uid, 'PUT', v), 'Sprint saved')} fields={sprintFields(s)} /></Section></>}
  </Page>;
}
const sprintFields = (s: any = {}) => [
  { name: 'name', label: 'Name', required: true, defaultValue: s.name }, { name: 'status', label: 'Status', type: 'select', defaultValue: s.status || 'planned', options: [['planned', 'Planned'], ['active', 'Active'], ['completed', 'Completed']] },
  { name: 'start_date', label: 'Start date', type: 'date', required: true, defaultValue: s.start_date }, { name: 'end_date', label: 'End date', type: 'date', required: true, defaultValue: s.end_date },
  { name: 'goal', label: 'Goal', type: 'textarea', defaultValue: s.goal }];

function Sprints() {
  const { model: m, d, can, act, uid, pid } = useApp();
  return <Page crumbs={[['Overview', '/'], ['Sprints']]} title="Sprints">
    {!m.sprints.length ? <Empty>No sprints yet.</Empty> : <div className="grid md:grid-cols-2 gap-4 mb-8">{m.sprints.map((s: any) => { const c = d.statSprint(s); return (
      <div key={s.id} className="card p-4 hover:border-brand"><div className="flex justify-between font-medium"><Link to={`/s/${s.id}`} className="hover:text-brand">{s.name}</Link><div className="flex items-center gap-2"><Badge s={s.status} />{can('manage') && <button aria-label={`Delete ${s.name}`} title={d.reqsInSprint(s).length ? 'Remove this sprint’s requirements from it first.' : 'Delete sprint'} disabled={d.reqsInSprint(s).length > 0} className="text-[#EF4444] hover:bg-red-50 rounded p-1 disabled:cursor-not-allowed disabled:opacity-40" onClick={() => {
        if (confirm(`Delete ${s.name}? The sprint must have no requirements.`)) act(() => api(`/sprints/${s.id}`, uid, 'DELETE'), 'Sprint deleted');
      }}><Trash2 size={14} /></button>}</div></div>
        <Link to={`/s/${s.id}`} className="block"><div className="text-xs text-mute mb-2 mt-1">{dates(s)} · {d.epicsOf(s).length} epics · {d.reqsInSprint(s).length} requirements</div><p className="text-sm mb-3">{s.goal}</p><Bar c={c} /><Counts c={c} /></Link></div>); })}</div>}
    {can('manage') && <Section title="New sprint"><Form label="Create sprint" submit={(v: any) => act(() => api(`/projects/${pid}/sprints`, uid, 'POST', v), 'Sprint created')} fields={sprintFields()} /></Section>}
  </Page>;
}

const epicFields = (e: any = {}) => [
  { name: 'title', label: 'Title', required: true, defaultValue: e.title },
  { name: 'start_date', label: 'Start date', type: 'date', required: true, defaultValue: e.start_date }, { name: 'end_date', label: 'End date', type: 'date', required: true, defaultValue: e.end_date },
  { name: 'description', label: 'Description', type: 'textarea', defaultValue: e.description }];

function Epics() {
  const { model: m, d, can, act, uid, pid } = useApp();
  const [q, setQ] = useState('');
  const rows = m.epics.filter((e: any) => `${e.code} ${e.title}`.toLowerCase().includes(q.toLowerCase()));
  return <Page crumbs={[['Overview', '/'], ['Epics']]} title="Epics">
    <div className="flex flex-wrap gap-2 mb-4">
      <input aria-label="Search" placeholder="Search by ID or title" className="input w-64" value={q} onChange={e => setQ(e.target.value)} /></div>
    {!rows.length ? <Empty>No epics match. {can('manage') ? 'Create one below.' : ''}</Empty> : <div className="grid md:grid-cols-2 gap-4 mb-8">{rows.map((e: any) => { const c = d.statEpic(e); return (
      <Link key={e.id} to={`/e/${e.id}`} className="card p-4 hover:border-brand block">
        <div className="flex justify-between gap-2 font-medium"><span>{e.code}: {e.title}</span></div>
        <div className="text-xs text-mute mb-2">{dates(e)} · {d.reqsOf(e).length} requirements · {d.sprintsOf(e).length} sprints</div>
        <p className="text-sm mb-3 line-clamp-2">{e.description}</p><Bar c={c} /><Counts c={c} /></Link>); })}</div>}
    {can('manage') && <Section title="New epic"><p className="text-sm text-mute mb-3">An epic’s dates must cover every sprint that delivers its requirements.</p>
      <Form label="Create epic" submit={(v: any) => act(() => api(`/projects/${pid}/epics`, uid, 'POST', v), 'Epic created')} fields={epicFields()} /></Section>}
  </Page>;
}

function EpicD() {
  const { id } = useParams(); const nav = useNavigate(); const { model: m, d, can, act, uid } = useApp();
  const e = by(m.epics, id); if (!e) return <NF />; const c = d.statEpic(e);
  const reqs = d.reqsOf(e); const inRange = m.sprints.filter((x: any) => covers(e, x));
  return <Page crumbs={[['Overview', '/'], ['Epics', '/epics'], [e.code]]} title={`${e.code}: ${e.title}`}
    actions={can('manage') && <button className="btn text-[#EF4444]" onClick={async () => { if (confirm(`Delete ${e.code}? Its requirements and test scenarios will be deleted; registered unit tests will remain unassigned.`) && await act(() => api(`/epics/${e.id}`, uid, 'DELETE'), 'Epic deleted')) nav('/epics'); }}><Trash2 size={14} />Delete epic</button>}>
    <Section title="Epic"><p className="text-sm mb-4">{e.description || 'No description.'}</p>
      <div className="grid grid-cols-4 gap-4 mb-4"><Meta k="Dates" v={dates(e)} /><Meta k="Sprints" v={inRange.length} /><Meta k="Requirements" v={reqs.length} /><Meta k="Progress" v={`${pct(c)}% passed`} /></div>
      <Bar c={c} /><Counts c={c} /></Section>
    <Section title="Sprints inside this epic’s dates">{!inRange.length ? <p className="text-sm text-mute">No sprint falls inside {dates(e)} yet.</p> : inRange.map((x: any) => <div key={x.id} className="flex justify-between py-1.5 text-sm">
      <Link to={`/s/${x.id}`} className="hover:text-brand">{x.name} <span className="text-mute">· {dates(x)}</span></Link><span className="text-mute">{reqs.filter((r: any) => r.sprint_id === x.id).length} of this epic’s requirements</span></div>)}</Section>
    <Section title="Functional requirements">{reqs.map((r: any) => <div key={r.id} className="flex justify-between py-1.5 text-sm"><Link to={`/r/${r.id}`} className="hover:text-brand">{r.code}: {r.title} <span className="text-mute">· {by(m.sprints, r.sprint_id)?.name ?? 'Not planned'}</span></Link><Badge s={d.reqSt(r)} /></div>)}
      {!reqs.length && <p className="text-sm text-mute">No requirements yet.</p>}</Section>
    {can('manage') && <Section title="Edit epic"><Form key={e.title + e.description + e.start_date + e.end_date} label="Save epic" submit={(v: any) => act(() => api(`/epics/${e.id}`, uid, 'PUT', v), 'Epic saved')} fields={epicFields(e)} /></Section>}
  </Page>;
}

function ReqD() {
  const { id } = useParams(); const nav = useNavigate(); const { model: m, d, can, act, uid, pid, toast } = useApp();
  const [scenarios, setScenarios] = useState<any[]>([]);
  useEffect(() => {
    api(`/projects/${pid}/test-scenarios`, uid).then((items: any[]) => setScenarios(items.filter(item => item.requirementId === Number(id)))).catch(() => setScenarios([]));
  }, [id, pid, uid]);
  const r = by(m.reqs, id); if (!r) return <NF />;
  const e = by(m.epics, r.epic_id); const s = by(m.sprints, r.sprint_id);
  const testCount = scenarios.reduce((total, scenario) => total + scenario.unitTests.length, 0);
  const runRequirement = async () => {
    try {
      const run = await api(`/projects/${pid}/test-runs`, uid, 'POST', { requirement_id: r.id });
      toast('Requirement test run queued'); nav(`/run/${run.id}`);
    } catch (error) { toast(error instanceof Error ? error.message : 'Could not start the requirement tests.', true); }
  };
  return <Page crumbs={[['Overview', '/'], ['Requirements', '/requirements'], ...(s ? [[s.name, `/s/${s.id}`]] : []), [e.code, `/e/${e.id}`], [r.code]]} title={`${r.code}: ${r.title}`} badge={<Badge s={d.reqSt(r)} />}
    actions={<div className="flex gap-2">{can('execute') && <button className="btn btn-primary" disabled={!testCount} onClick={runRequirement}><Play size={14} />Run all tests</button>}{can('manage') && <button className="btn text-[#EF4444]" onClick={async () => { if (confirm(`Delete ${r.code}? Its scenarios will be deleted and registered unit tests will become unassigned.`) && await act(() => api(`/requirements/${r.id}`, uid, 'DELETE'), 'Requirement deleted')) nav('/requirements'); }}><Trash2 size={14} />Delete requirement</button>}</div>}>
    <Section title="Details"><p className="text-sm mb-4">{r.description || 'No description.'}</p>
      <div className="grid grid-cols-4 gap-4"><Meta k="Priority" v={r.priority} /><Meta k="Epic" v={<Link className="text-brand" to={`/e/${e.id}`}>{e.code}: {e.title}</Link>} /><Meta k="Sprint" v={s?.name ?? '—'} /><Meta k="Status" v={<Badge s={d.reqSt(r)} />} /></div></Section>
    <Section title="Acceptance criteria">{lines(r.criteria).length ? <ul className="list-disc pl-5 text-sm space-y-1">{lines(r.criteria).map((l, i) => <li key={i}>{l}</li>)}</ul> : <p className="text-sm text-mute">None recorded.</p>}</Section>
    <Section title="Test scenarios">
      {scenarios.map(scenario => <div key={scenario.id} className="flex flex-wrap items-center justify-between gap-3 border-b border-line py-2 text-sm last:border-0">
        <Link to={`/test-scenarios#${scenario.id}`} className="font-medium text-brand hover:underline">{scenario.title}</Link>
        <span className="text-mute">{scenario.unitTests.length} unit tests</span>
      </div>)}
      {!scenarios.length && <p className="mb-3 text-sm text-mute">No test scenarios are linked to this requirement yet.</p>}
      {can('author') && <Link className="btn btn-primary mt-3" to={`/test-scenarios?requirement=${r.id}`}><Plus size={14} />Create scenario for this requirement</Link>}
    </Section>
    {can('manage') && <Section title="Edit requirement"><Form key={r.title + r.criteria + r.description + r.sprint_id} label="Save changes" submit={(v: any) => act(() => api(`/requirements/${r.id}`, uid, 'PUT', { ...v, sprint_id: sprintChoice(v.sprint_id) }), 'Requirement saved')} fields={[
      { name: 'title', label: 'Title', defaultValue: r.title, required: true },
      { name: 'sprint_id', label: `Sprint (inside the epic’s dates: ${dates(e)})`, type: 'select', defaultValue: r.sprint_id ?? '', options: [['', 'Not planned yet'], ...m.sprints.filter((x: any) => covers(e, x) || x.id === r.sprint_id).map((x: any) => [x.id, `${x.name} (${dates(x)})`])] },
      { name: 'priority', label: 'Priority', type: 'select', defaultValue: r.priority, options: ['High', 'Medium', 'Low'].map(x => [x, x]) },
      { name: 'description', label: 'Description', type: 'textarea', defaultValue: r.description }, { name: 'criteria', label: 'Acceptance criteria', type: 'textarea', defaultValue: r.criteria }]} /></Section>}
  </Page>;
}

function TcD() {
  const { id } = useParams(); const nav = useNavigate(); const { model: m, d, can, act, uid } = useApp();
  const [running, setRunning] = useState(false); const [dr, setDr] = useState<any>({}); const [notes, setNotes] = useState('');
  const t = by(m.tcs, id); if (!t) return <NF />;
  const r = by(m.reqs, t.requirement_id); const e = r && by(m.epics, r.epic_id); const s = r && by(m.sprints, r.sprint_id); const steps = d.stepsOf(t);
  const runs = m.runs.filter((x: any) => x.tc_id === t.id);
  const mark = (sid: number, k: string, v: string) => setDr({ ...dr, [sid]: { ...dr[sid], [k]: v } });
  const done = async () => {
    const results = Object.entries(dr).filter(([, v]: any) => v.status).map(([sid, v]: any) => ({ step_id: Number(sid), status: v.status, actual: v.actual }));
    if (await act(() => api(`/test-cases/${t.id}/execute`, uid, 'POST', { results, notes }), 'Test run completed')) { setRunning(false); setDr({}); setNotes(''); }
  };
  return <Page crumbs={[['Overview', '/'], ...(r ? [...(s ? [['Sprints', '/sprints'], [s.name, `/s/${s.id}`]] : [['Epics', '/epics']]), [e.code, `/e/${e.id}`], [r.code, `/r/${r.id}`]] : [['Test Cases', '/test-cases']]), [t.code]]}
    title={`${t.code}: ${t.title}`} badge={<Badge s={d.tcSt(t)} />}
    actions={<>
      {can('execute') && !running && <button className="btn btn-primary" onClick={() => setRunning(true)}><Play size={14} />Run test case</button>}
      {can('manage') && <button className="btn text-[#EF4444]" onClick={async () => {
        if (confirm(`Delete ${t.code}? Its steps and test runs will be deleted.`) && await act(() => api(`/test-cases/${t.id}`, uid, 'DELETE'), 'Test case deleted')) nav(r ? `/r/${r.id}` : '/test-cases');
      }}><Trash2 size={14} />Delete test case</button>}
    </>}>
    <Section title="Details"><p className="text-sm mb-4">{t.description}</p><div className="grid grid-cols-3 gap-4">
      <Meta k="Linked requirement" v={r ? <Link className="text-brand" to={`/r/${r.id}`}>{r.code}: {r.title}</Link> : 'Not linked'} /><Meta k="Preconditions" v={t.preconditions || '—'} /><Meta k="Expected result" v={t.expected || '—'} /></div></Section>
    {can('manage') && <Section title="Linked requirement"><Form key={String(t.requirement_id)} label="Save link" submit={(v: any) => act(() => api(`/test-cases/${t.id}/link`, uid, 'PUT', { requirement_id: v.requirement_id ? Number(v.requirement_id) : null }), v.requirement_id ? 'Test case linked' : 'Test case unlinked')}
      fields={[{ name: 'requirement_id', label: 'Requirement', type: 'select', defaultValue: t.requirement_id ?? '', options: [['', 'Not linked'], ...requirementOptions(m)] }]} /></Section>}
    {can('author') && <Section title="Edit test case"><TestCaseForm key={`${t.title}${t.description}${t.preconditions}${t.expected}${steps.map((x: any) => `${x.action}|${x.expected}`).join('\n')}`}
      initial={{ title: t.title, description: t.description, preconditions: t.preconditions, expected: t.expected, requirement_id: String(t.requirement_id ?? ''), steps: steps.map((x: any) => ({ action: x.action, expected: x.expected || '' })) }}
      submitLabel="Save test case" onSubmit={(v: any) => act(() => api(`/test-cases/${t.id}`, uid, 'PUT', v), 'Test case updated')} /></Section>}
    <Section title={running ? 'Execute steps' : 'Steps'}>
      {steps.map((s: any) => running ? <div key={s.id} className="border border-line rounded-lg p-3 mb-2 text-sm">
        <div className="font-medium">Step {s.num}: {s.action}</div><div className="text-mute mb-2">Expected: {s.expected}</div>
        <div className="flex gap-2 items-center"><button aria-pressed={dr[s.id]?.status === 'passed'} onClick={() => mark(s.id, 'status', 'passed')} className={`btn ${dr[s.id]?.status === 'passed' ? 'bg-[#10B981] text-white border-[#10B981]' : ''}`}>Pass</button>
          <button aria-pressed={dr[s.id]?.status === 'failed'} onClick={() => mark(s.id, 'status', 'failed')} className={`btn ${dr[s.id]?.status === 'failed' ? 'bg-[#EF4444] text-white border-[#EF4444]' : ''}`}>Fail</button>
          <input aria-label={`Actual result for step ${s.num}`} placeholder="Actual result" className="input" value={dr[s.id]?.actual || ''} onChange={e => mark(s.id, 'actual', e.target.value)} /></div></div>
        : <details key={s.id} className="border border-line rounded-lg px-3 py-2 mb-2 text-sm"><summary className="cursor-pointer flex items-center justify-between gap-3"><span><b>Step {s.num}</b> {s.action}</span><Badge s={s.status || 'waiting'} /></summary>
          <div className="mt-2 text-mute">Expected: <span className="text-ink">{s.expected || '—'}</span></div><div className="text-mute">Actual: <span className="text-ink">{s.actual || '—'}</span></div></details>)}
      {running && <div className="mt-3"><label className="text-sm text-mute">Execution notes<textarea className="input mt-1" rows={2} value={notes} onChange={e => setNotes(e.target.value)} /></label>
        <div className="flex gap-2 mt-3"><button className="btn btn-primary" onClick={done}>Complete test run</button><button className="btn" onClick={() => setRunning(false)}>Cancel</button></div></div>}</Section>
    <Section title="Run history">{!runs.length ? <p className="text-sm text-mute">Never executed.</p> : runs.map((x: any) => <Link key={x.id} to={`/run/${x.id}`} className="flex justify-between text-sm py-1.5 hover:text-brand"><span>Run #{x.id} by {x.by}</span><span className="text-mute">{new Date(x.executed_at).toLocaleString()} · {x.passed}/{x.total} passed</span></Link>)}</Section>
  </Page>;
}

// ---------- Test runs ----------
function Runs() {
  return <Page crumbs={[['Overview', '/'], ['Test Runs']]} title="Test Runs">
    <Empty>JUnit execution history will appear here after the test runner service is connected. Unit tests and requirement scenarios are already stored in the backend.</Empty>
  </Page>;
}
const steps = (m: any, tc: number) => m.steps.filter((s: any) => s.test_case_id === tc).length;

function RunD() {
  const { id } = useParams(); const nav = useNavigate(); const { model: m, can, act, uid } = useApp();
  const x = by(m.runs, id); if (!x) return <NF />;
  const res = m.results.filter((r: any) => r.run_id === x.id);
  return <Page crumbs={[['Overview', '/'], ['Test Runs', '/runs'], [`Run #${x.id}`]]} title={`Run #${x.id}`} badge={<Badge s={x.failed ? 'failed' : 'passed'} />}
    actions={can('manage') && <button className="btn text-[#EF4444]" onClick={async () => {
      if (confirm(`Delete run #${x.id}?`) && await act(() => api(`/runs/${x.id}`, uid, 'DELETE'), 'Test run deleted')) nav('/runs');
    }}><Trash2 size={14} />Delete run</button>}>
    <Section title="Execution summary"><div className="grid grid-cols-4 gap-4"><Meta k="Test case" v={<Link className="text-brand" to={`/t/${x.tc_id}`}>{x.code}: {x.title}</Link>} /><Meta k="Sprint" v={by(m.sprints, x.sprint_id)?.name ?? '—'} />
      <Meta k="Executed" v={`${new Date(x.executed_at).toLocaleString()} by ${x.by}`} /><Meta k="Success rate" v={`${x.total ? Math.round(x.passed / x.total * 100) : 0}% (${x.passed}/${x.total})`} /></div>
      {x.notes && <p className="text-sm mt-4"><b>Notes:</b> {x.notes}</p>}</Section>
    <Section title="Step results">{res.map((r: any) => <div key={r.step_id} className="flex justify-between gap-4 py-2 text-sm border-b border-line last:border-0">
      <div><b>Step {r.num}</b> {r.action}<div className="text-mute">Expected: {r.expected || '—'} · Actual: {r.actual || '—'}</div></div><Badge s={r.status} /></div>)}</Section>
  </Page>;
}

function NoProjects({ name, onSignOut }: { name?: string; onSignOut: () => void }) {
  return (
    <main className="grid min-h-screen place-items-center bg-slate-50 px-6">
      <div className="card max-w-md p-8 text-center">
        <Logo />
        <h1 className="mt-6 text-lg font-semibold">{name ? `Welcome, ${name.split(' ')[0]}` : 'Welcome'}</h1>
        <p className="mt-2 text-sm text-mute">You are not a member of any project yet. Ask a Project Manager to add you, then sign in again.</p>
        <button className="btn mt-6" onClick={onSignOut}><LogOut size={14} />Sign out</button>
      </div>
    </main>
  );
}

function Gate() {
  const { uid, model, project, projects, projectsLoaded, users, logout } = useApp();
  if (!uid) return <Login />;
  if (projectsLoaded && !projects.length) return <NoProjects name={users.find((user: any) => user.id === uid)?.name} onSignOut={logout} />;
  if (!project || !model) return <Shell><div className="p-10 text-center text-mute">Loading project…</div></Shell>;
  return <Shell><Routes>
    <Route path="/" element={<Overview />} /><Route path="/tree" element={<Tree />} /><Route path="/requirements" element={<Requirements />} />
    <Route path="/sprints" element={<Sprints />} /><Route path="/epics" element={<Epics />} /><Route path="/test-cases" element={<UnitTests />} /><Route path="/unit-tests/:id" element={<UnitTestDetail />} /><Route path="/test-scenarios" element={<TestScenarios />} /><Route path="/runs" element={<TestRuns />} /><Route path="/project" element={<ProjectD />} /><Route path="/users" element={<Users />} /><Route path="/account/password" element={<ChangePassword />} />
    <Route path="/s/:id" element={<SprintD />} /><Route path="/e/:id" element={<EpicD />} /><Route path="/r/:id" element={<ReqD />} />
    <Route path="/t/:id" element={<TcD />} /><Route path="/run/:id" element={<TestRunDetail />} /><Route path="*" element={<Navigate to="/" />} />
  </Routes></Shell>;
}
export default function App() { return <BrowserRouter><Provider><Gate /></Provider></BrowserRouter>; }
