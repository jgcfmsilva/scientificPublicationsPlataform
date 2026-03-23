export type ProcessStatus = "PENDING" | "APPROVED" | "REJECTED" | "CORRECTED" | "CANCELLED" | string;

export type ChangeLogEntry = {
  id: number;
  publicationId?: number | null;
  changedByUsername?: string | null;
  changedByName?: string | null;
  fieldsJson?: string | null;
  description?: string | null;
  action?: string | null;
  changedAt?: string | null;
};

export type PublicationProcess = {
  id: number;
  publicationId?: number | null;
  publicationTitle?: string | null;
  createdBy?: string | null;
  createdAt?: string | null;
  status?: ProcessStatus | null;
  reason?: string | null;
  resolvedBy?: string | null;
  resolvedAt?: string | null;
  comments?: string | null;
  changeLog?: ChangeLogEntry | null;
};

export type ProcessFilters = {
  status?: ProcessStatus | "ALL";
  publicationId?: number | string;
  createdBy?: string;
  resolvedBy?: string;
  sort?: "createdAt" | "resolvedAt";
  order?: "asc" | "desc";
};
