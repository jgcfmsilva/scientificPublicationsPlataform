<template>
  <div class="space-y-8">
    <div class="flex flex-wrap items-end justify-between gap-4">
      <div>
        <p class="text-xs uppercase tracking-[0.3em] text-[color:var(--text-muted)]">Histórico</p>
        <h1 class="font-heading text-3xl font-semibold text-[color:var(--text)]">Histórico de edições</h1>
        <p class="mt-2 text-sm text-[color:var(--text-muted)]">
          {{ publicationSubtitle }}
        </p>
      </div>
      <div class="flex flex-wrap items-center gap-2">
        <BaseButton variant="outline" @click="navigateTo(ROUTE_LINKS.myPublications)">
          Voltar
        </BaseButton>
        <BaseButton variant="outline" :loading="loading" @click="fetchChangeLog">
          Atualizar
        </BaseButton>
      </div>
    </div>

    <BaseCard variant="glass" padding="lg">
      <div class="grid gap-4 md:grid-cols-2 lg:grid-cols-4">
        <BaseInput v-model="filters.term" label="Pesquisar" placeholder="Descrição, ação, campo..." />
        <BaseSelect v-model="filters.action" label="Ação">
          <option v-for="option in actionOptions" :key="option.value" :value="option.value">
            {{ option.label }}
          </option>
        </BaseSelect>
        <BaseInput v-model="filters.user" label="Utilizador" placeholder="Nome ou username" />
        <div class="grid gap-4 md:grid-cols-2">
          <BaseInput v-model="filters.startDate" label="Desde" type="date" />
          <BaseInput v-model="filters.endDate" label="Até" type="date" />
        </div>
      </div>
      <div class="mt-4 flex flex-wrap items-center gap-2 text-xs text-[color:var(--text-muted)]">
        <span>{{ filteredLogs.length }} registo{{ filteredLogs.length === 1 ? "" : "s" }}</span>
        <span>-</span>
        <span v-if="filtersActive">Filtros ativos</span>
        <BaseButton v-if="filtersActive" size="sm" variant="ghost" @click="resetFilters">
          Limpar filtros
        </BaseButton>
      </div>
    </BaseCard>

    <AlertBanner v-if="error" tone="error">{{ error }}</AlertBanner>

    <BaseCard variant="glass" padding="lg">
      <div v-if="loading" class="py-8">
        <BaseSpinner />
      </div>
      <div v-else class="space-y-4">
        <div
          v-for="log in filteredLogs"
          :key="log.id"
          class="rounded-2xl border border-[color:var(--border)] bg-[color:var(--surface)]/70 px-4 py-4"
        >
          <div class="flex flex-wrap items-start justify-between gap-3">
            <div>
              <div class="flex flex-wrap items-center gap-2">
                <BaseBadge size="sm" :tone="actionTone(log.action)">
                  {{ formatAction(log.action) }}
                </BaseBadge>
                <span class="text-xs text-[color:var(--text-muted)]">
                  {{ log.changedByName || log.changedByUsername || "Utilizador" }}
                </span>
              </div>
              <p class="mt-2 text-sm text-[color:var(--text)]">
                {{ log.description || "Sem descrição." }}
              </p>
            </div>
            <span class="text-xs text-[color:var(--text-muted)]">
              {{ formatDateTime(log.changedAt) }}
            </span>
          </div>
          <div v-if="parseFields(log.fieldsJson).length" class="mt-3 text-xs text-[color:var(--text-muted)]">
            <p class="font-semibold text-[color:var(--text)]">Alterações</p>
            <div class="mt-2 space-y-1">
              <p v-for="(entry, idx) in parseFields(log.fieldsJson)" :key="`${log.id}-${idx}`">
                {{ entry.field || "Campo" }}: {{ entry.oldValue ?? "-" }} -> {{ entry.newValue ?? "-" }}
              </p>
            </div>
          </div>
        </div>
        <p v-if="!filteredLogs.length" class="text-sm text-[color:var(--text-muted)]">
          Sem registos para os filtros selecionados.
        </p>
      </div>
    </BaseCard>
  </div>
</template>

<script setup lang="ts">
import { ROUTE_LINKS } from "@/router";
import { changeLogService } from "@/services/changelog/changelog.service";
import { publicationsService } from "@/services/publications/publications.service";
import type { ChangeLogEntry } from "@/types/process";
import type { Publication } from "@/types/publication";
import { formatDateTime } from "@/utils/date";

definePageMeta({ title: "Histórico de edições" });

const route = useRoute();

const publication = ref<Publication | null>(null);
const logs = ref<ChangeLogEntry[]>([]);
const loading = ref(false);
const error = ref("");

const filters = reactive({
  term: "",
  action: "",
  user: "",
  startDate: "",
  endDate: "",
});

const publicationId = computed(() => Number(route.params.id));

const publicationSubtitle = computed(() => {
  if (publication.value?.title) return publication.value.title;
  if (publicationId.value) return `Publicação #${publicationId.value}`;
  return "Histórico de alterações da publicação.";
});

const actionOptions = computed(() => {
  const actions = Array.from(
    new Set(logs.value.map((log) => log.action).filter(Boolean))
  ) as string[];
  return [
    { label: "Todas", value: "" },
    ...actions.map((action) => ({
      label: formatAction(action),
      value: action,
    })),
  ];
});

const filtersActive = computed(() =>
  Boolean(filters.term || filters.action || filters.user || filters.startDate || filters.endDate)
);

const resetFilters = () => {
  filters.term = "";
  filters.action = "";
  filters.user = "";
  filters.startDate = "";
  filters.endDate = "";
};

const formatAction = (action?: string | null) => {
  if (!action) return "Ação";
  const normalized = String(action).toUpperCase();
  const labels: Record<string, string> = {
    CREATE: "Criação",
    UPDATE: "Atualização",
    DELETE: "Eliminação",
    SUBMIT: "Submissão",
    UPDATE_TAGS: "Atualização de tags",
    UPDATE_STATUS: "Alteração de estado",
    UPDATE_VISIBILITY: "Visibilidade",
  };
  if (labels[normalized]) return labels[normalized];
  const label = normalized.replace(/_/g, " ").toLowerCase();
  return label.charAt(0).toUpperCase() + label.slice(1);
};

const actionTone = (action?: string | null) => {
  const normalized = String(action || "").toUpperCase();
  if (normalized === "CREATE") return "success";
  if (normalized === "DELETE") return "danger";
  if (normalized === "SUBMIT") return "warning";
  if (normalized.startsWith("UPDATE")) return "info";
  return "neutral";
};

const parseFields = (fieldsJson?: string | null) => {
  if (!fieldsJson) return [] as { field?: string; oldValue?: string; newValue?: string }[];
  try {
    const parsed = JSON.parse(fieldsJson);
    if (!Array.isArray(parsed)) return [];
    return parsed.map((entry: any) => ({
      field: entry?.field,
      oldValue: entry?.oldValue,
      newValue: entry?.newValue,
    }));
  } catch {
    return [];
  }
};

const filteredLogs = computed(() => {
  const term = filters.term.trim().toLowerCase();
  const action = filters.action;
  const user = filters.user.trim().toLowerCase();
  const start = filters.startDate ? new Date(filters.startDate).getTime() : null;
  const end = filters.endDate ? new Date(filters.endDate).getTime() + 24 * 60 * 60 * 1000 - 1 : null;

  return logs.value.filter((log) => {
    const haystack = [
      log.description,
      log.action,
      log.changedByName,
      log.changedByUsername,
      log.fieldsJson,
    ]
      .filter(Boolean)
      .join(" ")
      .toLowerCase();

    const matchesTerm = !term || haystack.includes(term);
    const matchesAction = !action || String(log.action || "").toUpperCase() === action.toUpperCase();
    const matchesUser =
      !user ||
      String(log.changedByName || log.changedByUsername || "")
        .toLowerCase()
        .includes(user);

    const changedAt = log.changedAt ? new Date(log.changedAt).getTime() : null;
    const matchesStart = !start || (changedAt ? changedAt >= start : false);
    const matchesEnd = !end || (changedAt ? changedAt <= end : false);

    return matchesTerm && matchesAction && matchesUser && matchesStart && matchesEnd;
  });
});

const fetchPublication = async () => {
  if (!publicationId.value) return;
  try {
    publication.value = await publicationsService.getPublication(publicationId.value);
  } catch {
    publication.value = null;
  }
};

const fetchChangeLog = async () => {
  if (!publicationId.value) return;
  loading.value = true;
  error.value = "";
  try {
    logs.value = await changeLogService.listByPublication(publicationId.value);
  } catch (err) {
    error.value = "Não foi possível carregar o histórico.";
  } finally {
    loading.value = false;
  }
};

onMounted(async () => {
  await fetchPublication();
  await fetchChangeLog();
});
</script>
