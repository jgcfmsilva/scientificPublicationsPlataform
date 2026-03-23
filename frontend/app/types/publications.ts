import type { PublicationFilters, PublicationStatus } from "./publication";

export type PublicationFiltersForm = {
  title: string;
  author: string;
  tag: string;
  scientificArea: string;
  status: PublicationStatus | "ALL" | "";
  startDate: string;
  endDate: string;
  filterBy: PublicationFilters["filterBy"] | "";
  min: string;
  max: string;
  orderBy: PublicationFilters["orderBy"] | "";
  orderDir: "ASC" | "DESC";
};

export * from "./publication";
