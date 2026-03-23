import type { Router } from "vue-router";
import type { AccessConfig } from "@/config/route-access";
import { ACCESS } from "@/config/route-access";
import { canAccessRoute } from "@/utils/canAccess";
import { useAuthStore } from "@/stores/auth";
import { useUiStore } from "@/stores/ui";

export type LayoutKey = "auth" | "default";

export type RouteMetaConfig = {
  requiresAuth: boolean;
  layout: LayoutKey;
  access: AccessConfig;
  guestOnly?: boolean;
};

export type AppRoute = {
  name: string;
  path: string;
  meta: RouteMetaConfig;
};

export const ROUTE_PATHS = {
  home: "/",
  login: "/login",
  forgotPassword: "/forgot-password",
  resetPassword: "/reset-password",
  publications: "/publications",
  publicationDetails: "/publications/:id",
  publicationCreate: "/publications/new",
  publicationEdit: "/publications/:id/edit",
  publicationsSubmit: "/publications/submit",
  publicationsUpload: "/publications/upload",
  myPublications: "/my/publications",
  myPublicationsChangelog: "/my/publications/:id/changelog",
  myActivity: "/my/activity",
  myProcesses: "/my/processes",
  tags: "/tags",
  tagDetails: "/tags/:id",
  tagSubscriptions: "/tags/subscriptions",
  profile: "/profile",
  security: "/security",
  moderationPublications: "/moderation/publications",
  moderationPublicationDetails: "/moderation/publications/:id",
  managementTags: "/management/tags",
  adminUsers: "/admin/users",
  adminUserDetails: "/admin/users/:id",
  adminActivity: "/admin/activity",
  processes: "/processes",
  users: "/admin/users",
  commentsModeration: "/moderation/comments",
} as const;

export const ROUTE_LINKS = {
  ...ROUTE_PATHS,
  publicationDetails: (id: string | number) => `/publications/${id}`,
  publicationEdit: (id: string | number) => `/publications/${id}/edit`,
  publicationChangelog: (id: string | number) => `/my/publications/${id}/changelog`,
  moderationPublicationDetails: (id: string | number) => `/moderation/publications/${id}`,
  tagDetails: (id: string | number) => `/tags/${id}`,
  adminUserDetails: (id: string | number) => `/admin/users/${id}`,
};

export const ROUTE_CONFIG: AppRoute[] = [
  {
    name: "login",
    path: ROUTE_PATHS.login,
    meta: { requiresAuth: false, layout: "auth", access: ACCESS.PUBLIC },
  },
  {
    name: "forgot-password",
    path: ROUTE_PATHS.forgotPassword,
    meta: { requiresAuth: false, layout: "auth", access: ACCESS.PUBLIC, guestOnly: true },
  },
  {
    name: "reset-password",
    path: ROUTE_PATHS.resetPassword,
    meta: { requiresAuth: false, layout: "auth", access: ACCESS.PUBLIC, guestOnly: true },
  },
  {
    name: "home",
    path: ROUTE_PATHS.home,
    meta: { requiresAuth: true, layout: "default", access: ACCESS.AUTHENTICATED },
  },
  {
    name: "publications",
    path: ROUTE_PATHS.publications,
    meta: { requiresAuth: true, layout: "default", access: ACCESS.AUTHENTICATED },
  },
  {
    name: "publication-details",
    path: ROUTE_PATHS.publicationDetails,
    meta: { requiresAuth: true, layout: "default", access: ACCESS.AUTHENTICATED },
  },
  {
    name: "publication.new",
    path: ROUTE_PATHS.publicationCreate,
    meta: { requiresAuth: true, layout: "default", access: ACCESS.AUTHENTICATED },
  },
  {
    name: "publication-edit",
    path: ROUTE_PATHS.publicationEdit,
    meta: { requiresAuth: true, layout: "default", access: ACCESS.AUTHENTICATED },
  },
  {
    name: "publications-submit",
    path: ROUTE_PATHS.publicationsSubmit,
    meta: { requiresAuth: true, layout: "default", access: ACCESS.AUTHENTICATED },
  },
  {
    name: "publications-upload",
    path: ROUTE_PATHS.publicationsUpload,
    meta: { requiresAuth: true, layout: "default", access: ACCESS.AUTHENTICATED },
  },
  {
    name: "my-publications",
    path: ROUTE_PATHS.myPublications,
    meta: { requiresAuth: true, layout: "default", access: ACCESS.AUTHENTICATED },
  },
  {
    name: "my-publications-changelog",
    path: ROUTE_PATHS.myPublicationsChangelog,
    meta: { requiresAuth: true, layout: "default", access: ACCESS.AUTHENTICATED },
  },
  {
    name: "my-activity",
    path: ROUTE_PATHS.myActivity,
    meta: { requiresAuth: true, layout: "default", access: ACCESS.NON_ADMIN },
  },
  {
    name: "my-processes",
    path: ROUTE_PATHS.myProcesses,
    meta: { requiresAuth: true, layout: "default", access: ACCESS.AUTHENTICATED },
  },
  {
    name: "tags",
    path: ROUTE_PATHS.tags,
    meta: { requiresAuth: true, layout: "default", access: ACCESS.AUTHENTICATED },
  },
  {
    name: "tags-detail",
    path: ROUTE_PATHS.tagDetails,
    meta: { requiresAuth: true, layout: "default", access: ACCESS.AUTHENTICATED },
  },
  {
    name: "tags-subscriptions",
    path: ROUTE_PATHS.tagSubscriptions,
    meta: { requiresAuth: true, layout: "default", access: ACCESS.AUTHENTICATED },
  },
  {
    name: "profile",
    path: ROUTE_PATHS.profile,
    meta: { requiresAuth: true, layout: "default", access: ACCESS.AUTHENTICATED },
  },
  {
    name: "security",
    path: ROUTE_PATHS.security,
    meta: { requiresAuth: true, layout: "default", access: ACCESS.AUTHENTICATED },
  },
  {
    name: "moderation-publications",
    path: ROUTE_PATHS.moderationPublications,
    meta: { requiresAuth: true, layout: "default", access: ACCESS.RESPONSAVEL_OR_ABOVE },
  },
  {
    name: "moderation-publication-details",
    path: ROUTE_PATHS.moderationPublicationDetails,
    meta: { requiresAuth: true, layout: "default", access: ACCESS.RESPONSAVEL_OR_ABOVE },
  },
  {
    name: "management-tags",
    path: ROUTE_PATHS.managementTags,
    meta: { requiresAuth: true, layout: "default", access: ACCESS.RESPONSAVEL_OR_ABOVE },
  },
  {
    name: "admin-users",
    path: ROUTE_PATHS.adminUsers,
    meta: { requiresAuth: true, layout: "default", access: ACCESS.ADMIN_ONLY },
  },
  {
    name: "admin-user-details",
    path: ROUTE_PATHS.adminUserDetails,
    meta: { requiresAuth: true, layout: "default", access: ACCESS.ADMIN_ONLY },
  },
  {
    name: "admin-activity",
    path: ROUTE_PATHS.adminActivity,
    meta: { requiresAuth: true, layout: "default", access: ACCESS.ADMIN_ONLY },
  },
  {
    name: "users",
    path: ROUTE_PATHS.users,
    meta: { requiresAuth: true, layout: "default", access: ACCESS.ADMIN_ONLY },
  },
  {
    name: "comments-moderation",
    path: ROUTE_PATHS.commentsModeration,
    meta: { requiresAuth: true, layout: "default", access: ACCESS.RESPONSAVEL_OR_ABOVE },
  },
];

export const ROUTE_META_BY_PATH = new Map(ROUTE_CONFIG.map((route) => [route.path, route.meta]));

const normalizePath = (path: string) => (path.length > 1 ? path.replace(/\/+$/, "") : path);

const getRouteAccess = (meta: unknown, path?: string): AccessConfig => {
  if (meta && typeof meta === "object" && "access" in meta) {
    return (meta as { access: AccessConfig }).access;
  }
  if (path) {
    const fallbackMeta = ROUTE_META_BY_PATH.get(normalizePath(path));
    if (fallbackMeta?.access) return fallbackMeta.access;
  }
  return ACCESS.AUTHENTICATED;
};

export const registerRouterGuards = (router: Router) => {
  router.beforeEach(async (to) => {
    const auth = useAuthStore();
    const ui = useUiStore();

    const needsValidation = auth.isInitializing || (!!auth.token && !auth.user);
    if (auth.loading || needsValidation) {
      await auth.validateSession();
    }

    const access = getRouteAccess(to.meta, to.path);

    if (access.type === "public") {
      if ((to.meta as RouteMetaConfig | undefined)?.guestOnly && auth.isAuthenticated) {
        if (process.client) {
          ui.pushToast({
            title: "Sessão já iniciada",
            message: "Faça logout para redefinir a password.",
            tone: "info",
          });
        }
        return ROUTE_LINKS.home;
      }
      return true;
    }

    if (!auth.isAuthenticated) {
      return ROUTE_LINKS.login;
    }

    if (!canAccessRoute(auth.role, access, auth.isAuthenticated)) {
      if (process.client) {
        ui.pushToast({ title: "Sem Permissão", message: "Não tens acesso a esta área.", tone: "error" });
      }
      return ROUTE_LINKS.home;
    }

    return true;
  });
};
