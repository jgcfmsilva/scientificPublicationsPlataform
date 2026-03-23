import type { Capability } from "@/config/capabilities";
import { hasAllCapabilities, hasAnyCapability, hasCapability } from "@/config/capabilities";
import type { RoleInput } from "@/config/roles";

export const can = (role: RoleInput, capability: Capability): boolean => hasCapability(role, capability);

export const canAny = (role: RoleInput, capabilities: Capability[]): boolean =>
  hasAnyCapability(role, capabilities);

export const canAll = (role: RoleInput, capabilities: Capability[]): boolean =>
  hasAllCapabilities(role, capabilities);
