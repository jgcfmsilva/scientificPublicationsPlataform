import { defineStore } from "pinia";
import type { Tag, TagPayload, TagVisibilityPayload } from "@/types/tag";
import { tagsService } from "@/services/tags/tags.service";
import { useAuthStore } from "@/stores/auth";

export const useTagsStore = defineStore("tags", () => {
  const items = ref<Tag[]>([]);
  const loading = ref(false);

  const fetchTags = async () => {
    loading.value = true;
    try {
      items.value = await tagsService.list();
    } finally {
      loading.value = false;
    }
  };

  const searchTags = async (query: string) => {
    loading.value = true;
    try {
      items.value = await tagsService.search(query);
    } finally {
      loading.value = false;
    }
  };

  const createTag = async (payload: TagPayload) => {
    const created = await tagsService.create(payload);
    items.value = [created, ...items.value];
    return created;
  };

  const updateTag = async (id: number, payload: TagVisibilityPayload) => {
    const updated = await tagsService.updateVisibility(id, payload);
    items.value = items.value.map((item) => (item.id === id ? updated : item));
    return updated;
  };

  const removeTag = async (id: number) => {
    await tagsService.remove(id);
    items.value = items.value.filter((item) => item.id !== id);
  };

  const subscribe = async (id: number, refresh = true) => {
    await tagsService.subscribe(id);
    if (refresh) {
      await fetchTags();
    }
  };

  const unsubscribe = async (id: number, refresh = true) => {
    await tagsService.unsubscribe(id);
    if (refresh) {
      await fetchTags();
    }
  };

  const isSubscribed = (tag: Tag) => {
    const authStore = useAuthStore();
    const email = authStore.user?.email;
    if (!email || !tag.subscribers) return false;
    return tag.subscribers.includes(email);
  };

  return {
    items,
    loading,
    fetchTags,
    searchTags,
    createTag,
    updateTag,
    removeTag,
    subscribe,
    unsubscribe,
    isSubscribed,
  };
});
