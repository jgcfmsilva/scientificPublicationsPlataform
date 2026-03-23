<template>
  <div class="space-y-8">
    <div v-if="tag">
      <h2 class="font-heading text-2xl font-semibold text-ink-900">{{ tag.name }}</h2>
      <p class="mt-2 text-sm text-ink-600">{{ tag.description || "Sem descricao" }}</p>
    </div>

    <div v-if="publications.loading" class="py-12">
      <BaseSpinner />
    </div>

    <div v-else class="grid gap-6 lg:grid-cols-2">
      <PublicationCard v-for="item in publications.items" :key="item.id" :publication="item" />
    </div>
  </div>
</template>

<script setup lang="ts">
definePageMeta({ title: "Detalhe da tag", subtitle: "Publicações associadas" });

const route = useRoute();
const tags = useTagsStore();
const publications = usePublicationsStore();

const tag = computed(() => tags.items.find((item) => item.id === Number(route.params.id)));

const load = async () => {
  if (!tags.items.length) {
    await tags.fetchTags();
  }
  if (tag.value) {
    await publications.fetchPublications({ tag: tag.value.name });
  }
};

onMounted(load);
</script>
