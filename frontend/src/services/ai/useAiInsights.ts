import { useCallback, useEffect, useRef, useState } from 'react';
import type { AiProvider, InsightContext, ProjectInsights } from './types';

/** Loads insights and reloads when the context changes (for example after a test run is recorded). */
export function useAiInsights(provider: AiProvider, ctx: InsightContext) {
  const [data, setData] = useState<ProjectInsights | null>(null);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);
  const abort = useRef<AbortController | null>(null);

  const refresh = useCallback(() => {
    abort.current?.abort();
    const ac = (abort.current = new AbortController());
    setLoading(true);
    provider.getInsights(ctx, { signal: ac.signal })
      .then(r => { if (!ac.signal.aborted) { setData(r); setError(''); } })
      .catch(e => { if (!ac.signal.aborted) setError(e.message || 'Insights are unavailable'); })
      .finally(() => { if (!ac.signal.aborted) setLoading(false); });
  }, [provider, ctx]);

  useEffect(() => { refresh(); return () => abort.current?.abort(); }, [refresh]);
  return { data, error, loading, refresh };
}
