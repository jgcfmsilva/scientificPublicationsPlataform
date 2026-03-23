import { rolesAtLeast } from "@/config/roles";
import { Role } from "@/enums/Role";

type RoleList = readonly Role[];

export type AccessConfig =
  | { type: "public" }
  | { type: "authenticated" }
  | { type: "roles"; roles: RoleList };

export const ACCESS = {
  PUBLIC: { type: "public" } as const,
  AUTHENTICATED: { type: "authenticated" } as const,
  ONLY_COLABORADOR: { type: "roles", roles: [Role.COLABORADOR] } as const,
  COLABORADOR_OR_ABOVE: { type: "roles", roles: rolesAtLeast(Role.COLABORADOR) } as const,
  RESPONSAVEL_OR_ABOVE: { type: "roles", roles: rolesAtLeast(Role.RESPONSAVEL) } as const,
  ADMIN_ONLY: { type: "roles", roles: rolesAtLeast(Role.ADMINISTRADOR) } as const,
  NON_ADMIN: { type: "roles", roles: [Role.COLABORADOR, Role.RESPONSAVEL] } as const,
};
