<template>
  <div class="space-y-8">
    <div v-if="errorState === 'not-found'">
      <BaseCard variant="glass" padding="lg">
        <h1 class="font-heading text-2xl text-[color:var(--text)]">Publicação não encontrada</h1>
        <p class="mt-2 text-sm text-[color:var(--text-muted)]">Não existe nenhuma publicação com este ID.</p>
      </BaseCard>
    </div>
    <div v-else-if="errorState === 'forbidden'">
      <BaseCard variant="glass" padding="lg">
        <h1 class="font-heading text-2xl text-[color:var(--text)]">Sem permissões</h1>
        <p class="mt-2 text-sm text-[color:var(--text-muted)]">Não tens acesso a esta publicação.</p>
      </BaseCard>
    </div>
    <div v-else-if="loading" class="py-12">
      <BaseSpinner />
    </div>
    <div v-else-if="publication" class="space-y-8">
      <PublicationHeader
        :publication="publication"
        :show-status="true"
        :show-visibility="canViewVisibility"
        :show-tags="canViewTags"
        :can-toggle-visibility="canToggleVisibility"
        :can-toggle-comments="canToggleComments"
        :can-toggle-tags="canToggleTags"
        @toggle-visibility="toggleVisibility"
        @toggle-comments="toggleComments"
        @toggle-tags="toggleTags"
      >
        <template #actions>
          <BaseBadge v-if="hasOpenProcess" class="mr-2" tone="info">Processo em Aberto</BaseBadge>
          <BaseButton v-if="canEdit" size="sm" variant="primary"
            @click="navigateTo(ROUTE_LINKS.publicationEdit(publication.id))">
            Editar Publicação
          </BaseButton>
        </template>
      </PublicationHeader>

      <div class="flex flex-wrap items-center gap-2">
        <button
          type="button"
          class="rounded-full px-4 py-2 text-xs font-semibold"
          :class="activeTab === 'details' ? 'bg-[color:var(--primary)] text-[color:var(--on-accent)]' : 'border border-[color:var(--border)] text-[color:var(--text)]'"
          @click="activeTab = 'details'"
        >
          Detalhes
        </button>
        <button
          v-if="canViewProcessesTab"
          type="button"
          class="rounded-full px-4 py-2 text-xs font-semibold"
          :class="activeTab === 'processes' ? 'bg-[color:var(--primary)] text-[color:var(--on-accent)]' : 'border border-[color:var(--border)] text-[color:var(--text)]'"
          @click="activeTab = 'processes'"
        >
          Processos
        </button>
      </div>

      <div v-if="activeTab === 'details'" class="space-y-6">
        <BaseCard variant="glass" padding="lg">
          <h2 class="font-heading text-xl font-semibold text-[color:var(--text)]">Resumo</h2>
          <p class="mt-3 text-sm text-[color:var(--text-muted)] whitespace-pre-line">
            {{ publication.abstractText || "Resumo não disponível." }}
          </p>
          <div class="mt-4 flex flex-wrap items-center gap-3">
            <BaseButton
              size="sm"
              variant="outline"
              :loading="aiLoading"
              @click="generateSummary"
            >
              Gerar resumo
            </BaseButton>
            <BaseButton
              v-if="publication.filePath"
              size="sm"
              variant="outline"
              :loading="fileLoading"
              @click="downloadFile"
            >
              Abrir ficheiro
            </BaseButton>
            <span class="text-xs text-[color:var(--text-muted)]">
              {{ publication.filePath ? "Ficheiro disponível" : "Sem ficheiro associado" }}
            </span>
          </div>
        </BaseCard>

        <BaseCard v-if="publication.contentText" variant="glass" padding="lg">
          <h2 class="font-heading text-xl font-semibold text-[color:var(--text)]">Conteúdo</h2>
          <div
            class="mt-10 text-sm text-[color:var(--text-muted)] publication-content"
            v-html="publication.contentText"
          />
        </BaseCard>

        <BaseCard variant="glass" padding="lg">
          <div class="flex flex-wrap items-center justify-between gap-4">
            <div>
              <h2 class="font-heading text-xl font-semibold text-[color:var(--text)]">Classificação</h2>
              <p v-if="isLoggedIn && canRate" class="mt-2 text-sm text-[color:var(--text-muted)]">
                Avalia esta publicação de 1 a 5 estrelas.
              </p>
            </div>
            <span class="text-xs text-[color:var(--text-muted)]">
              {{ ratingSummary }}
            </span>
          </div>
          <div class="mt-4">
            <div v-if="!isLoggedIn" class="text-xs text-[color:var(--text-muted)]">
              Inicia sessão para classificar.
            </div>
            <div v-else-if="!canRate" class="text-xs text-[color:var(--text-muted)]">
              Não podes classificar a tua própria publicação!
            </div>
            <div v-else class="flex flex-wrap items-center gap-4">
              <div class="flex items-center gap-1" role="radiogroup" aria-label="Classificação da publicação">
                <button
                  v-for="value in ratingOptions"
                  :key="value"
                  type="button"
                  class="rounded-full p-2 transition-colors focus-ring disabled:cursor-not-allowed disabled:opacity-60"
                  :class="ratingStarClass(value)"
                  :disabled="ratingLoading"
                  role="radio"
                  :aria-checked="value === ratingValue"
                  :aria-label="`Classificar com ${value} estrela${value === 1 ? '' : 's'}`"
                  @mouseenter="ratingHover = value"
                  @mouseleave="ratingHover = 0"
                  @focus="ratingHover = value"
                  @blur="ratingHover = 0"
                  @click="submitRating(value)"
                >
                  <svg class="h-5 w-5" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
                    <path
                      d="M11.049 2.927c.3-.921 1.603-.921 1.902 0l1.519 4.674a1 1 0 00.95.69h4.915c.969 0 1.371 1.24.588 1.81l-3.976 2.888a1 1 0 00-.363 1.118l1.518 4.674c.3.922-.755 1.688-1.538 1.118l-3.976-2.888a1 1 0 00-1.176 0l-3.976 2.888c-.783.57-1.838-.197-1.538-1.118l1.518-4.674a1 1 0 00-.363-1.118l-3.976-2.888c-.784-.57-.38-1.81.588-1.81h4.914a1 1 0 00.951-.69l1.519-4.674z"
                    />
                  </svg>
                </button>
              </div>
              <span class="text-xs text-[color:var(--text-muted)]">
                {{ ratingHint }}
              </span>
              <BaseButton
                v-if="ratingValue"
                size="sm"
                variant="outline"
                :loading="ratingRemoving"
                :disabled="ratingLoading"
                @click="removeRating"
              >
                Remover classificação
              </BaseButton>
            </div>
            <span v-if="ratingError" class="mt-2 block text-xs text-[color:var(--danger)]">
              {{ ratingError }}
            </span>
          </div>
        </BaseCard>

        <BaseCard variant="glass" padding="lg">
          <div class="flex items-center justify-between">
            <div>
              <h2 class="font-heading text-xl font-semibold text-[color:var(--text)]">Comentários</h2>
              <p class="mt-2 text-sm text-[color:var(--text-muted)]">Feedback da comunidade.</p>
            </div>
            <span class="text-xs text-[color:var(--text-muted)]">
              {{ comments.length || 0 }} comentário{{ (comments.length || 0) === 1 ? "" : "s" }}
            </span>
          </div>
          <div v-if="!canViewComments" class="mt-4 text-xs text-[color:var(--text-muted)]">
            Comentários ocultos nesta publicação.
          </div>
          <div v-else class="mt-6 space-y-6">
            <CommentList
              :comments="comments"
              :can-moderate="canModerate"
              :current-username="auth.user?.username || null"
              :busy-id="commentActionId"
              :edit-success-id="editSuccessId"
              @toggle="toggleCommentVisibility"
              @edit="editComment"
              @delete="deleteComment"
            />
            <div v-if="canComment" class="rounded-2xl border border-ink-200 bg-ink-100 px-4 py-4">
              <BaseTextarea
                v-model="commentDraft"
                label="Adicionar comentário"
                placeholder="Partilhe a sua opinião..."
                :rows="4"
              />
              <div class="mt-3 flex flex-wrap items-center justify-between gap-3">
                <span v-if="commentError" class="text-xs text-[color:var(--danger)]">{{ commentError }}</span>
                <BaseButton size="sm" :loading="commentLoading" @click="submitComment">
                  Publicar comentário
                </BaseButton>
              </div>
            </div>
            <p v-else-if="commentsSupported" class="text-xs text-[color:var(--text-muted)]">
              Inicia sessão para comentar.
            </p>
          </div>
        </BaseCard>
      </div>

      <div v-else-if="canViewProcessesTab" class="space-y-4">
        <AlertBanner v-if="processError" tone="error">{{ processError }}</AlertBanner>
        <PublicationProcessTimeline
          :processes="processes"
          :loading="processesLoading"
          :can-approve-reject="canApproveReject"
          :action-loading="actionLoading"
          @view="openProcessDetails"
          @approve="approvePublication"
          @reject="openRejectModal"
        />
      </div>
    </div>
  </div>

  <BaseModal
    :open="detailsOpen"
    :title="detailsTitle"
    subtitle="Detalhes do processo selecionado."
    subtitle-class="text-ink-800"
    @close="detailsOpen = false"
  >
    <div v-if="detailsLoading" class="py-6">
      <BaseSpinner />
    </div>
    <AlertBanner v-else-if="detailsError" tone="error">{{ detailsError }}</AlertBanner>
    <div v-else-if="selectedProcess" class="space-y-4 text-sm text-[color:var(--text-muted)]">
      <div class="flex flex-wrap items-start justify-between gap-4">
        <div>
          <p>
            <span class="font-semibold text-[color:var(--text)]">Publicação:</span>
            {{ selectedProcess.publicationTitle || selectedProcess.publicationId || "—" }}
          </p>
          <p>
            <span class="font-semibold text-[color:var(--text)]">Criado por:</span>
            {{ selectedProcess.createdBy || "—" }}
          </p>
          <p>
            <span class="font-semibold text-[color:var(--text)]">Criado em:</span>
            {{ formatDate(selectedProcess.createdAt) }}
          </p>
        </div>
        <BaseBadge :tone="statusTone(selectedProcess.status)">
          {{ formatStatus(selectedProcess.status) }}
        </BaseBadge>
      </div>
      <div>
        <p>
          <span class="font-semibold text-[color:var(--text)]">Resolvido por:</span>
          {{ selectedProcess.resolvedBy || "—" }}
        </p>
        <p>
          <span class="font-semibold text-[color:var(--text)]">Resolvido em:</span>
          {{ formatDate(selectedProcess.resolvedAt) }}
        </p>
      </div>
      <div v-if="selectedProcess.reason">
        <p class="font-semibold text-[color:var(--text)]">Motivo</p>
        <p>{{ selectedProcess.reason }}</p>
      </div>
      <div v-if="selectedProcess.comments">
        <p class="font-semibold text-[color:var(--text)]">Observações</p>
        <p>{{ selectedProcess.comments }}</p>
      </div>
    </div>
  </BaseModal>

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
</template>

<script setup lang="ts">
import type { AxiosError } from "axios";
import CommentList from "@/components/publications/CommentList.vue";
import PublicationHeader from "@/components/publications/PublicationHeader.vue";
import PublicationProcessTimeline from "@/components/publications/PublicationProcessTimeline.vue";
import { commentsService } from "@/services/publications/comments.service";
import { publicationsService } from "@/services/publications/publications.service";
import { processesService } from "@/services/processes/processes.service";
import type { Comment } from "@/types/comment";
import type { Publication } from "@/types/publication";
import type { PublicationProcess } from "@/types/process";
import { ROUTE_LINKS } from "@/router";
import { CAPABILITIES } from "@/config/capabilities";
import { can } from "@/utils/access/can";
import { aiService } from "@/services/ai/ai.service";
import { ratingsService } from "~/services";

definePageMeta({ title: "Detalhe da publicação" });

const route = useRoute();
const auth = useAuthStore();
const ui = useUiStore();

const publication = ref<Publication | null>(null);
const comments = ref<Comment[]>([]);
const processes = ref<PublicationProcess[]>([]);
const commentDraft = ref("");
const commentError = ref("");
const commentLoading = ref(false);
const commentActionId = ref<number | null>(null);
const editSuccessId = ref<number | null>(null);
const loading = ref(false);
const processesLoading = ref(false);
const actionLoading = ref(false);
const fileLoading = ref(false);
const aiLoading = ref(false);
const errorState = ref<"not-found" | "forbidden" | null>(null);
const processError = ref("");
const detailsOpen = ref(false);
const detailsLoading = ref(false);
const detailsError = ref("");
const selectedProcess = ref<PublicationProcess | null>(null);
const activeTab = ref<"details" | "processes">("details");
const commentsSupported = commentsService.supported;
const ratingOptions = [1, 2, 3, 4, 5];
const ratingHover = ref(0);
const ratingValue = ref(0);
const ratingLoading = ref(false);
const ratingRemoving = ref(false);
const ratingError = ref("");

const canViewHidden = computed(() => can(auth.role, CAPABILITIES.CAN_VIEW_HIDDEN_PUBLICATIONS));
const isCollaborator = computed(() => String(auth.role || "").toUpperCase() === "COLABORADOR");
const canApproveReject = computed(() => can(auth.role, CAPABILITIES.CAN_APPROVE_REJECT_PUBLICATIONS));
const canModerate = computed(() => can(auth.role, CAPABILITIES.CAN_MODERATE_PUBLICATIONS));
const canEditAny = computed(() => can(auth.role, CAPABILITIES.CAN_EDIT_ANY_PUBLICATION_FIELDS));
const isOwner = computed(() => {
  if (!publication.value) return false;
  const username = auth.user?.username;
  if (!username) return false;
  return publication.value.createdBy === username || publication.value.author === username;
});
const canEditOwn = computed(() => {
  if (!publication.value) return false;
  if (!can(auth.role, CAPABILITIES.CAN_EDIT_PUBLICATION_FIELDS)) return false;
  return isOwner.value;
});
const canEdit = computed(() => canEditAny.value || canEditOwn.value);
const canToggleVisibility = computed(() => canModerate.value || canEditAny.value);
const canViewVisibility = computed(() => canViewHidden.value || isOwner.value);
const canViewComments = computed(() => {
  if (!publication.value) return false;
  return canViewHidden.value || isOwner.value || publication.value.showComments;
});
const canViewTags = computed(() => {
  if (!publication.value) return false;
  return canViewVisibility.value || publication.value.showTags;
});
const canComment = computed(() => commentsSupported && canViewComments.value && auth.isAuthenticated);
const canToggleComments = computed(() => canEditAny.value);
const canToggleTags = computed(() => canEditAny.value);
const currentUserKey = computed(() => auth.user?.username || auth.user?.name || "");

const isLoggedIn = computed(() => auth.isAuthenticated);
const canRate = computed(() => !isOwner.value);
const showRatingCard = computed(() => !isOwner.value);

const ratingActiveValue = computed(() => ratingHover.value || ratingValue.value);
const ratingSummary = computed(() => {
  if (!publication.value) return "Sem classificações";
  const avg = publication.value.averageRating ?? 0;
  const count = publication.value.ratingCount;
  if (typeof count === "number") {
    if (!count) return "Sem classificações";
    return `${avg.toFixed(1)} (${count})`;
  }
  if (!avg) return "Sem classificações";
  return avg.toFixed(1);
});
const ratingHint = computed(() => {
  if (!canRate.value) return "Inicia sessão para classificar.";
  if (ratingLoading.value) {
    return ratingRemoving.value ? "A remover classificação..." : "A guardar classificação...";
  }
  if (ratingHover.value) return `Selecionado: ${ratingHover.value} de 5`;
  if (ratingValue.value) return `A tua classificação: ${ratingValue.value} de 5`;
  return "Seleciona 1 a 5 estrelas";
});

const ratingStarClass = (value: number) =>
  value <= ratingActiveValue.value ? "text-ember-600" : "text-ink-400 hover:text-ember-600";


const canViewProcessesTab = computed(() => {
  if (!isCollaborator.value) return processes.value;
  if (!currentUserKey.value) return [];
  
  return isOwner.value
});

const hasOpenProcess = computed(() =>
  processes.value.some(
    (process) => String(process.status || "").toUpperCase() === "PENDING"
  )
);

const formatStatus = (status?: string | null) => {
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

const statusTone = (status?: string | null) => {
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

const getId = () => Number(route.params.id);

const loadPublication = async () => {
  const id = getId();
  if (!id) return;
  loading.value = true;
  errorState.value = null;
  try {
    publication.value = await publicationsService.getPublication(id);
    comments.value = publication.value.comments || [];
    await loadComments();
  } catch (error) {
    const status = (error as AxiosError)?.response?.status;
    if (status === 404) errorState.value = "not-found";
    else if (status === 403) errorState.value = "forbidden";
    else errorState.value = "not-found";
  } finally {
    loading.value = false;
  }
};

const loadComments = async () => {
  if (!publication.value) return;
  if (!commentsSupported || !canViewComments.value) {
    comments.value = canViewComments.value ? publication.value.comments || [] : [];
    publication.value.comments = comments.value;
    return;
  }
  try {
    comments.value = await commentsService.list(publication.value.id);
  } catch (error) {
    comments.value = publication.value.comments || [];
  }
  publication.value.comments = comments.value;
};

const submitComment = async () => {
  if (!publication.value) return;
  const content = commentDraft.value.trim();
  if (!content) {
    commentError.value = "Escreve um comentário antes de publicar.";
    return;
  }
  commentLoading.value = true;
  commentError.value = "";
  try {
    await commentsService.create(publication.value.id, { content });
    commentDraft.value = "";
    await loadComments();
    ui.pushToast({ title: "Comentário publicado", tone: "success" });
  } catch (error) {
    commentError.value = "Não foi possível publicar o comentário.";
  } finally {
    commentLoading.value = false;
  }
};

const editComment = async ({ comment, content }: { comment: Comment; content: string }) => {
  if (!publication.value) return;
  const trimmed = content.trim();
  if (!trimmed) {
    ui.pushToast({ title: "Comentário vazio", tone: "error" });
    return;
  }
  commentActionId.value = comment.id;
  try {
    const updated = await commentsService.update(publication.value.id, comment.id, { content: trimmed });
    comments.value = comments.value.map((item) => (item.id === comment.id ? updated : item));
    editSuccessId.value = comment.id;
    setTimeout(() => {
      editSuccessId.value = null;
    }, 0);
    ui.pushToast({ title: "Comentário atualizado", tone: "success" });
  } catch (error) {
    ui.pushToast({ title: "Erro ao atualizar comentário", tone: "error" });
  } finally {
    commentActionId.value = null;
  }
};

const toggleCommentVisibility = async (comment: Comment) => {
  if (!publication.value) return;
  commentActionId.value = comment.id;
  try {
    const updated = await commentsService.toggleVisibility(
      publication.value.id,
      comment.id,
      !comment.visible
    );
    comments.value = comments.value.map((item) => (item.id === comment.id ? updated : item));
    ui.pushToast({
      title: updated.visible ? "Comentário visível" : "Comentário oculto",
      tone: "success",
    });
  } catch (error) {
    ui.pushToast({ title: "Erro ao atualizar visibilidade", tone: "error" });
  } finally {
    commentActionId.value = null;
  }
};

const deleteComment = async (comment: Comment) => {
  if (!publication.value) return;
  const confirmed = window.confirm("Tens a certeza que queres apagar este comentário?");
  if (!confirmed) return;
  commentActionId.value = comment.id;
  try {
    await commentsService.remove(publication.value.id, comment.id);
    comments.value = comments.value.filter((item) => item.id !== comment.id);
    ui.pushToast({ title: "Comentário apagado", tone: "success" });
  } catch (error) {
    ui.pushToast({ title: "Erro ao apagar comentário", tone: "error" });
  } finally {
    commentActionId.value = null;
  }
};

const loadProcesses = async () => {
  const id = getId();
  if (!id) return;
  processesLoading.value = true;
  processError.value = "";
  try {
    processes.value = await publicationsService.getPublicationProcesses(id);
  } catch (error) {
    processError.value = "Não foi possível carregar o histórico.";
  } finally {
    processesLoading.value = false;
  }
};

const downloadFile = async () => {
  if (!publication.value?.filePath) return;
  fileLoading.value = true;
  try {
    const { blob, contentType } = await publicationsService.downloadPublicationFile(
      publication.value.id
    );
    const fileBlob = new Blob([blob], {
      type: contentType || publication.value.fileType || "application/pdf",
    });
    const fileUrl = URL.createObjectURL(fileBlob);
    const opened = window.open(fileUrl, "_blank", "noopener");
    if (!opened) {
      const link = document.createElement("a");
      link.href = fileUrl;
      link.target = "_blank";
      link.rel = "noopener";
      link.click();
      link.remove();
    }
    setTimeout(() => URL.revokeObjectURL(fileUrl), 60000);
  } catch (error) {
    ui.pushToast({ title: "Não foi possível abrir o ficheiro", tone: "error" });
  } finally {
    fileLoading.value = false;
  }
};

const approvePublication = async (_processId?: number) => {
  if (!_processId) return;
  actionLoading.value = true;
  try {
    await publicationsService.approve(_processId);
    await loadPublication();
    await loadProcesses();
    ui.pushToast({ title: "Publicação aprovada", tone: "success" });
  } catch (error) {
    ui.pushToast({ title: "Erro ao aprovar", tone: "error" });
  } finally {
    actionLoading.value = false;
  }
};

const toggleVisibility = async () => {
  if (!publication.value) return;
  actionLoading.value = true;
  try {
    await publicationsService.updatePublication(publication.value.id, {
      visible: !publication.value.visible,
    });
    await loadPublication();
    ui.pushToast({ title: "Visibilidade atualizada", tone: "success" });
  } catch (error) {
    ui.pushToast({ title: "Erro ao atualizar visibilidade", tone: "error" });
  } finally {
    actionLoading.value = false;
  }
};

const toggleComments = async () => {
  if (!publication.value) return;
  actionLoading.value = true;
  try {
    await publicationsService.updatePublication(publication.value.id, {
      showComments: !publication.value.showComments,
    });
    await loadPublication();
    ui.pushToast({ title: "Comentários atualizados", tone: "success" });
  } catch (error) {
    ui.pushToast({ title: "Erro ao atualizar comentários", tone: "error" });
  } finally {
    actionLoading.value = false;
  }
};

const toggleTags = async () => {
  if (!publication.value) return;
  actionLoading.value = true;
  try {
    await publicationsService.updatePublication(publication.value.id, {
      showTags: !publication.value.showTags,
    });
    await loadPublication();
    ui.pushToast({ title: "Tags atualizadas", tone: "success" });
  } catch (error) {
    ui.pushToast({ title: "Erro ao atualizar tags", tone: "error" });
  } finally {
    actionLoading.value = false;
  }
};

const detailsTitle = computed(() =>
  selectedProcess.value ? `Processo #${selectedProcess.value.id}` : "Processo"
);

const openProcessDetails = async (processId: number) => {
  detailsOpen.value = true;
  detailsLoading.value = true;
  detailsError.value = "";
  try {
    selectedProcess.value = await processesService.getProcessById(processId);
  } catch (error) {
    detailsError.value = "Não foi possível carregar os detalhes do processo.";
    selectedProcess.value = null;
  } finally {
    detailsLoading.value = false;
  }
};

const loadMyRating = async () => {
  if (!publication.value || !canRate.value) {
    ratingValue.value = 0;
    return;
  }
  try {
    const rating = await ratingsService.getMy(publication.value.id);
    ratingValue.value = rating?.value ?? 0;
  } catch (error) {
    ratingValue.value = 0;
  }
};

const refreshPublication = async () => {
  if (!publication.value) return;
  try {
    publication.value = await publicationsService.getPublication(publication.value.id);
  } catch (error) {
    // Keep existing publication data if refresh fails.
  }
};

const submitRating = async (value: number) => {
  if (!publication.value) return;
  if (!canRate.value) {
    ratingError.value = "Inicia sessão para classificar.";
    return;
  }
  if (ratingLoading.value) return;
  if (value < 1 || value > 5) return;
  ratingLoading.value = true;
  ratingRemoving.value = false;
  ratingError.value = "";
  try {
    await ratingsService.rate(publication.value.id, value);
    ratingValue.value = value;
    ratingHover.value = 0;
    await refreshPublication();
    ui.pushToast({ title: "Classificação registada", tone: "success" });
  } catch (error) {
    ratingError.value = "Não foi possível guardar a classificação.";
  } finally {
    ratingLoading.value = false;
  }
};

const removeRating = async () => {
  if (!publication.value) return;
  if (!canRate.value) {
    ratingError.value = "Inicia sessão para remover a classificação.";
    return;
  }
  if (!ratingValue.value) return;
  if (ratingLoading.value) return;
  ratingLoading.value = true;
  ratingRemoving.value = true;
  ratingError.value = "";
  try {
    await ratingsService.remove(publication.value.id);
    ratingValue.value = 0;
    ratingHover.value = 0;
    await refreshPublication();
    ui.pushToast({ title: "Classificação removida", tone: "success" });
  } catch (error) {
    ratingError.value = "Não foi possível remover a classificação.";
  } finally {
    ratingLoading.value = false;
    ratingRemoving.value = false;
  }
};

const rejectOpen = ref(false);
const rejectReason = ref("");
const rejectComments = ref("");
const rejectProcessId = ref<number | null>(null);

const openRejectModal = (processId?: number) => {
  rejectReason.value = "";
  rejectComments.value = "";
  rejectProcessId.value = processId ?? null;
  rejectOpen.value = true;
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
    rejectOpen.value = false;
    rejectProcessId.value = null;
    await loadPublication();
    await loadProcesses();
    ui.pushToast({ title: "Publicação rejeitada", tone: "success" });
  } catch (error) {
    ui.pushToast({ title: "Erro ao rejeitar", tone: "error" });
  } finally {
    actionLoading.value = false;
  }
};

const generateSummary = async () => {
  if (!publication.value) return;
  aiLoading.value = true;
  try {
    aiService.summarizePublication(publication.value.id);
    ui.pushToast({
      title: "A IA está a gerar o resumo para a publicação em background. Dentro de momentos está disponível...",
      tone: "success",
    });
  } catch (error) {
    ui.pushToast({ title: "Erro ao gerar resumo", tone: "error" });
  } finally {
    aiLoading.value = false;
  }
};

watch(
  () => auth.isAuthenticated,
  async (isAuthenticated) => {
    if (!publication.value) return;
    if (isAuthenticated) {
      await loadMyRating();
    } else {
      ratingValue.value = 0;
      ratingError.value = "";
    }
  }
);

watchEffect(() => {
  if (!canViewProcessesTab.value && activeTab.value === "processes") {
    activeTab.value = "details";
  }
});

onMounted(async () => {
  await loadPublication();
  if (!errorState.value && canViewProcessesTab.value) {
    await loadProcesses();
  }
});
</script>

<style scoped>
.publication-content :deep(p) {
  margin-top: 0.75rem;
}

.publication-content :deep(p:first-child) {
  margin-top: 0;
}

.publication-content :deep(ul),
.publication-content :deep(ol) {
  margin: 0.75rem 0 0.75rem 1.5rem;
}

.publication-content :deep(li) {
  margin-top: 0.25rem;
}

.publication-content :deep(a) {
  color: var(--primary);
  text-decoration: underline;
}

.publication-content :deep(.ql-align-center) {
  text-align: center;
}

.publication-content :deep(.ql-align-right) {
  text-align: right;
}

.publication-content :deep(.ql-align-justify) {
  text-align: justify;
}
</style>
