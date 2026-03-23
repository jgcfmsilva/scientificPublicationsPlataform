import type { ApiMessage } from "@/types/common";
import { useApi } from "@/composables/useApi";

export const aiService = {
  async summarizePublication(id: number): Promise<ApiMessage> {
    const api = useApi();
    const { data } = await api.post<ApiMessage>(`/ai/summarize/${id}`);
    return data;
  },
  async summarizeText(text: string, prompt: string): Promise<ApiMessage> {
    const api = useApi();
    const { data } = await api.post<ApiMessage>("/ai/summarize/text", { text, prompt });
    return data;
  },
  async analyzePublication(id: number): Promise<ApiMessage> {
    const api = useApi();
    const { data } = await api.post<ApiMessage>(`/ai/analyze/${id}`);
    return data;
  },
};
