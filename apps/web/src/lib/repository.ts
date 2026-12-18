import type { Project, Worker } from './models';

/** Provider boundary: a future cloud implementation can replace the demo provider. */
export interface DashboardRepository {
  projects(): Promise<readonly Project[]>;
  workers(): Promise<readonly Worker[]>;
}
export interface AuthProvider { currentUser(): Promise<{ name: string } | null> }
