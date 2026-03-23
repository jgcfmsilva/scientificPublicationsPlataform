<template>
  <div class="relative">
    <div class="absolute left-0 right-0 top-6 h-px bg-ink-300/70" />
    <div class="grid gap-4 sm:grid-cols-3">
      <div
        v-for="item in steps"
        :key="item.id"
        class="relative flex flex-col items-center gap-2 text-center"
      >
        <div
          class="relative z-10 flex h-12 w-12 items-center justify-center rounded-full text-sm font-semibold"
          :class="stepClass(item.id)"
        >
          {{ item.id }}
        </div>
        <div>
          <p class="text-sm font-semibold text-[color:var(--text)]">{{ item.title }}</p>
          <p class="text-xs text-[color:var(--text-muted)]">{{ item.subtitle }}</p>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
type StepItem = {
  id: number;
  title: string;
  subtitle: string;
};

const props = defineProps<{
  steps: StepItem[];
  current: number;
}>();

const stepClass = (id: number) => {
  if (props.current === id) {
    return "bg-[color:var(--primary)] text-[color:var(--on-accent)] shadow-soft";
  }
  if (props.current > id) {
    return "bg-mint-600/20 text-mint-700";
  }
  return "bg-ink-200 text-ink-600";
};
</script>
