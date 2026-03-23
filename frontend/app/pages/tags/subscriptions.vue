<template>
  <div class="space-y-8">
    <div>
      <h2 class="font-heading text-2xl font-semibold text-ink-900">Minhas tags subscritas</h2>
      <p class="text-sm text-ink-600">Acompanhe as tags subscritas.</p>
    </div>

    <div v-if="tags.loading" class="py-12">
      <BaseSpinner />
    </div>

    <div v-else-if="!subscribed.length" class="py-12 text-center text-sm text-ink-600">
      Ainda nao subscreveste nenhuma tag.
    </div>

    <div v-else class="grid gap-6 lg:grid-cols-2">
      <div v-for="tag in subscribed" :key="tag.id" class="rounded-3xl bg-ink-100 p-6 shadow-soft">
        <h3 class="font-heading text-lg font-semibold text-ink-900">{{ tag.name }}</h3>
        <p class="mt-2 text-sm text-ink-600">{{ tag.description || "Sem descricao" }}</p>
        <div class="mt-4 flex items-center justify-between">
          <span class="text-xs text-ink-500">{{ tag.subscribers?.length || 0 }} subscrições</span>
          <BaseButton size="sm" variant="outline" @click="unsubscribe(tag.id)">Remover</BaseButton>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
definePageMeta({ title: "Subscricoes", subtitle: "Minhas tags" });

const tags = useTagsStore();
const auth = useAuthStore();
const ui = useUiStore();

const subscribed = computed(() =>
  tags.items.filter((tag) => tag.subscribers?.includes(auth.user?.email || ""))
);

const unsubscribe = async (id: number) => {
  await tags.unsubscribe(id);
  ui.pushToast({ title: "Subscrição removida", tone: "info" });
};

onMounted(tags.fetchTags);
</script>
