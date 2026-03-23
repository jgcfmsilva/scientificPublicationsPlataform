<template>
  <span
    class="inline-flex items-center rounded-full font-semibold transition-all duration-200 backdrop-blur-sm"
    :class="[toneClasses, sizeClasses]"
  >
    <slot />
  </span>
</template>

<script setup lang="ts">
type Tone = "neutral" | "success" | "warning" | "info" | "danger";
type Size = "xs" | "sm" | "md";

const props = defineProps<{ tone?: Tone; size?: Size }>();

const toneClasses = computed(() => {
  const tone = props.tone || "neutral";
  const classes = {
    neutral: "app-badge-neutral",
    success: "app-badge-success",
    warning: "app-badge-warning",
    info: "app-badge-info",
    danger: "app-badge-danger",
  };
  return classes[tone];
});

const sizeClasses = computed(() => {
  const size = props.size || "md";
  const classes = {
    xs: "px-2 py-0.5 text-[10px]",
    sm: "px-2.5 py-1 text-xs",
    md: "px-3 py-1.5 text-xs",
  };
  return classes[size];
});
</script>
