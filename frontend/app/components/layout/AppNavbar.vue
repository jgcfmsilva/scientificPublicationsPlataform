<template>
  <header
    class="fixed left-0 right-0 top-0 z-40 border-b border-[color:var(--border)]/60 bg-[color:var(--panel)]/80 shadow-soft backdrop-blur">
    <div class="mx-auto flex w-full max-w-6xl items-center justify-between gap-4 px-4 py-3 sm:px-6">
      <NuxtLink :to="brandTo" class="flex items-center gap-3 group">
        <div
          class="flex h-10 w-10 items-center justify-center rounded-2xl bg-gradient-to-br from-pine-700 to-ocean-700 text-[color:var(--on-accent)] shadow-glow-sm transition-all duration-300 group-hover:scale-105 group-hover:shadow-glow">
          <span class="font-heading text-base font-semibold">CI</span>
        </div>
        <div class="hidden sm:block">
          <div
            class="font-heading text-base font-semibold text-[color:var(--text)] transition-colors group-hover:text-[color:var(--primary)]">
            Centro de Investigação
          </div>
          <div class="text-[10px] uppercase tracking-[0.3em] text-[color:var(--text-muted)]">
            Cientifica
          </div>
        </div>
      </NuxtLink>

      <ClientOnly>
        <nav class="hidden items-center gap-2 md:flex">
          <NuxtLink
            v-for="item in items"
            :key="item.key || item.to"
            :to="item.to"
            class="rounded-full px-4 py-2 text-sm font-semibold transition-all duration-200 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-offset-2 focus-visible:ring-[color:var(--primary)]"
            :class="navLinkClasses(item)"
          >
            {{ item.label }}
          </NuxtLink>
        </nav>

        <template #fallback>
          <nav class="hidden items-center gap-2 md:flex">
            <div class="h-9 w-24 rounded-full bg-[color:var(--surface-2)]/60" />
            <div class="h-9 w-24 rounded-full bg-[color:var(--surface-2)]/60" />
            <div class="h-9 w-24 rounded-full bg-[color:var(--surface-2)]/60" />
          </nav>
        </template>
      </ClientOnly>

      <div class="flex items-center gap-2">
        <div v-if="loading" class="hidden items-center gap-2 lg:flex">
          <span class="text-xs font-semibold text-[color:var(--text-muted)]">A carregar</span>
        </div>
        <ClientOnly>
          <template #fallback>
            <div class="hidden lg:block h-8 w-28 rounded-full bg-[color:var(--surface-2)]/60" />
          </template>

          <BaseButton
            v-if="authItems.length && !auth.isAuthenticated"
            variant="outline"
            size="sm"
            @click="navigateTo(authItems[0].to)"
          >
            {{ authItems[0].label }}
          </BaseButton>

          <UserMenuDropdown
            v-else-if="props.userMenuItems?.length && auth.isAuthenticated"
            :items="userMenuItems"
            :user-name="auth.user?.name || auth.user?.username"
            :user-email="auth.user?.email"
            :avatar-url="auth.user?.avatarUrl"
          />
        </ClientOnly>
        <button
          v-if="auth.isAuthenticated"
          class="lg:hidden rounded-full border-2 border-[color:var(--border)]/60 px-4 py-2 text-xs font-semibold text-[color:var(--text)] hover:bg-[color:var(--surface-2)]/70 hover:border-[color:var(--primary)] transition-all duration-200 focus-ring"
          @click="mobileOpen = true">
          Menu
        </button>
      </div>
    </div>

    <BaseModal v-if="mobileOpen" :open="mobileOpen" title="Navegação" subtitle="Escolha o destino"
      @close="mobileOpen = false">
      <div class="flex flex-col gap-3">
        <NuxtLink v-for="item in items" :key="item.key || item.to" :to="item.to"
          class="rounded-2xl border-2 border-[color:var(--border)]/60 px-4 py-3 text-sm font-semibold text-[color:var(--text)] hover:border-[color:var(--primary)] hover:bg-[color:var(--primary)]/5 transition-all duration-200"
          @click="mobileOpen = false">
          {{ item.label }}
        </NuxtLink>
        <template v-if="authItems.length && !auth.isAuthenticated">
          <NuxtLink v-for="item in authItems" :key="item.key || item.to" :to="item.to"
            class="rounded-2xl border-2 border-[color:var(--border)]/60 px-4 py-3 text-sm font-semibold text-[color:var(--text)] hover:border-[color:var(--primary)] hover:bg-[color:var(--primary)]/5 transition-all duration-200"
            @click="mobileOpen = false">
            {{ item.label }}
          </NuxtLink>
        </template>
        <template v-else-if="userMenuItems.length && auth.isAuthenticated">
          <button v-for="item in userMenuItems" :key="item.key"
            class="rounded-2xl border-2 border-[color:var(--border)]/60 px-4 py-3 text-left text-sm font-semibold text-[color:var(--text)] hover:border-[color:var(--primary)] hover:bg-[color:var(--primary)]/5 transition-all duration-200"
            @click="handleUserItem(item)">
            {{ item.label }}
          </button>
        </template>
      </div>
    </BaseModal>
  </header>
</template>

<script setup lang="ts">
import UserMenuDropdown from "@/components/layout/UserMenuDropdown.vue";
import { ROUTE_LINKS } from "@/router";

type NavItem = {
  key?: string;
  label: string;
  to: string;
  icon?: string;
};

type UserMenuItem = {
  key: string;
  label: string;
  to?: string;
  action?: "logout";
  icon?: string;
};

const props = withDefaults(
  defineProps<{
    items: NavItem[];
    authItems?: NavItem[];
    userMenuItems?: UserMenuItem[];
    loading?: boolean;
    brandTitle?: string;
    brandSubtitle?: string;
    brandTo?: string;
  }>(),
  {
    authItems: () => [],
    userMenuItems: () => [],
    loading: false,
    brandTitle: "Publicações Cientificas",
    brandSubtitle: "DAE",
    brandTo: "/",
  }
);

const auth = useAuthStore();
const route = useRoute();
const mobileOpen = ref(false);

const isActive = (item: NavItem) => {
  if (item.to === "/") return route.path === "/";
  const matches = route.path === item.to || route.path.startsWith(`${item.to}/`);
  if (!matches) return false;
  return !props.items.some(
    (other) =>
      other.to !== item.to &&
      route.path.startsWith(other.to) &&
      other.to.startsWith(item.to)
  );
};

const navLinkClasses = (item: NavItem) => {
  const active = isActive(item);
  return active
    ? "bg-[color:var(--primary)] text-[color:var(--primary-contrast)] shadow-glow-sm"
    : "text-[color:var(--text)] hover:bg-[color:var(--surface-2)]/70 hover:text-[color:var(--text)]";
};

const handleUserItem = (item: UserMenuItem) => {
  if (item.action === "logout") {
    auth.logout();
    mobileOpen.value = false;
    navigateTo(ROUTE_LINKS.login);
    return;
  }
  if (item.to) {
    mobileOpen.value = false;
    navigateTo(item.to);
  }
};
</script>
