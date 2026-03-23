<template>
  <div
    class="rounded-3xl transition-all duration-300"
    :class="[cardClasses]"
  >
    <slot />
  </div>
</template>

<script setup lang="ts">
type Variant = "glass" | "glass-elevated" | "solid" | "border";
type Padding = "none" | "sm" | "md" | "lg" | "xl";

const props = defineProps<{
  variant?: Variant;
  padding?: Padding;
  hoverable?: boolean;
}>();

const cardClasses = computed(() => {
  const variant = props.variant || "glass";
  const padding = props.padding || "md";
  const hoverable = props.hoverable ? "hover:-translate-y-1 hover:shadow-lift" : "";

  const variantClasses = {
    glass: "glass-panel",
    "glass-elevated": "glass-panel-elevated",
    solid: "bg-ink-200/50 border border-ink-300/50",
    border: "bg-ink-100/30 border border-ink-400/30",
  };

  const paddingClasses = {
    none: "p-0",
    sm: "p-4",
    md: "p-6",
    lg: "p-8",
    xl: "p-10",
  };

  return [variantClasses[variant], paddingClasses[padding], hoverable, "shadow-soft"].filter(Boolean).join(" ");
});
</script>
