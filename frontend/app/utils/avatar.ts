export const DEFAULT_AVATAR_URL = "/avatar-default.svg";

export const getAvatarUrl = (avatarUrl?: string | null): string =>
  avatarUrl && avatarUrl.trim() ? avatarUrl : DEFAULT_AVATAR_URL;
