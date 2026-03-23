import { Role } from "@/enums/Role";

export type User = {
  id?: number;
  username: string;
  name: string;
  email: string;
  avatarUrl?: string | null;
  createdAt?: string;
  mustChangePassword?: boolean;
  role: Role | string | { value: Role | string };
  active: boolean;
};

export type CreateUser = {
  username: string;
  name: string;
  email: string;
  password?: string;
  avatarUrl?: string | null;
  role: Role | string | { value: Role | string };
  active: boolean;
};

export type UserUpdatePayload = {
  name?: string;
  email?: string;
  password?: string;
  avatarUrl?: string | null;
  role?: Role | string | { value: Role | string };
  active?: boolean;
};
