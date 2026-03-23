export type Tag = {
  id: number;
  name: string;
  visible: boolean;
  description?: string;
  createdAt?: string;
  updatedAt?: string;
  deletedAt?: string | null;
  subscribers?: string[];
};

export type TagPayload = {
  name: string;
  description?: string;
};

export type TagVisibilityPayload = {
  visible: boolean;
};
