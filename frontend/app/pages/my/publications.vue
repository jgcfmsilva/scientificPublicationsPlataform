<template>
  <div class="space-y-8">
    <div v-if="showList" class="space-y-8">
    <div class="flex flex-wrap items-end justify-between gap-4">
      <div>
        <p class="text-xs uppercase tracking-[0.3em] text-[color:var(--text-muted)]">Gestão</p>
        <h1 class="font-heading text-3xl font-semibold text-[color:var(--text)]">As minhas publicações</h1>
        <p class="mt-2 text-sm text-[color:var(--text-muted)]">
          Acompanhe estado, edições e visibilidade das suas submissões.
        </p>
      </div>
      <BaseButton variant="outline" @click="navigateTo(ROUTE_LINKS.publicationsSubmit)">
        Nova submissão
      </BaseButton>
    </div>

    <BaseCard variant="glass" padding="lg">
      <div class="grid gap-4 md:grid-cols-2">
        <BaseInput v-model="search" label="Pesquisar" placeholder="Título ou autor" />
        <BaseSelect v-model="selectedStatus" label="Estado">
          <option v-for="status in statusOptions" :key="status.value" :value="status.value">
            {{ status.label }}
          </option>
        </BaseSelect>
      </div>
    </BaseCard>

    <div class="space-y-4">
      <BaseCard v-for="publication in filteredPublications" :key="publication.id" variant="glass" padding="lg">
        <div class="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h2 class="text-lg font-semibold text-[color:var(--text)]">{{ publication.title }}</h2>
            <p class="mt-1 text-xs text-[color:var(--text-muted)]">
              {{ formatDateTime(publication.createdAt) }}
            </p>
          </div>
          <div class="flex flex-wrap items-center gap-2">
            <BaseBadge>{{ visibilityLabel(publication.visible) }}</BaseBadge>
            <BaseBadge :tone="statusTone(publication.status)">
              {{ statusLabel(publication.status) }}
            </BaseBadge>
          </div>
        </div>
        <div class="mt-4 flex flex-wrap gap-3">
          <BaseButton size="sm" variant="outline" @click="navigateTo(ROUTE_LINKS.publicationDetails(publication.id))">
            Ver detalhes
          </BaseButton>
          <BaseButton
            size="sm"
            variant="outline"
            @click="navigateTo(ROUTE_LINKS.publicationEdit(publication.id))"
          >
            Editar
          </BaseButton>
          <BaseButton
            size="sm"
            variant="outline"
            @click="navigateTo(ROUTE_LINKS.publicationChangelog(publication.id))">
            Histórico de edições (changelog)
          </BaseButton>
          <BaseButton
            v-if="showMyActivity"
            size="sm"
            variant="outline"
            @click="navigateTo(ROUTE_LINKS.myActivity)"
          >
            Ver atividade
          </BaseButton>
        </div>
      </BaseCard>
    </div>
    </div>
    <NuxtPage v-else />
  </div>
</template>

<script setup lang="ts">
import { ROUTE_LINKS } from "@/router";
import { formatDateTime } from "@/utils/date";

definePageMeta({ title: "Minhas publicações" });

const search = ref("");
const selectedStatus = ref("");
const publicationsStore = usePublicationsStore();
const auth = useAuthStore();
const route = useRoute();

const showList = computed(() => !route.params.id);
const showMyActivity = computed(() => !auth.isAdmin);

const statusOptions = [
  { label: "Todos", value: "" },
  { label: "Visível", value: "VISIBLE" },
  { label: "Oculta", value: "HIDDEN" },
  { label: "Pendente", value: "PENDING" },
  { label: "Ativa", value: "ACTIVE" },
  { label: "Rejeitada", value: "REJECTED" },
  { label: "Arquivada", value: "ARCHIVED" },
];

const statusTone = (status?: string | null) => {
  const value = String(status || "").toUpperCase();

  if (value === "ACTIVE") return "success";
  if (value === "REJECTED") return "danger";
  if (value === "ARCHIVED") return "warning";
  if (value === "DRAFT") return "info";
  if (value === "PENDING_APPROVAL") return "info";
  if (value === "PENDING_AUTHOR") return "info";

  return "neutral";
};

const visibilityLabel = (visible?: boolean) => (visible ? "Visível" : "Oculta");

const statusLabel = (status?: string | null) => {
  const map: Record<string, string> = {
    pending_author: "Por submeter",
    pending_approval: "Pendente de revisão",
    active: "Ativa",
    rejected: "Rejeitada",
    archived: "Arquivada",
    draft: "Rascunho",
  };

  const key = String(status || "").toLowerCase();
  return key ? map[key] || "Sem estado definido" : "Sem estado definido";
};

const filteredPublications = computed(() => {
  const term = search.value.toLowerCase();
  const username = auth.user?.username;
  const list = publicationsStore.items.filter((publication) => {
    const matchesOwner = !username || publication.createdBy === username;
    const matchesTerm = !term || publication.title.toLowerCase().includes(term);
    const statusValue = selectedStatus.value;
    const matchesVisibility =
      !statusValue ||
      (statusValue === "VISIBLE" && publication.visible) ||
      (statusValue === "HIDDEN" && !publication.visible);
    const matchesStatus =
      !statusValue ||
      (["PENDING", "ACTIVE", "REJECTED", "ARCHIVED"].includes(statusValue) &&
        publication.status?.toUpperCase() === statusValue);
    return matchesOwner && matchesTerm && (matchesVisibility || matchesStatus);
  });
  return list;
});

onMounted(() => {
  if (!publicationsStore.items.length) {
    publicationsStore.fetchPublications();
  }
});
</script>
