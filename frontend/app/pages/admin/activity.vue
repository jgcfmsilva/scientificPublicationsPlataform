<template>
  <div class="space-y-8">
    <div>
      <p class="text-xs uppercase tracking-[0.3em] text-[color:var(--text-muted)]">Auditoria</p>
      <h1 class="font-heading text-3xl font-semibold text-[color:var(--text)]">Atividade na plataforma</h1>
    </div>

    <BaseCard variant="glass" padding="lg">
      <div class="grid gap-4 md:grid-cols-[1.4fr,1fr,1fr,1fr,auto]">
        <BaseInput v-model="username" label="Utilizador" placeholder="username" />
        <BaseSelect v-model="selectedAction" label="Ação">
          <option v-for="option in actionOptions" :key="option.value" :value="option.value">
            {{ option.label }}
          </option>
        </BaseSelect>
        <BaseInput v-model="dateFrom" type="date" label="De" />
        <BaseInput v-model="dateTo" type="date" label="Até" />
        <div class="flex items-end gap-2">
          <BaseButton variant="outline" :loading="history.loading" @click="applyFilters">
            Procurar
          </BaseButton>
          <BaseButton variant="ghost" @click="clearFilters">
            Limpar
          </BaseButton>
        </div>
      </div>
      <div class="mt-4 flex items-center gap-3 text-xs text-[color:var(--text-muted)]">
        <BaseToggle v-model="includeSelf" />
        <span>Incluir a minha atividade</span>
      </div>
    </BaseCard>

    <AlertBanner v-if="!history.supported" tone="warning">
      O backend atual não disponibiliza histórico de atividade.
    </AlertBanner>

    <div v-if="history.loading" class="py-12">
      <BaseSpinner />
    </div>

    <BaseCard v-else variant="glass" padding="lg">
      <ActivityList :items="history.events" />
      <p v-if="!history.events.length" class="mt-4 text-xs text-[color:var(--text-muted)]">
        Sem eventos para o utilizador selecionado.
      </p>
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
import ActivityList from "@/components/dashboard/ActivityList.vue";
import type { HistoryEvent } from "@/types/history";

definePageMeta({ title: "Auditoria", subtitle: "Atividade" });

const route = useRoute();
const auth = useAuthStore();
const history = useHistoryStore();
const username = ref(String(route.query.username || ""));
const selectedAction = ref("");
const dateFrom = ref("");
const dateTo = ref("");
const includeSelf = ref(false);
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
  "criou utilizador",
  "editou utilizador",
  "alterou conta de utilizador",
  "removeu utilizador",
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
  const params: {
    action?: string;
    from?: string;
    to?: string;
    includeSelf?: boolean;
    limit?: number;
    offset?: number;
  } = {};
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
  if (includeSelf.value) {
    params.includeSelf = true;
  }
  params.limit = pageSize.value;
  params.offset = (currentPage.value - 1) * pageSize.value;
  return params;
};

const load = async () => {
  const requesterUsername = auth.user?.username || "";
  if (username.value && !includeSelf.value && requesterUsername === username.value) {
    history.events = [];
    return;
  }
  const params = buildParams();
  if (!username.value) {
    await history.fetchAll(params);
    return;
  }
  await history.fetchByUser(username.value, params);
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
  username.value = "";
  selectedAction.value = "";
  dateFrom.value = "";
  dateTo.value = "";
  includeSelf.value = false;
  currentPage.value = 1;
  load();
};

const resolveQueryValue = (value: string | string[] | null | undefined) => {
  if (Array.isArray(value)) return value[0] || "";
  return value || "";
};

watch(
  () => route.query.username,
  (value: string | string[] | null | undefined) => {
    username.value = resolveQueryValue(value);
    currentPage.value = 1;
    load();
  },
  { immediate: true }
);
</script>
