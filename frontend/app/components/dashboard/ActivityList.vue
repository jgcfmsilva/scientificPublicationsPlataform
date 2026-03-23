<template>
  <div class="space-y-3">
    <div
      v-for="(item, index) in items"
      :key="item.id"
      class="glass-card rounded-2xl px-4 py-3 border-l-4 transition-all duration-300 hover:-translate-x-1 animate-slide-up"
      :style="{ animationDelay: `${index * 50}ms` }"
      :class="actionBorderClass(item.action)"
    >
      <div class="flex items-start justify-between gap-3">
        <div class="flex min-w-0 flex-1 items-start gap-3">
          <div class="h-10 w-10 shrink-0 overflow-hidden rounded-full border border-ink-200 bg-ink-100">
            <img :src="getAvatarUrl(item.avatarUrl)" alt="Avatar" class="h-full w-full object-cover" />
          </div>
          <div class="min-w-0 flex-1">
            <p class="text-xs font-semibold text-ink-700">{{ item.username || "-" }}</p>
            <p class="mt-1 text-sm font-semibold text-ink-900">{{ item.action }}</p>
          </div>
        </div>
        <span class="text-xs text-ink-500 whitespace-nowrap">{{ formatDateTime(item.createdAt) }}</span>
      </div>
    </div>
    <div v-if="!items.length" class="text-center py-8 text-ink-500 text-sm">
      Sem atividade recente
    </div>
  </div>
</template>

<script setup lang="ts">
import type { HistoryEvent } from "@/types/history";
import { formatDateTime } from "@/utils/date";
import { getAvatarUrl } from "@/utils/avatar";

const props = defineProps<{ items: HistoryEvent[] }>();

const actionBorderClass = (action: string) => {
  const actionLower = action.toLowerCase();
  if (actionLower.includes("criou") || actionLower.includes("adicionou")) return "border-l-mint-600";
  if (actionLower.includes("editou") || actionLower.includes("atualizou") || actionLower.includes("mudou")) {
    return "border-l-ocean-600";
  }
  if (actionLower.includes("removeu") || actionLower.includes("eliminou")) return "border-l-ember-600";
  return "border-l-pine-600";
};
</script>
