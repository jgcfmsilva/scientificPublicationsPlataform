import type { Comment } from "./comment";

export type PublicationStatus =
  | "archived"
  | "pending_author"
  | "pending_approval"
  | "active"
  | "rejected";

export type Publication = {
  id: number;
  title: string;
  author?: string;
  abstractText?: string;
  contentText?: string;
  filePath?: string;
  fileType?: string;
  visible: boolean;
  showComments: boolean;
  showTags: boolean;
  createdAt: string;
  updatedAt?: string;
  createdBy?: string;
  tags?: string[];
  comments?: Comment[];
  commentCount?: number;
  averageRating?: number;
  ratingCount?: number;
  status?: PublicationStatus;
  deletedAt?: string | null;
  scientificArea?: string;
};

export type PublicationFilters = {
  title?: string;
  author?: string;
  tag?: string;
  scientificArea?: string;
  status?: PublicationStatus | "ALL";
  startDate?: string;
  endDate?: string;
  filterBy?: "rating_average" | "comment_number" | "rating_number";
  min?: number;
  max?: number;
  orderBy?: "comment_number" | "rating_average" | "rating_number";
  orderDir?: "asc" | "desc" | "ASC" | "DESC";
};

export type PublicationUpdatePayload = {
  title?: string;
  abstractText?: string;
  contentText?: string;
  scientificArea?: string;
  tags?: string[];
  visible?: boolean;
  showComments?: boolean;
  showTags?: boolean;
  archived?: boolean;
  status?: PublicationStatus;
  submit?: boolean;
};

export type PublicationTextPayload = {
  title: string;
  content: string;
  scientificArea: string;
};

export type PublicationUploadPayload = {
  title: string;
  scientificArea: string;
  file: File;
};
