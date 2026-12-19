import { config } from '../../config';
import type { AiProvider } from './types';
import { HttpAiProvider } from './httpProvider';
import { RuleBasedProvider } from './ruleBasedProvider';

/** The single place that decides which provider the app uses. */
export function createAiProvider(): AiProvider {
  return config.aiProvider === 'http' ? new HttpAiProvider(config.apiBaseUrl) : new RuleBasedProvider();
}
export const aiProvider = createAiProvider();
export * from './types';
