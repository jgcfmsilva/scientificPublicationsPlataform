<template>
  <div class="glass-card rounded-3xl px-6 py-5 shadow-soft hover:shadow-lift animate-fade-in">
    <div class="flex flex-wrap items-start justify-between gap-3">
      <div class="flex-1 min-w-0">
        <h3
          class="font-heading text-lg font-semibold text-ink-900 line-clamp-2 transition-colors group-hover:text-ocean-600">
          {{ publication.title }}
        </h3>
        <p class="mt-1.5 text-xs text-ink-700">
          {{ publication.scientificArea || "Área não definida" }}
          <span v-if="publication.author"> • {{ publication.author }}</span>
        </p>
      </div>
      <div v-if="showStatus" class="flex flex-col items-end gap-2">
        <BaseBadge :tone="statusTone" size="sm">
          {{ statusLabel }}
        </BaseBadge>
        <BaseBadge :tone="visibilityTone" size="sm">
          {{ visibilityLabel }}
        </BaseBadge>
      </div>
    </div>
    <div v-if="publication.tags?.length" class="mt-4 flex flex-wrap gap-2">
      <BaseBadge v-for="tag in publication.tags" :key="tag" tone="neutral" size="sm"
        class="hover:bg-ink-300/50 transition-colors cursor-pointer">
        {{ tag }}
      </BaseBadge>
    </div>
    <div class="mt-5 flex flex-wrap items-center justify-between gap-4">
      <div class="flex flex-wrap items-center gap-4 text-xs text-ink-700">
        <span class="flex items-center gap-1.5">
          <svg class="h-3.5 w-3.5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
            <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2"
              d="M8 7V3m8 4V3m-9 8h10M5 21h14a2 2 0 002-2V7a2 2 0 00-2-2H5a2 2 0 00-2 2v12a2 2 0 002 2z" />
          </svg>
          {{ formatDateTime(publication.createdAt) }}
        </span>
        <span class="flex items-center gap-1.5">
          <svg class="h-3.5 w-3.5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
            <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2"
              d="M11.049 2.927c.3-.921 1.603-.921 1.902 0l1.519 4.674a1 1 0 00.95.69h4.915c.969 0 1.371 1.24.588 1.81l-3.976 2.888a1 1 0 00-.363 1.118l1.518 4.674c.3.922-.755 1.688-1.538 1.118l-3.976-2.888a1 1 0 00-1.176 0l-3.976 2.888c-.783.57-1.838-.197-1.538-1.118l1.518-4.674a1 1 0 00-.363-1.118l-3.976-2.888c-.784-.57-.38-1.81.588-1.81h4.914a1 1 0 00.951-.69l1.519-4.674z" />
          </svg>
          {{ ratingLabel }}
        </span>
        <span class="flex items-center gap-1.5">
          <svg class="h-3.5 w-3.5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
            <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2"
              d="M7 8h10M7 12h4m1 8h5a2 2 0 002-2V7a2 2 0 00-2-2H5a2 2 0 00-2 2v8l4 4z" />
          </svg>
          {{ commentLabel }}
        </span>
      </div>
      <div class="flex items-center gap-2">
        <BaseButton size="sm" variant="outline" @click="navigateTo(ROUTE_LINKS.publicationDetails(publication.id))">
          Ver detalhes
        </BaseButton>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import type { Publication } from "@/types/publication";
import { ROUTE_LINKS } from "@/router";
import { formatDateTime } from "@/utils/date";

const props = withDefaults(defineProps<{ publication: Publication; showStatus?: boolean }>(), {
  showStatus: false,
});

const statusLabel = computed(() => {
  if (props.publication.status === "active") return "Ativa";
  if (props.publication.status === "pending_approval") return "Pendente de Aprovação";
  if (props.publication.status === "pending_author") return "Por submeter";
  if (props.publication.status === "rejected") return "Rejeitada";
  if (props.publication.status === "archived") return "Arquivada";
  return "Indefinida";
});

const statusTone = computed(() => {
  if (props.publication.status === "active") return "success";
  if (props.publication.status === "rejected") return "warning";
  if (props.publication.status === "archived") return "neutral";
  if (props.publication.status === "pending_approval") return "info";
  return "neutral";
});

const visibilityTone = computed(() => {
  if (props.publication.visible) return "success";
  return "warning";
});

const visibilityLabel = computed(() =>
  props.publication.visible ? "Visibilidade: Visível" : "Visibilidade: Oculta"
);

const ratingLabel = computed(() => {
  const rating = props.publication.averageRating ?? 0;
  const count = props.publication.ratingCount;
  if (typeof count === "number") {
    return `${rating.toFixed(1)} (${count})`;
  }
  return rating.toFixed(1);
});
console.log(props.publication)
const commentLabel = computed(() => {
  const count =
    typeof props.publication.commentCount === "number"
      ? props.publication.commentCount
      : props.publication.comments?.length ?? 0;
  return `${count} comentário${count === 1 ? "" : "s"}`;
});
</script>
