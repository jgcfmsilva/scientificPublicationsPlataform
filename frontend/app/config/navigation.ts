import type { AccessConfig } from "@/config/route-access";
import { ACCESS } from "@/config/route-access";
import { ROUTE_LINKS } from "@/router";

export type NavigationItem = {
  key: string;
  label: string;
  to: string;
  access: AccessConfig;
  visibility?: "any" | "guest";
};

export type UserMenuItem = {
  key: string;
  label: string;
  to?: string;
  action?: "logout";
  access: AccessConfig;
};

const TAGS_NAV_ITEM: NavigationItem = {
  key: "tags",
  label: "Tags",
  to: ROUTE_LINKS.tags,
  access: ACCESS.AUTHENTICATED,
};

export const PRIMARY_NAV_ITEMS: NavigationItem[] = [
  { key: "home", label: "Início", to: ROUTE_LINKS.home, access: ACCESS.AUTHENTICATED },
  { key: "publications", label: "Publicações", to: ROUTE_LINKS.publications, access: ACCESS.AUTHENTICATED },
  TAGS_NAV_ITEM,
  {
    key: "moderation-publications",
    label: "Processos",
    to: ROUTE_LINKS.moderationPublications,
    access: ACCESS.RESPONSAVEL_OR_ABOVE,
  }
];

export const AUTH_NAV_ITEMS: NavigationItem[] = [];

export const USER_MENU_ITEMS: UserMenuItem[] = [
  { key: "profile", label: "Perfil", to: ROUTE_LINKS.profile, access: ACCESS.AUTHENTICATED },
  { key: "security", label: "Segurança", to: ROUTE_LINKS.security, access: ACCESS.AUTHENTICATED },
  { key: "my-activity", label: "Minha atividade", to: ROUTE_LINKS.myActivity, access: ACCESS.NON_ADMIN },
  {
    key: "my-publications",
    label: "Minhas Publicações",
    to: ROUTE_LINKS.myPublications,
    access: ACCESS.AUTHENTICATED,
  },
  {
    key: "my-processes",
    label: "Meus Processos",
    to: ROUTE_LINKS.myProcesses,
    access: ACCESS.ONLY_COLABORADOR,
  },
  { key: "logout", label: "Terminar Sessão", action: "logout", access: ACCESS.AUTHENTICATED },
];
