<template>
  <div class="space-y-4">
    <div v-if="loading" class="py-8">
      <BaseSpinner />
    </div>
    <div
      v-for="process in processes"
      :key="process.id"
      class="rounded-3xl border border-[color:var(--border)] bg-[color:var(--surface)]/80 p-5 shadow-soft"
    >
      <div class="flex flex-wrap items-start justify-between gap-3">
        <div>
          <p class="text-xs uppercase tracking-[0.3em] text-[color:var(--text-muted)]">Processo</p>
          <h3 class="mt-2 text-lg font-semibold text-[color:var(--text)]">#{{ process.id }}</h3>
        </div>
        <BaseBadge :tone="statusTone(process.status)" size="sm">
          {{ formatStatus(process.status) }}
        </BaseBadge>
      </div>
      <div class="mt-4 grid gap-4 text-xs text-[color:var(--text-muted)] md:grid-cols-2">
        <div class="space-y-1">
          <p v-if="process.createdBy">Criado por {{ process.createdBy }}</p>
          <p v-if="process.createdAt">Criado em {{ formatDate(process.createdAt) }}</p>
        </div>
        <div class="space-y-1">
          <p v-if="process.resolvedBy">Resolvido por {{ process.resolvedBy }}</p>
          <p v-if="process.resolvedAt">Resolvido em {{ formatDate(process.resolvedAt) }}</p>
        </div>
      </div>
      <div v-if="process.reason || process.comments" class="mt-4 space-y-2 text-sm text-[color:var(--text-muted)]">
        <p v-if="process.reason"><span class="font-semibold text-[color:var(--text)]">Motivo:</span> {{ process.reason }}</p>
        <p v-if="process.comments"><span class="font-semibold text-[color:var(--text)]">Notas:</span> {{ process.comments }}</p>
      </div>
      <div class="mt-4 flex flex-wrap items-center justify-between gap-3">
        <div v-if="canApproveReject && isPending(process.status)" class="flex flex-wrap items-center gap-3">
          <BaseButton size="sm" :loading="actionLoading" @click="emit('approve', process.id)">
            Aprovar Processo
          </BaseButton>
          <BaseButton size="sm" variant="outline" :loading="actionLoading" @click="emit('reject', process.id)">
            Rejeitar Processo
          </BaseButton>
        </div>
        <BaseButton size="sm" variant="outline" @click="emit('view', process.id)">
          Ver detalhes
        </BaseButton>
      </div>
    </div>
    <p v-if="!loading && !processes.length" class="text-sm text-[color:var(--text-muted)]">
      Sem processos para mostrar.
    </p>
  </div>
</template>

<script setup lang="ts">
import type { PublicationProcess, ProcessStatus } from "@/types/process";

const props = defineProps<{
  processes: PublicationProcess[];
  loading?: boolean;
  canApproveReject?: boolean;
  actionLoading?: boolean;
}>();

const emit = defineEmits<{
  (e: "view", processId: number): void;
  (e: "approve", processId: number): void;
  (e: "reject", processId: number): void;
}>();

const isPending = (status?: ProcessStatus | null) =>
  String(status || "").toUpperCase() === "PENDING" || String(status || "").toUpperCase() === "CORRECTED";

const formatStatus = (status?: ProcessStatus | null) => {
  if (!status) return "Indefinido";
  const map: Record<string, string> = {
    pending: "Pendente de revisão",
    approved: "Aprovado",
    rejected: "Rejeitado",
    corrected: "Corrigido",
    cancelled: "Cancelado",
    PENDING: "Pendente de revisão",
    APPROVED: "Aprovado",
    REJECTED: "Rejeitado",
    CORRECTED: "Corrigido",
    CANCELLED: "Cancelado",
  };
  return map[String(status)] || String(status);
};

const statusTone = (status?: ProcessStatus | null) => {
  const value = String(status || "").toUpperCase();
  if (value === "APPROVED") return "success";
  if (value === "REJECTED") return "danger";
  if (value === "CORRECTED") return "warning";
  if (value === "PENDING") return "info";
  return "neutral";
};

const formatDate = (value?: string | null) => {
  if (!value) return "—";
  const date = new Date(value);
  if (Number.isNaN(date.valueOf())) return value;
  return date.toLocaleDateString("pt-PT", { day: "2-digit", month: "short", year: "numeric" });
};
</script>
