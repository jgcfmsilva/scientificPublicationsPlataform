import { useApi } from "@/composables/useApi";

type RatingResponse = {
  id: number;
  value: number;
  username?: string | null;
  publicationId?: number | null;
};

export const ratingsService = {
  async rate(publicationId: number, value: number) {
    const api = useApi();
    const { data } = await api.post<RatingResponse>(
      `/publications/${publicationId}/ratings`,
      { value }
    );
    return data;
  },
  async getAverage(publicationId: number) {
    const api = useApi();
    const { data } = await api.get<{ average: number }>(
      `/publications/${publicationId}/ratings`
    );
    return data;
  },
  async getMy(publicationId: number) {
    const api = useApi();
    const response = await api.get<RatingResponse | { message?: string }>(
      `/publications/${publicationId}/ratings/me`,
      {
        validateStatus: (status) => status === 200 || status === 404,
      }
    );
    if (response.status === 404) {
      return null;
    }
    return response.data as RatingResponse;
  },
  async remove(publicationId: number) {
    const api = useApi();
    await api.delete(`/publications/${publicationId}/ratings/me`);
  },
};
