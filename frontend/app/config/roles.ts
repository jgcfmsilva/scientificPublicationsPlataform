import { Role } from "@/enums/Role";

export type RoleInput = Role | string | { value?: Role | string } | null | undefined;

const ROLE_ORDER: Role[] = [Role.COLABORADOR, Role.RESPONSAVEL, Role.ADMINISTRADOR];

const ROLE_LEVEL = ROLE_ORDER.reduce((acc, role, index) => {
  acc[role] = index;
  return acc;
}, {} as Record<Role, number>);

const ROLE_ALIASES: Record<string, Role> = {
  COLABORADOR: Role.COLABORADOR,
  RESPONSAVEL: Role.RESPONSAVEL,
  ADMIN: Role.ADMINISTRADOR,
  ADMINISTRADOR: Role.ADMINISTRADOR,
};

export const ROLE_LABELS: Record<Role, string> = {
  [Role.COLABORADOR]: "Colaborador",
  [Role.RESPONSAVEL]: "Responsavel",
  [Role.ADMINISTRADOR]: "Administrador",
};

export const normalizeRole = (role: RoleInput): Role | null => {
  if (!role) return null;
  if (typeof role === "object" && "value" in role) {
    return normalizeRole(role.value);
  }
  const value = String(role).toUpperCase();
  return ROLE_ALIASES[value] ?? null;
};

export const roleLevel = (role: Role): number => ROLE_LEVEL[role] ?? -1;

export const rolesAtLeast = (minimum: Role): Role[] => {
  const minLevel = roleLevel(minimum);
  return ROLE_ORDER.filter((role) => roleLevel(role) >= minLevel);
};

export const isRoleAtLeast = (role: RoleInput, minimum: Role): boolean => {
  const resolved = normalizeRole(role);
  if (!resolved) return false;
  return roleLevel(resolved) >= roleLevel(minimum);
};

export const getRoleLabel = (role: RoleInput): string => {
  const resolved = normalizeRole(role);
  return resolved ? ROLE_LABELS[resolved] : "Sem role";
};
