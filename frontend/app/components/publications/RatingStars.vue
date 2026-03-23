<template>
  <div class="flex items-center gap-1">
    <button
      v-for="star in 5"
      :key="star"
      type="button"
      class="text-lg transition"
      :class="star <= displayValue ? 'text-ember-500' : 'text-ink-300'"
      :disabled="readonly"
      @click="emit('update:modelValue', star)"
      @mouseover="hoverValue = star"
      @mouseleave="hoverValue = 0"
    >
      ★
    </button>
    <span v-if="showValue" class="ml-2 text-xs text-ink-500">{{ displayValue.toFixed(1) }}</span>
  </div>
</template>

<script setup lang="ts">
const props = defineProps<{
  modelValue: number;
  readonly?: boolean;
  showValue?: boolean;
}>();

const emit = defineEmits<{
  (e: "update:modelValue", value: number): void;
}>();

const hoverValue = ref(0);
const displayValue = computed(() => (hoverValue.value ? hoverValue.value : props.modelValue));
</script>
