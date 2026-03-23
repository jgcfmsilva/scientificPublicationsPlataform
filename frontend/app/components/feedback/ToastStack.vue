<template>
  <div class="fixed left-4 right-4 top-24 z-[70] flex flex-col gap-3 pointer-events-none sm:left-auto sm:right-6">
    <TransitionGroup name="toast">
      <div
        v-for="toast in ui.toasts"
        :key="toast.id"
        class="pointer-events-auto glass-panel-elevated w-full sm:min-w-[280px] sm:max-w-md rounded-2xl px-4 py-3 shadow-lift animate-slide-up app-alert"
        :class="toneClasses(toast.tone)"
      >
        <div class="flex items-start justify-between gap-3">
          <div class="flex-1 min-w-0">
            <div class="flex items-center gap-2">
              <span v-if="toastIcon(toast.tone)" class="text-sm" v-html="toastIcon(toast.tone)" />
              <p class="text-sm font-semibold">{{ toast.title }}</p>
            </div>
            <p v-if="toast.message" class="mt-1 text-xs opacity-80">{{ toast.message }}</p>
          </div>
          <button
            class="text-xs opacity-70 transition-colors hover:opacity-100"
            @click="ui.removeToast(toast.id)"
          >
            Fechar
          </button>
        </div>
      </div>
    </TransitionGroup>
  </div>
</template>

<script setup lang="ts">
const ui = useUiStore();

const toneClasses = (tone?: string) => {
  const classes = {
    success: "app-alert-success",
    error: "app-alert-error",
    info: "app-alert-info",
    warning: "app-alert-warning",
  };
  return classes[tone as keyof typeof classes] || "app-alert-info";
};

const toastIcon = (tone?: string) => {
  const icons = {
    success: "✓",
    error: "✕",
    info: "ℹ",
    warning: "⚠",
  };
  return icons[tone as keyof typeof icons] || "";
};
</script>

<style scoped>
.toast-enter-active,
.toast-leave-active {
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

.toast-enter-from {
  opacity: 0;
  transform: translateX(100%);
}

.toast-leave-to {
  opacity: 0;
  transform: translateX(100%) scale(0.95);
}

.toast-move {
  transition: transform 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}
</style>
