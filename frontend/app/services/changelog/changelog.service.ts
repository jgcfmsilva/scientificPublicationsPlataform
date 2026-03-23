import { useApi } from "@/composables/useApi";
import type { ChangeLogEntry } from "@/types/process";

export const changeLogService = {
  async listByPublication(publicationId: number): Promise<ChangeLogEntry[]> {
    const api = useApi();
    const response = await api.get<ChangeLogEntry[]>(`/changelog/publication/${publicationId}`);
    return response.data;
  },
};
