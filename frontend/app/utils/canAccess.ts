import type { AccessConfig } from "@/config/route-access";
import type { RoleInput } from "@/config/roles";
import { normalizeRole } from "@/config/roles";

export const canAccessRoute = (
  role: RoleInput,
  access: AccessConfig,
  isAuthenticated = true
): boolean => {
  if (access.type === "public") return true;
  if (!isAuthenticated) return false;
  if (access.type === "authenticated") return true;
  const resolved = normalizeRole(role);
  if (!resolved) return false;
  return access.roles.includes(resolved);
};
