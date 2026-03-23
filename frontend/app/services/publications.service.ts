import type {
  Publication,
  PublicationFilters,
  PublicationTextPayload,
  PublicationUpdatePayload,
  PublicationUploadPayload,
} from "@/types/publication";
import type { PublicationProcess } from "@/types/process";
import { publicationsService } from "@/services/publications/publications.service";

export const listPublications = (filters: PublicationFilters = {}) =>
  publicationsService.listPublications(filters);

export const getPublication = (id: number): Promise<Publication> => publicationsService.getPublication(id);

export const createPublicationByUpload = (payload: PublicationUploadPayload | FormData) =>
  publicationsService.createPublicationByUpload(payload);

export const createPublicationByText = (payload: PublicationTextPayload) =>
  publicationsService.createPublicationByText(payload);

export const updatePublication = (id: number, payload: PublicationUpdatePayload) =>
  publicationsService.updatePublication(id, payload);

export const updatePublicationWithFile = (
  id: number,
  payload: PublicationUpdatePayload,
  file: File
) => publicationsService.updatePublicationWithFile(id, payload, file);

export const approvePublication = (id: number) => publicationsService.approvePublication(id);

export const rejectPublication = (id: number) => publicationsService.rejectPublication(id);

export const removePublication = (id: number) => publicationsService.remove(id);

export const getPublicationProcesses = (id: number): Promise<PublicationProcess[]> =>
  publicationsService.getPublicationProcesses(id);

export { publicationsService };
