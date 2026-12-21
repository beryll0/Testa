import type { AiProvider, InsightContext, PriorityItem, ProjectInsights, RiskItem, Severity } from './types';

const DAY = 864e5;
const plural = (n: number, w: string) => `${n} ${w}${n === 1 ? '' : 's'}`;

/**
 * Deterministic stand-in used while no model is connected. It follows the same contract as a real
 * model so the UI is built against the final shape. It never claims to be AI (source.kind = 'rule-based').
 */
export class RuleBasedProvider implements AiProvider {
  async getInsights(ctx: InsightContext): Promise<ProjectInsights> {
    const { model: m, derived: d } = ctx.data;
    const sprint = m.sprints.find((s: any) => s.id === ctx.sprintId) ?? null;
    const reqs: any[] = sprint ? d.reqsInSprint(sprint) : m.reqs;

    // Score each unverified requirement.
    const scored = reqs.filter(r => d.reqSt(r) !== 'verified').map(r => {
      // Evidence for a requirement is the unit tests of its scenarios and their latest results.
      const tcs: any[] = d.unitTestsOf(r); const st = tcs.map((t: any) => t.status || 'waiting');
      const failed = st.filter(x => x === 'failed').length, waiting = st.filter(x => x === 'waiting').length;
      const prio = { High: 20, Medium: 10, Low: 0 }[r.priority as 'High'] ?? 0;
      const score = (failed ? 100 : 0) + (!tcs.length ? 60 : 0) + waiting * 5 + prio + (r.sprint_id && m.sprints.find((s: any) => s.id === r.sprint_id)?.status === 'active' ? 30 : 0);
      const reason = failed ? `${failed} of ${plural(tcs.length, 'unit test')} failing.`
        : !tcs.length ? 'No unit tests are linked through a scenario, so it cannot be verified.'
        : `${waiting} of ${plural(tcs.length, 'unit test')} not run yet.`;
      const action = failed ? 'Investigate the failing unit tests, then re-run them.' : !tcs.length ? 'Create a test scenario for it and add unit tests.' : 'Run the remaining tests.';
      const severity: Severity = failed || (!tcs.length && r.priority === 'High') ? 'high' : score >= 50 ? 'medium' : 'low';
      return { r, score, reason, action, severity };
    }).sort((a, b) => b.score - a.score || a.r.code.localeCompare(b.r.code)).slice(0, 5);

    const priorities: PriorityItem[] = scored.map((x, i) => ({
      rank: i + 1, severity: x.severity, reason: x.reason, suggestedAction: x.action,
      entity: { type: 'requirement', id: x.r.id, code: x.r.code, title: x.r.title },
    }));

    // Risks.
    const ref = (r: any) => ({ type: 'requirement' as const, id: r.id, code: r.code, title: r.title });
    const risks: RiskItem[] = [];
    const failing = reqs.filter(r => d.reqSt(r) === 'failed');
    const untested = reqs.filter(r => !d.unitTestsOf(r).length);
    const c = sprint ? d.statSprint(sprint) : d.statAll();
    if (failing.length) risks.push({ severity: 'high', title: `${plural(failing.length, 'requirement')} failing`, detail: 'At least one linked unit test has failed.', entities: failing.slice(0, 4).map(ref) });
    if (sprint?.status === 'active' && c.waiting) {
      const left = Math.ceil((new Date(sprint.end_date + 'T23:59:59').getTime() - Date.now()) / DAY);
      if (left < 0) risks.push({ severity: 'medium', title: `${sprint.name} is past its end date`, detail: `${plural(c.waiting, 'unit test')} still waiting. Close the sprint or move the date.`, entities: [{ type: 'sprint', id: sprint.id, title: sprint.name }] });
      else if (left <= 3) risks.push({ severity: 'high', title: `${sprint.name} ends in ${plural(left, 'day')}`, detail: `${plural(c.waiting, 'unit test')} not run yet.`, entities: [{ type: 'sprint', id: sprint.id, title: sprint.name }] });
    }
    if (untested.length) risks.push({ severity: 'medium', title: `${plural(untested.length, 'requirement')} without unit tests`, detail: 'They stay in "Waiting for Tests" until a scenario with unit tests is added.', entities: untested.slice(0, 4).map(ref) });

    // Summary.
    const total = c.passed + c.failed + c.waiting;
    const verified = reqs.filter(r => d.reqSt(r) === 'verified').length;
    const scope = sprint ? sprint.name : 'The project';
    const summary = `${scope} has ${plural(reqs.length, 'requirement')}: ${verified} verified, ${failing.length} failing, ${reqs.length - verified - failing.length} waiting for tests. `
      + (total ? `${Math.round(c.passed / total * 100)}% of ${plural(total, 'unit test')} pass.` : 'No unit tests have been linked yet.');

    return { generatedAt: new Date().toISOString(), source: { kind: 'rule-based', name: 'Rule-based preview' }, summary, priorities, risks };
  }
}
