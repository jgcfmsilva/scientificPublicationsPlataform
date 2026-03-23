<template>
  <div class="space-y-8">
    <div class="flex flex-wrap items-end justify-between gap-4">
      <div>
        <p class="text-xs uppercase tracking-[0.3em] text-[color:var(--text-muted)]">Repositório</p>
        <h1 class="font-heading text-3xl font-semibold text-[color:var(--text)]">Publicações</h1>
        <p class="mt-2 text-sm text-[color:var(--text-muted)]">
          Pesquise, filtre e explore publicações por área, data e relevância.
        </p>
      </div>
      <BaseButton v-if="canCreate" @click="navigateTo(ROUTE_LINKS.publicationCreate)">
        Nova publicação
      </BaseButton>
    </div>

    <BaseCard variant="glass" padding="lg" class="flex flex-wrap items-center justify-between gap-4">
      <div class="space-y-1">
        <p class="text-xs uppercase tracking-[0.3em] text-[color:var(--text-muted)]">Pesquisa</p>
        <p class="text-sm text-[color:var(--text-muted)] line-clamp-2">
          {{ filtersSummary }}
        </p>
      </div>
      <div class="flex items-center gap-2">
        <BaseButton v-if="hasActiveFilters" size="sm" variant="outline" @click="resetFilters">
          Limpar
        </BaseButton>
        <BaseButton size="sm" @click="filtersOpen = true">Pesquisar</BaseButton>
      </div>
    </BaseCard>
    <AlertBanner v-if="error" tone="error">{{ error }}</AlertBanner>

    <BaseModal :open="filtersOpen" title="Pesquisar publicações"
      subtitle="Use todos os filtros disponíveis para refinar resultados." panel-class="max-w-5xl"
      content-class="max-h-[70vh] overflow-y-auto pr-1" @close="filtersOpen = false">
      <PublicationsFilters
        :model-value="filters"
        :areas="areas"
        :status-options="statusOptions"
        :filter-by-options="filterByOptions"
        :order-by-options="orderByOptions"
        :loading="loading"
        :show-status-filter="canViewStatus"
        @apply="applyFilters"
        @reset="resetFilters"
      />
    </BaseModal>

    <div class="flex flex-wrap items-center justify-between gap-4">
      <div class="flex items-center gap-2 text-xs text-[color:var(--text-muted)]">
        <span>{{ visiblePublications.length }} resultados</span>
        <span>·</span>
        <span>Página {{ currentPage }} de {{ totalPages }}</span>
      </div>
      <div class="flex flex-wrap items-center gap-2">
        <BaseSelect v-model="viewMode" label="Vista">
          <option value="grid">Cards</option>
          <option value="table">Tabela</option>
        </BaseSelect>
        <BaseSelect v-model="pageSize" label="Por pagina">
          <option v-for="size in pageSizes" :key="size" :value="String(size)">{{ size }}</option>
        </BaseSelect>
      </div>
    </div>

    <div v-if="loading" class="py-12">
      <BaseSpinner />
    </div>
    <div v-else>
      <div v-if="viewMode === 'grid'" class="grid gap-4 md:grid-cols-2">
        <PublicationCard
          v-for="publication in pagedPublications"
          :key="publication.id"
          :publication="publication"
          :show-status="canViewStatus"
        />
      </div>
      <BaseTable v-else>
        <template #head>
          <tr>
            <th class="px-4 py-3 text-xs uppercase tracking-[0.2em]">Título</th>
            <th class="px-4 py-3 text-xs uppercase tracking-[0.2em]">Autor</th>
            <th class="px-4 py-3 text-xs uppercase tracking-[0.2em]">Área</th>
            <th class="px-4 py-3 text-xs uppercase tracking-[0.2em]">Tags</th>
            <th class="px-4 py-3 text-xs uppercase tracking-[0.2em]">Data</th>
            <th v-if="canViewStatus" class="px-4 py-3 text-xs uppercase tracking-[0.2em]">Estado</th>
            <th class="px-4 py-3 text-xs uppercase tracking-[0.2em]">Rating</th>
            <th class="px-4 py-3 text-xs uppercase tracking-[0.2em]">Comentários</th>
            <th class="px-4 py-3 text-xs uppercase tracking-[0.2em]"></th>
          </tr>
        </template>
        <tr v-for="publication in pagedPublications" :key="publication.id" class="border-t border-ink-200">
          <td class="px-4 py-3 font-semibold text-ink-900">{{ publication.title }}</td>
          <td class="px-4 py-3 text-ink-800">{{ publication.author || "—" }}</td>
          <td class="px-4 py-3 text-ink-800">{{ publication.scientificArea || "—" }}</td>
          <td class="px-4 py-3 text-ink-800">
            {{ publication.tags?.length ? publication.tags.join(", ") : "—" }}
          </td>
          <td class="px-4 py-3 text-ink-800">{{ formatDateTime(publication.createdAt) }}</td>
          <td v-if="canViewStatus" class="px-4 py-3 text-ink-800">
            <BaseBadge :tone="statusTone(publication.status)" size="sm">
              {{ statusLabel(publication.status) }}
            </BaseBadge>
          </td>
          <td class="px-4 py-3 text-ink-800">{{ (publication.averageRating ?? 0).toFixed(1) }}</td>
          <td class="px-4 py-3 text-ink-800">
            {{ publication.commentCount ?? publication.comments?.length ?? 0 }}
          </td>
          <td class="px-4 py-3 text-right">
            <BaseButton size="sm" variant="outline" @click="navigateTo(ROUTE_LINKS.publicationDetails(publication.id))">
              Ver detalhes
            </BaseButton>
          </td>
        </tr>
      </BaseTable>

      <p v-if="!pagedPublications.length" class="mt-6 text-sm text-[color:var(--text-muted)]">
        Não foram encontradas publicações com os filtros aplicados.
      </p>
    </div>

    <div class="flex flex-wrap items-center justify-between gap-4">
      <div class="text-xs text-[color:var(--text-muted)]">
        A mostrar {{ pagedPublications.length }} de {{ visiblePublications.length }}
      </div>
      <div class="flex items-center gap-2">
        <BaseButton variant="outline" size="sm" :disabled="currentPage <= 1" @click="previousPage">
          Anterior
        </BaseButton>
        <BaseButton variant="outline" size="sm" :disabled="currentPage >= totalPages" @click="nextPage">
          Seguinte
        </BaseButton>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import type { PublicationFilters } from "@/types/publication";
import type { PublicationFiltersForm } from "@/types/publications";
import type { ScientificAreaOption } from "@/types/scientific-area";
import { scientificAreasService } from "@/services/scientific-areas/scientific-areas.service";
import { ROUTE_LINKS } from "@/router";
import { CAPABILITIES } from "@/config/capabilities";
import { can } from "@/utils/access/can";
import PublicationsFilters from "@/components/publications/PublicationsFilters.vue";
import PublicationCard from "@/components/publications/PublicationCard.vue";
import { formatDateTime } from "@/utils/date";

definePageMeta({ title: "Publicações" });

const route = useRoute();
const router = useRouter();
const auth = useAuthStore();
const publications = usePublicationsStore();

const areas = ref<ScientificAreaOption[]>([]);
const loading = ref(false);
const error = ref("");

const canCreate = computed(() => can(auth.role, CAPABILITIES.CAN_CREATE_PUBLICATIONS));
const canViewHidden = computed(() => can(auth.role, CAPABILITIES.CAN_VIEW_HIDDEN_PUBLICATIONS));
const canViewStatus = computed(() => can(auth.role, CAPABILITIES.CAN_MODERATE_PUBLICATIONS));

const statusOptions = [
  { label: "Todos", value: "ALL" },
  { label: "Pendente de Aprovação", value: "pending_approval" },
  { label: "Por submeter", value: "pending_author" },
  { label: "Ativa", value: "active" },
  { label: "Rejeitada", value: "rejected" },
  { label: "Arquivada", value: "archived" },
];

const filterByOptions = [
  { label: "Selecionar", value: "" },
  { label: "Média de rating", value: "rating_average" },
  { label: "Número de comentários", value: "comment_number" },
  { label: "Número de ratings", value: "rating_number" },
];

const orderByOptions = [
  { label: "Selecionar", value: "" },
  { label: "Média de rating", value: "rating_average" },
  { label: "Número de comentários", value: "comment_number" },
  { label: "Número de ratings", value: "rating_number" },
];

const emptyFilters: PublicationFiltersForm = {
  title: "",
  author: "",
  tag: "",
  scientificArea: "",
  status: "ALL",
  startDate: "",
  endDate: "",
  filterBy: "",
  min: "",
  max: "",
  orderBy: "",
  orderDir: "DESC",
};

const filters = ref<PublicationFiltersForm>({ ...emptyFilters });
const filtersOpen = ref(false);

const viewMode = ref<"grid" | "table">("grid");
const pageSizes = [6, 12, 24];
const pageSize = ref(String(pageSizes[1]));
const currentPage = ref(1);

const totalPages = computed(() => {
  const total = Math.ceil(visiblePublications.value.length / Number(pageSize.value || 1));
  return Math.max(total, 1);
});

const visiblePublications = computed(() => {
  if (canViewHidden.value) return publications.items;
  return publications.items.filter(
    (publication) => publication.visible && publication.status === "active"
  );
});

const pagedPublications = computed(() => {
  const size = Number(pageSize.value || 1);
  const start = (currentPage.value - 1) * size;
  return visiblePublications.value.slice(start, start + size);
});

const statusLabel = (status?: string | null) => {
  if (status === "active") return "Ativa";
  if (status === "pending_approval") return "Pendente de Aprovação";
  if (status === "pending_author") return "Por submeter";
  if (status === "rejected") return "Rejeitada";
  if (status === "archived") return "Arquivada";
  return "Indefinida";
};

const statusTone = (status?: string | null) => {
  if (status === "active") return "success";
  if (status === "rejected") return "warning";
  if (status === "archived") return "neutral";
  if (status === "pending_approval") return "info";
  return "neutral";
};

const getOptionLabel = (options: { label: string; value: string }[], value: string) =>
  options.find((option) => option.value === value)?.label || value;

const hasActiveFilters = computed(() => {
  const form = filters.value;
  return Boolean(
    form.title ||
    form.author ||
    form.tag ||
    form.scientificArea ||
    (canViewStatus.value && form.status && form.status !== "ALL") ||
    form.startDate ||
    form.endDate ||
    form.filterBy ||
    form.min ||
    form.max ||
    form.orderBy
  );
});

const filtersSummary = computed(() => {
  const form = filters.value;
  const parts: string[] = [];

  if (form.title) parts.push(`Título: ${form.title}`);
  if (form.author) parts.push(`Autor: ${form.author}`);
  if (form.tag) parts.push(`Tag: ${form.tag}`);
  if (form.scientificArea) parts.push(`Área: ${form.scientificArea}`);
  if (canViewStatus.value && form.status && form.status !== "ALL") {
    parts.push(`Estado: ${getOptionLabel(statusOptions, form.status)}`);
  }
  if (form.startDate || form.endDate) {
    parts.push(`Datas: ${form.startDate || "—"} → ${form.endDate || "—"}`);
  }
  if (form.filterBy) {
    const label = getOptionLabel(filterByOptions, form.filterBy);
    const min = form.min || "—";
    const max = form.max || "—";
    parts.push(`Métricas: ${label} (${min}–${max})`);
  }
  if (form.orderBy) {
    const label = getOptionLabel(orderByOptions, form.orderBy);
    parts.push(`Ordenação: ${label} ${form.orderDir}`);
  }

  if (!parts.length) return "Sem filtros aplicados.";
  return parts.join(" · ");
});

const parseQuery = (query: Record<string, unknown>): PublicationFiltersForm => ({
  title: typeof query.title === "string" ? query.title : "",
  author: typeof query.author === "string" ? query.author : "",
  tag: typeof query.tag === "string" ? query.tag : "",
  scientificArea: typeof query.scientificArea === "string" ? query.scientificArea : "",
  status:
    canViewStatus.value && typeof query.status === "string"
      ? (query.status as PublicationFiltersForm["status"])
      : "ALL",
  startDate: typeof query.startDate === "string" ? query.startDate : "",
  endDate: typeof query.endDate === "string" ? query.endDate : "",
  filterBy: typeof query.filterBy === "string" ? (query.filterBy as PublicationFiltersForm["filterBy"]) : "",
  min: typeof query.min === "string" ? query.min : "",
  max: typeof query.max === "string" ? query.max : "",
  orderBy: typeof query.orderBy === "string" ? (query.orderBy as PublicationFiltersForm["orderBy"]) : "",
  orderDir:
    typeof query.orderDir === "string" && query.orderDir.toUpperCase() === "ASC" ? "ASC" : "DESC",
});

const toApiFilters = (form: PublicationFiltersForm): PublicationFilters => {
  const payload: PublicationFilters = {};
  if (form.title) payload.title = form.title;
  if (form.author) payload.author = form.author;
  if (form.tag) payload.tag = form.tag;
  if (form.scientificArea) payload.scientificArea = form.scientificArea;
  if (canViewStatus.value && form.status && form.status !== "ALL") payload.status = form.status;
  if (form.startDate) payload.startDate = form.startDate;
  if (form.endDate) payload.endDate = form.endDate;
  if (form.filterBy) payload.filterBy = form.filterBy;
  if (form.min) {
    const value = Number(form.min);
    if (!Number.isNaN(value)) payload.min = value;
  }
  if (form.max) {
    const value = Number(form.max);
    if (!Number.isNaN(value)) payload.max = value;
  }
  if (form.orderBy) {
    payload.orderBy = form.orderBy;
    payload.orderDir = form.orderDir;
  }
  return payload;
};

const buildQuery = (form: PublicationFiltersForm) => {
  const query: Record<string, string> = {};
  if (form.title) query.title = form.title;
  if (form.author) query.author = form.author;
  if (form.tag) query.tag = form.tag;
  if (form.scientificArea) query.scientificArea = form.scientificArea;
  if (canViewStatus.value && form.status && form.status !== "ALL") query.status = form.status;
  if (form.startDate) query.startDate = form.startDate;
  if (form.endDate) query.endDate = form.endDate;
  if (form.filterBy) query.filterBy = form.filterBy;
  if (form.min) query.min = form.min;
  if (form.max) query.max = form.max;
  if (form.orderBy) {
    query.orderBy = form.orderBy;
    query.orderDir = form.orderDir;
  }
  return query;
};

const fetchPublications = async (form: PublicationFiltersForm) => {
  loading.value = true;
  error.value = "";
  try {
    await publications.fetchPublications(toApiFilters(form));
  } catch (err) {
    error.value = "Não foi possível carregar publicações.";
  } finally {
    loading.value = false;
  }
};

const applyFilters = (nextFilters: PublicationFiltersForm) => {
  router.replace({ query: buildQuery(nextFilters) });
  filtersOpen.value = false;
};

const resetFilters = () => {
  router.replace({ query: {} });
  filtersOpen.value = false;
};

const loadAreas = async () => {
  areas.value = await scientificAreasService.list();
};

const nextPage = () => {
  if (currentPage.value < totalPages.value) currentPage.value += 1;
};

const previousPage = () => {
  if (currentPage.value > 1) currentPage.value -= 1;
};

watch(
  () => route.query,
  async (query) => {
    const parsed = parseQuery(query);
    filters.value = parsed;
    currentPage.value = 1;
    await fetchPublications(parsed);
  },
  { immediate: true }
);

watch(
  () => pageSize.value,
  () => {
    currentPage.value = 1;
  }
);

onMounted(loadAreas);
</script>
