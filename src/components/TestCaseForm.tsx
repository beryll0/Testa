import { useState } from 'react';
import { ArrowDown, ArrowUp, Plus, Trash2 } from 'lucide-react';

export type StepDraft = { action: string; expected: string };
export type TestCaseDraft = {
  title: string; description: string; preconditions: string; expected: string; requirement_id: string; steps: StepDraft[];
};
export const emptyDraft = (requirement_id = ''): TestCaseDraft => ({
  title: '', description: '', preconditions: '', expected: '', requirement_id, steps: [{ action: '', expected: '' }],
});

/** Editable list of steps: add, remove and reorder. Numbers are assigned from the order on save. */
export function StepsEditor({ steps, onChange }: { steps: StepDraft[]; onChange: (s: StepDraft[]) => void }) {
  const set = (i: number, k: keyof StepDraft, v: string) => onChange(steps.map((s, j) => (j === i ? { ...s, [k]: v } : s)));
  const move = (i: number, to: number) => { const n = [...steps]; const [x] = n.splice(i, 1); n.splice(to, 0, x); onChange(n); };
  return (
    <div>
      <ol className="space-y-2">
        {steps.map((s, i) => (
          <li key={i} className="grid grid-cols-[2rem_1fr_auto] gap-2 items-start">
            <span className="pt-2 text-sm text-mute text-right">{i + 1}.</span>
            <div className="grid gap-2 sm:grid-cols-2">
              <input aria-label={`Step ${i + 1} action`} placeholder="What the tester does" className="input" value={s.action} onChange={e => set(i, 'action', e.target.value)} />
              <input aria-label={`Step ${i + 1} expected result`} placeholder="What should happen" className="input" value={s.expected} onChange={e => set(i, 'expected', e.target.value)} />
            </div>
            <div className="flex gap-1">
              <button type="button" className="btn px-2" aria-label={`Move step ${i + 1} up`} disabled={i === 0} onClick={() => move(i, i - 1)}><ArrowUp size={14} /></button>
              <button type="button" className="btn px-2" aria-label={`Move step ${i + 1} down`} disabled={i === steps.length - 1} onClick={() => move(i, i + 1)}><ArrowDown size={14} /></button>
              <button type="button" className="btn px-2 text-[#EF4444]" aria-label={`Remove step ${i + 1}`} disabled={steps.length === 1} onClick={() => onChange(steps.filter((_, j) => j !== i))}><Trash2 size={14} /></button>
            </div>
          </li>
        ))}
      </ol>
      <button type="button" className="btn mt-3" onClick={() => onChange([...steps, { action: '', expected: '' }])}><Plus size={14} />Add step</button>
    </div>
  );
}

/**
 * One form for creating and editing a test case.
 * requirements = [[id, label], ...] shows a "Linked requirement" picker; omit it when the requirement is fixed.
 * onSubmit gets the draft and returns a truthy value on success (the form then resets if resetOnSuccess).
 */
export default function TestCaseForm({ initial, requirements, submitLabel, onSubmit, resetOnSuccess, onCancel }: {
  initial: TestCaseDraft; requirements?: [number, string][]; submitLabel: string;
  onSubmit: (d: TestCaseDraft) => Promise<any> | any; resetOnSuccess?: boolean; onCancel?: () => void;
}) {
  const [d, setD] = useState<TestCaseDraft>(initial);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const field = (k: keyof TestCaseDraft) => (e: any) => setD({ ...d, [k]: e.target.value });

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!d.title.trim()) return setError('Enter a title.');
    if (!d.steps.some(s => s.action.trim())) return setError('Add at least one step with an action.');
    setError(''); setBusy(true);
    const steps = d.steps.filter(s => s.action.trim()).map(s => ({ action: s.action.trim(), expected: s.expected.trim() }));
    const ok = await onSubmit({ ...d, title: d.title.trim(), steps });
    setBusy(false);
    if (ok && resetOnSuccess) setD(initial);
  };

  return (
    <form onSubmit={submit} className="grid gap-4">
      <div className="grid gap-3 sm:grid-cols-2">
        <label className="text-sm"><span className="text-mute">Title</span>
          <input className="input mt-1" placeholder="Short name, for example “Sign in with a valid account”" value={d.title} onChange={field('title')} /></label>
        {requirements && <label className="text-sm"><span className="text-mute">Linked requirement</span>
          <select className="input mt-1" value={d.requirement_id} onChange={field('requirement_id')}>
            <option value="">Not linked</option>{requirements.map(([id, label]) => <option key={id} value={id}>{label}</option>)}</select></label>}
        <label className="text-sm sm:col-span-2"><span className="text-mute">Description</span>
          <textarea rows={2} className="input mt-1" placeholder="What this test checks and why" value={d.description} onChange={field('description')} /></label>
        <label className="text-sm"><span className="text-mute">Preconditions</span>
          <textarea rows={2} className="input mt-1" placeholder="State the system must be in before step 1" value={d.preconditions} onChange={field('preconditions')} /></label>
        <label className="text-sm"><span className="text-mute">Expected result</span>
          <textarea rows={2} className="input mt-1" placeholder="The overall outcome when the test passes" value={d.expected} onChange={field('expected')} /></label>
      </div>
      <div><div className="text-sm text-mute mb-2">Steps</div><StepsEditor steps={d.steps} onChange={steps => setD({ ...d, steps })} /></div>
      {error && <p role="alert" className="text-sm text-[#EF4444]">{error}</p>}
      <div className="flex gap-2"><button className="btn btn-primary" disabled={busy}>{submitLabel}</button>{onCancel && <button type="button" className="btn" onClick={onCancel}>Cancel</button>}</div>
    </form>
  );
}
