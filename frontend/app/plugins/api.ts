import axios, { type AxiosError, type AxiosInstance } from "axios";
import { useAuthStore, useUiStore } from "@/stores";
import { ROUTE_LINKS } from "@/router";
import { getApiErrorMessage } from "@/utils/api-error";

let sessionExpiredHandled = false;

export default defineNuxtPlugin(() => {
  const config = useRuntimeConfig();

  const api: AxiosInstance = axios.create({
    baseURL: config.public.apiBase,
    timeout: Number(config.public.apiTimeout || 10000),
    headers: {
      Accept: "application/json",
    },
  });

  api.interceptors.request.use((request) => {
    const authStore = useAuthStore();

    const token = authStore.token;
    if (token) {
      request.headers.Authorization = `Bearer ${token}`;
    }
    if (sessionExpiredHandled && token) {
      sessionExpiredHandled = false;
    }
    return request;
  });

  api.interceptors.response.use(
    (response) => {
      return response;
    },
    async (error: AxiosError) => {
      const status = error.response?.status;
      const message = getApiErrorMessage(error);
      const requestUrl = error.config?.url || "";

      const AUTH_ENDPOINTS = [
        "/auth/login",
        "/auth/register",
        "/auth/forgot-password",
        "/auth/reset-password",
        "/auth/reset-password/validate",
        "/auth/validate",
      ];
      const isAuthRequest = AUTH_ENDPOINTS.some((endpoint) => requestUrl.includes(endpoint));

      if (process.client) {
        const ui = useUiStore();
        const authStore = useAuthStore();

        // Remover lógica de refresh token - não implementada no store
        // Se receber 401, fazer logout diretamente
        if (status === 401 && !isAuthRequest) {
          if (sessionExpiredHandled) {
            return Promise.reject(error);
          }
          sessionExpiredHandled = true;
          authStore.logout();
          ui.pushToast({ title: "Sessão terminada", message, tone: "error" });
          navigateTo(ROUTE_LINKS.login);
        } else if (status === 403) {
          ui.pushToast({ title: "Acesso negado", message, tone: "error" });
        } else if (status && status >= 500) {
          ui.pushToast({ title: "Erro no servidor", message, tone: "error" });
        } else if (status && status >= 400 && !isAuthRequest) {
          ui.pushToast({ title: "Não foi possível concluir", message, tone: "error" });
        }
      }

      return Promise.reject(error);
    }
  );

  return {
    provide: {
      api,
    },
  };
});
