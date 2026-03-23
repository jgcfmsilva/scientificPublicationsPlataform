<template>
  <div class="space-y-8">
    <div>
      <p class="text-xs uppercase tracking-[0.3em] text-[color:var(--text-muted)]">Histórico</p>
      <h1 class="font-heading text-3xl font-semibold text-[color:var(--text)]">Minha atividade</h1>
      <p class="mt-2 text-sm text-[color:var(--text-muted)]">
        Registos cronológicos das suas interações.
      </p>
    </div>

    <BaseCard variant="glass" padding="lg">
      <div class="grid gap-4 md:grid-cols-[1fr,1fr,1fr,auto]">
        <BaseSelect v-model="selectedAction" label="Ação">
          <option v-for="option in actionOptions" :key="option.value" :value="option.value">
            {{ option.label }}
          </option>
        </BaseSelect>
        <BaseInput v-model="dateFrom" type="date" label="De" />
        <BaseInput v-model="dateTo" type="date" label="Até" />
        <div class="flex items-end gap-2">
          <BaseButton variant="outline" :loading="history.loading" @click="applyFilters">
            Filtrar
          </BaseButton>
          <BaseButton variant="ghost" @click="clearFilters">
            Limpar
          </BaseButton>
        </div>
      </div>
    </BaseCard>

    <BaseCard variant="glass" padding="lg">
      <div v-if="history.loading" class="py-8">
        <BaseSpinner />
      </div>
      <div v-else class="space-y-4">
        <AlertBanner v-if="!history.supported" tone="warning">
          Histórico indisponível na API atual.
        </AlertBanner>
        <div
          v-for="event in history.events"
          :key="event.id"
          class="rounded-2xl border border-[color:var(--border)] bg-[color:var(--surface)]/60 px-4 py-3"
        >
          <div class="flex items-center justify-between">
            <p class="text-sm font-semibold text-[color:var(--text)]">{{ event.action }}</p>
            <span class="text-xs text-[color:var(--text-muted)]">{{ formatDateTime(event.createdAt) }}</span>
          </div>
        </div>
        <p v-if="!history.events.length" class="text-xs text-[color:var(--text-muted)]">
          Sem eventos para o período selecionado.
        </p>
      </div>
      <div class="mt-6 flex items-center justify-between text-xs text-[color:var(--text-muted)]">
        <span>Página {{ currentPage }}</span>
        <div class="flex items-center gap-2">
          <BaseButton variant="outline" :disabled="!canPrev" @click="prevPage">
            Anterior
          </BaseButton>
          <BaseButton variant="outline" :disabled="!canNext" @click="nextPage">
            Seguinte
          </BaseButton>
        </div>
      </div>
    </BaseCard>
  </div>
</template>

<script setup lang="ts">
import { formatDateTime } from "@/utils/date";
import type { HistoryEvent } from "@/types/history";

definePageMeta({ title: "Minha atividade" });

const history = useHistoryStore();
const selectedAction = ref("");
const dateFrom = ref("");
const dateTo = ref("");
const currentPage = ref(1);
const pageSize = ref(10);

const KNOWN_ACTIONS = [
  "Login",
  "mudou de password",
  "mudou de foto",
  "subscreveu uma tag",
  "criou uma publicacao",
  "editou uma publicacao",
  "eliminou uma publicacao",
];

const actionOptions = computed(() => {
  const dynamic = history.events.map((event: HistoryEvent) => event.action).filter(Boolean);
  const seen = new Set<string>();
  const actions = [...KNOWN_ACTIONS, ...dynamic].filter((action) => {
    if (seen.has(action)) return false;
    seen.add(action);
    return true;
  });
  return [
    { label: "Todas", value: "" },
    ...actions.map((action) => ({ label: action, value: action })),
  ];
});

const formatApiDate = (date: Date) => date.toISOString().slice(0, 19);

const buildParams = () => {
  const params: { action?: string; from?: string; to?: string; limit?: number; offset?: number } = {};
  if (selectedAction.value) {
    params.action = selectedAction.value;
  }
  if (dateFrom.value) {
    const from = new Date(`${dateFrom.value}T00:00:00`);
    params.from = formatApiDate(from);
  }
  if (dateTo.value) {
    const to = new Date(`${dateTo.value}T23:59:59`);
    params.to = formatApiDate(to);
  }
  params.limit = pageSize.value;
  params.offset = (currentPage.value - 1) * pageSize.value;
  return params;
};

const load = async () => {
  await history.fetchOwn(buildParams());
};

const applyFilters = () => {
  currentPage.value = 1;
  load();
};

const canPrev = computed(() => currentPage.value > 1);
const canNext = computed(() => history.events.length === pageSize.value);

const nextPage = () => {
  if (!canNext.value) return;
  currentPage.value += 1;
  load();
};

const prevPage = () => {
  if (!canPrev.value) return;
  currentPage.value -= 1;
  load();
};

const clearFilters = () => {
  selectedAction.value = "";
  dateFrom.value = "";
  dateTo.value = "";
  currentPage.value = 1;
  load();
};

onMounted(load);
</script>
