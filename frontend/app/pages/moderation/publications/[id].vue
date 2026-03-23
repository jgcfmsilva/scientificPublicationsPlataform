<template>
  <div class="space-y-8">
    <div class="flex flex-wrap items-center justify-between gap-4">
      <div>
        <p class="text-xs uppercase tracking-[0.3em] text-[color:var(--text-muted)]">Processo</p>
        <h1 class="font-heading text-3xl font-semibold text-[color:var(--text)]">#{{ process?.id || "—" }}</h1>
        <p class="mt-2 text-sm text-[color:var(--text-muted)]">
          {{ process?.publicationTitle || "Publicação não identificada" }}
        </p>
      </div>
      <BaseBadge :tone="statusTone(process?.status)">
        {{ formatStatus(process?.status) }}
      </BaseBadge>
    </div>

    <BaseCard variant="glass" padding="lg">
      <div class="grid gap-6 md:grid-cols-2">
        <div class="space-y-2 text-sm text-[color:var(--text-muted)]">
          <p><span class="font-semibold text-[color:var(--text)]">Publicação:</span> {{ process?.publicationId || "—" }}
          </p>
          <p><span class="font-semibold text-[color:var(--text)]">Criado por:</span> {{ process?.createdBy || "—" }}</p>
          <p><span class="font-semibold text-[color:var(--text)]">Criado em:</span> {{ formatDate(process?.createdAt) }}
          </p>
        </div>
        <div class="space-y-2 text-sm text-[color:var(--text-muted)]">
          <p><span class="font-semibold text-[color:var(--text)]">Resolvido por:</span> {{ process?.resolvedBy || "—" }}
          </p>
          <p><span class="font-semibold text-[color:var(--text)]">Resolvido em:</span> {{
            formatDate(process?.resolvedAt) }}</p>
          <p><span class="font-semibold text-[color:var(--text)]">Estado:</span> {{ formatStatus(process?.status) }}</p>
        </div>
      </div>
      <div v-if="process?.reason || process?.comments" class="mt-6 space-y-3 text-sm text-[color:var(--text-muted)]">
        <div v-if="process?.reason">
          <p class="font-semibold text-[color:var(--text)]">Motivo</p>
          <p>{{ process?.reason }}</p>
        </div>
        <div v-if="process?.comments">
          <p class="font-semibold text-[color:var(--text)]">Observações</p>
          <p>{{ process?.comments }}</p>
        </div>
      </div>
      <AlertBanner v-if="error" tone="error" class="mt-6">{{ error }}</AlertBanner>
    </BaseCard>

    <BaseCard v-if="process?.changeLog" variant="glass" padding="lg">
      <div class="flex flex-wrap items-start justify-between gap-4">
        <div>
          <h2 class="font-heading text-xl font-semibold text-[color:var(--text)]">Alterações submetidas</h2>
          <p class="mt-2 text-xs text-[color:var(--text-muted)]">
            {{ changeLogSummary }}
          </p>
        </div>
        <span class="text-xs text-[color:var(--text-muted)]">
          {{ formatDate(process?.changeLog?.changedAt) }}
        </span>
      </div>
      <div v-if="changeEntries.length" class="mt-4 space-y-3">
        <div
          v-for="(entry, index) in changeEntries"
          :key="`${entry.field || 'field'}-${index}`"
          class="rounded-2xl border border-[color:var(--border)] bg-[color:var(--surface)]/70 p-4 text-sm text-[color:var(--text-muted)]"
        >
          <template v-if="entry.field === 'contentText'">
            <h2 class="font-heading text-xl font-semibold text-[color:var(--text)]">Conteúdo Antigo</h2>
            <div
              class="mt-10 text-sm text-[color:var(--text-muted)] publication-content"
              v-html="entry.oldValue"
            />
            <h2 class="mt-10 font-heading text-xl font-semibold text-[color:var(--text)]">Conteúdo Novo</h2>
            <div
              class="mt-10 text-sm text-[color:var(--text-muted)] publication-content"
              v-html="entry.newValue"
            />
          </template>
          <template v-else>
            <p class="font-semibold text-[color:var(--text)]">{{ entry.field === 'abstractText' ? 'Resumo' : entry.field === 'title' ? 'Título' : entry.field || "Campo" }}</p>
            <p class="mt-2 text-xs uppercase tracking-[0.2em] text-[color:var(--text-muted)]">Anterior</p>
            <p class="text-sm text-[color:var(--text)]">{{ entry.oldValue || "—" }}</p>
            <p class="mt-3 text-xs uppercase tracking-[0.2em] text-[color:var(--text-muted)]">Novo</p>
            <p class="text-sm text-[color:var(--text)]">{{ entry.newValue || "—" }}</p>
          </template>
        </div>
      </div>
      <p v-else class="mt-4 text-sm text-[color:var(--text-muted)]">
        Sem alterações detalhadas registadas.
      </p>
    </BaseCard>

    <div class="flex justify-start gap-3">
      <BaseButton variant="primary" @click="navigateTo(ROUTE_LINKS.moderationPublications)">
        Voltar aos processos
      </BaseButton>
      <template v-if="process?.id && isPending(process?.status)">
        <BaseButton
          variant="success"
          :disabled="isUpdating"
          :loading="isUpdating"
          @click="approvePublication(process?.id)"
        >
          Aprovar Processo
        </BaseButton>
        <BaseButton
          variant="danger"
          :disabled="isUpdating"
          :loading="isUpdating"
          @click="openRejectModal(process?.id)"
        >
          Rejeitar Processo
        </BaseButton>
      </template>
    </div>

    <BaseModal
      :open="rejectOpen"
      title="Rejeitar processo"
      subtitle="Indique o motivo e comentários."
      subtitle-class="text-ink-800"
      @close="rejectOpen = false"
    >
      <div class="space-y-4">
        <BaseTextarea v-model="rejectReason" label="Motivo" placeholder="Ex.: Bastantes erros ortográficos no texto" :rows="3" />
        <BaseTextarea v-model="rejectComments" label="Comentários" placeholder="Observações adicionais" :rows="4" />
        <div class="flex justify-end gap-2">
          <BaseButton variant="danger" @click="rejectOpen = false">Cancelar</BaseButton>
          <BaseButton :loading="actionLoading" @click="confirmReject">Confirmar rejeição</BaseButton>
        </div>
      </div>
  </BaseModal>
  </div>
</template>

<script setup lang="ts">
import { ROUTE_LINKS } from "@/router";
import { processesService } from "@/services/processes/processes.service";
import type { ChangeLogEntry, ProcessStatus, PublicationProcess } from "@/types/process";
import { publicationsService } from "~/services";

definePageMeta({ title: "Detalhe do processo" });

const route = useRoute();
const ui = useUiStore();
const process = ref<PublicationProcess | null>(null);
const error = ref("");
const isUpdating = ref(false);
const rejectOpen = ref(false);
const rejectReason = ref("");
const rejectComments = ref("");
const actionLoading = ref(false);
const rejectProcessId = ref<number | null>(null);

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

const isPending = (status?: ProcessStatus | null) => {
  const value = String(status || "").toUpperCase();
  return value === "PENDING" || value === "CORRECTED";
};

const formatDate = (value?: string | null) => {
  if (!value) return "—";
  const date = new Date(value);
  if (Number.isNaN(date.valueOf())) return value;
  return date.toLocaleDateString("pt-PT", { day: "2-digit", month: "short", year: "numeric" });
};

const changeEntries = computed(() => {
  const raw = process.value?.changeLog?.fieldsJson;
  if (!raw) return [] as { field?: string; oldValue?: string; newValue?: string }[];
  try {
    const parsed = JSON.parse(raw);
    if (!Array.isArray(parsed)) return [];
    return parsed.map((entry: any) => ({
      field: entry?.field,
      oldValue: entry?.oldValue,
      newValue: entry?.newValue,
    }));
  } catch {
    return [];
  }
});

const changeLogSummary = computed(() => {
  const log: ChangeLogEntry | null | undefined = process.value?.changeLog;
  if (!log) return "Sem informação de alterações.";
  const author = log.changedByName || log.changedByUsername || "Utilizador";
  return `${author} submeteu alterações para revisão.`;
});

const fetchProcess = async () => {
  const id = Number(route.params.id);
  if (!id) {
    error.value = "Processo invalido.";
    return;
  }
  try {
    process.value = await processesService.getProcessById(id);
  } catch (err) {
    error.value = "Não foi possível carregar o processo.";
  }
};

const openRejectModal = (processId?: number) => {
  rejectReason.value = "";
  rejectComments.value = "";
  rejectProcessId.value = processId ?? null;
  rejectOpen.value = true;
};

const approvePublication = async (_processId?: number) => {
  if (!_processId) return;
  actionLoading.value = true;
  try {
    await publicationsService.approve(_processId);
    fetchProcess();
    ui.pushToast({ title: "Publicação aprovada", tone: "success" });
  } catch (error) {
    ui.pushToast({ title: "Erro ao aprovar", tone: "error" });
  } finally {
    actionLoading.value = false;
  }
};

const confirmReject = async () => {
  if (!rejectProcessId.value) {
    ui.pushToast({ title: "Processo inválido", tone: "error" });
    return;
  }
  actionLoading.value = true;
  try {
    await publicationsService.reject(rejectProcessId.value, {
      reason: rejectReason.value.trim(),
      comments: rejectComments.value.trim(),
    });
    fetchProcess();
    rejectOpen.value = false;
    rejectProcessId.value = null;
    ui.pushToast({ title: "Publicação rejeitada", tone: "success" });
  } catch (error) {
    ui.pushToast({ title: "Erro ao rejeitar", tone: "error" });
  } finally {
    actionLoading.value = false;
  }
};

onMounted(fetchProcess);
</script>
