import type { EntityRef } from './types';

/** Maps an entity reference to its detail page. */
export const entityPath = (e: Pick<EntityRef, 'type' | 'id'>) =>
  ({ requirement: `/r/${e.id}`, testcase: `/t/${e.id}`, epic: `/e/${e.id}`, sprint: `/s/${e.id}` })[e.type];
