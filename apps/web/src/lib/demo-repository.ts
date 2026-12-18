import type { DashboardRepository } from './repository';

/** Deliberately empty: the foundation does not pretend to contain real project data. */
export const demoRepository: DashboardRepository = {
  async projects() { return []; },
  async workers() { return []; },
};
