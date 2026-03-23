<template>
  <div class="relative" ref="dropdownRef">
    <button
      class="hidden items-center gap-3 rounded-full border-2 border-[color:var(--border)]/60 bg-[color:var(--surface)]/80 px-3 py-1.5 text-xs font-semibold text-[color:var(--text)] shadow-soft transition-all duration-200 hover:border-[color:var(--primary)] hover:bg-[color:var(--surface-2)]/70 hover:shadow-soft-lg lg:flex hover:-translate-y-0.5 hover:shadow-soft-sm"
      @click.stop="toggleDropdown">
      <span class="flex h-9 w-9 items-center justify-center overflow-hidden rounded-2xl shadow-glow-sm">
        <img :src="resolvedAvatarUrl" alt="Avatar" class="h-full w-full object-cover" />
      </span>
      <span class="flex flex-col items-start leading-tight">
        <span class="text-[11px] uppercase tracking-[0.2em] text-[color:var(--text-muted)]">Conta</span>
        <span class="text-sm font-semibold text-[color:var(--text)]">
          {{ userName || "Utilizador" }}
        </span>
      </span>
      <span
        class="rounded-full border border-gray-400 bg-[color:var(--surface)]/70 px-2.5 py-0.5 text-[10px] font-semibold uppercase tracking-[0.2em] text-[color:var(--text)]">
        {{ roleLabel }}
      </span>
      <span class="text-xs text-[color:var(--text-muted)] transition-transform duration-200"
        :class="dropdownOpen ? 'rotate-180' : ''">
        ▾
      </span>
    </button>

    <Transition name="dropdown">
      <div v-if="dropdownOpen"
        class="absolute right-0 top-14 hidden w-72 rounded-3xl border border-[color:var(--border)]/60 bg-[color:var(--surface)]/90 p-3 shadow-lift lg:block animate-slide-down bg-white"
        @click.stop>
        <div class="rounded-2xl bg-[color:var(--surface-2)]/80 px-4 py-4">
          <div class="flex items-center gap-3">
            <span class="flex h-12 w-12 items-center justify-center overflow-hidden rounded-2xl shadow-glow-sm">
              <img :src="resolvedAvatarUrl" alt="Avatar" class="h-full w-full object-cover" />
            </span>
            <div>
              <p class="mt-1 text-sm font-semibold text-[color:var(--text)]">
                {{ userName || "Utilizador" }}
              </p>
              <p class="text-xs text-[color:var(--text-muted)]">
                {{ userEmail || "Email não definido" }}
              </p>
            </div>
          </div>
        </div>
        <div class="mt-3 flex flex-col gap-1">
          <button v-for="item in items" :key="item.key"
            class="rounded-2xl px-4 py-2.5 text-left text-sm font-semibold transition-all duration-200 hover:-translate-y-0.5 hover:shadow-soft-sm"
            :class="item.action === 'logout'
              ? 'text-[color:var(--danger)] hover:bg-[color:var(--danger)]/10'
              : 'text-[color:var(--text)] hover:bg-[color:var(--surface-2)]/70'
              " @click="handleItem(item)">
            {{ item.label }}
          </button>
        </div>
      </div>
    </Transition>
  </div>
</template>

<script setup lang="ts">
import { getRoleLabel } from "@/config/roles";
import { getAvatarUrl } from "@/utils/avatar";
import { ROUTE_LINKS } from "@/router";

type UserMenuItem = {
  key: string;
  label: string;
  to?: string;
  action?: "logout";
  icon?: string;
};

const props = defineProps<{
  items: UserMenuItem[];
  userName?: string | null;
  userEmail?: string | null;
  avatarUrl?: string | null;
}>();

const auth = useAuthStore();
const dropdownOpen = ref(false);
const dropdownRef = ref<HTMLElement | null>(null);
const roleLabel = computed(() => getRoleLabel(auth.role));
const resolvedAvatarUrl = computed(() => getAvatarUrl(props.avatarUrl));

const toggleDropdown = () => {
  dropdownOpen.value = !dropdownOpen.value;
};

const handleItem = (item: UserMenuItem) => {
  dropdownOpen.value = false;
  if (item.action === "logout") {
    auth.logout();
    navigateTo(ROUTE_LINKS.login);
    return;
  }
  if (item.to) {
    navigateTo(item.to);
  }
};

const handleOutsideClick = (event: MouseEvent) => {
  if (!dropdownOpen.value) return;
  const target = event.target as Node;
  if (dropdownRef.value && !dropdownRef.value.contains(target)) {
    dropdownOpen.value = false;
  }
};

onMounted(() => {
  if (process.client) {
    window.addEventListener("click", handleOutsideClick);
  }
});

onBeforeUnmount(() => {
  if (process.client) {
    window.removeEventListener("click", handleOutsideClick);
  }
});
</script>

<style scoped>
.dropdown-enter-active,
.dropdown-leave-active {
  transition: all 0.2s cubic-bezier(0.4, 0, 0.2, 1);
}

.dropdown-enter-from,
.dropdown-leave-to {
  opacity: 0;
  transform: translateY(-10px);
}
</style>
