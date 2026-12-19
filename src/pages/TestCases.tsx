import { useState } from 'react';
import { Link } from 'react-router-dom';
import { Plus, Trash2 } from 'lucide-react';
import { api, Badge, Empty, Page, useApp } from '../lib';
import TestCaseForm, { emptyDraft } from '../components/TestCaseForm';

const by = (a: any[], id: any) => a.find(x => x.id == id);

/** Requirement picker options, shared by the list and detail pages. */
export const requirementOptions = (m: any): [number, string][] =>
  m.reqs.map((r: any) => [r.id, `${r.code}: ${r.title} (${by(m.epics, r.epic_id)?.code ?? ''})`]);

export default function TestCases() {
  const { model: m, d, can, act, uid, pid } = useApp();
  const [f, setF] = useState({ q: '', status: '', link: '', req: '' });
  const [creating, setCreating] = useState(false);
  const set = (k: string) => (e: any) => setF({ ...f, [k]: e.target.value });

  const rows = m.tcs.filter((t: any) =>
    `${t.code} ${t.title}`.toLowerCase().includes(f.q.toLowerCase()) && (!f.status || d.tcSt(t) === f.status)
    && (!f.link || (f.link === 'linked' ? t.requirement_id : !t.requirement_id)) && (!f.req || t.requirement_id == f.req));
  const lastRun = (t: any) => m.runs.find((r: any) => r.tc_id === t.id);

  return (
    <Page crumbs={[['Overview', '/'], ['Test Cases']]} title="Test Cases"
      actions={can('author') && !creating && <button className="btn btn-primary" onClick={() => setCreating(true)}><Plus size={14} />New test case</button>}>
      {creating && <section className="card p-5 mb-6"><h2 className="font-semibold mb-3">New test case</h2>
        <TestCaseForm initial={emptyDraft()} requirements={requirementOptions(m)} submitLabel="Create test case" resetOnSuccess onCancel={() => setCreating(false)}
          onSubmit={async v => {
            const r = await act(() => api(`/projects/${pid}/test-cases`, uid, 'POST', v), 'Test case created');
            if (r) setCreating(false); return r;
          }} /></section>}

      <div className="flex flex-wrap gap-2 mb-4">
        <input aria-label="Search" placeholder="Search by ID or title" className="input w-64" value={f.q} onChange={set('q')} />
        <select aria-label="Status" className="input w-auto" value={f.status} onChange={set('status')}>
          <option value="">All statuses</option><option value="passed">Passed</option><option value="failed">Failed</option><option value="waiting">Waiting for Tests</option></select>
        <select aria-label="Requirement link" className="input w-auto" value={f.link} onChange={set('link')}>
          <option value="">Linked and not linked</option><option value="linked">Linked</option><option value="none">Not linked</option></select>
        <select aria-label="Requirement" className="input w-auto max-w-64" value={f.req} onChange={set('req')}>
          <option value="">All requirements</option>{m.reqs.map((r: any) => <option key={r.id} value={r.id}>{r.code}: {r.title}</option>)}</select>
      </div>

      {!m.tcs.length ? <Empty>No test cases yet. {can('author') ? 'Use “New test case” to write the first one.' : ''}</Empty>
        : !rows.length ? <Empty>No test cases match these filters.</Empty>
        : <div className="card divide-y divide-line">{rows.map((t: any) => {
          const r = by(m.reqs, t.requirement_id); const run = lastRun(t);
          return (
            <div key={t.id} className="p-3 grid grid-cols-12 gap-2 items-center text-sm">
              <Link to={`/t/${t.id}`} className="col-span-4 font-medium hover:text-brand">{t.code}: {t.title}</Link>
              <span className="col-span-3">{r ? <Link to={`/r/${r.id}`} className="text-mute hover:text-brand">{r.code}: {r.title}</Link> : <span className="text-[#F59E0B]">Not linked</span>}</span>
              <span className="col-span-1 text-mute text-xs">{d.stepsOf(t).length} steps</span>
              <span className="col-span-2 text-mute text-xs">{run ? `Run ${new Date(run.executed_at).toLocaleDateString()}` : 'Never run'}</span>
              <span className="col-span-1"><Badge s={d.tcSt(t)} /></span>
              <span className="col-span-1 text-right">{can('manage') && <button className="btn px-2 text-[#EF4444]" aria-label={`Delete ${t.code}`}
                onClick={() => confirm(`Delete ${t.code}? Its steps and test runs will be deleted.`) && act(() => api(`/test-cases/${t.id}`, uid, 'DELETE'), 'Test case deleted')}><Trash2 size={14} /></button>}</span>
            </div>);
        })}</div>}
    </Page>
  );
}
