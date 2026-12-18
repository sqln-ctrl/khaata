/** Money is represented in PKR minor units, matching Android's Long fields. */
export interface Project { id: number; name: string; location: string; clientName: string; clientContact: string; budgetMinor: number | null; contractMinor: number | null; startDate: string; endDate: string; description: string; notes: string; status: string; progressPercent: number; currentStage: string }
export interface Worker { id: number; name: string; phone: string; trade: string; dailyRateMinor: number; archived: boolean }
export interface WorkerAssignment { id: number; workerId: number; projectId: number; startedAt: number; endedAt: number | null }
export interface FinanceTransaction { id: number; projectId: number; kind: string; amountMinor: number; date: string; category: string; reference: string; notes: string }
