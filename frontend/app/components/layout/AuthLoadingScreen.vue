<template>
  <div v-if="isLoading"
    class="fixed inset-0 z-50 flex items-center justify-center bg-[color:var(--panel)]/95 backdrop-blur-sm">
    <div class="flex flex-col items-center gap-4">
      <div
        class="h-12 w-12 animate-spin rounded-full border-4 border-[color:var(--border)] border-t-[color:var(--primary)]" />
      <p class="text-sm font-semibold text-[color:var(--text-muted)]">A carregar...</p>
    </div>
  </div>
</template>

<script setup lang="ts">
const auth = useAuthStore();

const isLoading = computed(() => {
  if (process.server) return false;
  return auth.loading;
});
</script>
