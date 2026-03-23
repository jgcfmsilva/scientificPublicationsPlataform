<template>
  <label class="flex flex-col gap-2 text-sm text-ink-700">
    <span v-if="label" class="font-semibold text-ink-800">{{ label }}</span>
    <div class="relative">
      <select
        :value="modelValue"
        class="w-full appearance-none rounded-2xl border-2 border-ink-400 bg-ink-200 px-4 py-3 pr-10 text-ink-900 outline-none focus:border-[color:var(--primary)] focus:ring-4 focus:ring-[color:var(--ring)]"
        :class="error ? 'app-input-error' : ''"
        :disabled="disabled"
        @change="emit('update:modelValue', ($event.target as HTMLSelectElement).value)"
      >
        <option v-if="placeholder" value="" disabled>{{ placeholder }}</option>
        <slot />
      </select>
      <span class="pointer-events-none absolute right-4 top-1/2 -translate-y-1/2 text-ink-500">
        <svg viewBox="0 0 20 20" fill="currentColor" class="h-4 w-4" aria-hidden="true">
          <path fill-rule="evenodd" d="M5.23 7.21a.75.75 0 0 1 1.06.02L10 10.94l3.71-3.71a.75.75 0 1 1 1.06 1.06l-4.24 4.25a.75.75 0 0 1-1.06 0L5.21 8.27a.75.75 0 0 1 .02-1.06z" clip-rule="evenodd" />
        </svg>
      </span>
    </div>
    <span v-if="hint" class="text-xs text-ink-500">{{ hint }}</span>
    <span v-if="error" class="text-xs font-semibold text-[color:var(--danger)]">{{ error }}</span>
  </label>
</template>

<script setup lang="ts">
const props = defineProps<{
  modelValue: string;
  label?: string;
  placeholder?: string;
  hint?: string;
  error?: string;
  disabled?: boolean;
}>();

const emit = defineEmits<{
  (e: "update:modelValue", value: string): void;
}>();
</script>
