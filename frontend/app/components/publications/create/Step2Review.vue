<template>
  <div class="space-y-6">
    <div class="flex flex-wrap items-start justify-between gap-4">
      <div>
        <p class="text-xs uppercase tracking-[0.3em] text-[color:var(--text-muted)]">Step 2</p>
        <h2 class="font-heading text-2xl font-semibold text-[color:var(--text)]">Revisão</h2>
        <p class="mt-2 text-sm text-[color:var(--text-muted)]">
          Verifique e ajuste os dados gerados automaticamente.
        </p>
      </div>
    </div>

    <AlertBanner v-if="aiLoading" tone="info">Estamos a gerar automaticamente o resumo...</AlertBanner>
    <AlertBanner v-if="aiWarning" tone="warning">{{ aiWarning }}</AlertBanner>

    <div v-if="!publication" class="py-12">
      <BaseSpinner />
    </div>

    <div v-else class="grid gap-6 lg:grid-cols-[minmax(0,1fr)_320px]">
      <BaseCard variant="glass" padding="lg" class="relative overflow-hidden">
        <AIGenerationLoading v-if="aiLoading" />

        <form class="space-y-6" @submit.prevent="save">
          <div class="space-y-4">
            <BaseInput
              v-model="form.title"
              label="Título"
              placeholder="Título da publicação"
              :disabled="true"
            />
            <BaseInput
              v-model="form.scientificArea"
              label="Área científica"
              placeholder="Área científica"
              :disabled="true"
            />
          </div>

          <BaseTextarea
            v-model="form.abstractText"
            label="Resumo"
            :rows="10"
            :disabled="disabled"
          />

          <div v-if="publication.contentText" class="space-y-3">
            <label class="text-sm font-semibold text-[color:var(--text)]">Texto submetido</label>
            <ClientOnly>
              <div
                class="publication-editor-readonly overflow-hidden rounded-2xl border-2 border-ink-400 bg-ink-200/70"
              >
                <QuillEditor
                  :content="publication.contentText"
                  content-type="html"
                  theme="bubble"
                  :read-only="true"
                  :enable="false"
                />
              </div>
              <template #fallback>
                <BaseTextarea :model-value="publication.contentText" :rows="10" disabled />
              </template>
            </ClientOnly>
          </div>

          <div class="space-y-3">
            <label class="text-sm font-semibold text-[color:var(--text)]">Tags</label>
            <div class="flex flex-wrap gap-2">
              <button
                v-for="tag in form.tags"
                :key="tag"
                type="button"
                class="flex items-center gap-2 rounded-full border border-[color:var(--border)] bg-[color:var(--surface)]/70 px-3 py-1 text-xs text-[color:var(--text)]"
                :disabled="disabled"
                @click="removeTag(tag)"
              >
                {{ tag }}
                <span class="text-[color:var(--text-muted)]">✕</span>
              </button>
            </div>
            <div class="space-y-2">
              <p class="text-xs font-semibold text-[color:var(--text-muted)]">
                Tags disponíveis ({{ availableTagOptions.length }})
              </p>
              <BaseInput v-model="tagSearch" placeholder="Pesquisar tags" :disabled="disabled || tagsLoading" />
              <div v-if="tagsLoading" class="text-xs text-[color:var(--text-muted)]">
                A carregar tags...
              </div>
              <div v-else class="flex flex-wrap gap-2">
                <button
                  v-for="tag in paginatedTags"
                  :key="tag.id"
                  type="button"
                  class="rounded-full border border-ink-400/70 px-3 py-1 text-xs text-ink-700 transition hover:border-[color:var(--primary)] hover:text-[color:var(--primary)] disabled:opacity-60"
                  :disabled="disabled || isTagSelected(tag.name)"
                  @click="addSpecificTag(tag.name)"
                >
                  {{ tag.name }}
                </button>
                <span v-if="!paginatedTags.length" class="text-xs text-[color:var(--text-muted)]">
                  Sem resultados para esta pesquisa.
                </span>
              </div>
              <div class="flex items-center justify-between text-xs text-[color:var(--text-muted)]">
                <span>Página {{ tagsPage }} de {{ tagsTotalPages }}</span>
                <div class="flex items-center gap-2">
                  <BaseButton
                    size="sm"
                    variant="outline"
                    :disabled="tagsPage <= 1 || disabled"
                    @click="tagsPage -= 1"
                  >
                    Anterior
                  </BaseButton>
                  <BaseButton
                    size="sm"
                    variant="outline"
                    :disabled="tagsPage >= tagsTotalPages || disabled"
                    @click="tagsPage += 1"
                  >
                    Seguinte
                  </BaseButton>
                </div>
              </div>
            </div>
          </div>

          <div v-if="canModerate" class="space-y-3">
            <p class="text-sm font-semibold text-[color:var(--text)]">Visibilidade</p>
            <div class="grid gap-4 sm:grid-cols-2">
              <div
                class="flex items-center justify-between gap-4 rounded-2xl border border-[color:var(--border)] bg-[color:var(--surface)]/70 px-4 py-3"
                :class="disabled ? 'opacity-60 pointer-events-none' : ''"
              >
                <div>
                  <p class="text-sm font-semibold text-[color:var(--text)]">Comentários</p>
                  <p class="text-xs text-[color:var(--text-muted)]">Mostrar comentários na publicação.</p>
                </div>
                <BaseToggle v-model="form.showComments" />
              </div>
              <div
                class="flex items-center justify-between gap-4 rounded-2xl border border-[color:var(--border)] bg-[color:var(--surface)]/70 px-4 py-3"
                :class="disabled ? 'opacity-60 pointer-events-none' : ''"
              >
                <div>
                  <p class="text-sm font-semibold text-[color:var(--text)]">Tags</p>
                  <p class="text-xs text-[color:var(--text-muted)]">Mostrar tags na publicação.</p>
                </div>
                <BaseToggle v-model="form.showTags" />
              </div>
            </div>
          </div>

          <AlertBanner v-if="fieldErrors.form" tone="error">{{ fieldErrors.form }}</AlertBanner>
          <AlertBanner v-if="error" tone="error">{{ error }}</AlertBanner>

          <div class="flex flex-wrap items-center justify-between gap-3">
            <BaseButton variant="danger" :disabled="disabled" @click="cancel">Cancelar submissão</BaseButton>
            <div class="flex flex-wrap items-center gap-3">
              <BaseButton type="submit" :loading="loading" :disabled="disabled">Guardar revisão</BaseButton>
              <BaseButton variant="outline" :disabled="disabled" @click="continueFlow">
                {{ continueLabel }}
              </BaseButton>
            </div>
          </div>
        </form>
      </BaseCard>

      <div class="space-y-4">
        <BaseCard variant="border" padding="md">
          <h3 class="font-heading text-lg font-semibold text-[color:var(--text)]">Dados da publicação</h3>
          <div class="mt-4 space-y-3 text-sm text-[color:var(--text-muted)]">
            <div v-for="item in infoRows" :key="item.label" class="flex items-start justify-between gap-4">
              <span class="text-[color:var(--text)] font-semibold">{{ item.label }}</span>
              <span class="text-right">{{ item.value }}</span>
            </div>
          </div>
        </BaseCard>

      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { defineAsyncComponent } from "vue";
import "@vueup/vue-quill/dist/vue-quill.bubble.css";
import type { Publication, PublicationUpdatePayload } from "@/types/publication";
import type { Tag } from "@/types/tag";
import { formatDateTime } from "@/utils/date";
import { CAPABILITIES } from "@/config/capabilities";
import { can } from "@/utils/access/can";

const QuillEditor = defineAsyncComponent(async () => {
  const module = await import("@vueup/vue-quill");
  return module.QuillEditor;
});

const formatStatus = (status?: string | null) => {
  if (!status) return "Indefinido";
  const map: Record<string, string> = {
    pending_author: "Por submeter",
    pending_approval: "Pendente de revisão",
    active: "Ativa",
    rejected: "Rejeitada",
    archived: "Arquivada",
    draft: "Rascunho",
  };
  return map[status] || status;
};

const props = defineProps<{
  publication: Publication | null;
  availableTags?: Tag[];
  tagsLoading?: boolean;
  loading?: boolean;
  aiLoading?: boolean;
  aiWarning?: string;
  error?: string;
}>();

const emit = defineEmits<{
  (e: "save", payload: PublicationUpdatePayload): void;
  (e: "continue", dirty: boolean): void;
  (e: "cancel"): void;
}>();

const auth = useAuthStore();

const form = reactive({
  title: "",
  scientificArea: "",
  abstractText: "",
  tags: [] as string[],
  showComments: true,
  showTags: true,
});

const tagInput = ref("");
const isSyncing = ref(false);
const lastPublicationId = ref<number | null>(null);
const touchedFields = reactive({
  abstractText: false,
  tags: false,
  showComments: false,
  showTags: false,
});
const fieldErrors = reactive({
  form: "",
});

const loading = computed(() => props.loading ?? false);
const aiLoading = computed(() => props.aiLoading ?? false);
const disabled = computed(() => loading.value || aiLoading.value);
const aiWarning = computed(() => props.aiWarning || "");
const error = computed(() => props.error || "");
const tagsLoading = computed(() => props.tagsLoading ?? false);
const tagSearch = ref("");
const tagsPage = ref(1);
const tagsPageSize = 10;
const canModerate = computed(() => can(auth.role, CAPABILITIES.CAN_MODERATE_PUBLICATIONS));
const continueLabel = computed(() =>
  canModerate.value ? "Criar publicação" : "Submeter para a aprovação"
);

const availableTagOptions = computed(() => {
  const tags = props.availableTags || [];
  return [...tags].sort((a, b) => a.name.localeCompare(b.name));
});

const filteredTags = computed(() => {
  const query = tagSearch.value.trim().toLowerCase();
  if (!query) return availableTagOptions.value;
  return availableTagOptions.value.filter((tag) => tag.name.toLowerCase().includes(query));
});

const tagsTotalPages = computed(() => Math.max(1, Math.ceil(filteredTags.value.length / tagsPageSize)));

const paginatedTags = computed(() => {
  const start = (tagsPage.value - 1) * tagsPageSize;
  return filteredTags.value.slice(start, start + tagsPageSize);
});

const resetErrors = () => {
  fieldErrors.form = "";
};

const syncForm = () => {
  if (!props.publication) return;
  const publicationId = props.publication.id;
  if (publicationId !== lastPublicationId.value) {
    touchedFields.abstractText = false;
    touchedFields.tags = false;
    lastPublicationId.value = publicationId;
  }
  isSyncing.value = true;
  form.title = props.publication.title || "";
  form.scientificArea = props.publication.scientificArea || "";
  if (!touchedFields.abstractText) {
    form.abstractText = props.publication.abstractText || "";
  }
  if (!touchedFields.tags) {
    form.tags = [...(props.publication.tags || [])];
  }
  if (!touchedFields.showComments) {
    form.showComments = !!props.publication.showComments;
  }
  if (!touchedFields.showTags) {
    form.showTags = !!props.publication.showTags;
  }
  tagInput.value = "";
  isSyncing.value = false;
};

watch(
  () => props.publication,
  () => syncForm(),
  { immediate: true }
);

watch(
  () => form.abstractText,
  () => {
    if (!isSyncing.value) {
      touchedFields.abstractText = true;
    }
  },
  { flush: "sync" }
);

watch(
  () => form.tags.slice(),
  () => {
    if (!isSyncing.value) {
      touchedFields.tags = true;
    }
  },
  { flush: "sync" }
);

watch(
  () => form.showComments,
  () => {
    if (!isSyncing.value) {
      touchedFields.showComments = true;
    }
  },
  { flush: "sync" }
);

watch(
  () => form.showTags,
  () => {
    if (!isSyncing.value) {
      touchedFields.showTags = true;
    }
  },
  { flush: "sync" }
);

watch(tagSearch, () => {
  tagsPage.value = 1;
});

const normalizeTags = (tags: string[]) =>
  tags
    .map((tag) => tag.trim())
    .filter(Boolean)
    .filter((tag, index, list) => list.indexOf(tag) === index);

const buildPayload = (): PublicationUpdatePayload => {
  if (!props.publication) return {};

  const payload: PublicationUpdatePayload = {};
  if (form.abstractText !== (props.publication.abstractText || "")) {
    payload.abstractText = form.abstractText;
  }
  if (form.scientificArea !== (props.publication.scientificArea || "")) {
    payload.scientificArea = form.scientificArea || undefined;
  }
  const normalizedTags = normalizeTags(form.tags);
  const currentTags = normalizeTags(props.publication.tags || []);
  if (normalizedTags.join("|") !== currentTags.join("|")) {
    payload.tags = normalizedTags;
  }
  if (canModerate.value && form.showComments !== !!props.publication.showComments) {
    payload.showComments = form.showComments;
  }
  if (canModerate.value && form.showTags !== !!props.publication.showTags) {
    payload.showTags = form.showTags;
  }

  return payload;
};

const hasChanges = computed(() => Object.keys(buildPayload()).length > 0);

const addSpecificTag = (value: string) => {
  const trimmed = value.trim();
  if (!trimmed) return;
  if (!form.tags.includes(trimmed)) {
    form.tags.push(trimmed);
  }
};

const isTagSelected = (value: string) => form.tags.includes(value);

const removeTag = (tag: string) => {
  form.tags = form.tags.filter((item) => item !== tag);
};

const save = () => {
  resetErrors();
  if (!props.publication) return;

  const payload = buildPayload();
  if (!Object.keys(payload).length) {
    fieldErrors.form = "Nenhuma alteração para guardar.";
    return;
  }

  emit("save", payload);
};

const continueFlow = () => {
  emit("continue", hasChanges.value);
};

const cancel = () => {
  emit("cancel");
};

const infoRows = computed(() => {
  if (!props.publication) return [];

  const publication = props.publication;
  const rows = [
    { label: "Autor", value: publication.author },
    { label: "Estado", value: formatStatus(publication.status) },
    {
      label: "Visibilidade",
      value:
        typeof publication.visible === "boolean"
          ? publication.visible
            ? "Visível"
            : "Oculta"
          : null,
    },
    {
      label: "Comentários",
      value:
        typeof publication.showComments === "boolean"
          ? publication.showComments
            ? "Ativos"
            : "Inativos"
          : null,
    },
    {
      label: "Tags",
      value:
        typeof publication.showTags === "boolean"
          ? publication.showTags
            ? "Ativas"
            : "Inativas"
          : null,
    },
    { label: "Criado em", value: formatDateTime(publication.createdAt) },
    { label: "Atualizado em", value: formatDateTime(publication.updatedAt) },
    { label: "Ficheiro", value: publication.filePath ? "PDF" : null },
  ];

  return rows.filter((row) => row.value !== null && row.value !== undefined && row.value !== "");
});
</script>

<style scoped>
.publication-editor-readonly :deep(.ql-editor) {
  min-height: 240px;
}
</style>
