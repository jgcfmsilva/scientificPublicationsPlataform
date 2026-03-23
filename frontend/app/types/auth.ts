import { Role } from "@/enums/Role";

export type LoginRequest = {
  username: string;
  password: string;
};

export type RegisterRequest = {
  username: string;
  name: string;
  email: string;
  password: string;
};

export type TokenResponse = {
  token: string;
  refreshToken?: string;
  role: Role | string | { value: Role | string };
  username: string;
};

export type ForgotPasswordRequest = {
  email: string;
};

export type ResetPasswordRequest = {
  token: string;
  newPassword: string;
};

export type ResetPasswordTokenValidationRequest = {
  token: string;
};
