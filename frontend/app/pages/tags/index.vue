<template>
  <div class="space-y-8">
    <div class="flex flex-wrap items-start justify-between gap-4">
      <div>
        <p class="text-xs uppercase tracking-[0.3em] text-[color:var(--text-muted)]">Tags</p>
        <h1 class="font-heading text-3xl font-semibold text-[color:var(--text)]">Explorar Tags</h1>
        <p class="mt-2 text-sm text-[color:var(--text-muted)]">
          Subscrições personalizadas para receber recomendações.
        </p>
      </div>
      <div class="flex gap-2">
        <BaseButton v-if="canImportTags" size="sm" variant="outline" @click="openImportModal">Importar CSV</BaseButton>
        <BaseButton size="sm" variant="outline" @click="openAddTagModal">Adicionar tag</BaseButton>
      </div>
    </div>

    <BaseCard variant="glass" padding="lg">
      <BaseInput v-model="searchQuery" label="Pesquisar tags" placeholder="Escreva para procurar" />
    </BaseCard>

    <div v-if="tags.loading" class="space-y-3 py-12 text-center text-xs text-[color:var(--text-muted)]">
      <BaseSpinner />
      <p>A pesquisar...</p>
    </div>
    <div v-else-if="!tags.items.length" class="py-12 text-center text-sm text-[color:var(--text-muted)]">
      {{ searchQuery.trim() ? "Não foram encontradas tags." : "Sem tags para mostrar." }}
    </div>
    <div v-else class="grid gap-4 md:grid-cols-2">
      <BaseCard v-for="tag in tags.items" :key="tag.id" variant="glass" padding="lg">
        <div class="flex items-start justify-between gap-3">
          <div>
            <p class="text-xs uppercase tracking-[0.3em] text-[color:var(--text-muted)]">Tag</p>
            <h2 class="mt-2 text-lg font-semibold text-[color:var(--text)]">{{ tag.name }}</h2>
            <p class="mt-2 text-xs text-[color:var(--text-muted)]">
              {{ tag.description || "Sem descrição" }}
            </p>
          </div>
          <div class="flex flex-row items-end gap-2">
            <BaseButton size="sm" :variant="isSubscribed(tag) ? 'primary' : 'outline'" @click="toggleTag(tag)">
              {{ isSubscribed(tag) ? "Subscrita" : "Subscrever" }}
            </BaseButton>
            <BaseButton
              v-if="canToggleTagVisibility"
              size="sm"
              variant="outline"
              :loading="visibilityLoading[tag.id]"
              @click="toggleVisibility(tag)"
            >
              {{ isVisible(tag) ? "Ocultar" : "Mostrar" }}
            </BaseButton>
          </div>
        </div>
        <div class="flex gap-3 mt-3 items-center">
          <BaseBadge :tone="isVisible(tag) ? 'success' : 'neutral'">
            {{ isVisible(tag) ? "Visível" : "Oculta" }}
          </BaseBadge>
          <div class="text-xs text-[color:var(--text-muted)]">
            {{ tag.subscribers?.length || 0 }} {{ tag.subscribers?.length === 1 ? "subscrição" : "subscrições" }}
          </div>
        </div>
      </BaseCard>
    </div>
  </div>

  <BaseModal
    :open="addTagOpen"
    title="Adicionar tag"
    subtitle="Preencha os dados da nova tag."
    subtitle-class="text-ink-800"
    @close="addTagOpen = false"
  >
    <div class="space-y-4">
      <BaseInput v-model="newTagName" label="Nome" placeholder="Ex.: Biotecnologia" />
      <BaseTextarea v-model="newTagDescription" label="Descrição" placeholder="Breve descrição" :rows="3" />
      <p v-if="newTagError" class="text-xs text-[color:var(--danger)]">{{ newTagError }}</p>
      <div class="flex justify-end gap-2">
        <BaseButton variant="danger" @click="addTagOpen = false">Cancelar</BaseButton>
        <BaseButton :loading="newTagLoading" @click="submitNewTag">Guardar</BaseButton>
      </div>
    </div>
  </BaseModal>

  <BaseModal
    v-if="canImportTags"
    :open="importModalOpen"
    title="Importar tags via CSV"
    subtitle="Formato: name, description, visible"
    subtitle-class="text-ink-800"
    @close="importModalOpen = false"
  >
    <div class="space-y-4">
      <p class="text-xs text-[color:var(--text-muted)]">
        Inclua cabeçalho: <code>name,description,visible</code>. <br>Valores de visibilidade aceitam: <code>true/1/yes/sim</code>.
      </p>
      <input
        type="file"
        accept=".csv"
        class="w-full rounded-md border border-[color:var(--border)] bg-[color:var(--surface)] p-2 text-sm"
        @change="onImportFileChange"
      />
      <p v-if="importError" class="text-xs text-[color:var(--danger)]">{{ importError }}</p>
      <div v-if="importLoading" class="space-y-2">
        <div class="flex justify-between text-xs text-[color:var(--text-muted)]">
          <span>A importar tags...</span>
          <span>{{ importProgress }}/{{ importTotal }}</span>
        </div>
        <div class="h-2 w-full overflow-hidden rounded-full bg-[color:var(--border)]">
          <div
            class="h-full bg-[color:var(--primary)] transition-all"
            :style="{ width: importProgressPercent + '%' }"
          />
        </div>
      </div>
      <div class="flex justify-end gap-2">
        <BaseButton variant="danger" @click="importModalOpen = false" :disabled="importLoading">Cancelar</BaseButton>
        <BaseButton :loading="importLoading" @click="submitImport">Importar</BaseButton>
      </div>
    </div>
  </BaseModal>
</template>

<script setup lang="ts">
import { Role } from "@/enums/Role";

definePageMeta({ title: "Tags" });

const tags = useTagsStore();
const ui = useUiStore();
const auth = useAuthStore();
const searchQuery = ref("");
const searchTimer = ref<ReturnType<typeof setTimeout> | null>(null);

const isSubscribed = (tag: Parameters<typeof tags.isSubscribed>[0]) => tags.isSubscribed(tag);

const toggleTag = async (tag: Parameters<typeof tags.isSubscribed>[0]) => {
  if (isSubscribed(tag)) {
    await tags.unsubscribe(tag.id, false);
    ui.pushToast({ title: "Subscrição removida", tone: "info" });
  } else {
    await tags.subscribe(tag.id, false);
    ui.pushToast({ title: "Tag subscrita", tone: "success" });
  }
  await refreshTags();
};

const refreshTags = async () => {
  const query = searchQuery.value.trim();
  if (query) {
    await tags.searchTags(query);
  } else {
    await tags.fetchTags();
  }
};

watch(searchQuery, () => {
  if (searchTimer.value) {
    clearTimeout(searchTimer.value);
  }
  searchTimer.value = setTimeout(() => {
    refreshTags();
  }, 400);
});

onBeforeUnmount(() => {
  if (searchTimer.value) {
    clearTimeout(searchTimer.value);
  }
});

onMounted(refreshTags);

const addTagOpen = ref(false);
const newTagName = ref("");
const newTagDescription = ref("");
const newTagError = ref("");
const newTagLoading = ref(false);

const openAddTagModal = () => {
  newTagName.value = "";
  newTagDescription.value = "";
  newTagError.value = "";
  addTagOpen.value = true;
};

const submitNewTag = async () => {
  const name = newTagName.value.trim();
  if (!name) {
    newTagError.value = "Indique um nome para a tag.";
    return;
  }
  newTagLoading.value = true;
  newTagError.value = "";
  try {
    await tags.createTag({
      name,
      description: newTagDescription.value.trim() || undefined,
    });

    ui.pushToast({ title: "Tag criada", tone: "success" });
    addTagOpen.value = false;
  } catch (error: any) {
    newTagError.value = error?.response?.data?.message || "Ocorreu um erro ao criar a tag.";
  } finally {
    newTagLoading.value = false;
  }
};

const visibilityLoading = ref<Record<number, boolean>>({});

const isVisible = (tag: { visible: boolean }) => tag.visible;

const toggleVisibility = async (tag: { id: number; visible: boolean }) => {
  visibilityLoading.value[tag.id] = true;
  try {
    await tags.updateTag(tag.id, {
      visible: isVisible(tag) ? false : true,
    });
    await refreshTags();
    ui.pushToast({
      title: isVisible(tag) ? "Tag ocultada" : "Tag visível",
      tone: "success",
    });
  } catch (error: any) {
    ui.pushToast({ title: "Erro ao atualizar visibilidade", tone: "error" });
  } finally {
    visibilityLoading.value[tag.id] = false;
  }
};

const canToggleTagVisibility = computed(
  () => auth.role === Role.RESPONSAVEL || auth.role === Role.ADMINISTRADOR
);
const canImportTags = computed(() => auth.role === Role.ADMINISTRADOR);

const importModalOpen = ref(false);
const importFile = ref<File | null>(null);
const importError = ref("");
const importLoading = ref(false);
const importProgress = ref(0);
const importTotal = ref(0);
const IMPORT_ROW_DELAY_MS = 400;

const importProgressPercent = computed(() =>
  importTotal.value ? Math.min(100, Math.round((importProgress.value / importTotal.value) * 100)) : 0
);

const openImportModal = () => {
  if (!canImportTags.value) return;
  importFile.value = null;
  importError.value = "";
  importProgress.value = 0;
  importTotal.value = 0;
  importModalOpen.value = true;
};

const onImportFileChange = (event: Event) => {
  const target = event.target as HTMLInputElement;
  importFile.value = target.files?.[0] || null;
  importError.value = "";
};

const parseCsv = (text: string) => {
  const lines = text.split(/\r?\n/).map((l) => l.trim()).filter(Boolean);
  if (!lines.length) throw new Error("Ficheiro vazio.");
  const [headerLine, ...rows] = lines;
  const headers = headerLine.split(",").map((h) => h.trim().toLowerCase());
  const required = ["name", "description", "visible"];
  const missing = required.filter((r) => !headers.includes(r));
  if (missing.length) throw new Error(`Cabeçalho em falta: ${missing.join(", ")}`);
  const idx = (key: string) => headers.indexOf(key);
  return rows.map((line, i) => {
    const cols = line.split(",").map((c) => c.trim());
    if (cols.length < 3) throw new Error(`Linha ${i + 2} incompleta.`);
    const name = cols[idx("name")];
    const description = cols[idx("description")];
    const visibleRaw = cols[idx("visible")]?.toLowerCase();
    if (!name) throw new Error(`Linha ${i + 2}: nome é obrigatório.`);
    const visible = ["true", "1", "yes", "sim"].includes(visibleRaw);
    return { name, description: description || undefined, visible };
  });
};

const submitImport = async () => {
  if (!canImportTags.value) {
    importError.value = "Apenas administradores podem importar tags.";
    return;
  }
  if (!importFile.value) {
    importError.value = "Selecione um ficheiro CSV.";
    return;
  }
  importLoading.value = true;
  importError.value = "";
  importProgress.value = 0;
  importTotal.value = 0;
  try {
    const text = await importFile.value.text();
    const rows = parseCsv(text);
    if (!rows.length) throw new Error("Nenhuma linha válida encontrada.");
    importTotal.value = rows.length;
    for (const row of rows) {
      const response = await tags.createTag(row);
      console.log("Import response:", response);
      importProgress.value += 1;
      await new Promise((resolve) => setTimeout(resolve, IMPORT_ROW_DELAY_MS));
    }
    await refreshTags();
    ui.pushToast({ title: "Tags importadas", tone: "success" });
    importModalOpen.value = false;
  } catch (error: any) {
    console.log("Import error:", error);
    importError.value = error?.response?.data?.error || "Erro ao importar CSV.";
  } finally {
    importLoading.value = false;
  }
};
</script>
