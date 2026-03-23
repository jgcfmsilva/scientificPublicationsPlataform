<template>
  <div class="space-y-4">
    <div
      v-for="comment in comments"
      :key="comment.id"
      class="rounded-2xl border-2 border-ink-400/80 bg-ink-100 px-4 py-4"
    >
      <div class="flex flex-wrap items-center justify-between gap-2">
        <div class="text-sm font-semibold text-gray-800">
          {{ comment.authorName || comment.authorUsername || comment.author || "Anonimo" }}
        </div>
        <div class="flex items-center gap-2 text-xs text-gray-700">
          <BaseBadge v-if="!comment.visible" tone="warning" size="xs">Oculto</BaseBadge>
          <span>{{ formatDateTime(comment.createdAt) }}</span>
        </div>
      </div>

      <div v-if="editingId === comment.id" class="mt-3 space-y-2">
        <BaseTextarea v-model="editDraft" placeholder="Atualiza o teu comentário..." :rows="3" />
        <div class="flex flex-wrap gap-2">
          <BaseButton
            size="sm"
            variant="outline"
            :disabled="isBusy(comment.id)"
            @click="confirmEdit(comment)"
          >
            Guardar
          </BaseButton>
          <BaseButton size="sm" variant="ghost" :disabled="isBusy(comment.id)" @click="cancelEdit">
            Cancelar
          </BaseButton>
        </div>
      </div>
      <p v-else class="mt-2 text-sm text-gray-700">{{ comment.content }}</p>

      <div v-if="canManage(comment)" class="mt-3 flex flex-wrap justify-end gap-2">
        <BaseButton
          v-if="canEdit(comment)"
          size="sm"
          variant="outline"
          :disabled="isBusy(comment.id)"
          @click="startEdit(comment)"
        >
          Editar
        </BaseButton>
        <BaseButton
          v-if="canToggle(comment)"
          size="sm"
          variant="outline"
          :disabled="isBusy(comment.id)"
          @click="$emit('toggle', comment)"
        >
          {{ comment.visible ? "Ocultar" : "Mostrar" }}
        </BaseButton>
        <BaseButton
          v-if="canDelete(comment)"
          size="sm"
          variant="danger"
          :disabled="isBusy(comment.id)"
          @click="$emit('delete', comment)"
        >
          Apagar
        </BaseButton>
      </div>
    </div>
    <div
      v-if="!comments.length"
      class="rounded-2xl border border-dashed border-ink-200 px-4 py-6 text-center text-sm text-ink-800"
    >
      Sem comentários por agora.
    </div>
  </div>
</template>

<script setup lang="ts">
import type { Comment } from "@/types/comment";
import { formatDateTime } from "@/utils/date";

const props = defineProps<{
  comments: Comment[];
  canModerate?: boolean;
  currentUsername?: string | null;
  busyId?: number | null;
  editSuccessId?: number | null;
}>();

const emit = defineEmits<{
  (e: "toggle", comment: Comment): void;
  (e: "edit", payload: { comment: Comment; content: string }): void;
  (e: "delete", comment: Comment): void;
}>();

const editingId = ref<number | null>(null);
const editDraft = ref("");

const isAuthor = (comment: Comment) => {
  const username = props.currentUsername;
  if (!username) return false;
  return comment.authorUsername === username || comment.author === username;
};

const canEdit = (comment: Comment) => isAuthor(comment);
const canToggle = (comment: Comment) => Boolean(props.canModerate) || isAuthor(comment);
const canDelete = (comment: Comment) => Boolean(props.canModerate) || isAuthor(comment);
const canManage = (comment: Comment) => canEdit(comment) || canToggle(comment) || canDelete(comment);

const isBusy = (commentId: number) => props.busyId === commentId;

const startEdit = (comment: Comment) => {
  editingId.value = comment.id;
  editDraft.value = comment.content;
};

const cancelEdit = () => {
  editingId.value = null;
  editDraft.value = "";
};

const confirmEdit = (comment: Comment) => {
  if (isBusy(comment.id)) return;
  emit("edit", { comment, content: editDraft.value });
};

watch(
  () => props.editSuccessId,
  (value) => {
    if (!value) return;
    if (editingId.value === value) {
      cancelEdit();
    }
  }
);
</script>
