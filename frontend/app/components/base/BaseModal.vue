<template>
  <Teleport to="body">
    <Transition name="modal">
      <div v-if="open"
        class="fixed inset-0 z-50 flex items-start justify-center bg-[color:var(--overlay)] backdrop-blur-sm px-4 py-6 sm:items-center sm:py-10"
        @click.self="emit('close')">
        <div class="glass-panel-elevated w-full max-h-[85vh] overflow-y-auto overscroll-contain rounded-3xl p-6 shadow-lift animate-scale-in" :class="panelClass">
          <div class="flex items-start justify-between gap-4">
            <div class="flex-1 min-w-0">
              <h3 class="font-heading text-xl font-semibold text-ink-900">{{ title }}</h3>
              <p
                v-if="subtitle"
                class="mt-2 text-sm"
                :class="props.subtitleClass || 'text-ink-600'"
              >
                {{ subtitle }}
              </p>
            </div>
            <button
              class="flex h-8 w-8 items-center justify-center rounded-full bg-ink-300/50 text-ink-600 transition-colors hover:bg-ink-300 hover:text-ink-900 focus-ring"
              @click="emit('close')">
              ✕
            </button>
          </div>
          <div class="mt-6" :class="contentClass">
            <slot />
          </div>
          <div v-if="$slots.actions" class="mt-6 flex justify-end gap-3">
            <slot name="actions" />
          </div>
        </div>
      </div>
    </Transition>
  </Teleport>
</template>

<script setup lang="ts">
const props = defineProps<{
  open: boolean;
  title: string;
  subtitle?: string;
  subtitleClass?: string;
  panelClass?: string;
  contentClass?: string;
}>();

const panelClass = computed(() => props.panelClass || "max-w-lg");
const contentClass = computed(() => props.contentClass || "");

const emit = defineEmits<{
  (e: "close"): void;
}>();

const setBodyOverflow = (isOpen: boolean) => {
  if (!process.client) return;
  document.body.style.overflow = isOpen ? "hidden" : "";
};

onBeforeUnmount(() => {
  setBodyOverflow(false);
});

onMounted(() => {
  watch(
    () => props.open,
    (isOpen) => setBodyOverflow(isOpen),
    { immediate: true }
  );
});
</script>

<style scoped>
.modal-enter-active,
.modal-leave-active {
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

.modal-enter-from,
.modal-leave-to {
  opacity: 0;
}

.modal-enter-from .glass-panel-elevated,
.modal-leave-to .glass-panel-elevated {
  transform: scale(0.95) translateY(10px);
}
</style>
