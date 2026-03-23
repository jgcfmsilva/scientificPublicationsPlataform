<template>
  <div class="py-12">
    <BaseSpinner />
  </div>
</template>

<script setup lang="ts">
import { ROUTE_LINKS } from "@/router";

definePageMeta({ title: "Submeter publicação" });

onMounted(() => {
  navigateTo(ROUTE_LINKS.publicationCreate);
});
</script>
