import type { ScientificAreaOption } from "@/types/scientific-area";
import { useApi } from "@/composables/useApi";

export const scientificAreasService = {
  async list() {
    const api = useApi();
    const { data } = await api.get<ScientificAreaOption[] | string[]>("/scientific-areas");

    if (!Array.isArray(data)) return [];
    if (!data.length) return [];
    if (typeof data[0] === "string") {
      return (data as string[]).map((value) => ({ value, label: value }));
    }

    return (data as ScientificAreaOption[]).map((area) => ({
      value: area.value ?? area.label,
      label: area.label ?? area.value,
    }));
  },
};
