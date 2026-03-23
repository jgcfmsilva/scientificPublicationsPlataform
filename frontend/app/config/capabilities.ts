import type { RoleInput } from "@/config/roles";
import { normalizeRole } from "@/config/roles";
import { Role } from "@/enums/Role";

export const CAPABILITIES = {
  CAN_CREATE_PUBLICATIONS: "CAN_CREATE_PUBLICATIONS",
  CAN_EDIT_PUBLICATION_FIELDS: "CAN_EDIT_PUBLICATION_FIELDS",
  CAN_EDIT_ANY_PUBLICATION_FIELDS: "CAN_EDIT_ANY_PUBLICATION_FIELDS",
  CAN_MODERATE_PUBLICATIONS: "CAN_MODERATE_PUBLICATIONS",
  CAN_APPROVE_REJECT_PUBLICATIONS: "CAN_APPROVE_REJECT_PUBLICATIONS",
  CAN_VIEW_HIDDEN_PUBLICATIONS: "CAN_VIEW_HIDDEN_PUBLICATIONS",
} as const;

export type Capability = (typeof CAPABILITIES)[keyof typeof CAPABILITIES];

const ROLE_CAPABILITIES: Record<Role, Capability[]> = {
  [Role.COLABORADOR]: [
    CAPABILITIES.CAN_CREATE_PUBLICATIONS,
    CAPABILITIES.CAN_EDIT_PUBLICATION_FIELDS,
  ],
  [Role.RESPONSAVEL]: [
    CAPABILITIES.CAN_CREATE_PUBLICATIONS,
    CAPABILITIES.CAN_EDIT_PUBLICATION_FIELDS,
    CAPABILITIES.CAN_EDIT_ANY_PUBLICATION_FIELDS,
    CAPABILITIES.CAN_MODERATE_PUBLICATIONS,
    CAPABILITIES.CAN_APPROVE_REJECT_PUBLICATIONS,
    CAPABILITIES.CAN_VIEW_HIDDEN_PUBLICATIONS,
  ],
  [Role.ADMINISTRADOR]: [
    CAPABILITIES.CAN_CREATE_PUBLICATIONS,
    CAPABILITIES.CAN_EDIT_PUBLICATION_FIELDS,
    CAPABILITIES.CAN_EDIT_ANY_PUBLICATION_FIELDS,
    CAPABILITIES.CAN_MODERATE_PUBLICATIONS,
    CAPABILITIES.CAN_APPROVE_REJECT_PUBLICATIONS,
    CAPABILITIES.CAN_VIEW_HIDDEN_PUBLICATIONS,
  ],
};

export const getCapabilitiesForRole = (role: RoleInput): Capability[] => {
  const resolved = normalizeRole(role);
  if (!resolved) return [];
  return ROLE_CAPABILITIES[resolved] ?? [];
};

export const hasCapability = (role: RoleInput, capability: Capability): boolean =>
  getCapabilitiesForRole(role).includes(capability);

export const hasAnyCapability = (role: RoleInput, capabilities: Capability[]): boolean =>
  capabilities.some((capability) => hasCapability(role, capability));

export const hasAllCapabilities = (role: RoleInput, capabilities: Capability[]): boolean =>
  capabilities.every((capability) => hasCapability(role, capability));
