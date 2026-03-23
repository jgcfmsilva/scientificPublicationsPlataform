<template>
  <BaseCard variant="glass" padding="lg">
    <div class="space-y-8">
      <div class="space-y-4">
        <p class="text-xs uppercase tracking-[0.3em] text-[color:var(--text-muted)]">Texto</p>
        <div class="grid gap-4 lg:grid-cols-3">
          <BaseInput v-model="draft.title" label="Título" placeholder="Título da publicação" />
          <BaseInput v-model="draft.author" label="Autor" placeholder="Nome do autor" />
          <div class="space-y-2">
            <BaseInput v-model="draft.tag" label="Tag" placeholder="Ex: AI, Química" />
            <div v-if="tagSuggestions.length" class="flex flex-wrap gap-2">
              <button v-for="tag in tagSuggestions" :key="tag.id ?? tag.name" type="button"
                class="rounded-full border border-[color:var(--border)] bg-[color:var(--surface)]/70 px-3 py-1 text-xs text-[color:var(--text)] transition hover:border-[color:var(--primary)]"
                @click="selectTag(tag.name)">
                {{ tag.name }}
              </button>
            </div>
            <p v-if="tagsLoading" class="text-xs text-[color:var(--text-muted)]">A procurar tags...</p>
          </div>
        </div>
      </div>

      <div class="space-y-4">
        <p class="text-xs uppercase tracking-[0.3em] text-[color:var(--text-muted)]">Classificação / étricas</p>
        <div class="grid gap-4 lg:grid-cols-[1fr,1fr,1fr]">
          <BaseSelect v-model="draft.filterBy" label="Filtrar por">
            <option v-for="option in filterByOptions" :key="option.value" :value="option.value">
              {{ option.label }}
            </option>
          </BaseSelect>
          <BaseInput v-model="draft.min" label="Mínimo" type="number" placeholder="Min" />
          <BaseInput v-model="draft.max" label="Máximo" type="number" placeholder="Max" />
        </div>
      </div>

      <div class="grid gap-6 lg:grid-cols-3">
        <div class="space-y-4">
          <p class="text-xs uppercase tracking-[0.3em] text-[color:var(--text-muted)]">Área científica</p>
          <BaseSelect v-model="draft.scientificArea" label="Área">
            <option value="">Todas</option>
            <option v-for="area in areas" :key="area.value" :value="area.value">
              {{ area.label }}
            </option>
          </BaseSelect>
        </div>
        <div v-if="showStatusFilter" class="space-y-4">
          <p class="text-xs uppercase tracking-[0.3em] text-[color:var(--text-muted)]">Status</p>
          <BaseSelect v-model="draft.status" label="Estado">
            <option v-for="option in statusOptions" :key="option.value" :value="option.value">
              {{ option.label }}
            </option>
          </BaseSelect>
        </div>
        <div class="space-y-4">
          <p class="text-xs uppercase tracking-[0.3em] text-[color:var(--text-muted)]">Datas</p>
          <div class="grid gap-4 sm:grid-cols-2">
            <BaseInput v-model="draft.startDate" label="Início" type="date" />
            <BaseInput v-model="draft.endDate" label="Fim" type="date" />
          </div>
        </div>
      </div>

      <div class="space-y-4">
        <p class="text-xs uppercase tracking-[0.3em] text-[color:var(--text-muted)]">Ordenar por</p>
        <div class="grid gap-4 lg:grid-cols-[1fr,1fr]">
          <BaseSelect v-model="draft.orderBy" label="Ordenar por">
            <option v-for="option in orderByOptions" :key="option.value" :value="option.value">
              {{ option.label }}
            </option>
          </BaseSelect>
          <BaseSelect v-model="draft.orderDir" label="Direção">
            <option value="DESC">Descendente</option>
            <option value="ASC">Ascendente</option>
          </BaseSelect>
        </div>
      </div>

      <div class="flex flex-wrap justify-end gap-3">
        <BaseButton variant="outline" @click="resetFilters">Limpar</BaseButton>
        <BaseButton :loading="loading" @click="applyFilters">Pesquisar</BaseButton>
      </div>
    </div>
  </BaseCard>
</template>

<script setup lang="ts">
import type { ScientificAreaOption } from "@/types/scientific-area";
import type { PublicationFiltersForm } from "@/types/publications";
import type { Tag } from "@/types/tag";
import { tagsService } from "@/services/tags/tags.service";

type SelectOption = { label: string; value: string };

const props = withDefaults(
  defineProps<{
    modelValue: PublicationFiltersForm;
    areas: ScientificAreaOption[];
    statusOptions: SelectOption[];
    filterByOptions: SelectOption[];
    orderByOptions: SelectOption[];
    loading?: boolean;
    showStatusFilter?: boolean;
  }>(),
  {
    showStatusFilter: true,
  }
);

const emit = defineEmits<{
  (e: "apply", value: PublicationFiltersForm): void;
  (e: "reset"): void;
}>();

const draft = reactive<PublicationFiltersForm>({ ...props.modelValue });

watch(
  () => props.modelValue,
  (value) => {
    Object.assign(draft, value);
  },
  { deep: true }
);

const tagSuggestions = ref<Tag[]>([]);
const tagsLoading = ref(false);
let tagTimer: ReturnType<typeof setTimeout> | null = null;

const runTagSearch = () => {
  if (tagTimer) clearTimeout(tagTimer);
  const term = draft.tag.trim();
  if (!term) {
    tagSuggestions.value = [];
    return;
  }
  tagTimer = setTimeout(async () => {
    tagsLoading.value = true;
    try {
      tagSuggestions.value = await tagsService.search(term);
    } catch (error) {
      tagSuggestions.value = [];
    } finally {
      tagsLoading.value = false;
    }
  }, 300);
};

watch(
  () => draft.tag,
  () => {
    runTagSearch();
  }
);

const selectTag = (tagName: string) => {
  draft.tag = tagName;
  tagSuggestions.value = [];
};

const applyFilters = () => {
  emit("apply", { ...draft });
};

const resetFilters = () => {
  emit("reset");
};

onBeforeUnmount(() => {
  if (tagTimer) clearTimeout(tagTimer);
});
</script>
