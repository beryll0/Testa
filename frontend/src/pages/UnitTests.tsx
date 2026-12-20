import { FormEvent, useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { Plus } from 'lucide-react';
import { api, Empty, Page, useApp } from '../lib';

type UnitTest = { id: number; title: string; description: string; junitId: string; scenarioId: number | null; scenarioTitle: string | null; requirementId: number | null; requirementCode: string | null; requirementTitle: string | null };
type CatalogTest = { testId: string; name: string; description: string };

/** Lists and registers project unit-test metadata from the backend catalog. */
export default function UnitTests() {
  const { pid, uid, can, toast, refreshModel } = useApp();
  const [rows, setRows] = useState<UnitTest[] | null>(null);
  const [creating, setCreating] = useState(false);
  const [error, setError] = useState('');
  const [catalog, setCatalog] = useState<CatalogTest[]>([]);
  const [catalogError, setCatalogError] = useState('');
  const [catalogBuild, setCatalogBuild] = useState('');
  const [runningId, setRunningId] = useState<number | null>(null);
  const [draft, setDraft] = useState({ title: '', description: '', junitId: '' });

  const refresh = useCallback(() => {
    setError('');
    return api(`/projects/${pid}/unit-tests`, uid).then(setRows).catch((e: Error) => {
      setRows([]);
      setError(e.message || 'Could not load unit tests.');
    });
  }, [pid, uid]);
  useEffect(() => { refresh(); }, [refresh]);
  useEffect(() => {
    api(`/projects/${pid}/tester/catalog`, uid).then((value: { tests?: CatalogTest[]; buildStatus?: string; buildError?: string }) => {
      setCatalog(value.tests ?? []); setCatalogBuild(value.buildStatus ?? ''); setCatalogError(value.buildError ?? '');
    }).catch((e: Error) => { setCatalog([]); setCatalogError(e.message || 'Could not load the demo test catalog.'); });
  }, [pid, uid]);

  const create = async (event: FormEvent) => {
    event.preventDefault();
    if (!draft.title.trim() || !draft.junitId.trim()) { setError('Enter a test name and JUnit identifier.'); return; }
    setError('');
    try {
      await api(`/projects/${pid}/unit-tests`, uid, 'POST', { title: draft.title.trim(), description: draft.description.trim(), junit_id: draft.junitId.trim() });
      toast('Unit test registered');
      setDraft({ title: '', description: '', junitId: '' }); setCreating(false); await Promise.all([refresh(), refreshModel()]);
    } catch (e) { setError(e instanceof Error ? e.message : 'Could not register the unit test.'); }
  };

  const run = async (unitTestId: number) => {
    setRunningId(unitTestId);
    try {
      const result = await api(`/projects/${pid}/test-runs`, uid, 'POST', { unit_test_id: unitTestId });
      toast('Unit test execution queued'); location.href = `/run/${result.id}`;
    } catch (e) {
      toast(e instanceof Error ? e.message : 'Could not start the unit test.', true);
      setRunningId(null);
    }
  };

  return (
    <Page crumbs={[["Overview", "/"], ['Unit Tests']]} title="Unit Tests"
      actions={can('author') && !creating && <button className="btn btn-primary" onClick={() => setCreating(true)}><Plus size={14} />Add unit test</button>}>
      {creating && <section className="card mb-6 p-5">
        <h2 className="mb-1 font-semibold">Register a unit test</h2>
      <p className="mb-4 text-sm text-mute">Choose an existing compiled JUnit test published by the demo runner. Link it to a requirement by adding it to a test scenario.</p>
        {(catalogError || (catalogBuild && catalogBuild.toUpperCase() !== 'READY')) && <div className="mb-3 rounded-lg border border-amber-200 bg-amber-50 p-3 text-sm text-amber-800">
          <b>{catalogError ? 'Demo test catalog is unavailable' : `Demo build status: ${catalogBuild}`}</b><p className="mt-1 whitespace-pre-wrap text-xs">{catalogError || (catalogBuild.toUpperCase() === 'BUILD_FAILED' ? 'The demo project did not compile.' : 'The demo runner is preparing the test catalog.')}</p>
        </div>}
        <form className="grid gap-3 sm:grid-cols-2" onSubmit={create}>
          <label className="text-sm"><span className="text-mute">Test name</span><input className="input mt-1" autoFocus value={draft.title} onChange={e => setDraft({ ...draft, title: e.target.value })} /></label>
          <label className="text-sm"><span className="text-mute">Available demo test</span><select className="input mt-1" required value={draft.junitId} onChange={e => {
            const selected = catalog.find(test => test.testId === e.target.value);
            setDraft({ ...draft, junitId: e.target.value, title: selected?.name ?? draft.title, description: selected?.description ?? draft.description });
          }}><option value="">Select a compiled test</option>{catalog.map(test => <option key={test.testId} value={test.testId}>{test.name} · {test.testId}</option>)}</select></label>
          <label className="text-sm sm:col-span-2"><span className="text-mute">What does this test verify?</span><textarea className="input mt-1" rows={2} value={draft.description} onChange={e => setDraft({ ...draft, description: e.target.value })} /></label>
          {error && <p role="alert" className="text-sm text-[#EF4444] sm:col-span-2">{error}</p>}
          <div className="flex gap-2 sm:col-span-2"><button className="btn btn-primary" disabled={!catalog.length || catalogBuild.toUpperCase() !== 'READY'}>Register test</button><button type="button" className="btn" onClick={() => { setCreating(false); setError(''); }}>Cancel</button></div>
        </form>
      </section>}
      {rows === null ? <Empty>Loading unit tests…</Empty> : error && !creating ? <Empty>{error}</Empty> : !rows.length ? <Empty>No unit tests registered for this project yet.</Empty> : <div className="card divide-y divide-line">
        {rows.map(test => <article key={test.id} className="p-4">
          <div className="flex flex-wrap items-center gap-2"><Link to={`/unit-tests/${test.id}`} className="font-medium text-brand hover:underline">{test.title}</Link>
            {test.requirementCode ? <span className="rounded-full bg-mint px-2 py-0.5 text-[11px] font-medium text-brand">{test.requirementCode}</span> : <span className="rounded-full bg-slate-100 px-2 py-0.5 text-[11px] text-mute">Not in a scenario</span>}</div>
          {can('execute') && <button className="btn mt-2" disabled={runningId === test.id} onClick={() => run(test.id)}>{runningId === test.id ? 'Starting…' : 'Run unit test'}</button>}
          {test.description && <p className="mt-1 text-sm text-mute">{test.description}</p>}
          <code className="mt-2 block break-all text-xs text-brand">{test.junitId}</code>
        </article>)}
      </div>}
    </Page>
  );
}

/** Shows one persisted JUnit registration and its requirement/scenario relationship. */
export function UnitTestDetail() {
  const { id } = useParams(); const { uid, pid, can, toast } = useApp();
  const [test, setTest] = useState<UnitTest | null>(null); const [error, setError] = useState('');
  useEffect(() => { api(`/unit-tests/${id}`, uid).then(setTest).catch((e: Error) => setError(e.message)); }, [id, uid]);
  if (error) return <Page crumbs={[["Overview", "/"], ['Unit Tests', '/test-cases']]} title="Unit test unavailable"><Empty>{error}</Empty></Page>;
  if (!test) return <Page crumbs={[["Overview", "/"], ['Unit Tests', '/test-cases']]} title="Unit test"><Empty>Loading unit test…</Empty></Page>;
  const run = async () => {
    try {
      const result = await api(`/projects/${pid}/test-runs`, uid, 'POST', { unit_test_id: test.id });
      toast('Unit test execution queued'); location.href = `/run/${result.id}`;
    } catch (e) { toast(e instanceof Error ? e.message : 'Could not start the unit test.', true); }
  };
  return <Page crumbs={[["Overview", "/"], ['Unit Tests', '/test-cases'], [test.title]]} title={test.title}
    actions={can('execute') && <button className="btn btn-primary" onClick={run}>Run unit test</button>}>
    <section className="card mb-4 p-5"><h2 className="mb-3 font-semibold">Unit test details</h2>
      <p className="text-sm">{test.description || 'No description provided.'}</p>
      <dl className="mt-4 grid gap-4 sm:grid-cols-2">
        <div><dt className="text-xs text-mute">JUnit method</dt><dd className="mt-1 break-all font-mono text-sm">{test.junitId}</dd></div>
        <div><dt className="text-xs text-mute">Requirement (through scenario)</dt><dd className="mt-1 text-sm">{test.requirementId && test.requirementCode
          ? <Link to={`/r/${test.requirementId}`} className="font-medium text-brand hover:underline">{test.requirementCode}: {test.requirementTitle}</Link>
          : 'Not assigned to a scenario yet.'}</dd></div>
      </dl>
    </section>
    <section className="card p-5"><h2 className="mb-3 font-semibold">Scenario</h2>
      {test.scenarioId ? <Link to={`/test-scenarios#${test.scenarioId}`} className="text-sm font-medium text-brand hover:underline">{test.scenarioTitle}</Link> : <p className="text-sm text-mute">This unit test has not been assigned to a scenario.</p>}
    </section>
    <p className="mt-4 text-sm text-mute">Run history and automatic JUnit output are available in Test Runs.</p>
  </Page>;
}
