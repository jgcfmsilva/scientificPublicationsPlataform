import type { HistoryEvent } from "@/types/history";
import { useApi } from "@/composables/useApi";

export type HistoryQuery = {
  action?: string;
  from?: string;
  to?: string;
  limit?: number;
  offset?: number;
  includeSelf?: boolean;
};

export const historyService = {
  supported: true,
  async listOwn(params?: HistoryQuery): Promise<HistoryEvent[]> {
    const api = useApi();
    const { data } = await api.get<HistoryEvent[]>("/users/me/activities", { params });
    return data;
  },
  async listAll(params?: HistoryQuery): Promise<HistoryEvent[]> {
    const api = useApi();
    const { data } = await api.get<HistoryEvent[]>("/users/activities", { params });
    return data;
  },
  async listByUser(username: string, params?: HistoryQuery): Promise<HistoryEvent[]> {
    const api = useApi();
    const { data } = await api.get<HistoryEvent[]>(`/users/${username}/activities`, { params });
    return data;
  },
};
