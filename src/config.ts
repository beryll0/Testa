// Runtime configuration (Vite env vars). See .env.example and docs/AI_INTEGRATION.md.
export const config = {
  /** 'rule-based' = local preview, no model. 'http' = call the backend's /api/ai/insights endpoint. */
  aiProvider: (import.meta.env.VITE_AI_PROVIDER ?? 'rule-based') as 'rule-based' | 'http',
  /** Base URL of the backend, e.g. http://localhost:5000. Empty = same origin. */
  apiBaseUrl: (import.meta.env.VITE_API_BASE_URL ?? '') as string,
};
