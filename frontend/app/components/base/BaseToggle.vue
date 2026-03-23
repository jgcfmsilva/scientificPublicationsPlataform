<template>
  <button
    type="button"
    class="relative inline-flex h-7 w-12 items-center rounded-full border transition"
    :class="modelValue ? 'bg-[color:var(--primary)] border-[color:var(--primary)]' : 'bg-[color:var(--surface-2)] border-[color:var(--border)]'"
    @click="emit('update:modelValue', !modelValue)"
  >
    <span
      class="inline-block h-5 w-5 transform rounded-full bg-[color:var(--surface)] transition shadow-sm ring-1 ring-[color:var(--border)]"
      :class="modelValue ? 'translate-x-6' : 'translate-x-1'"
    />
  </button>
</template>

<script setup lang="ts">
const props = defineProps<{ modelValue: boolean }>();

const emit = defineEmits<{
  (e: "update:modelValue", value: boolean): void;
}>();
</script>
