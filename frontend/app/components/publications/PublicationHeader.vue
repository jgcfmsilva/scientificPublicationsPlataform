<template>
  <div class="grid gap-6 md:grid-cols-[1fr_auto] md:items-start">
    <!-- ESQUERDA -->
    <div class="space-y-4 min-w-0">
      <div class="space-y-2">
        <p class="text-xs uppercase tracking-[0.3em] text-[color:var(--text-muted)]">Publicação</p>

        <h1 class="font-heading text-3xl font-semibold text-[color:var(--text)] break-words">
          {{ publication.title + " (#" + publication.id + ")" }}
        </h1>

        <div v-if="showTags && publication.tags?.length" class="flex flex-wrap gap-2">
          <BaseBadge v-for="tag in publication.tags" :key="tag" tone="neutral" size="sm">
            {{ tag }}
          </BaseBadge>
        </div>

        <div class="flex flex-wrap items-center gap-x-2 gap-y-1 text-xs text-[color:var(--text-muted)]">
          <span>{{ publication.scientificArea || "Área não definida" }}</span>
          <span v-if="publication.author">· {{ publication.author }}</span>
          <span v-if="publication.createdAt">· {{ formatDateTime(publication.createdAt) }}</span>
        </div>
      </div>

      <!-- MÉTRICAS -->
      <div class="flex flex-wrap items-center gap-4 text-xs text-[color:var(--text-muted)]">
        <span class="flex items-center gap-1.5">
          <svg class="h-4 w-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
            <path
              stroke-linecap="round"
              stroke-linejoin="round"
              stroke-width="2"
              d="M11.049 2.927c.3-.921 1.603-.921 1.902 0l1.519 4.674a1 1 0 00.95.69h4.915c.969 0 1.371 1.24.588 1.81l-3.976 2.888a1 1 0 00-.363 1.118l1.518 4.674c.3.922-.755 1.688-1.538 1.118l-3.976-2.888a1 1 0 00-1.176 0l-3.976 2.888c-.783.57-1.838-.197-1.538-1.118l1.518-4.674a1 1 0 00-.363-1.118l-3.976-2.888c-.784-.57-.38-1.81.588-1.81h4.914a1 1 0 00.951-.69l1.519-4.674z"
            />
          </svg>
          {{ ratingLabel }}
        </span>

        <span class="flex items-center gap-1.5">
          <svg class="h-4 w-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
            <path
              stroke-linecap="round"
              stroke-linejoin="round"
              stroke-width="2"
              d="M7 8h10M7 12h4m1 8h5a2 2 0 002-2V7a2 2 0 00-2-2H5a2 2 0 00-2 2v8l4 4z"
            />
          </svg>
          {{ commentLabel }}
        </span>
      </div>

      <div class="flex flex-wrap gap-2 items-center">
          <BaseBadge v-if="showStatus" :tone="statusTone" size="sm" aria-label="Estado da publicação">
            Estado: {{ statusLabel }}
          </BaseBadge>

          <BaseBadge v-if="showVisibility" :tone="publication.visible ? 'success' : 'warning'" size="sm">
            Visibilidade: {{ publication.visible ? "Visível" : "Oculta" }}
            <BaseToggle
              v-if="canToggleVisibility"
              class="ml-2"
              :model-value="publication.visible"
              aria-label="Alternar visibilidade"
              @update:model-value="emit('toggle-visibility')"
            />
          </BaseBadge>

          <BaseBadge :tone="props.publication.showComments ? 'success' : 'danger'" size="sm">
            Comentários: {{ props.publication.showComments ? "Ativos" : "Desativados" }}
            <BaseToggle
              v-if="canToggleComments"
              class="ml-2"
              :model-value="props.publication.showComments"
              aria-label="Alternar comentários"
              @update:model-value="emit('toggle-comments')"
            />
          </BaseBadge>
          <BaseBadge :tone="props.publication.showTags ? 'success' : 'danger'" size="sm">
            Tags: {{ props.publication.showTags ? "Visíveis" : "Ocultas" }}
            <BaseToggle
              v-if="canToggleTags"
              class="ml-2"
              :model-value="props.publication.showTags"
              aria-label="Alternar tags"
              @update:model-value="emit('toggle-tags')"
            />
          </BaseBadge>
        </div>
    </div>

    <!-- DIREITA -->
    <div class="flex flex-col items-stretch gap-2 md:items-end md:min-w-[220px]">
      <div class="flex justify-end">
        <slot name="actions" />
      </div>
    </div>
  </div>
</template>


<script setup lang="ts">
import type { Publication } from "@/types/publication";
import { formatDateTime } from "@/utils/date";

const props = withDefaults(
  defineProps<{
    publication: Publication;
    showStatus?: boolean;
    showVisibility?: boolean;
    showTags?: boolean;
    canToggleVisibility?: boolean;
    canToggleComments?: boolean;
    canToggleTags?: boolean;
  }>(),
  {
    showStatus: false,
    showVisibility: false,
    showTags: true,
    canToggleVisibility: false,
    canToggleComments: false,
    canToggleTags: false,
  }
);

const emit = defineEmits<{
  (e: "toggle-visibility"): void;
  (e: "toggle-comments"): void;
  (e: "toggle-tags"): void;
}>();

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
  return "info";
});

const ratingLabel = computed(() => {
  const rating = props.publication.averageRating ?? 0;
  const count = props.publication.ratingCount;
  if (typeof count === "number") {
    return `${rating.toFixed(1)} (${count})`;
  }
  return rating.toFixed(1);
});

const commentLabel = computed(() => {
  const count =
    typeof props.publication.commentCount === "number"
      ? props.publication.commentCount
      : props.publication.comments?.length ?? 0;
  return `${count} comentário${count === 1 ? "" : "s"}`;
});
</script>
