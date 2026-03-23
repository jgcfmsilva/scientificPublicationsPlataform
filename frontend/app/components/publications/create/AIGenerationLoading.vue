<template>
  <div
    class="absolute inset-0 z-10 flex items-center justify-center rounded-3xl bg-[color:var(--surface)]/80 backdrop-blur-sm"
  >
    <div class="flex flex-col items-center gap-3 text-center">
      <BaseSpinner />
      <p class="text-sm font-semibold text-[color:var(--text)]">{{ resolvedMessage }}</p>
      <p v-if="resolvedHint" class="text-xs text-[color:var(--text-muted)]">{{ resolvedHint }}</p>
    </div>
  </div>
</template>

<script setup lang="ts">
const props = defineProps<{
  message?: string;
  hint?: string;
}>();

const resolvedMessage = computed(() => props.message || "Estamos a gerar automaticamente o resumo...");
const resolvedHint = computed(() => props.hint || "Isto pode demorar alguns segundos.");
</script>
