import { useCallback, useEffect, useRef, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { api, Badge, Empty, Page, useApp } from '../lib';

type RunTest = { unitTestId: number; testTitle: string; junitId: string; status: string; durationMillis: number | null; message: string; stackTrace: string };
type TestRun = { id: number; scenarioId: number | null; scenarioTitle: string | null; requirementId: number | null; requirementCode: string | null; requirementTitle: string | null; runnerRevision: string | null; status: string; buildError: string | null; createdAt: string; startedAt: string | null; finishedAt: string | null; durationMillis: number | null; tests: RunTest[] };
const active = (status: string) => ['QUEUED', 'RUNNING'].includes(status);
const displayStatus = (status: string) => status.toLowerCase().replaceAll('_', ' ');
const showDate = (value?: string | null) => value ? new Date(value).toLocaleString() : '—';

/** Lists persisted automated JUnit executions and refreshes queued or running results. */
export default function TestRuns() {
  const { pid, uid, refreshModel } = useApp();
  const [rows, setRows] = useState<TestRun[] | null>(null);
  const [error, setError] = useState('');
  // When a run finishes, reload the project so the tree, counts and badges pick up the new results.
  const wasActive = useRef(false);
  useEffect(() => {
    if (!rows) return;
    const now = rows.some(run => active(run.status));
    if (wasActive.current && !now) refreshModel();
    wasActive.current = now;
  }, [rows, refreshModel]);
  const refresh = useCallback(() => api(`/projects/${pid}/test-runs`, uid).then(setRows).catch((e: Error) => setError(e.message)), [pid, uid]);
  useEffect(() => { refresh(); const timer = window.setInterval(refresh, 2500); return () => window.clearInterval(timer); }, [refresh]);
  return <Page crumbs={[["Overview", "/"], ['Test Runs']]} title="Test Runs">
    {error ? <Empty>{error}</Empty> : !rows ? <Empty>Loading test runs…</Empty> : !rows.length ? <Empty>No automated test runs yet. Start a unit test or a scenario to see its JUnit results here.</Empty> :
      <div className="card divide-y divide-line">{rows.map(run => <Link key={run.id} to={`/run/${run.id}`} className="flex flex-wrap items-center justify-between gap-3 p-4 hover:bg-slate-50">
        <div><b>Run #{run.id}</b><p className="mt-1 text-sm text-mute">{run.scenarioTitle || (run.requirementCode ? `${run.requirementCode}: ${run.requirementTitle}` : `${run.tests.length} selected unit test${run.tests.length === 1 ? '' : 's'}`)} · {showDate(run.createdAt)}</p></div>
        <div className="flex items-center gap-3"><span className="text-xs text-mute">{run.durationMillis == null ? '' : `${run.durationMillis} ms`}</span><Badge s={displayStatus(run.status)} /></div>
      </Link>)}</div>}
  </Page>;
}

/** Shows execution timing, build diagnostics, and JUnit's result for each selected test. */
export function TestRunDetail() {
  const { id } = useParams(); const { uid, refreshModel } = useApp();
  const [run, setRun] = useState<TestRun | null>(null); const [error, setError] = useState('');
  // Reload the project once this run has its final result, so statuses elsewhere in the app update.
  const finishedStatus = run && !active(run.status) ? run.status : null;
  useEffect(() => { if (finishedStatus) refreshModel(); }, [finishedStatus, refreshModel]);
  const refresh = useCallback(() => api(`/test-runs/${id}`, uid).then(setRun).catch((e: Error) => setError(e.message)), [id, uid]);
  useEffect(() => { refresh(); const timer = window.setInterval(refresh, 2000); return () => window.clearInterval(timer); }, [refresh]);
  if (error) return <Page crumbs={[["Overview", "/"], ['Test Runs', '/runs']]} title="Run unavailable"><Empty>{error}</Empty></Page>;
  if (!run) return <Page crumbs={[["Overview", "/"], ['Test Runs', '/runs']]} title="Test run"><Empty>Loading test run…</Empty></Page>;
  return <Page crumbs={[["Overview", "/"], ['Test Runs', '/runs'], [`Run #${run.id}`]]} title={`Run #${run.id}`} badge={<Badge s={displayStatus(run.status)} />}>
    <section className="card mb-4 p-5"><h2 className="mb-3 font-semibold">Execution summary</h2>
      <dl className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4 text-sm">
        <div><dt className="text-xs text-mute">Scope</dt><dd className="mt-1">{run.scenarioTitle || (run.requirementCode ? `${run.requirementCode}: ${run.requirementTitle}` : 'Single unit test')}</dd></div>
        <div><dt className="text-xs text-mute">Demo revision</dt><dd className="mt-1 break-all font-mono text-xs">{run.runnerRevision || '—'}</dd></div>
        <div><dt className="text-xs text-mute">Requested</dt><dd className="mt-1">{showDate(run.createdAt)}</dd></div>
        <div><dt className="text-xs text-mute">Started</dt><dd className="mt-1">{showDate(run.startedAt)}</dd></div>
        <div><dt className="text-xs text-mute">Finished · duration</dt><dd className="mt-1">{showDate(run.finishedAt)}{run.durationMillis == null ? '' : ` · ${run.durationMillis} ms`}</dd></div>
      </dl>
      {run.buildError && <div className="mt-4 rounded-lg border border-red-200 bg-red-50 p-3"><b className="text-sm text-red-700">Demo build failed</b><pre className="mt-2 overflow-auto whitespace-pre-wrap text-xs text-red-800">{run.buildError}</pre></div>}
    </section>
    <section className="card p-5"><h2 className="mb-3 font-semibold">JUnit results</h2>
      <div className="divide-y divide-line">{run.tests.map(test => <article key={test.unitTestId} className="py-4 first:pt-0 last:pb-0">
        <div className="flex flex-wrap items-center justify-between gap-2"><div><Link to={`/unit-tests/${test.unitTestId}`} className="font-medium text-brand hover:underline">{test.testTitle}</Link><code className="mt-1 block break-all text-xs text-mute">{test.junitId}</code></div>
          <div className="flex items-center gap-3"><span className="text-xs text-mute">{test.durationMillis == null ? '' : `${test.durationMillis} ms`}</span><Badge s={displayStatus(test.status)} /></div></div>
        {test.message && <p className="mt-2 whitespace-pre-wrap text-sm text-mute">{test.message}</p>}
        {test.stackTrace && <details className="mt-2"><summary className="cursor-pointer text-xs text-brand">Show JUnit stack trace</summary><pre className="mt-2 max-h-96 overflow-auto rounded bg-slate-50 p-3 text-xs">{test.stackTrace}</pre></details>}
      </article>)}</div>
    </section>
    {active(run.status) && <p className="mt-3 text-xs text-mute">Refreshing runner status automatically…</p>}
  </Page>;
}
