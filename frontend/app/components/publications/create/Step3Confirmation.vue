<template>
  <div class="space-y-6">
    <div>
      <p class="text-xs uppercase tracking-[0.3em] text-[color:var(--text-muted)]">Step 3</p>
      <h2 class="font-heading text-2xl font-semibold text-[color:var(--text)]">Confirmação</h2>
    </div>

    <BaseCard variant="glass" padding="xl">
      <div class="flex flex-col items-center gap-4 text-center">
        <div class="flex h-16 w-16 items-center justify-center rounded-full bg-mint-600/20 text-2xl text-mint-700">
          ✓
        </div>
        <div>
          <h3 class="font-heading text-xl font-semibold text-[color:var(--text)]">
            {{ headline }}
          </h3>
          <p class="mt-2 text-sm text-[color:var(--text-muted)]">
            Estado: <span class="font-semibold text-[color:var(--text)]">{{ statusLabel }}</span>
          </p>
        </div>
        <div class="flex flex-wrap justify-center gap-3">
          <BaseButton :disabled="!publication" @click="goToPublication">Ver publicação</BaseButton>
          <BaseButton variant="outline" @click="goToMyPublications">Ver as minhas publicações</BaseButton>
          <BaseButton variant="ghost" @click="goToCatalog">Voltar à lista de publicações</BaseButton>
        </div>
      </div>
    </BaseCard>
  </div>
</template>

<script setup lang="ts">
import type { Publication } from "@/types/publication";
import { ROUTE_LINKS } from "@/router";
import { CAPABILITIES } from "@/config/capabilities";
import { can } from "@/utils/access/can";

const props = defineProps<{
  publication: Publication | null;
}>();

const auth = useAuthStore();
const canModerate = computed(() => can(auth.role, CAPABILITIES.CAN_MODERATE_PUBLICATIONS));
const headline = computed(() =>
  canModerate.value ? "Publicação criada com sucesso" : "Publicação submetida para aprovação com sucesso"
);

const statusLabel = computed(() => {
  const status = props.publication?.status;
  if (!status) return "Pendente de revisão";
  const map: Record<string, string> = {
    pending_author: "Por submeter",
    pending_approval: "Pendente de revisão",
    active: "Ativa",
    rejected: "Rejeitada",
    archived: "Arquivada",
    draft: "Rascunho",
  };
  return map[status] || status;
});

const goToPublication = () => {
  if (!props.publication) return;
  navigateTo(ROUTE_LINKS.publicationDetails(props.publication.id));
};

const goToMyPublications = () => {
  navigateTo(ROUTE_LINKS.myPublications);
};

const goToCatalog = () => {
  navigateTo(ROUTE_LINKS.publications);
};
</script>
