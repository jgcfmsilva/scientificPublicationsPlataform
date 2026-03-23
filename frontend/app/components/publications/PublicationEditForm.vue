<template>
  <BaseCard variant="glass" padding="lg">
    <form class="space-y-6" @submit.prevent="submit">
      <div v-if="!canEditAnything" class="text-sm text-[color:var(--text-muted)]">
        Não tens permissões para editar esta publicação.
      </div>

      <div v-if="canEditCore" class="space-y-6">
        <div class="grid gap-4 lg:grid-cols-2">
          <BaseInput v-model="form.title" label="Título" placeholder="Título da publicação" />
          <BaseSelect v-model="form.scientificArea" label="Área científica">
            <option value="">Selecionar área</option>
            <option v-for="area in areas" :key="area.value" :value="area.value">
              {{ area.label }}
            </option>
          </BaseSelect>
        </div>
        <BaseTextarea v-model="form.abstractText" label="Resumo/Abstract" :rows="6" />
        <div class="space-y-3">
          <label class="text-sm font-semibold text-[color:var(--text)]">Tags</label>
          <div class="flex flex-wrap gap-2">
            <button
              v-for="tag in form.tags"
              :key="tag"
              type="button"
              class="flex items-center gap-2 rounded-full border border-[color:var(--border)] bg-[color:var(--surface)]/70 px-3 py-1 text-xs text-[color:var(--text)]"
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
            <BaseInput v-model="tagSearch" placeholder="Pesquisar tags" :disabled="tagsLoading" />
            <div v-if="tagsLoading" class="text-xs text-[color:var(--text-muted)]">
              A carregar tags...
            </div>
            <div v-else class="flex flex-wrap gap-2">
              <button
                v-for="tag in paginatedTags"
                :key="tag.id"
                type="button"
                class="rounded-full border border-ink-400/70 px-3 py-1 text-xs text-ink-700 transition hover:border-[color:var(--primary)] hover:text-[color:var(--primary)] disabled:opacity-60"
                :disabled="isTagSelected(tag.name)"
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
                  :disabled="tagsPage <= 1"
                  @click="tagsPage -= 1"
                >
                  Anterior
                </BaseButton>
                <BaseButton
                  size="sm"
                  variant="outline"
                  :disabled="tagsPage >= tagsTotalPages"
                  @click="tagsPage += 1"
                >
                  Seguinte
                </BaseButton>
              </div>
            </div>
          </div>
        </div>
        <div v-if="isTextPublication" class="space-y-3">
          <label class="text-sm font-semibold text-[color:var(--text)]">Conteúdo</label>
          <ClientOnly>
            <div
              class="publication-editor overflow-hidden rounded-2xl border-2 border-ink-400 bg-ink-200/70"
              :class="contentError ? 'app-input-error' : ''"
            >
              <QuillEditor v-model:content="content" content-type="html" theme="snow" />
            </div>
            <template #fallback>
              <BaseTextarea v-model="content" :rows="10" placeholder="Escreva a publicação." />
            </template>
          </ClientOnly>
          <p v-if="contentError" class="text-xs font-semibold text-[color:var(--danger)]">{{ contentError }}</p>
        </div>
        <div v-else class="space-y-3">
          <label class="text-sm font-semibold text-[color:var(--text)]">Ficheiro</label>
          <input
            type="file"
            accept=".pdf,.zip,application/pdf,application/zip"
            class="block w-full rounded-2xl border border-[color:var(--border)] bg-[color:var(--surface)]/70 px-4 py-3 text-sm text-[color:var(--text)]"
            @change="handleFile"
          />
          <p v-if="currentFileName" class="text-xs text-[color:var(--text-muted)]">
            Ficheiro atual: {{ currentFileName }}
          </p>
          <p v-if="fileError" class="text-xs font-semibold text-[color:var(--danger)]">{{ fileError }}</p>
        </div>
      </div>

      <div v-if="canEditModeration" class="space-y-6">
        <!-- Status, Visibilidade e Arquivada -->
        <div class="flex gap-4">
          <div class="min-w-[80px] space-y-2 flex flex-col justify-center items-start">
            <BaseSelect v-model="form.status" label="Status">
              <option value="">Selecionar</option>
              <option v-for="option in statusOptions" :key="option.value" :value="option.value">
                {{ option.label }}
              </option>
            </BaseSelect>
          </div>
          <div class="min-w-[80px] space-y-2 flex flex-col justify-center items-start">
            <label class="text-sm font-semibold text-[color:var(--text)]">Visível</label>
            <BaseToggle v-model="form.visible" />
          </div>
          <div class="min-w-[80px] space-y-2 flex flex-col justify-center items-start">
            <label class="text-sm font-semibold text-[color:var(--text)]">Arquivada</label>
            <BaseToggle v-model="form.archived" />
          </div>
          <div class="min-w-[80px] space-y-2 flex flex-col justify-center items-start">
            <label class="text-sm font-semibold text-[color:var(--text)]">Mostrar comentários</label>
            <BaseToggle v-model="form.showComments" />
          </div>
          <div class="min-w-[80px] space-y-2 flex flex-col justify-center items-start">
            <label class="text-sm font-semibold text-[color:var(--text)]">Mostrar tags</label>
            <BaseToggle v-model="form.showTags" />
          </div>
        </div>
      </div>

      <AlertBanner v-if="error" tone="error">{{ error }}</AlertBanner>
      <div class="flex flex-wrap justify-end gap-3">
        <BaseButton
          variant="primary"
          type="button"
          :disabled="!canEditCore || loading"
          @click="submit(shouldSubmitForReview)"
        >
          {{ submitLabel }}
        </BaseButton>
      </div>
    </form>
  </BaseCard>
</template>

<script setup lang="ts">
import { defineAsyncComponent } from "vue";
import "@vueup/vue-quill/dist/vue-quill.snow.css";
import type { Publication, PublicationStatus, PublicationUpdatePayload } from "@/types/publication";
import type { ScientificAreaOption } from "@/types/scientific-area";
import type { Tag } from "~/types";

const QuillEditor = defineAsyncComponent(async () => {
  const module = await import("@vueup/vue-quill");
  return module.QuillEditor;
});

const props = defineProps<{
  publication: Publication;
  areas: ScientificAreaOption[];
  availableTags?: Tag[];
  tagsLoading?: boolean;
  canEditOwn: boolean;
  canEditAny: boolean;
  canModerate: boolean;
  loading?: boolean;
}>();

type SubmitPayload = {
  payload: PublicationUpdatePayload;
  file?: File | null;
};

const emit = defineEmits<{
  (e: "submit", payload: SubmitPayload): void;
}>();

const statusOptions: { label: string; value: PublicationStatus }[] = [
  { label: "Por submeter", value: "pending_author" },
  { label: "Pendente", value: "pending_approval" },
  { label: "Ativa", value: "active" },
  { label: "Rejeitada", value: "rejected" },
  { label: "Arquivada", value: "archived" },
];

const canEditCore = computed(() => props.canEditOwn || props.canEditAny);
const canEditModeration = computed(() => props.canModerate || props.canEditAny);
const canEditAnything = computed(() => canEditCore.value || canEditModeration.value);
const submitLabel = computed(() => (props.canModerate ? "Guardar" : "Submeter para revisão"));
const shouldSubmitForReview = computed(() => !props.canModerate);
const isFilePublication = computed(() => Boolean(props.publication.filePath));
const isTextPublication = computed(() => !isFilePublication.value);

const form = reactive({
  title: "",
  abstractText: "",
  scientificArea: "",
  tags: [] as string[],
  status: "" as PublicationStatus | "",
  visible: false,
  showComments: false,
  showTags: false,
  archived: false,
});

const tagsLoading = computed(() => props.tagsLoading ?? false);
const tagSearch = ref("");
const tagsPage = ref(1);
const tagsPageSize = 10;

const availableTagOptions = computed(() => {
  const tags = props.availableTags || [];
  return [...tags].sort((a, b) => a.name.localeCompare(b.name));
});

const filteredTags = computed(() => {
  const query = tagSearch.value.trim().toLowerCase();
  if (!query) return availableTagOptions.value;
  return availableTagOptions.value.filter((tag) => tag.name.toLowerCase().includes(query));
});

const addSpecificTag = (value: string) => {
  const trimmed = value.trim();
  if (!trimmed) return;
  if (!form.tags.includes(trimmed)) {
    form.tags.push(trimmed);
  }
};

const isTagSelected = (value: string) => form.tags.includes(value);

const tagsTotalPages = computed(() => Math.max(1, Math.ceil(filteredTags.value.length / tagsPageSize)));

const paginatedTags = computed(() => {
  const start = (tagsPage.value - 1) * tagsPageSize;
  return filteredTags.value.slice(start, start + tagsPageSize);
});

const content = shallowRef("");
const file = ref<File | null>(null);
const contentError = ref("");
const fileError = ref("");
const tagInput = ref("");
const error = ref("");

const extractFileName = (value?: string) => {
  if (!value) return "";
  const normalized = value.replace(/\\/g, "/");
  const parts = normalized.split("/");
  return parts[parts.length - 1] || value;
};

const currentFileName = computed(() => file.value?.name || extractFileName(props.publication.filePath));

const syncForm = () => {
  form.title = props.publication.title || "";
  form.abstractText = props.publication.abstractText || "";
  form.scientificArea = props.publication.scientificArea || "";
  form.tags = [...(props.publication.tags || [])];
  form.status = props.publication.status || "";
  form.visible = props.publication.visible;
  form.showComments = props.publication.showComments;
  form.showTags = props.publication.showTags;
  form.archived = props.publication.status === "archived";
  content.value = props.publication.contentText || "";
  file.value = null;
};

watch(
  () => props.publication,
  () => {
    syncForm();
  },
  { immediate: true }
);

const normalizeTags = (tags: string[]) => tags.map((tag) => tag.trim()).filter(Boolean);

const handleFile = (event: Event) => {
  const target = event.target as HTMLInputElement;
  file.value = target.files?.[0] || null;
};

const isAllowedFile = (value: File | null) => {
  if (!value) return true;
  if (value.type === "application/pdf" || value.type === "application/zip") return true;
  const name = value.name.toLowerCase();
  return name.endsWith(".pdf") || name.endsWith(".zip");
};

const removeTag = (tag: string) => {
  form.tags = form.tags.filter((item) => item !== tag);
};

const submit = (submitForReview: boolean | Event = false) => {
  error.value = "";
  contentError.value = "";
  fileError.value = "";
  if (!canEditAnything.value) return;

  const shouldSubmitForReview = submitForReview === true;

  if (canEditCore.value && !form.title.trim()) {
    error.value = "Titulo obrigatorio.";
    return;
  }

  if (isFilePublication.value && canEditCore.value && file.value && !isAllowedFile(file.value)) {
    fileError.value = "O ficheiro deve ser PDF ou ZIP.";
    return;
  }

  const payload: PublicationUpdatePayload = {};

  if (canEditCore.value) {
    const title = form.title.trim();
    if (title && title !== props.publication.title) payload.title = title;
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
    if (isTextPublication.value) {
      const normalizedContent = content.value.trim();
      if (normalizedContent !== (props.publication.contentText || "")) {
        payload.contentText = normalizedContent;
      }
    }
  }

  if (canEditModeration.value) {
    if (form.status && form.status !== props.publication.status) payload.status = form.status;
    if (form.visible !== props.publication.visible) payload.visible = form.visible;
    if (form.showComments !== props.publication.showComments) payload.showComments = form.showComments;
    if (form.showTags !== props.publication.showTags) payload.showTags = form.showTags;
    const archived = form.archived;
    if (archived !== (props.publication.status === "archived")) {
      payload.archived = archived;
    }
  }

  if (shouldSubmitForReview) {
    payload.submit = true;
  }

  const selectedFile = isFilePublication.value ? file.value : null;
  if (!Object.keys(payload).length && !selectedFile) {
    error.value = "Nenhuma alteracao para guardar.";
    return;
  }

  emit("submit", { payload, file: selectedFile });
};
</script>

<style scoped>
.publication-editor :deep(.ql-editor) {
  height: 400px;
  overflow-y: auto;
}
</style>
