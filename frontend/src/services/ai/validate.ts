import type { ProjectInsights } from './types';

const SEV = ['high', 'medium', 'low'];
const ENT = ['requirement', 'testcase', 'epic', 'sprint'];
const bad = (what: string): never => { throw new Error(`AI response is invalid: ${what}`); };

/** Guards the UI against a malformed backend response. Throws with a readable message. */
export function parseInsights(json: any): ProjectInsights {
  if (!json || typeof json !== 'object') bad('not an object');
  if (typeof json.summary !== 'string') bad('summary must be a string');
  if (!json.source || typeof json.source.name !== 'string' || !['model', 'rule-based'].includes(json.source.kind)) bad('source.kind and source.name are required');
  if (!Array.isArray(json.priorities) || !Array.isArray(json.risks)) bad('priorities and risks must be arrays');
  json.priorities.forEach((p: any, i: number) => {
    if (!p?.entity || !ENT.includes(p.entity.type) || typeof p.entity.id !== 'number' || typeof p.entity.title !== 'string') bad(`priorities[${i}].entity`);
    if (!SEV.includes(p.severity) || typeof p.reason !== 'string') bad(`priorities[${i}] severity/reason`);
  });
  json.risks.forEach((r: any, i: number) => {
    if (!SEV.includes(r?.severity) || typeof r.title !== 'string' || typeof r.detail !== 'string') bad(`risks[${i}]`);
  });
  return { generatedAt: json.generatedAt ?? new Date().toISOString(), ...json };
}
