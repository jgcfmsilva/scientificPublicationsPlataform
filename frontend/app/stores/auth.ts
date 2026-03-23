import { defineStore } from "pinia";
import type { User } from "@/types";
import { authService, usersService } from "@/services";
import { setToken as saveToken, clearToken } from "@/utils/token";
import { isRoleAtLeast } from "@/config/roles";
import { Role } from "@/enums/Role";
import type { UserUpdatePayload } from "@/types/user";

interface AuthState {
  user: User | null;
  token: string | null;
  isInitializing: boolean;
  loading: boolean;
}

export const useAuthStore = defineStore("auth", {
  state: (): AuthState => ({
    user: null,
    token: null,
    isInitializing: true,
    loading: false,
  }),

  getters: {
    isAuthenticated: (state) => !!state.token && !!state.user,
    isAdmin: (state) => isRoleAtLeast(state.user?.role, Role.ADMINISTRADOR),
    role: (state) => state.user?.role || null,
  },

  actions: {
    setUser(user: User | null) {
      this.user = user;
    },

    setToken(token: string | null) {
      this.token = token;
      if (process.client && token) {
        saveToken(token);
      }
    },

    async login(email: string, password: string) {
      this.loading = true;
      try {
        const config = useRuntimeConfig();
        const data = await $fetch(`${config.public.apiBase}/auth/login`, {
          method: "POST",
          body: { username: email, password },
        });

        const token = (data as any).token;
        if (!token) throw new Error("Token em falta");

        this.setToken(token);

        try {
          await this.validateSession();
        } catch (error) {
          console.error("Erro ao obter dados do utilizador após login:", error);
        }
        return { success: true, user: this.user };
      } catch (error: any) {
        const apiMessage =
          error?.data?.message ||
          error?.data?.error ||
          error?.response?._data?.message ||
          error?.message ||
          "Credenciais inválidas.";
        const status =
          error?.statusCode ||
          error?.response?.status ||
          error?.status;

        const err = new Error(apiMessage);
        (err as any).status = status;
        throw err;
      } finally {
        this.loading = false;
        this.isInitializing = false;
      }
    },

    logout() {
      this.user = null;
      this.token = null;
      this.loading = false;
      this.isInitializing = false;

      if (process.client) {
        clearToken();
      }
    },

    async validateSession() {
      try {
        if (!this.token) return;
        const hasAvatar = !!(this.user?.avatarUrl && this.user.avatarUrl.trim());
        if (this.user && hasAvatar) return;

        const user = await authService.validate(this.token);
        if (user) this.setUser(user);
      } catch (error) {
        console.error("Erro ao obter perfil do utilizador:", error);
        this.logout();
      } finally {
        this.isInitializing = false;
        this.loading = false;
      }
    },

    async fetchProfile() {
      if (!this.token) return null;
      try {
        const user = await authService.validate(this.token);
        if (user) this.setUser(user);
        return user;
      } catch (error) {
        console.error("Erro ao obter perfil do utilizador:", error);
        this.logout();
        throw error;
      }
    },

    async updateProfile(payload: UserUpdatePayload) {
      if (!this.token) {
        throw new Error("Sessao invalida");
      }
      const user = await usersService.updateMe(payload);
      if (user) this.setUser(user);
      return user;
    },

    async uploadAvatar(file: File) {
      if (!this.token) {
        throw new Error("Sessao invalida");
      }
      const user = await usersService.uploadMyAvatar(file);
      if (user) this.setUser(user);
      return user;
    },

    async changePassword(currentPassword: string, newPassword: string) {
      if (!this.token) {
        throw new Error("Sessao invalida");
      }
      return usersService.changePassword(currentPassword, newPassword);
    },
  },

  persist: {
    pick: ["user", "token"],
  },
});
