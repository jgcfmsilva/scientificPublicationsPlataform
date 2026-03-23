import type {
  LoginRequest,
  RegisterRequest,
  TokenResponse,
  ForgotPasswordRequest,
  ResetPasswordRequest,
  ResetPasswordTokenValidationRequest,
} from "@/types/auth";
import type { ApiMessage } from "@/types/common";
import { useApi } from "@/composables/useApi";
import type { User } from "~/types";

export const authService = {
  async login(payload: LoginRequest) {
    const api = useApi();
    const { data } = await api.post<TokenResponse>("/auth/login", payload);
    return data;
  },
  async register(payload: RegisterRequest) {
    const api = useApi();
    const { data } = await api.post<ApiMessage>("/auth/register", payload);
    return data;
  },
  async refresh(refreshToken: string) {
    const api = useApi();
    const config = useRuntimeConfig();
    const endpoint = config.public.authRefreshEndpoint;
    if (!endpoint) {
      throw new Error("Refresh endpoint not configured.");
    }
    const { data } = await api.post<TokenResponse>(endpoint, { refreshToken });
    return data;
  },
  async validate(token: string) {
    const api = useApi();
    const { data } = await api.get<User>("/auth/validate", {
      headers: { Authorization: `Bearer ${token}` },
    });
    return data;
  },
  async forgotPassword(payload: ForgotPasswordRequest) {
    const api = useApi();
    const { data } = await api.post<ApiMessage>("/auth/forgot-password", payload);
    return data;
  },
  async resetPassword(payload: ResetPasswordRequest) {
    const api = useApi();
    const { data } = await api.post<ApiMessage>("/auth/reset-password", payload);
    return data;
  },
  async validateResetToken(payload: ResetPasswordTokenValidationRequest) {
    const api = useApi();
    const { data } = await api.post<ApiMessage>("/auth/reset-password/validate", payload);
    return data;
  },
};
