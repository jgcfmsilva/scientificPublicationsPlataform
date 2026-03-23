<template>
  <button :type="type" :disabled="disabled || loading"
    class="inline-flex items-center justify-center gap-2 rounded-full font-semibold transition-all duration-200 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-offset-2 focus-visible:ring-offset-[color:var(--surface)] focus-visible:ring-[color:var(--ring)] disabled:opacity-60 disabled:cursor-not-allowed"
    :class="[variantClasses, sizeClasses]">
    <span v-if="loading" class="h-4 w-4 animate-spin rounded-full border-2 border-current/40 border-t-current" />
    <slot />
  </button>
</template>

<script setup lang="ts">
type Variant = "primary" | "secondary" | "outline" | "ghost" | "danger" | "success" | "emphasis";
type Size = "sm" | "md" | "lg" | "xl";

const props = defineProps<{
  variant?: Variant;
  size?: Size;
  loading?: boolean;
  disabled?: boolean;
  type?: "button" | "submit" | "reset";
}>();

const variantClasses = computed(() => {
  const variant = props.variant || "primary";
  const classes = {
    primary: "bg-ocean-700 text-[color:var(--on-accent)] hover:from-pine-600 hover:to-ocean-600 hover:shadow-glow-sm hover:-translate-y-0.5",
    secondary: "bg-ink-200 text-ink-900 hover:bg-ink-300 hover:-translate-y-0.5",
    outline: "border-2 border-ink-400 text-ink-900 hover:border-ocean-600 hover:text-ocean-600 hover:bg-ocean-600/5",
    ghost: "text-ink-600 hover:bg-ink-200/70 hover:text-ink-900",
    danger: "bg-gradient-to-r from-ember-700 to-ember-600 text-[color:var(--on-accent)] hover:from-ember-600 hover:to-ember-500 hover:shadow-glow-sm hover:-translate-y-0.5",
    success: "bg-gradient-to-r from-mint-700 to-mint-600 text-[color:var(--on-accent)] hover:from-mint-600 hover:to-mint-500 hover:shadow-glow-sm hover:-translate-y-0.5",
    emphasis: "bg-gradient-to-r from-pine-700 to-ocean-700 text-[color:var(--on-accent)] hover:from-pine-600 hover:to-ocean-600 hover:shadow-glow hover:-translate-y-0.5 shadow-soft",
  };
  return classes[variant];
});

const sizeClasses = computed(() => {
  const size = props.size || "md";
  const classes = {
    sm: "text-xs px-4 py-2 gap-1.5",
    md: "text-sm px-5 py-2.5 gap-2",
    lg: "text-base px-6 py-3 gap-2",
    xl: "text-lg px-8 py-3.5 gap-2.5",
  };
  return classes[size];
});

const loading = computed(() => props.loading ?? false);
const disabled = computed(() => props.disabled ?? false);
const type = computed(() => props.type ?? "button");
</script>
