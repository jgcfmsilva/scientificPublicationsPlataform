import type { ProcessFilters, PublicationProcess } from "@/types/process";
import { useApi } from "@/composables/useApi";

export const processesService = {
  async getMyProcesses(filters: ProcessFilters = {}) {
    const api = useApi();
    const params: Record<string, string | number> = {};

    if (filters.status && filters.status !== "ALL") {
      params.status = String(filters.status);
    }
    if (filters.publicationId) {
      params.publicationId = String(filters.publicationId);
    }
    if (filters.createdBy) {
      params.createdBy = filters.createdBy;
    }
    if (filters.resolvedBy) {
      params.resolvedBy = filters.resolvedBy;
    }
    if (filters.sort) {
      params.sort = filters.sort;
    }
    if (filters.order) {
      params.order = filters.order;
    }

    const { data } = await api.get<PublicationProcess[]>("/processes", { params });
    return data;
  },
  async getProcessById(id: number) {
    const api = useApi();
    const { data } = await api.get<PublicationProcess>(`/processes/${id}`);
    return data;
  },
};
