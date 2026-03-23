<template>
  <div class="space-y-10">
    <div v-if="notFound">
      <BaseCard variant="glass" padding="lg">
        <h1 class="font-heading text-2xl text-[color:var(--text)]">Publicação não encontrada</h1>
        <p class="mt-2 text-sm text-[color:var(--text-muted)]">
          Não existe nenhuma publicação com o ID indicado.
        </p>
        <div class="mt-6">
          <BaseButton variant="outline" @click="navigateTo(ROUTE_LINKS.publications)">
            Voltar à lista de publicações
          </BaseButton>
        </div>
      </BaseCard>
    </div>
    <template v-else>
      <div class="flex flex-wrap items-start justify-between gap-4">
        <div>
          <p class="text-xs uppercase tracking-[0.3em] text-[color:var(--text-muted)]">Criar</p>
          <h1 class="font-heading text-3xl font-semibold text-[color:var(--text)]">Nova publicação</h1>
          <p class="mt-2 text-sm text-[color:var(--text-muted)]">
            Submeta um PDF ou escreva a publicação diretamente.
          </p>
        </div>
        <div class="rounded-3xl border border-[color:var(--border)] bg-[color:var(--surface)]/70 px-4 py-3 text-xs">
          <span class="font-semibold text-[color:var(--text)]">Submissão</span>
          <span class="text-[color:var(--text-muted)]"> · Assistida por IA</span>
        </div>
      </div>

      <PublicationCreateStepper :steps="steps" :current="step" />

      <Step1PublicationInfo
        v-if="step === 1"
        :areas="areas"
        :areas-loading="areasLoading"
        :loading="creating"
        :error="step1Error"
        @submit="handleSubmit"
      />
    <Step2Review
      v-else-if="step === 2"
      :publication="publication"
      :available-tags="availableTags"
      :tags-loading="tagsLoading"
      :loading="saving"
      :ai-loading="aiLoading"
      :ai-warning="aiWarning"
      :error="step2Error"
      @save="handleSave"
        @continue="handleContinue"
        @cancel="handleCancel"
      />
      <Step3Confirmation v-else :publication="publication" />
    </template>
  </div>
</template>

<script setup lang="ts">
import type { AxiosError } from "axios";
import type { PublicationUpdatePayload } from "@/types/publication";
import type { Tag } from "@/types/tag";
import type { ScientificAreaOption } from "@/types/scientific-area";
import { scientificAreasService } from "@/services/scientific-areas/scientific-areas.service";
import { usersService } from "@/services";
import { getApiErrorMessage } from "@/utils/api-error";
import { ROUTE_LINKS } from "@/router";
import { CAPABILITIES } from "@/config/capabilities";
import { can } from "@/utils/access/can";

type Step1Payload =
  | { mode: "upload"; title: string; scientificArea: string; file: File }
  | { mode: "text"; title: string; scientificArea: string; content: string };

const step = ref(1);
const areas = ref<ScientificAreaOption[]>([]);
const areasLoading = ref(false);
const step1Error = ref("");
const step2Error = ref("");
const notFound = ref(false);

const ui = useUiStore();
const { ask } = useConfirm();
const route = useRoute();
const auth = useAuthStore();
const availableTags = ref<Tag[]>([]);
const tagsLoading = ref(false);

const {
  publication,
  creating,
  saving,
  aiLoading,
  aiWarning,
  createByUpload,
  createByText,
  loadPublication,
  waitForAiFields,
  saveReview,
  submitPublication,
  cancelPublication,
} = usePublicationCreateWizard();

const steps = [
  { id: 1, title: "Informação", subtitle: "Dados base" },
  { id: 2, title: "Revisão", subtitle: "Resumo e tags" },
  { id: 3, title: "Confirmação", subtitle: "Submissão" },
];
const canModerate = computed(() => can(auth.role, CAPABILITIES.CAN_MODERATE_PUBLICATIONS));

const syncRoute = (id?: number, stepValue?: number) => {
  const query: Record<string, string> = {};
  if (id) query.id = String(id);
  if (stepValue) query.step = String(stepValue);
  navigateTo({ path: ROUTE_LINKS.publicationCreate, query }, { replace: true });
};


const resolveErrorMessage = (error: unknown, fallback: string) => {
  if (error && typeof error === "object" && "response" in error) {
    const apiError = error as AxiosError;
    if (apiError.response?.status === 403) return "Sem permissões.";
    return getApiErrorMessage(apiError);
  }
  if (error instanceof Error && error.message) return error.message;
  return fallback;
};

const loadAreas = async () => {
  areasLoading.value = true;
  try {
    areas.value = await scientificAreasService.list();
  } finally {
    areasLoading.value = false;
  }
};

const loadTags = async () => {
  tagsLoading.value = true;
  try {
    availableTags.value = await usersService.getMyTags();
  } finally {
    tagsLoading.value = false;
  }
};

const handleSubmit = async (payload: Step1Payload) => {
  notFound.value = false;
  step1Error.value = "";
  try {
    const created =
      payload.mode === "upload"
        ? await createByUpload({
            title: payload.title,
            scientificArea: payload.scientificArea,
            file: payload.file,
          })
        : await createByText({
            title: payload.title,
            scientificArea: payload.scientificArea,
            content: payload.content,
          });

    step.value = 2;
    step2Error.value = "";
    syncRoute(created.id, 2);
    await waitForAiFields(created.id);
  } catch (error) {
    step1Error.value = resolveErrorMessage(error, "Não foi possível criar a publicação.");
  }
};

const handleSave = async (payload: PublicationUpdatePayload) => {
  if (!publication.value) return;
  step2Error.value = "";
  try {
    await saveReview(publication.value.id, payload);
    ui.pushToast({ title: "Revisão guardada", tone: "success" });
  } catch (error) {
    step2Error.value = resolveErrorMessage(error, "Não foi possível guardar a revisão.");
  }
};

const handleContinue = async (dirty: boolean) => {
  if (dirty) {
    const confirmed = await ask({
      title: "Continuar sem guardar?",
      message: "Existem alterações por guardar. Deseja avançar mesmo assim?",
      confirmText: "Continuar",
      cancelText: "Voltar",
    });
    if (!confirmed) return;
  }
  if (!publication.value) return;
  step2Error.value = "";
  try {
    if (canModerate.value) {
      step.value = 3;
      syncRoute(publication.value.id, 3);
      return;
    }

    await submitPublication(publication.value.id);
    step.value = 3;
    syncRoute(publication.value.id, 3);
  } catch (error) {
    step2Error.value = resolveErrorMessage(error, "Não foi possível submeter a publicação.");
  }
};

const handleCancel = async () => {
  if (!publication.value) return;
  const confirmed = await ask({
    title: "Cancelar submissão",
    message: "Esta ação elimina a publicação e não pode ser revertida.",
    confirmText: "Cancelar submissão",
    cancelText: "Manter",
    tone: "danger",
  });
  if (!confirmed) return;
  step2Error.value = "";
  try {
    await cancelPublication(publication.value.id);
    ui.pushToast({ title: "Publicação removida", tone: "info" });
    navigateTo(ROUTE_LINKS.publications);
  } catch (error) {
    step2Error.value = resolveErrorMessage(error, "Não foi possível cancelar a publicação.");
  }
};

const restoreFromRoute = async () => {
  const idParam = route.query.id;
  const idValue = Array.isArray(idParam) ? idParam[0] : idParam;
  const parsedId = typeof idValue === "string" ? Number(idValue) : NaN;
  if (!parsedId || Number.isNaN(parsedId)) return;

  try {
    await loadPublication(parsedId);
    notFound.value = false;
    const stepParam = Array.isArray(route.query.step) ? route.query.step[0] : route.query.step;
    const stepValue = typeof stepParam === "string" ? Number(stepParam) : NaN;
    if (!Number.isNaN(stepValue)) {
      step.value = Math.min(Math.max(stepValue, 2), 3);
    } else {
      step.value = 2;
    }
    await waitForAiFields(parsedId);
  } catch (error) {
    const status = (error as AxiosError)?.response?.status;
    if (status === 404) {
      notFound.value = true;
      step1Error.value = "";
      return;
    }
    step1Error.value = resolveErrorMessage(error, "Não foi possível recuperar a publicação.");
  }
};

onMounted(() => {
  loadAreas();
  loadTags();
  restoreFromRoute();
});
</script>
