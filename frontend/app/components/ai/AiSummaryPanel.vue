<template>
  <div class="rounded-3xl border border-ink-200 bg-ink-100 px-6 py-5">
    <div class="flex flex-wrap items-center justify-between gap-3">
      <div>
        <h3 class="font-heading text-lg font-semibold text-ink-900">Resumo por IA</h3>
        <p class="text-xs text-ink-500">
          {{ isGenerated ? "Conteudo gerado por IA" : "Sem resumo gerado" }}
        </p>
      </div>
      <div class="flex items-center gap-2">
        <BaseButton size="sm" variant="outline" @click="$emit('generate')">
          Gerar resumo
        </BaseButton>
        <BaseButton size="sm" @click="$emit('save', localSummary)">Guardar edicao</BaseButton>
      </div>
    </div>
    <div class="mt-4">
      <BaseTextarea v-model="localSummary" :rows="6" placeholder="Resumo editavel" />
    </div>
  </div>
</template>

<script setup lang="ts">
const props = defineProps<{ summary?: string; isGenerated?: boolean }>();

const emit = defineEmits<{
  (e: "generate"): void;
  (e: "save", value: string): void;
}>();

const localSummary = ref(props.summary || "");

watch(
  () => props.summary,
  (value) => {
    localSummary.value = value || "";
  }
);
</script>
