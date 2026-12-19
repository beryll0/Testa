// localStorage-backed stand-in for the REST API. Same routes, permissions and derived data as a real
// backend would provide, so swapping it for fetch() later only touches `api()` in lib.tsx.
const KEY = 'testa.db.v2';
type Row = any;
export const DEMO_PASSWORD = 'password123';

const seed = (): Row => {
  const steps: Row[] = []; let sid = 1;
  const tcs: Row[] = [
    [1, 1, 'TC-001', 'Successful OAuth Login', 'Sign in with valid provider account.', 'A registered provider account exists.', 'User lands on the dashboard.'],
    [1, 1, 'TC-002', 'Invalid OAuth Credentials', 'Attempt sign-in with a wrong password.', 'A registered provider account exists.', 'An error message is shown.'],
    [1, 1, 'TC-003', 'Expired OAuth Token', 'Reuse an expired token.', 'A token older than its lifetime.', 'User is sent back to sign-in.'],
    [1, 2, 'TC-004', 'Password reset email sent', 'Request a reset link.', 'A verified account exists.', 'Email arrives with a working link.'],
    [1, 3, 'TC-005', 'Session expires after 30 minutes', 'Leave a session idle.', 'User is signed in.', 'Session ends and user is redirected.'],
    [1, 4, 'TC-006', 'Checkout in EUR', 'Pay for a basket in euros.', 'Basket with one item.', 'Charge is made in EUR.'],
    [1, 6, 'TC-007', 'Order status updates', 'Move an order through statuses.', 'An open order exists.', 'Tracking page reflects each status.'],
    [1, 7, 'TC-008', 'Audit entry written on sign-in', 'Sign in and inspect the log.', 'Audit viewer access.', 'One audit entry exists.'],
    [2, 9, 'TC-001', 'Complete onboarding', 'Walk through all three screens.', 'Fresh install.', 'Home screen opens.'],
  ].map((a, i) => ({ id: i + 1, project_id: a[0], requirement_id: a[1], code: a[2], title: a[3], description: a[4], preconditions: a[5], expected: a[6] }));
  tcs.forEach(t => [1, 2, 3].forEach(n => steps.push({
    id: sid++, test_case_id: t.id, num: n,
    action: n === 1 ? 'Open the screen for: ' + t.title : n === 2 ? 'Perform the action under test' : 'Observe the outcome',
    expected: n === 1 ? 'Screen loads without errors' : n === 2 ? 'Action is accepted' : t.expected,
  })));
  const day = 864e5, ago = (d: number) => new Date(Date.now() - d * day).toISOString();
  const runs = [[1, 3, 'Smoke pass', 2], [2, 3, 'Error banner missing', 1], [4, 3, '', 1], [8, 3, '', 6]].map((a, i) => ({ id: i + 1, test_case_id: a[0], executed_by: a[1], notes: a[2], executed_at: ago(a[3] as number) }));
  const results: Row[] = []; let rid = 1;
  const add = (run: number, tc: number, f: (n: number) => [string, string] | null) =>
    steps.filter(s => s.test_case_id === tc).forEach(s => { const r = f(s.num); if (r) results.push({ id: rid++, run_id: run, step_id: s.id, status: r[0], actual: r[1] }); });
  add(1, 1, () => ['passed', 'As expected']); add(2, 2, n => n === 1 ? ['passed', 'As expected'] : n === 2 ? ['failed', 'No error banner displayed'] : null);
  add(3, 4, () => ['passed', 'As expected']); add(4, 8, () => ['passed', 'As expected']);
  const R = (a: any[]) => ({ id: a[0], epic_id: a[1], code: a[2], title: a[3], description: a[4], priority: a[5], criteria: a[6] });
  return {
    seq: { project: 10, sprint: 10, epic: 10, req: 20, tc: 20, step: 1000, run: 100, result: 1000 },
    users: [[1, 'Alex Morgan', 'alex@testa.dev'], [2, 'Dana Lee', 'dana@testa.dev'], [3, 'Sam Rivera', 'sam@testa.dev']].map(a => ({ id: a[0], name: a[1], email: a[2], active: true })),
    projects: [{ id: 1, name: 'CloudCommerce Platform', description: 'Multi-tenant e-commerce platform: auth, payments and order management.', status: 'active' },
      { id: 2, name: 'Atlas Mobile App', description: 'Companion mobile app for field teams.', status: 'active' }],
    memberships: [[1, 1, 'Project Manager'], [1, 2, 'Developer'], [1, 3, 'QA Analyst'], [2, 1, 'Developer'], [2, 3, 'Project Manager']].map(a => ({ project_id: a[0], user_id: a[1], role: a[2] })),
    sprints: [
      [1, 1, 'Sprint 2', 'Platform foundations and audit trail.', '2026-10-19', '2026-11-01', 'completed'], [2, 1, 'Sprint 3', 'Ship authentication, payments and order tracking.', '2026-11-30', '2026-12-20', 'active'],
      [3, 1, 'Sprint 4', 'Customer notifications.', '2026-12-21', '2027-01-10', 'planned'], [4, 2, 'Sprint 1', 'Onboarding flow.', '2026-12-01', '2026-12-20', 'active'],
    ].map(a => ({ id: a[0], project_id: a[1], name: a[2], goal: a[3], start_date: a[4], end_date: a[5], status: a[6] })),
    epics: [
      [1, 1, 2, 'EP-01', 'User Authentication', 'Sign-in, recovery and session handling.'], [2, 1, 2, 'EP-02', 'Payments', 'Checkout and stored payment methods.'],
      [3, 1, 2, 'EP-03', 'Order Management', 'Tracking and lifecycle of orders.'], [4, 1, 1, 'EP-00', 'Platform Foundations', 'Cross-cutting platform services.'],
      [5, 1, 3, 'EP-04', 'Notifications', 'Transactional messaging.'], [6, 2, 4, 'EP-01', 'Onboarding', 'First-run experience.'],
    ].map(a => ({ id: a[0], project_id: a[1], sprint_id: a[2], code: a[3], title: a[4], description: a[5] })),
    reqs: [
      R([1, 1, 'FR-01', 'OAuth Login', 'Users can sign in with an OAuth provider.', 'High', 'Valid provider credentials sign the user in\nInvalid credentials show an error\nExpired tokens force re-authentication']),
      R([2, 1, 'FR-02', 'Password Reset', 'Users can reset a forgotten password by email.', 'High', 'Reset email arrives within 1 minute\nLink expires after 24 hours']),
      R([3, 1, 'FR-03', 'Session Timeout', 'Idle sessions end automatically.', 'Medium', 'Session ends after 30 idle minutes\nUser is redirected to sign-in']),
      R([4, 2, 'FR-05', 'Multi-currency Checkout', 'Customers can pay in their local currency.', 'High', 'Price shown in selected currency\nExchange rate locked at checkout']),
      R([5, 2, 'FR-06', 'Saved Payment Methods', 'Customers can store cards securely.', 'Medium', 'Card tokenised, never stored raw\nCustomer can delete a saved card']),
      R([6, 3, 'FR-07', 'Order Tracking', 'Customers can follow an order status.', 'High', 'Status updates within 1 minute of change\nTracking link is shareable']),
      R([7, 4, 'FR-04', 'Audit Logging', 'Security-relevant actions are recorded.', 'Medium', 'Each sign-in writes an audit entry']),
      R([8, 5, 'FR-08', 'Email Order Confirmation', 'Customers receive an email after purchase.', 'Low', 'Email sent within 2 minutes']),
      R([9, 6, 'FR-01', 'Onboarding Flow', 'New users complete a 3-step intro.', 'High', 'Intro can be skipped']),
    ],
    tcs, steps, runs, results,
  };
};

const load = (): Row => { try { const s = localStorage.getItem(KEY); if (s) return JSON.parse(s); } catch { /* fall through */ } const d = seed(); save(d); return d; };
const save = (d: Row) => localStorage.setItem(KEY, JSON.stringify(d));
export const resetDb = () => localStorage.removeItem(KEY);

const fail = (message: string): never => { throw new Error(message); };
const PERMS: Record<string, string[]> = {
  view: ['Project Manager', 'Developer', 'QA Analyst'], manage: ['Project Manager'], author: ['Project Manager', 'QA Analyst'], execute: ['Project Manager', 'Developer', 'QA Analyst'],
};
const auth = (db: Row, uid: number, pid: number, perm: string) => {
  const m = db.memberships.find((x: Row) => x.user_id === uid && x.project_id === pid);
  if (!m) fail('You are not a member of this project');
  if (!PERMS[perm].includes(m.role)) fail(`${m.role} is not allowed to do this`);
};
// Accounts created before `active` existed have no flag, so only an explicit false means deactivated.
const isActive = (u: Row) => u.active !== false;
// There is no global admin role: a user who is Project Manager of at least one project may manage users.
const requireAdmin = (db: Row, uid: number) => {
  if (!db.memberships.some((x: Row) => x.user_id === uid && x.role === 'Project Manager')) fail('Only Project Managers can manage users');
};
const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const nextCode = (prefix: string, codes: string[], width = 2) => `${prefix}-${String(Math.max(0, ...codes.map(c => parseInt(c.split('-')[1]) || 0)) + 1).padStart(width, '0')}`;
const reqProject = (db: Row, id: number) => { const r = db.reqs.find((x: Row) => x.id === id) ?? fail('requirement not found'); return db.epics.find((e: Row) => e.id === r.epic_id).project_id; };
const tcProject = (db: Row, id: number) => (db.tcs.find((x: Row) => x.id === id) ?? fail('test case not found')).project_id;
const epicProject = (db: Row, id: number) => (db.epics.find((x: Row) => x.id === id) ?? fail('epic not found')).project_id;
const sprintProject = (db: Row, id: number) => (db.sprints.find((x: Row) => x.id === id) ?? fail('sprint not found')).project_id;

function model(db: Row, pid: number) {
  const epics = db.epics.filter((e: Row) => e.project_id === pid).sort((a: Row, b: Row) => a.code.localeCompare(b.code));
  const epicIds = new Set(epics.map((e: Row) => e.id));
  const reqs = db.reqs.filter((r: Row) => epicIds.has(r.epic_id)).sort((a: Row, b: Row) => a.code.localeCompare(b.code));
  const tcs = db.tcs.filter((t: Row) => t.project_id === pid).sort((a: Row, b: Row) => a.code.localeCompare(b.code));
  const tcIds = new Set(tcs.map((t: Row) => t.id));
  const latest = new Map<number, Row>(); db.results.forEach((x: Row) => latest.set(x.step_id, x));
  const steps = db.steps.filter((s: Row) => tcIds.has(s.test_case_id) && s.active !== false).sort((a: Row, b: Row) => a.test_case_id - b.test_case_id || a.num - b.num)
    .map((s: Row) => ({ ...s, status: latest.get(s.id)?.status ?? null, actual: latest.get(s.id)?.actual ?? null }));
  const runs = db.runs.filter((r: Row) => tcIds.has(r.test_case_id)).sort((a: Row, b: Row) => b.id - a.id).map((r: Row) => {
    const t = tcs.find((x: Row) => x.id === r.test_case_id), q = reqs.find((x: Row) => x.id === t.requirement_id), e = q && epics.find((x: Row) => x.id === q.epic_id);
    const res = db.results.filter((x: Row) => x.run_id === r.id);
    return { id: r.id, notes: r.notes, executed_at: r.executed_at, user_id: r.executed_by, by: db.users.find((u: Row) => u.id === r.executed_by).name, tc_id: t.id, code: t.code, title: t.title,
      sprint_id: e?.sprint_id ?? null, passed: res.filter((x: Row) => x.status === 'passed').length, failed: res.filter((x: Row) => x.status === 'failed').length, total: res.length };
  });
  const runIds = new Set(runs.map((r: Row) => r.id));
  const results = db.results.filter((x: Row) => runIds.has(x.run_id)).map((x: Row) => { const s = db.steps.find((y: Row) => y.id === x.step_id); return { run_id: x.run_id, step_id: x.step_id, status: x.status, actual: x.actual, num: s.num, action: s.action, expected: s.expected }; })
    .sort((a: Row, b: Row) => a.run_id - b.run_id || a.num - b.num);
  return {
    sprints: db.sprints.filter((s: Row) => s.project_id === pid).sort((a: Row, b: Row) => a.start_date.localeCompare(b.start_date)), epics, reqs, tcs, steps, runs, results,
    members: db.memberships.filter((m: Row) => m.project_id === pid).map((m: Row) => ({ id: m.user_id, name: db.users.find((u: Row) => u.id === m.user_id).name, role: m.role, active: isActive(db.users.find((u: Row) => u.id === m.user_id)) })),
  };
}

export async function request(path: string, uid: number | null, method: string, body: Row = {}): Promise<any> {
  const db = load(); const u = uid ?? 0; let m: RegExpMatchArray | null;
  if (uid != null && !isActive(db.users.find((x: Row) => x.id === uid) ?? { active: false })) fail('This account is deactivated');
  const route = (re: RegExp, meth: string) => (method === meth && (m = path.match(re))) ? m : null;
  const save_ = <T,>(v: T) => { save(db); return v; };

  // Mock only: the sign-in page lists demo accounts. A real backend should not expose this without authentication.
  if (route(/^\/users$/, 'GET')) return db.users.map((x: Row) => ({ ...x, active: isActive(x) }));
  if (route(/^\/admin\/users$/, 'GET')) {
    requireAdmin(db, u);
    return db.users.map((x: Row) => ({
      ...x, active: isActive(x),
      projects: db.memberships.filter((ms: Row) => ms.user_id === x.id).map((ms: Row) => ({ id: ms.project_id, name: db.projects.find((p: Row) => p.id === ms.project_id).name, role: ms.role })),
    }));
  }
  if (route(/^\/users$/, 'POST')) {
    requireAdmin(db, u);
    const name = String(body.name ?? '').trim(), email = String(body.email ?? '').trim();
    if (!name) fail('Enter a name');
    if (!EMAIL_RE.test(email)) fail('Enter a valid email address');
    if (db.users.some((x: Row) => x.email.toLowerCase() === email.toLowerCase())) fail('A user with this email already exists');
    const user = { id: Math.max(0, ...db.users.map((x: Row) => x.id)) + 1, name, email, active: true };
    db.users.push(user);
    return save_(user);
  }
  if (route(/^\/users\/(\d+)\/(deactivate|activate)$/, 'POST')) {
    requireAdmin(db, u);
    const id = +m![1], deactivate = m![2] === 'deactivate';
    const target = db.users.find((x: Row) => x.id === id) ?? fail('User not found');
    if (deactivate) {
      if (id === u) fail('You cannot deactivate your own account');
      for (const ms of db.memberships.filter((x: Row) => x.user_id === id && x.role === 'Project Manager')) {
        const others = db.memberships.some((x: Row) => x.project_id === ms.project_id && x.role === 'Project Manager' && x.user_id !== id
          && isActive(db.users.find((usr: Row) => usr.id === x.user_id)));
        if (!others) fail(`${db.projects.find((p: Row) => p.id === ms.project_id).name} would have no active Project Manager. Assign another one first`);
      }
    }
    target.active = !deactivate;
    return save_({ ...target });
  }
  if (route(/^\/auth\/login$/, 'POST')) {
    const email = String(body.email ?? '').trim().toLowerCase();
    const user = db.users.find((candidate: Row) => candidate.email.toLowerCase() === email);
    if (!user || body.password !== DEMO_PASSWORD) fail('Invalid email or password');
    if (!isActive(user)) fail('This account is deactivated. Ask a Project Manager to reactivate it');
    return { id: user.id };
  }
  if (route(/^\/me\/projects$/, 'GET'))
    return db.memberships.filter((x: Row) => x.user_id === u).map((x: Row) => ({ ...db.projects.find((p: Row) => p.id === x.project_id), role: x.role }));
  if (route(/^\/projects\/(\d+)\/model$/, 'GET')) { const pid = +m![1]; auth(db, u, pid, 'view'); return model(db, pid); }
  if (route(/^\/projects\/(\d+)\/members$/, 'POST')) {
    const pid = +m![1]; auth(db, u, pid, 'manage');
    const userId = Number(body.user_id);
    if (!Number.isInteger(userId) || !db.users.some((user: Row) => user.id === userId)) fail('Choose a valid user');
    if (!isActive(db.users.find((user: Row) => user.id === userId))) fail('This user is deactivated');
    if (!PERMS.view.includes(body.role)) fail('Choose a valid project role');
    if (db.memberships.some((membership: Row) => membership.project_id === pid && membership.user_id === userId)) fail('This user is already a project member');
    db.memberships.push({ project_id: pid, user_id: userId, role: body.role });
    return save_({ ok: true });
  }
  if (route(/^\/projects\/(\d+)\/members\/(\d+)$/, 'DELETE')) {
    const pid = +m![1], userId = +m![2]; auth(db, u, pid, 'manage');
    if (userId === u) fail('You cannot remove your own project membership');
    const membership = db.memberships.find((item: Row) => item.project_id === pid && item.user_id === userId);
    if (!membership) fail('This user is not a member of the project');
    if (membership.role === 'Project Manager' && db.memberships.filter((item: Row) => item.project_id === pid && item.role === 'Project Manager').length === 1)
      fail('A project must have at least one Project Manager');
    db.memberships = db.memberships.filter((item: Row) => item !== membership);
    return save_({ ok: true });
  }
  if (route(/^\/projects$/, 'POST')) {
    if (!u) fail('You must be signed in');
    if (!body.name?.trim()) fail('Project name is required');
    const status = body.status || 'active';
    if (!['active', 'on_hold', 'archived'].includes(status)) fail('Unknown project status');
    if (!db.seq.project) db.seq.project = 10;
    const pid = db.seq.project++;
    db.projects.push({ id: pid, name: body.name.trim(), description: body.description || '', status });
    db.memberships.push({ project_id: pid, user_id: u, role: 'Project Manager' });
    return save_({ id: pid });
  }
  if (route(/^\/projects\/(\d+)$/, 'DELETE')) {
    const pid = +m![1]; auth(db, u, pid, 'manage');
    const epicIds = new Set(db.epics.filter((e: Row) => e.project_id === pid).map((e: Row) => e.id));
    const reqIds = new Set(db.reqs.filter((r: Row) => epicIds.has(r.epic_id)).map((r: Row) => r.id));
    const tcIds = new Set(db.tcs.filter((t: Row) => t.project_id === pid).map((t: Row) => t.id));
    const stepIds = new Set(db.steps.filter((s: Row) => tcIds.has(s.test_case_id)).map((s: Row) => s.id));
    const runIds = new Set(db.runs.filter((r: Row) => tcIds.has(r.test_case_id)).map((r: Row) => r.id));
    db.projects = db.projects.filter((p: Row) => p.id !== pid);
    db.memberships = db.memberships.filter((x: Row) => x.project_id !== pid);
    db.sprints = db.sprints.filter((s: Row) => s.project_id !== pid);
    db.epics = db.epics.filter((e: Row) => e.project_id !== pid);
    db.reqs = db.reqs.filter((r: Row) => !reqIds.has(r.id));
    db.tcs = db.tcs.filter((t: Row) => t.project_id !== pid);
    db.steps = db.steps.filter((s: Row) => !stepIds.has(s.id));
    db.runs = db.runs.filter((r: Row) => !runIds.has(r.id));
    db.results = db.results.filter((r: Row) => !runIds.has(r.run_id) && !stepIds.has(r.step_id));
    return save_({ ok: true });
  }

  if (route(/^\/projects\/(\d+)\/sprints$/, 'POST')) {
    const pid = +m![1]; auth(db, u, pid, 'manage');
    if (!body.name || !body.start_date || !body.end_date) fail('Name and dates are required');
    const s = { id: db.seq.sprint++, project_id: pid, name: body.name, goal: body.goal || '', start_date: body.start_date, end_date: body.end_date, status: body.status || 'planned' };
    db.sprints.push(s); return save_({ id: s.id });
  }
  if (route(/^\/sprints\/(\d+)$/, 'PUT')) {
    const id = +m![1]; auth(db, u, sprintProject(db, id), 'manage');
    Object.assign(db.sprints.find((s: Row) => s.id === id), { name: body.name, goal: body.goal, start_date: body.start_date, end_date: body.end_date, status: body.status }); return save_({ ok: true });
  }
  if (route(/^\/sprints\/(\d+)$/, 'DELETE')) {
    const id = +m![1]; auth(db, u, sprintProject(db, id), 'manage');
    db.epics.forEach((e: Row) => { if (e.sprint_id === id) e.sprint_id = null; });
    db.sprints = db.sprints.filter((s: Row) => s.id !== id);
    return save_({ ok: true });
  }
  if (route(/^\/projects\/(\d+)\/epics$/, 'POST')) {
    const pid = +m![1]; auth(db, u, pid, 'manage'); if (!body.title) fail('Title is required');
    const e = { id: db.seq.epic++, project_id: pid, sprint_id: body.sprint_id || null, code: body.code || nextCode('EP', db.epics.filter((x: Row) => x.project_id === pid).map((x: Row) => x.code)), title: body.title, description: body.description || '' };
    db.epics.push(e); return save_({ id: e.id });
  }
  if (route(/^\/projects\/(\d+)\/requirements$/, 'POST')) {
    const pid = +m![1]; auth(db, u, pid, 'manage');
    const ep = db.epics.find((e: Row) => e.id == body.epic_id && e.project_id === pid);
    if (!ep || !body.title) fail('A title and an epic from this project are required');
    const codes = db.reqs.filter((r: Row) => db.epics.find((e: Row) => e.id === r.epic_id).project_id === pid).map((r: Row) => r.code);
    const r = { id: db.seq.req++, epic_id: ep.id, code: nextCode('FR', codes), title: body.title, description: body.description || '', priority: body.priority || 'Medium', criteria: body.criteria || '' };
    db.reqs.push(r); return save_({ id: r.id });
  }
  if (route(/^\/requirements\/(\d+)$/, 'PUT')) {
    const id = +m![1]; auth(db, u, reqProject(db, id), 'manage');
    Object.assign(db.reqs.find((r: Row) => r.id === id), { title: body.title, description: body.description, priority: body.priority, criteria: body.criteria }); return save_({ ok: true });
  }
  if (route(/^\/requirements\/(\d+)$/, 'DELETE')) {
    const id = +m![1]; auth(db, u, reqProject(db, id), 'manage');
    db.reqs = db.reqs.filter((r: Row) => r.id !== id); db.tcs.forEach((t: Row) => { if (t.requirement_id === id) t.requirement_id = null; }); return save_({ ok: true });
  }
  if (route(/^\/projects\/(\d+)\/test-cases$/, 'POST')) {
    const pid = +m![1]; auth(db, u, pid, 'author');
    const steps = (body.steps || []).filter((s: Row) => s.action);
    if (!body.title || !steps.length) fail('A title and at least one step are required');
    const reqId = body.requirement_id ? Number(body.requirement_id) : null;
    if (reqId && reqProject(db, reqId) !== pid) fail('Requirement is in another project');
    const t = { id: db.seq.tc++, project_id: pid, requirement_id: reqId, code: nextCode('TC', db.tcs.filter((x: Row) => x.project_id === pid).map((x: Row) => x.code), 3),
      title: body.title, description: body.description || '', preconditions: body.preconditions || '', expected: body.expected || '' };
    db.tcs.push(t); steps.forEach((s: Row, i: number) => db.steps.push({ id: db.seq.step++, test_case_id: t.id, num: i + 1, action: s.action, expected: s.expected || '', active: true }));
    return save_({ id: t.id });
  }
  if (route(/^\/test-cases\/(\d+)$/, 'PUT')) {
    const id = +m![1]; auth(db, u, tcProject(db, id), 'author');
    const steps = (body.steps || []).filter((s: Row) => s.action?.trim());
    if (!body.title?.trim() || !steps.length) fail('A title and at least one step are required');
    const testCase = db.tcs.find((t: Row) => t.id === id);
    Object.assign(testCase, { title: body.title.trim(), description: body.description || '', preconditions: body.preconditions || '', expected: body.expected || '' });
    db.steps.filter((s: Row) => s.test_case_id === id && s.active !== false).forEach((s: Row) => { s.active = false; });
    steps.forEach((s: Row, i: number) => db.steps.push({ id: db.seq.step++, test_case_id: id, num: i + 1, action: s.action.trim(), expected: s.expected?.trim() || '', active: true }));
    return save_({ ok: true });
  }
  if (route(/^\/test-cases\/(\d+)\/link$/, 'PUT')) {
    const id = +m![1]; const pid = tcProject(db, id); auth(db, u, pid, 'manage');
    if (body.requirement_id && reqProject(db, Number(body.requirement_id)) !== pid) fail('Requirement is in another project');
    db.tcs.find((t: Row) => t.id === id).requirement_id = body.requirement_id ? Number(body.requirement_id) : null; return save_({ ok: true });
  }
  if (route(/^\/test-cases\/(\d+)\/execute$/, 'POST')) {
    const id = +m![1]; auth(db, u, tcProject(db, id), 'execute');
    const results: Row[] = body.results || []; if (!results.length) fail('Record at least one step result');
    results.forEach(r => {
      if (!['passed', 'failed'].includes(r.status)) fail('Status must be passed or failed');
      if (!db.steps.some((s: Row) => s.id === r.step_id && s.test_case_id === id)) fail('Step does not belong to this test case');
    });
    const run = { id: db.seq.run++, test_case_id: id, executed_by: u, executed_at: new Date().toISOString(), notes: body.notes || '' }; db.runs.push(run);
    results.forEach(r => db.results.push({ id: db.seq.result++, run_id: run.id, step_id: r.step_id, status: r.status, actual: r.actual || '' }));
    return save_({ run_id: run.id });
  }
  if (route(/^\/test-cases\/(\d+)$/, 'DELETE')) {
    const id = +m![1]; auth(db, u, tcProject(db, id), 'manage');
    const runIds = new Set(db.runs.filter((r: Row) => r.test_case_id === id).map((r: Row) => r.id));
    db.steps = db.steps.filter((s: Row) => s.test_case_id !== id);
    db.runs = db.runs.filter((r: Row) => r.test_case_id !== id);
    db.results = db.results.filter((r: Row) => !runIds.has(r.run_id));
    db.tcs = db.tcs.filter((t: Row) => t.id !== id);
    return save_({ ok: true });
  }
  if (route(/^\/runs\/(\d+)$/, 'DELETE')) {
    const id = +m![1]; const run = db.runs.find((r: Row) => r.id === id) ?? fail('test run not found');
    auth(db, u, tcProject(db, run.test_case_id), 'manage');
    db.runs = db.runs.filter((r: Row) => r.id !== id);
    db.results = db.results.filter((r: Row) => r.run_id !== id);
    return save_({ ok: true });
  }
  if (route(/^\/projects\/(\d+)$/, 'PUT')) {
    const pid = +m![1]; auth(db, u, pid, 'manage');
    if (!body.name?.trim()) fail('Project name is required');
    if (!['active', 'on_hold', 'archived'].includes(body.status)) fail('Unknown project status');
    Object.assign(db.projects.find((p: Row) => p.id === pid), { name: body.name.trim(), description: body.description || '', status: body.status }); return save_({ ok: true });
  }
  if (route(/^\/epics\/(\d+)$/, 'PUT')) {
    const id = +m![1]; const pid = epicProject(db, id); auth(db, u, pid, 'manage');
    if (!body.title?.trim()) fail('Title is required');
    const sprintId = body.sprint_id ? +body.sprint_id : null;
    if (sprintId && sprintProject(db, sprintId) !== pid) fail('Sprint is in another project');
    Object.assign(db.epics.find((e: Row) => e.id === id), { title: body.title.trim(), description: body.description || '', sprint_id: sprintId }); return save_({ ok: true });
  }
  if (route(/^\/epics\/(\d+)$/, 'DELETE')) {
    const id = +m![1]; auth(db, u, epicProject(db, id), 'manage');
    const gone = new Set(db.reqs.filter((r: Row) => r.epic_id === id).map((r: Row) => r.id));
    db.reqs = db.reqs.filter((r: Row) => r.epic_id !== id); db.epics = db.epics.filter((e: Row) => e.id !== id);
    db.tcs.forEach((t: Row) => { if (gone.has(t.requirement_id)) t.requirement_id = null; }); return save_({ ok: true });
  }
  return fail(`Unknown route ${method} ${path}`);
}
