<template>
  <label class="flex flex-col gap-2 text-sm text-ink-600">
    <span v-if="label" class="font-semibold text-ink-800">{{ label }}</span>
    <div
      class="flex items-center gap-3 rounded-2xl border-2 border-ink-400 bg-ink-200/70 px-4 py-3 transition-all duration-200 focus-within:border-[color:var(--primary)] focus-within:bg-ink-200 focus-within:ring-4 focus-within:ring-[color:var(--ring)]"
      :class="[
        error ? 'app-input-error' : '',
        disabled ? 'opacity-50 cursor-not-allowed' : '',
      ]"
    >
      <span v-if="icon" class="text-ink-400 transition-colors">
        <slot name="icon" />
      </span>
      <input
        :type="type"
        :placeholder="placeholder"
        :value="modelValue"
        class="w-full bg-transparent text-ink-900 outline-none placeholder:text-ink-600 transition-colors"
        :disabled="disabled"
        @input="emit('update:modelValue', ($event.target as HTMLInputElement).value)"
      />
      <span v-if="$slots.action" class="flex items-center text-ink-500 transition-colors">
        <slot name="action" />
      </span>
    </div>
    <span v-if="hint" class="text-xs text-ink-500">{{ hint }}</span>
    <span v-if="error" class="text-xs font-semibold text-[color:var(--danger)] animate-fade-in">{{ error }}</span>
  </label>
</template>

<script setup lang="ts">
const props = defineProps<{
  modelValue: string;
  label?: string;
  placeholder?: string;
  type?: string;
  hint?: string;
  error?: string;
  disabled?: boolean;
  icon?: boolean;
}>();

const emit = defineEmits<{
  (e: "update:modelValue", value: string): void;
}>();

const type = computed(() => props.type || "text");
</script>
