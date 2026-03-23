<template>
  <div
    class="app-alert rounded-2xl px-4 py-3 text-sm font-semibold animate-fade-in backdrop-blur-sm shadow-soft"
    :class="toneClasses"
  >
    <div class="flex items-center gap-3">
      <span v-if="icon" class="text-base" v-html="icon" />
      <slot />
    </div>
  </div>
</template>

<script setup lang="ts">
type Tone = "success" | "error" | "info" | "warning";

const props = defineProps<{ tone?: Tone }>();

const toneClasses = computed(() => {
  const tone = props.tone || "info";
  const classes = {
    success: "app-alert-success",
    error: "app-alert-error",
    warning: "app-alert-warning",
    info: "app-alert-info",
  };
  return classes[tone];
});

const icon = computed(() => {
  const tone = props.tone || "info";
  const icons = {
    success: "✓",
    error: "✕",
    warning: "⚠",
    info: "ℹ",
  };
  return icons[tone];
});
</script>
