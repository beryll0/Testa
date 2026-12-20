import { FormEvent, useCallback, useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { Plus } from 'lucide-react';
import { api, Empty, Page, useApp } from '../lib';

type UnitTest = { id: number; title: string; description: string; junitId: string; scenarioId: number | null };
type Scenario = { id: number; title: string; description: string; requirementId: number; requirementCode: string; requirementTitle: string; unitTests: UnitTest[] };

/** Creates and lists requirement-bound groups of independent unit tests using backend data. */
export default function TestScenarios() {
  const { model, pid, uid, can, toast, refreshModel } = useApp(); const [searchParams] = useSearchParams();
  const [scenarios, setScenarios] = useState<Scenario[] | null>(null); const [tests, setTests] = useState<UnitTest[]>([]);
  const [creating, setCreating] = useState(false); const [error, setError] = useState(''); const [loadError, setLoadError] = useState('');
  const [draft, setDraft] = useState({ title: '', description: '', requirementId: searchParams.get('requirement') ?? '', unitTestIds: [] as number[] });

  const refresh = useCallback(async () => {
    setLoadError('');
    const [scenarioRows, testRows] = await Promise.all([
      api(`/projects/${pid}/test-scenarios`, uid), api(`/projects/${pid}/unit-tests`, uid),
    ]);
    setScenarios(scenarioRows); setTests(testRows);
  }, [pid, uid]);
  useEffect(() => { refresh().catch((e: Error) => { setScenarios([]); setLoadError(e.message || 'Could not load test scenarios.'); }); }, [refresh]);

  const assignedIds = new Set((scenarios ?? []).flatMap(scenario => scenario.unitTests.map(test => test.id)));
  const availableTests = tests.filter(test => test.scenarioId == null && !assignedIds.has(test.id));
  const toggle = (id: number) => setDraft(current => ({ ...current, unitTestIds: current.unitTestIds.includes(id) ? current.unitTestIds.filter(x => x !== id) : [...current.unitTestIds, id] }));

  const create = async (event: FormEvent) => {
    event.preventDefault(); setError('');
    if (!draft.title.trim() || !draft.requirementId || !draft.unitTestIds.length) { setError('Enter a name, choose a requirement, and select at least one unit test.'); return; }
    try {
      await api(`/projects/${pid}/test-scenarios`, uid, 'POST', {
        title: draft.title.trim(), description: draft.description.trim(), requirement_id: Number(draft.requirementId), unit_test_ids: draft.unitTestIds,
      });
      toast('Test scenario created'); setDraft({ title: '', description: '', requirementId: '', unitTestIds: [] }); setCreating(false); await Promise.all([refresh(), refreshModel()]);
    } catch (e) { setError(e instanceof Error ? e.message : 'Could not create the scenario.'); }
  };

  const run = async (scenarioId: number) => {
    try {
      const result = await api(`/projects/${pid}/test-runs`, uid, 'POST', { scenario_id: scenarioId });
      toast('Scenario execution queued'); location.href = `/run/${result.id}`;
    } catch (e) { toast(e instanceof Error ? e.message : 'Could not start the scenario.', true); }
  };

  return <Page crumbs={[["Overview", "/"], ['Test Scenarios']]} title="Test Scenarios"
    actions={can('author') && !creating && <button className="btn btn-primary" onClick={() => setCreating(true)}><Plus size={14} />Create scenario</button>}>
    {creating && <section className="card mb-6 p-5">
      <h2 className="mb-1 font-semibold">New test scenario</h2>
      <p className="mb-4 text-sm text-mute">A scenario belongs to one requirement and contains independent unit tests. Their execution order does not matter.</p>
      <form className="grid gap-4" onSubmit={create}>
        <div className="grid gap-3 sm:grid-cols-2">
          <label className="text-sm"><span className="text-mute">Scenario name</span><input className="input mt-1" autoFocus value={draft.title} onChange={e => setDraft({ ...draft, title: e.target.value })} /></label>
          <label className="text-sm"><span className="text-mute">Requirement</span><select className="input mt-1" required value={draft.requirementId} onChange={e => setDraft({ ...draft, requirementId: e.target.value })}>
            <option value="">Select a requirement</option>{model.reqs.map((req: any) => <option key={req.id} value={req.id}>{req.code}: {req.title}</option>)}
          </select></label>
          <label className="text-sm sm:col-span-2"><span className="text-mute">Scenario purpose</span><textarea className="input mt-1" rows={2} value={draft.description} onChange={e => setDraft({ ...draft, description: e.target.value })} /></label>
        </div>
        <fieldset className="rounded-lg border border-line p-3"><legend className="px-1 text-sm font-medium">Available unit tests</legend>
          {!draft.requirementId ? <p className="text-sm text-mute">Choose a requirement to continue.</p> : !availableTests.length ? <p className="text-sm text-mute">No unassigned unit tests. Add one from the Unit Tests page.</p> : <div className="divide-y divide-line">
            {availableTests.map(test => <label key={test.id} className="flex cursor-pointer items-start gap-3 py-3 text-sm"><input type="checkbox" className="mt-1 accent-emerald-600" checked={draft.unitTestIds.includes(test.id)} onChange={() => toggle(test.id)} />
              <span className="min-w-0 flex-1"><b>{test.title}</b><code className="mt-1 block break-all text-xs text-mute">{test.junitId}</code></span></label>)}
          </div>}
          <p className="mt-2 text-xs text-mute">A unit test can belong to only one scenario. The backend enforces this rule.</p>
        </fieldset>
        {error && <p role="alert" className="text-sm text-[#EF4444]">{error}</p>}
        <div className="flex gap-2"><button className="btn btn-primary" disabled={!can('author') || !availableTests.length}>Create scenario</button><button type="button" className="btn" onClick={() => { setCreating(false); setError(''); }}>Cancel</button></div>
      </form>
    </section>}
    {scenarios === null ? <Empty>Loading scenarios…</Empty> : loadError ? <Empty>{loadError}</Empty> : !scenarios.length ? <Empty>No test scenarios in this project yet.</Empty> : <div className="space-y-4">
      {scenarios.map(scenario => <article id={String(scenario.id)} key={scenario.id} className="card scroll-mt-20 p-4">
        <div className="flex flex-wrap items-start justify-between gap-2"><div><h2 className="font-semibold">{scenario.title}</h2><p className="mt-1 text-sm text-mute">{scenario.description || 'No description provided.'}</p></div>
          <div className="flex items-center gap-2"><span className="rounded-full bg-mint px-2.5 py-1 text-xs font-medium text-brand">{scenario.unitTests.length} unit test{scenario.unitTests.length === 1 ? '' : 's'}</span>
          {can('execute') && <button className="btn btn-primary" disabled={!scenario.unitTests.length} onClick={() => run(scenario.id)}>Run scenario</button>}</div>
        </div>
        <p className="mt-3 text-sm"><span className="text-mute">Requirement:</span>{' '}<Link to={`/r/${scenario.requirementId}`} className="font-medium text-brand hover:underline">{scenario.requirementCode}: {scenario.requirementTitle}</Link></p>
        <div className="mt-3 flex flex-wrap gap-2">{scenario.unitTests.map(test => <Link key={test.id} to={`/unit-tests/${test.id}`} className="rounded-md border border-line bg-slate-50 px-2.5 py-1.5 text-xs hover:border-brand hover:text-brand">{test.title}</Link>)}</div>
      </article>)}
    </div>}
  </Page>;
}
