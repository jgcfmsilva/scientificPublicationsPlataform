import type { Comment, CommentCreatePayload } from "@/types/comment";
import { useApi } from "@/composables/useApi";

export type CommentUpdatePayload = {
  content: string;
};

export const commentsService = {
  supported: true,
  async list(publicationId: number) {
    const api = useApi();
    const { data } = await api.get<Comment[]>(`/publications/${publicationId}/comments`);
    return data;
  },
  async create(publicationId: number, payload: CommentCreatePayload) {
    const api = useApi();
    const { data } = await api.post(`/publications/${publicationId}/comments`, payload);
    return data;
  },
  async update(publicationId: number, commentId: number, payload: CommentUpdatePayload) {
    const api = useApi();
    const { data } = await api.put<Comment>(
      `/publications/${publicationId}/comments/${commentId}`,
      payload
    );
    return data;
  },
  async toggleVisibility(publicationId: number, commentId: number, visible: boolean) {
    const api = useApi();
    const { data } = await api.put<Comment>(
      `/publications/${publicationId}/comments/${commentId}/visibility`,
      { visible }
    );
    return data;
  },
  async remove(publicationId: number, commentId: number) {
    const api = useApi();
    await api.delete(`/publications/${publicationId}/comments/${commentId}`);
  },
};
