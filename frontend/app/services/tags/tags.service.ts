import type { Tag, TagPayload, TagVisibilityPayload } from "@/types/tag";
import type { ApiMessage } from "@/types/common";
import { useApi } from "@/composables/useApi";

export const tagsService = {
  async list() {
    const api = useApi();
    const { data } = await api.get<Tag[]>("/tags");
    return data;
  },
  async search(query: string) {
    const api = useApi();
    const { data } = await api.get<Tag[]>("/tags/search", { params: { q: query } });
    return data;
  },
  async create(payload: TagPayload) {
    const api = useApi();
    const { data } = await api.post<Tag>("/tags", payload);
    return data;
  },
  async updateVisibility(id: number, payload: TagVisibilityPayload) {
    const api = useApi();
    const { data } = await api.put<Tag>(`/tags/${id}/visibility`, payload);
    return data;
  },
  async remove(id: number) {
    const api = useApi();
    const { data } = await api.delete<ApiMessage>(`/tags/${id}`);
    return data;
  },
  async addToPublication(publicationId: number, tags: string[]) {
    const api = useApi();
    const { data } = await api.post<ApiMessage>(`/tags/publications/${publicationId}`, tags);
    return data;
  },
  async removeFromPublication(tagId: number, publicationId: number) {
    const api = useApi();
    const { data } = await api.delete<ApiMessage>(`/tags/${tagId}/publications/${publicationId}`);
    return data;
  },
  async subscribe(tagId: number) {
    const api = useApi();
    const { data } = await api.post<ApiMessage>(`/tags/${tagId}/subscribe`);
    return data;
  },
  async unsubscribe(tagId: number) {
    const api = useApi();
    const { data } = await api.delete<ApiMessage>(`/tags/${tagId}/unsubscribe`);
    return data;
  },
};
