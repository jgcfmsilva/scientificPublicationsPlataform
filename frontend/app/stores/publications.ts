import { defineStore } from "pinia";
import type {
  Publication,
  PublicationFilters,
  PublicationTextPayload,
  PublicationUpdatePayload,
  PublicationUploadPayload,
} from "@/types/publication";
import { publicationsService } from "@/services/publications/publications.service";
import { ratingsService } from "@/services/publications/ratings.service";

export const usePublicationsStore = defineStore("publications", () => {
  const items = ref<Publication[]>([]);
  const selected = ref<Publication | null>(null);
  const loading = ref(false);
  const filters = ref<PublicationFilters>({});

  const fetchPublications = async (payload?: PublicationFilters) => {
    loading.value = true;
    try {
      const data = await publicationsService.list(payload || filters.value);
      items.value = data;
    } finally {
      loading.value = false;
    }
  };

  const fetchPublication = async (id: number) => {
    loading.value = true;
    try {
      const data = await publicationsService.get(id);
      selected.value = data;
      return data;
    } finally {
      loading.value = false;
    }
  };

  const uploadPublication = async (payload: PublicationUploadPayload) => {
    const created = await publicationsService.upload(payload);
    items.value = [created, ...items.value];
    return created;
  };

  const createFromText = async (payload: PublicationTextPayload) => {
    const created = await publicationsService.createFromText(payload);
    items.value = [created, ...items.value];
    return created;
  };

  const updatePublication = async (id: number, payload: PublicationUpdatePayload) => {
    const updated = await publicationsService.update(id, payload);
    items.value = items.value.map((item) => (item.id === id ? updated : item));
    if (selected.value?.id === id) {
      selected.value = updated;
    }
    return updated;
  };

  const approvePublication = async (id: number) => {
    await publicationsService.approve(id);
    await fetchPublication(id);
  };

  const rejectPublication = async (id: number) => {
    await publicationsService.reject(id);
    await fetchPublication(id);
  };

  const removePublication = async (id: number) => {
    await publicationsService.remove(id);
    items.value = items.value.filter((item) => item.id !== id);
    if (selected.value?.id === id) {
      selected.value = null;
    }
  };

  const ratePublication = async (id: number, value: number) => {
    await ratingsService.rate(id, value);
    await fetchPublication(id);
  };

  return {
    items,
    selected,
    loading,
    filters,
    fetchPublications,
    fetchPublication,
    uploadPublication,
    createFromText,
    updatePublication,
    approvePublication,
    rejectPublication,
    removePublication,
    ratePublication,
  };
});
