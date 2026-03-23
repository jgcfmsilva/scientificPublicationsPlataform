<template>
  <label class="flex flex-col gap-2 text-sm text-ink-700">
    <span v-if="label" class="font-semibold text-ink-800">{{ label }}</span>
    <textarea
      :rows="rows"
      :placeholder="placeholder"
      :value="modelValue"
      class="w-full resize-none rounded-2xl border border-ink-400 bg-ink-200 px-4 py-3 text-ink-900 outline-none focus:border-[color:var(--primary)] focus:ring-4 focus:ring-[color:var(--ring)]"
      :class="error ? 'app-input-error' : ''"
      :disabled="disabled"
      @input="emit('update:modelValue', ($event.target as HTMLTextAreaElement).value)"
    />
    <span v-if="hint" class="text-xs text-ink-500">{{ hint }}</span>
    <span v-if="error" class="text-xs font-semibold text-[color:var(--danger)]">{{ error }}</span>
  </label>
</template>

<script setup lang="ts">
const props = defineProps<{
  modelValue: string;
  label?: string;
  placeholder?: string;
  rows?: number;
  hint?: string;
  error?: string;
  disabled?: boolean;
}>();

const emit = defineEmits<{
  (e: "update:modelValue", value: string): void;
}>();

const rows = computed(() => props.rows || 4);
</script>
