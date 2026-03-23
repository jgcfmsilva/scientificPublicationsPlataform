<template>
  <div class="space-y-8">
    <div class="flex flex-wrap items-end justify-between gap-4">
      <div>
        <p class="text-xs uppercase tracking-[0.3em] text-[color:var(--text-muted)]">Processos</p>
        <h1 class="font-heading text-3xl font-semibold text-[color:var(--text)]">Processos de publicação</h1>
        <p class="mt-2 text-sm text-[color:var(--text-muted)]">
          Acompanhe os processos de aprovação de publicações.
        </p>
      </div>
    </div>

    <BaseCard variant="glass" padding="lg">
      <div class="grid gap-4 md:grid-cols-[1fr,1fr,auto]">
        <BaseSelect v-model="filters.status" label="Estado">
          <option v-for="option in statusOptions" :key="option.value" :value="option.value">
            {{ option.label }}
          </option>
        </BaseSelect>
        <BaseInput v-model="filters.publicationId" label="ID da publicação" placeholder="Opcional" />
        <div class="flex items-end">
          <BaseButton variant="outline" :loading="loading" @click="fetchProcesses">Filtrar</BaseButton>
        </div>
      </div>
      <p v-if="error" class="mt-4 text-xs text-[color:var(--text-muted)]">{{ error }}</p>
    </BaseCard>

    <div class="grid gap-4 md:grid-cols-2">
      <BaseCard v-for="process in processes" :key="process.id" variant="glass" padding="lg"
        class="transition-all duration-200 hover:-translate-y-1">
        <div class="flex items-start justify-between gap-3">
          <div>
            <p class="text-xs uppercase tracking-[0.3em] text-[color:var(--text-muted)]">Processo</p>
            <h2 class="mt-2 text-lg font-semibold text-[color:var(--text)]">#{{ process.id }}</h2>
            <p class="mt-1 text-xs text-[color:var(--text-muted)]">
              {{ process.publicationTitle || "Publicação sem título" }}
            </p>
          </div>
          <BaseBadge :tone="statusTone(process.status)">{{ formatStatus(process.status) }}</BaseBadge>
        </div>
        <div class="mt-4 space-y-1 text-xs text-[color:var(--text-muted)]">
          <p v-if="process.createdBy">Criado por {{ process.createdBy }}</p>
          <p v-if="process.createdAt">Criado em {{ formatDate(process.createdAt) }}</p>
          <p v-if="process.resolvedAt">Resolvido em {{ formatDate(process.resolvedAt) }}</p>
        </div>
        <div class="mt-4 gap-3 flex">
          <BaseButton size="sm" variant="outline"
            @click="navigateTo(ROUTE_LINKS.moderationPublicationDetails(process.id))">
            Ver detalhes
          </BaseButton>
          <BaseButton v-if="process.publicationId" size="sm" variant="outline"
            @click.stop="navigateTo(ROUTE_LINKS.publicationDetails(process.publicationId))">
            Ver publicação
          </BaseButton>
        </div>
      </BaseCard>
    </div>

    <p v-if="!loading && !processes.length" class="text-sm text-[color:var(--text-muted)]">
      Sem processos para mostrar.
    </p>
  </div>
</template>

<script setup lang="ts">
import { ROUTE_LINKS } from "@/router";
import { processesService } from "@/services/processes/processes.service";
import type { ProcessFilters, ProcessStatus, PublicationProcess } from "@/types/process";

definePageMeta({ title: "Processos" });

const route = useRoute();
const processes = ref<PublicationProcess[]>([]);
const loading = ref(false);
const error = ref("");

const filters = reactive<ProcessFilters>({
  status: "ALL",
  publicationId: "",
});

const statusOptions = [
  { label: "Todos", value: "ALL" },
  { label: "Pendente de revisão", value: "PENDING" },
  { label: "Aprovado", value: "APPROVED" },
  { label: "Rejeitado", value: "REJECTED" },
  { label: "Corrigido", value: "CORRECTED" },
  { label: "Cancelado", value: "CANCELLED" },
];

const formatStatus = (status?: ProcessStatus | null) => {
  if (!status) return "Indefinido";
  const normalized = String(status).toLowerCase();
  const map: Record<string, string> = {
    pending: "Pendente de revisão",
    approved: "Aprovado",
    rejected: "Rejeitado",
    corrected: "Corrigido",
    cancelled: "Cancelado",
  };
  return map[normalized] || String(status);
};

const statusTone = (status?: ProcessStatus | null) => {
  if (!status) return "neutral";
  const normalized = String(status).toLowerCase();
  if (normalized === "approved") return "success";
  if (normalized === "rejected") return "danger";
  if (normalized === "corrected") return "warning";
  if (normalized === "pending") return "info";
  return "neutral";
};

const formatDate = (value?: string | null) => {
  if (!value) return "—";
  const date = new Date(value);
  if (Number.isNaN(date.valueOf())) return value;
  return date.toLocaleDateString("pt-PT", { day: "2-digit", month: "short", year: "numeric" });
};

const applyQueryFilters = () => {
  if (typeof route.query.status === "string") {
    filters.status = route.query.status as ProcessStatus;
  }
  if (typeof route.query.publicationId === "string") {
    filters.publicationId = route.query.publicationId;
  }
};

const fetchProcesses = async () => {
  loading.value = true;
  error.value = "";
  try {
    const data = await processesService.getMyProcesses(filters);
    processes.value = data;
  } catch (err) {
    error.value = "Não foi possível carregar os processos.";
  } finally {
    loading.value = false;
  }
};

onMounted(async () => {
  applyQueryFilters();
  await fetchProcesses();
});
</script>
