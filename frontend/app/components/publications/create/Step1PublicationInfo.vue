<template>
  <div class="space-y-6">
    <div class="flex flex-wrap items-start justify-between gap-4">
      <div>
        <p class="text-xs uppercase tracking-[0.3em] text-[color:var(--text-muted)]">Step 1</p>
        <h2 class="font-heading text-2xl font-semibold text-[color:var(--text)]">Informação da publicação</h2>
        <p class="mt-2 text-sm text-[color:var(--text-muted)]">
          Escolha o modo de submissão e preencha os dados base.
        </p>
      </div>
      <div
        class="flex items-center gap-2 rounded-full border border-[color:var(--border)] bg-[color:var(--surface)]/70 p-1"
      >
        <button
          type="button"
          class="rounded-full px-4 py-2 text-xs font-semibold"
          :class="mode === 'upload'
            ? 'bg-[color:var(--primary)] text-[color:var(--on-accent)]'
            : 'text-[color:var(--text)]'"
          @click="mode = 'upload'"
        >
          Upload PDF
        </button>
        <button
          type="button"
          class="rounded-full px-4 py-2 text-xs font-semibold"
          :class="mode === 'text'
            ? 'bg-[color:var(--primary)] text-[color:var(--on-accent)]'
            : 'text-[color:var(--text)]'"
          @click="mode = 'text'"
        >
          Criar por texto
        </button>
      </div>
    </div>

    <BaseCard variant="glass" padding="lg">
      <form class="space-y-6" @submit.prevent="submit">
        <div class="space-y-4">
          <BaseInput v-model="form.title" label="Título" placeholder="Título da publicação" :error="errors.title" />
          <BaseSelect
            v-model="form.scientificArea"
            label="Área científica"
            :disabled="areasLoading"
            :error="errors.scientificArea"
          >
            <option value="">Selecionar área</option>
            <option v-for="area in areas" :key="area.value" :value="area.value">
              {{ area.label }}
            </option>
          </BaseSelect>
        </div>

        <div v-if="mode === 'upload'" class="space-y-3">
          <label class="text-sm font-semibold text-[color:var(--text)]">PDF</label>
          <input
            type="file"
            accept=".pdf,application/pdf"
            class="block w-full rounded-2xl border border-[color:var(--border)] bg-[color:var(--surface)]/70 px-4 py-3 text-sm text-[color:var(--text)]"
            @change="handleFile"
          />
          <p v-if="fileName" class="text-xs text-[color:var(--text-muted)]">Selecionado: {{ fileName }}</p>
          <p v-if="errors.file" class="text-xs font-semibold text-[color:var(--danger)]">{{ errors.file }}</p>
        </div>

        <div v-else class="space-y-4">
          <label class="text-sm font-semibold text-[color:var(--text)]">Conteúdo</label>
          <ClientOnly>
            <div
              class="publication-editor overflow-hidden rounded-2xl border-2 border-ink-400 bg-ink-200/70"
              :class="errors.content ? 'app-input-error' : ''"
            >
              <QuillEditor v-model:content="content" content-type="html" theme="snow" />
            </div>
            <template #fallback>
              <BaseTextarea v-model="content" :rows="10" placeholder="Escreva a publicação." />
            </template>
          </ClientOnly>
          <p v-if="errors.content" class="text-xs font-semibold text-[color:var(--danger)]">{{ errors.content }}</p>
        </div>

        <AlertBanner v-if="error" tone="error">{{ error }}</AlertBanner>
        <div class="flex justify-end">
          <BaseButton type="submit" :loading="loading">Continuar</BaseButton>
        </div>
      </form>
    </BaseCard>
  </div>
</template>

<script setup lang="ts">
import { defineAsyncComponent } from "vue";
import "@vueup/vue-quill/dist/vue-quill.snow.css";
import type { ScientificAreaOption } from "@/types/scientific-area";

const QuillEditor = defineAsyncComponent(async () => {
  const module = await import("@vueup/vue-quill");
  return module.QuillEditor;
});

type Step1Payload =
  | { mode: "upload"; title: string; scientificArea: string; file: File }
  | { mode: "text"; title: string; scientificArea: string; content: string };

const props = defineProps<{
  areas: ScientificAreaOption[];
  areasLoading?: boolean;
  loading?: boolean;
  error?: string;
}>();

const emit = defineEmits<{
  (e: "submit", payload: Step1Payload): void;
}>();

const mode = ref<"upload" | "text">("upload");
const form = reactive({
  title: "",
  scientificArea: "",
  file: null as File | null,
});
const content = shallowRef("");

const errors = reactive({
  title: "",
  scientificArea: "",
  file: "",
  content: "",
});

const loading = computed(() => props.loading ?? false);
const areasLoading = computed(() => props.areasLoading ?? false);
const error = computed(() => props.error || "");
const fileName = computed(() => form.file?.name || "");

const clearErrors = () => {
  errors.title = "";
  errors.scientificArea = "";
  errors.file = "";
  errors.content = "";
};

const handleFile = (event: Event) => {
  const target = event.target as HTMLInputElement;
  form.file = target.files?.[0] || null;
};

const isPdfFile = (file: File | null) => {
  if (!file) return false;
  if (file.type === "application/pdf") return true;
  return file.name.toLowerCase().endsWith(".pdf");
};

const stripHtml = (value: string) =>
  value
    .replace(/<style[^>]*>[\s\S]*?<\/style>/gi, "")
    .replace(/<script[^>]*>[\s\S]*?<\/script>/gi, "")
    .replace(/<[^>]*>/g, " ")
    .replace(/&nbsp;/g, " ")
    .replace(/\s+/g, " ")
    .trim();

const submit = () => {
  clearErrors();

  if (!form.title.trim()) errors.title = "Título obrigatório.";
  if (!form.scientificArea) errors.scientificArea = "Área científica obrigatória.";

  if (mode.value === "upload") {
    if (!form.file) {
      errors.file = "Ficheiro obrigatório.";
    } else if (!isPdfFile(form.file)) {
      errors.file = "O ficheiro deve ser PDF.";
    }
  }

  if (mode.value === "text" && !stripHtml(content.value)) {
    errors.content = "Conteúdo obrigatório.";
  }

  if (Object.values(errors).some((value) => value)) return;

  const title = form.title.trim();
  if (mode.value === "upload" && form.file) {
    emit("submit", {
      mode: "upload",
      title,
      scientificArea: form.scientificArea,
      file: form.file,
    });
    return;
  }

  emit("submit", {
    mode: "text",
    title,
    scientificArea: form.scientificArea,
    content: content.value.trim(),
  });
};
</script>

<style scoped>
.publication-editor :deep(.ql-editor) {
  height: 400px;
  overflow-y: auto;
}
</style>
