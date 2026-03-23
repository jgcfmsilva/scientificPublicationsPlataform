import type { Publication, PublicationTextPayload, PublicationUpdatePayload, PublicationUploadPayload } from "@/types/publication";
import {
  createPublicationByText,
  createPublicationByUpload,
  getPublication,
  removePublication,
  updatePublication,
} from "@/services/publications.service";

type WaitForAiOptions = {
  intervalMs?: number;
  timeoutMs?: number;
  placeholder?: string;
  backgroundIntervalMs?: number;
};

const DEFAULT_AI_PLACEHOLDER = "Resumo em processamento pela IA...";
const DEFAULT_AI_BACKGROUND_INTERVAL_MS = 5000;

const sleep = (ms: number) => new Promise((resolve) => setTimeout(resolve, ms));

const isAiReady = (publication: Publication | null, placeholder: string) => {
  if (!publication) return false;
  const summary = (publication.abstractText || "").trim();
  const summaryReady = summary.length > 0 && !summary.startsWith(placeholder);
  const tagsReady = Array.isArray(publication.tags) && publication.tags.length > 0;
  return summaryReady || tagsReady;
};

export const usePublicationCreateWizard = () => {
  const publication = ref<Publication | null>(null);
  const creating = ref(false);
  const saving = ref(false);
  const aiLoading = ref(false);
  const aiWarning = ref("");
  let aiBackgroundTimer: ReturnType<typeof setInterval> | null = null;

  const stopAiBackgroundPolling = () => {
    if (!aiBackgroundTimer) return;
    clearInterval(aiBackgroundTimer);
    aiBackgroundTimer = null;
  };

  const startAiBackgroundPolling = (id: number, placeholder: string, intervalMs: number) => {
    stopAiBackgroundPolling();
    aiBackgroundTimer = setInterval(async () => {
      try {
        const latest = await getPublication(id);
        publication.value = latest;
        if (isAiReady(latest, placeholder)) {
          aiWarning.value = "";
          stopAiBackgroundPolling();
        }
      } catch (error) {
        // Keep the warning and try again later.
      }
    }, intervalMs);
  };

  const createByUpload = async (payload: PublicationUploadPayload | FormData) => {
    creating.value = true;
    try {
      const created = await createPublicationByUpload(payload);
      publication.value = created;
      return created;
    } finally {
      creating.value = false;
    }
  };

  const createByText = async (payload: PublicationTextPayload) => {
    creating.value = true;
    try {
      const created = await createPublicationByText(payload);
      publication.value = created;
      return created;
    } finally {
      creating.value = false;
    }
  };

  const loadPublication = async (id: number) => {
    const loaded = await getPublication(id);
    publication.value = loaded;
    return loaded;
  };

  const waitForAiFields = async (id: number, options: WaitForAiOptions = {}) => {
    aiLoading.value = true;
    aiWarning.value = "";
    stopAiBackgroundPolling();

    const intervalMs = options.intervalMs ?? 1500;
    const timeoutMs = options.timeoutMs ?? 20000;
    const placeholder = options.placeholder ?? DEFAULT_AI_PLACEHOLDER;
    const backgroundIntervalMs = options.backgroundIntervalMs ?? DEFAULT_AI_BACKGROUND_INTERVAL_MS;
    const start = Date.now();

    let lastPublication: Publication | null = null;
    while (Date.now() - start < timeoutMs) {
      try {
        lastPublication = await getPublication(id);
        publication.value = lastPublication;
      } catch (error) {
        aiWarning.value =
          "Não foi possível confirmar a geração automática. Pode continuar e editar manualmente.";
        aiLoading.value = false;
        return lastPublication;
      }

      if (isAiReady(lastPublication, placeholder)) {
        aiLoading.value = false;
        return lastPublication;
      }

      await sleep(intervalMs);
    }

    aiLoading.value = false;
    aiWarning.value = "A IA está a trabalhar em background. Podes continuar a editar manualmente.";
    startAiBackgroundPolling(id, placeholder, backgroundIntervalMs);
    return lastPublication;
  };

  const saveReview = async (id: number, payload: PublicationUpdatePayload) => {
    saving.value = true;
    try {
      const updated = await updatePublication(id, payload);
      publication.value = updated;
      return updated;
    } finally {
      saving.value = false;
    }
  };

  const submitPublication = async (id: number) => {
    saving.value = true;
    try {
      const updated = await updatePublication(id, { submit: true });
      publication.value = updated;
      return updated;
    } finally {
      saving.value = false;
    }
  };

  const cancelPublication = async (id: number) => {
    saving.value = true;
    try {
      await removePublication(id);
      publication.value = null;
      stopAiBackgroundPolling();
    } finally {
      saving.value = false;
    }
  };

  onBeforeUnmount(() => {
    stopAiBackgroundPolling();
  });

  return {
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
  };
};
