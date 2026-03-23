export type HistoryEvent = {
  id: number;
  username: string;
  avatarUrl?: string | null;
  action: string;
  entity: string;
  entityId?: string;
  createdAt: string;
  metadata?: Record<string, string | number | boolean>;
};
