export type Comment = {
  id: number;
  author?: string;
  authorName?: string;
  authorUsername?: string;
  content: string;
  createdAt: string;
  visible: boolean;
};

export type CommentCreatePayload = {
  content: string;
};
