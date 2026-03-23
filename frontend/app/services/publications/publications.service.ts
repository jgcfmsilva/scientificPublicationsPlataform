import type {
  Publication,
  PublicationFilters,
  PublicationTextPayload,
  PublicationUpdatePayload,
  PublicationUploadPayload,
} from "@/types/publication";
import type { PublicationProcess } from "@/types/process";
import type { ApiMessage } from "@/types/common";
import { useApi } from "@/composables/useApi";

export const publicationsService = {
  async listPublications(filters: PublicationFilters = {}) {
    const api = useApi();
    const { data } = await api.get<Publication[]>("/publications", { params: filters });
    return data;
  },
  async list(filters: PublicationFilters = {}) {
    return publicationsService.listPublications(filters);
  },
  async getPublication(id: number) {
    const api = useApi();
    const { data } = await api.get<Publication>(`/publications/${id}`);
    return data;
  },
  async downloadPublicationFile(id: number) {
    const api = useApi();
    const response = await api.get<Blob>(`/publications/${id}/file`, {
      headers: {
        Accept: "application/pdf, application/octet-stream, */*",
      },
      responseType: "blob",
    });
    return {
      blob: response.data,
      contentType: response.headers["content-type"],
      contentDisposition: response.headers["content-disposition"],
    };
  },
  async get(id: number) {
    return publicationsService.getPublication(id);
  },
  async createPublicationByUpload(payload: PublicationUploadPayload | FormData) {
    const api = useApi();
    const formData =
      payload instanceof FormData
        ? payload
        : (() => {
            const data = new FormData();
            data.append("title", payload.title);
            data.append("scientificArea", payload.scientificArea);
            data.append("file", payload.file);
            return data;
          })();
    const { data } = await api.post<Publication>("/publications/upload", formData);
    return data;
  },
  async upload(payload: PublicationUploadPayload) {
    return publicationsService.createPublicationByUpload(payload);
  },
  async createPublicationByText(payload: PublicationTextPayload) {
    const api = useApi();
    const { data } = await api.post<Publication>("/publications/text", {
      title: payload.title,
      content: payload.content,
      scientific_area: payload.scientificArea,
    });
    return data;
  },
  async createFromText(payload: PublicationTextPayload) {
    return publicationsService.createPublicationByText(payload);
  },
  async updatePublication(id: number, payload: PublicationUpdatePayload) {
    const api = useApi();
    const { data } = await api.put<Publication>(`/publications/${id}`, payload);
    return data;
  },
  async updatePublicationWithFile(id: number, payload: PublicationUpdatePayload, file: File) {
    const api = useApi();
    const formData = new FormData();
    if (payload.title) formData.append("title", payload.title);
    if (payload.abstractText !== undefined) formData.append("abstractText", payload.abstractText);
    if (payload.contentText !== undefined) formData.append("contentText", payload.contentText);
    if (payload.scientificArea !== undefined) {
      formData.append("scientificArea", payload.scientificArea || "");
    }
    if (payload.tags && payload.tags.length) {
      formData.append("tags", JSON.stringify(payload.tags));
    }
    if (payload.visible !== undefined) formData.append("visible", String(payload.visible));
    if (payload.showComments !== undefined) formData.append("showComments", String(payload.showComments));
    if (payload.showTags !== undefined) formData.append("showTags", String(payload.showTags));
    if (payload.archived !== undefined) formData.append("archived", String(payload.archived));
    if (payload.status) formData.append("status", payload.status);
    if (payload.submit !== undefined) formData.append("submit", String(payload.submit));
    formData.append("file", file);

    const { data } = await api.put<Publication>(`/publications/${id}/file`, formData);
    return data;
  },
  async update(id: number, payload: PublicationUpdatePayload) {
    return publicationsService.updatePublication(id, payload);
  },
  async resolveProcess(id: number, payload: { status: "approved" | "rejected", reason?: string; comments?: string }) {
    const api = useApi();
    const { data } = await api.put<ApiMessage>(`/processes/${id}/resolve`, {
      status: payload.status,
      ...payload.reason ? { reason: payload.reason } : {},
      ...payload.comments ? { comments: payload.comments } : {},
    });
    return data;
  },
  async approve(id: number) {
    return publicationsService.resolveProcess(id, {
      status: "approved",
    });
  },
  async reject(id: number, options: { reason?: string; comments?: string }) {
    return publicationsService.resolveProcess(id, {
      status: "rejected",
      reason: options.reason,
      comments: options.comments,
    });
  },
  async getPublicationProcesses(id: number) {
    const api = useApi();
    const { data } = await api.get<PublicationProcess[]>(`/publications/${id}/processes`);
    return data;
  },
  async remove(id: number) {
    const api = useApi();
    const { data } = await api.delete<ApiMessage>(`/publications/${id}`);
    return data;
  },
};
