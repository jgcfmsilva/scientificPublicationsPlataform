<template>
  <div class="page-shell surface-grid app-root">
    <AppNavbar
      :items="primaryItems"
      :auth-items="authItems"
      :user-menu-items="userMenuItems"
      :loading="isAuthLoading"
      :brand-to="ROUTE_LINKS.home"
    />
    <main class="flex-1 pt-20 sm:pt-24">
      <div class="mx-auto w-full max-w-6xl px-4 pb-16 sm:px-6">
        <div class="mt-8">
          <slot />
        </div>
      </div>
    </main>
    <footer class="border-t border-[color:var(--border)] bg-[color:var(--panel)]/80">
      <div class="mx-auto w-full max-w-6xl px-4 py-6 text-xs app-text-muted sm:px-6">
        <span class="font-semibold text-[color:var(--text)]">DAE</span> · Plataforma de publicações
        científicas.
      </div>
    </footer>
    <ToastStack />
    <ConfirmDialog />
  </div>
</template>

<script setup lang="ts">
import type { NavigationItem, UserMenuItem } from "@/config/navigation";
import { AUTH_NAV_ITEMS, PRIMARY_NAV_ITEMS, USER_MENU_ITEMS } from "@/config/navigation";
import { ROUTE_LINKS } from "@/router";
import { canAccessRoute } from "@/utils/canAccess";

const auth = useAuthStore();

// Para evitar erros de hidratação, sempre usar valores seguros que são consistentes entre servidor e cliente
// No servidor, auth.isAuthenticated será sempre false, então usamos isso como padrão
const isAuthLoading = computed(() => {
  if (process.server) return false;
  return !!(auth.isAuthenticated && !auth.user);
});

const accessContext = computed(() => ({
  authenticated: process.client ? auth.isAuthenticated : false,
  role: process.client ? auth.role : null,
}));

const filterByAccess = <T extends { access: NavigationItem["access"]; visibility?: NavigationItem["visibility"] }>(
  items: T[]
) =>
  items.filter((item) => {
    const { authenticated, role } = accessContext.value;
    if (item.visibility === "guest" && authenticated) return false;
    return canAccessRoute(role, item.access, authenticated);
  });

const primaryItems = computed(() => filterByAccess(PRIMARY_NAV_ITEMS));
const authItems = computed(() => filterByAccess(AUTH_NAV_ITEMS));
const userMenuItems = computed<UserMenuItem[]>(() => {
  if (process.server) return [];
  return filterByAccess(USER_MENU_ITEMS);
});
</script>
