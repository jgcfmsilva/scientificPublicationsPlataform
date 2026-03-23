import { defineStore } from "pinia";
import type { CreateUser, User, UserUpdatePayload } from "@/types/user";
import { usersService } from "@/services/users/users.service";
import { useAuthStore } from "@/stores/auth";

export const useUsersStore = defineStore("users", () => {
  const items = ref<User[]>([]);
  const selected = ref<User | null>(null);
  const loading = ref(false);

  const resolveUser = async (username: string) => {
    const cached = items.value.find((item) => item.username === username) || selected.value;
    if (cached) return cached;
    try {
      return await usersService.get(username);
    } catch {
      return null;
    }
  };

  const fetchUsers = async () => {
    loading.value = true;
    try {
      items.value = await usersService.list();
    } finally {
      loading.value = false;
    }
  };

  const fetchUser = async (username: string) => {
    loading.value = true;
    try {
      const data = await usersService.get(username);
      selected.value = data;
      return data;
    } finally {
      loading.value = false;
    }
  };

  const syncAuthUser = (updated: User) => {
    const auth = useAuthStore();
    if (auth.user?.username === updated.username) {
      auth.setUser(updated);
    }
  };

  const createUser = async (payload: CreateUser) => {
    const created = await usersService.create(payload);
    items.value = [created, ...items.value];
    return created;
  };

  const updateUser = async (username: string, payload: UserUpdatePayload) => {
    const base = await resolveUser(username);
    if (!base) {
      throw new Error("User data not available for update.");
    }
    const updated = await usersService.update(username, {
      name: payload.name ?? base.name,
      email: payload.email ?? base.email,
      avatarUrl: payload.avatarUrl ?? base.avatarUrl ?? null,
      role: payload.role ?? base.role,
      active: payload.active ?? base.active,
      password: payload.password,
    });
    items.value = items.value.map((item) =>
      item.username === username ? updated : item
    );
    if (selected.value?.username === username) {
      selected.value = updated;
    }
    syncAuthUser(updated);
    return updated;
  };

  const uploadAvatar = async (username: string, file: File) => {
    const updated = await usersService.uploadAvatar(username, file);
    items.value = items.value.map((item) =>
      item.username === username ? updated : item
    );
    if (selected.value?.username === username) {
      selected.value = updated;
    }
    syncAuthUser(updated);
    return updated;
  };

  const removeUser = async (username: string) => {
    await usersService.remove(username);
    items.value = items.value.filter((item) => item.username !== username);
    if (selected.value?.username === username) {
      selected.value = null;
    }
  };

  return {
    items,
    selected,
    loading,
    fetchUsers,
    fetchUser,
    createUser,
    updateUser,
    uploadAvatar,
    removeUser,
  };
});
