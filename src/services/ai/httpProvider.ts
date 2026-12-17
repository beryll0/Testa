import type { AiProvider, InsightContext, ProjectInsights } from './types';
import { parseInsights } from './validate';

/**
 * Calls the backend. Backend contract: docs/AI_INTEGRATION.md
 *   POST {baseUrl}/api/ai/insights   body: { projectId, sprintId }   header: x-user-id
 *   -> 200 ProjectInsights JSON
 * Only ids are sent. The backend loads the data itself and applies the same
 * project-membership checks as every other endpoint.
 */
export class HttpAiProvider implements AiProvider {
  constructor(private baseUrl = '', private endpoint = '/api/ai/insights') {}

  async getInsights(ctx: InsightContext, opts?: { signal?: AbortSignal }): Promise<ProjectInsights> {
    const res = await fetch(this.baseUrl + this.endpoint, {
      method: 'POST',
      signal: opts?.signal,
      headers: { 'Content-Type': 'application/json', 'x-user-id': String(ctx.userId) },
      body: JSON.stringify({ projectId: ctx.projectId, sprintId: ctx.sprintId }),
    });
    const body = await res.json().catch(() => ({}));
    if (!res.ok) throw new Error(body.message || `Insights request failed (${res.status})`);
    return parseInsights(body);
  }
}
