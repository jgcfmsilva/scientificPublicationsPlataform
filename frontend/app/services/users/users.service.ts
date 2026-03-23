import type { CreateUser, User, UserUpdatePayload } from "@/types/user";
import type { Tag } from "@/types/tag";
import type { ApiMessage } from "@/types/common";
import { useApi } from "@/composables/useApi";

export const usersService = {
  async list() {
    const api = useApi();
    const { data } = await api.get<User[]>("/users");
    return data;
  },
  async get(username: string) {
    const api = useApi();
    const { data } = await api.get<User>(`/users/${username}`);
    return data;
  },
  async create(payload: CreateUser) {
    const api = useApi();
    const { data } = await api.post<User>("/users", payload);
    return data;
  },
  async update(username: string, payload: UserUpdatePayload) {
    const api = useApi();
    const { data } = await api.patch<User>(`/users/${username}`, payload);
    return data;
  },
  async updateMe(payload: UserUpdatePayload) {
    const api = useApi();
    const { data } = await api.put<User>("/users/me", payload);
    return data;
  },
  async changePassword(currentPassword: string, newPassword: string) {
    const api = useApi();
    const { data } = await api.put<ApiMessage>("/users/me/password", {
      currentPassword,
      newPassword,
    });
    return data;
  },
  async uploadMyAvatar(file: File) {
    const api = useApi();
    const formData = new FormData();
    formData.append("file", file);
    const { data } = await api.put<User>("/users/me/avatar", formData);
    return data;
  },
  async uploadAvatar(username: string, file: File) {
    const api = useApi();
    const formData = new FormData();
    formData.append("file", file);
    const { data } = await api.put<User>(`/users/${username}/avatar`, formData);
    return data;
  },
  async remove(username: string) {
    const api = useApi();
    const { data } = await api.delete<ApiMessage>(`/users/${username}`);
    return data;
  },
  async getMyTags() {
    const api = useApi();
    const { data } = await api.get<Tag[]>("/users/me/tags");
    return data;
  },
};
