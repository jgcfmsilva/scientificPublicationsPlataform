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
    <div v-else-if="publication" class="space-y-6">
      <div>
        <p class="text-xs uppercase tracking-[0.3em] text-[color:var(--text-muted)]">Editar</p>
        <h1 class="font-heading text-3xl font-semibold text-[color:var(--text)]">
          {{ publication.title }}
        </h1>
        <p class="mt-2 text-sm text-[color:var(--text-muted)]">Atualize os dados da publicação.</p>
      </div>

      <PublicationEditForm :publication="publication" :areas="areas" :available-tags="availableTagsForEdit"
      :tags-loading="tagsLoading" :can-edit-own="canEditOwn" :can-edit-any="canEditAny" 
      :can-moderate="canModerate" :loading="saving" @submit="submitUpdate" />
    </div>
  </div>
</template>

<script setup lang="ts">
import type { AxiosError } from "axios";
import type { Publication, PublicationUpdatePayload } from "@/types/publication";
import type { ScientificAreaOption } from "@/types/scientific-area";
import PublicationEditForm from "@/components/publications/PublicationEditForm.vue";
import { publicationsService } from "@/services/publications/publications.service";
import { scientificAreasService } from "@/services/scientific-areas/scientific-areas.service";
import { ROUTE_LINKS } from "@/router";
import { CAPABILITIES } from "@/config/capabilities";
import { can } from "@/utils/access/can";
import type { Tag } from "~/types";
import { usersService } from "~/services";
import { tagsService } from "@/services/tags/tags.service";

definePageMeta({ title: "Editar publicação" });

const route = useRoute();
const auth = useAuthStore();
const ui = useUiStore();

const publication = ref<Publication | null>(null);
const areas = ref<ScientificAreaOption[]>([]);
const loading = ref(false);
const saving = ref(false);
const errorState = ref<"not-found" | "forbidden" | null>(null);
const availableTags = ref<Tag[]>([]);
const availableTagsAdmin = ref<Tag[]>([]);
const tagsLoading = ref(false);

const isAdminOrResponsavel = computed(() =>
  ["ADMIN", "RESPONSAVEL"].includes(String(auth.role || "").toUpperCase())
);

const availableTagsForEdit = computed(() =>
  isAdminOrResponsavel.value ? availableTagsAdmin.value : availableTags.value
);

const canEditAny = computed(() => can(auth.role, CAPABILITIES.CAN_EDIT_ANY_PUBLICATION_FIELDS));
const canModerate = computed(() => can(auth.role, CAPABILITIES.CAN_MODERATE_PUBLICATIONS));
const canEditOwn = computed(() => {
  if (!publication.value) return false;
  if (!can(auth.role, CAPABILITIES.CAN_EDIT_PUBLICATION_FIELDS)) return false;
  const username = auth.user?.username;
  if (!username) return false;
  return publication.value.createdBy === username || publication.value.author === username;
});

const getId = () => Number(route.params.id);

const loadPublication = async () => {
  const id = getId();
  if (!id) return;
  loading.value = true;
  errorState.value = null;
  try {
    publication.value = await publicationsService.getPublication(id);
  } catch (error) {
    const status = (error as AxiosError)?.response?.status;
    if (status === 404) errorState.value = "not-found";
    else if (status === 403) errorState.value = "forbidden";
    else errorState.value = "not-found";
  } finally {
    loading.value = false;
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

const loadTagsAdmin = async () => {
  tagsLoading.value = true;
  try {
    availableTagsAdmin.value = await tagsService.list();
  } finally {
    tagsLoading.value = false;
  }
};

const loadTagsForRole = async () => {
  if (isAdminOrResponsavel.value) {
    await loadTagsAdmin();
  } else {
    await loadTags();
  }
};

const loadAreas = async () => {
  areas.value = await scientificAreasService.list();
};

const submitUpdate = async ({
  payload,
  file,
}: {
  payload: PublicationUpdatePayload;
  file?: File | null;
}) => {
  if (!publication.value) return;
  saving.value = true;
  try {
    if (file) {
      await publicationsService.updatePublicationWithFile(publication.value.id, payload, file);
    } else {
      await publicationsService.updatePublication(publication.value.id, payload);
    }
    const message = payload.submit ? "Submetido para revisão" : "Atualizado com sucesso";
    ui.pushToast({ title: message, tone: "success" });
    navigateTo(ROUTE_LINKS.publicationDetails(publication.value.id));
  } catch (error) {
    ui.pushToast({ title: "Erro ao atualizar", tone: "error" });
  } finally {
    saving.value = false;
  }
};

onMounted(async () => {
  await Promise.all([loadPublication(), loadAreas(), loadTagsForRole()]);
});
</script>
