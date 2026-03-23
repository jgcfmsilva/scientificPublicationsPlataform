<template>
  <BaseBadge :tone="active ? 'success' : 'warning'">
    {{ active ? "Ativo" : "Suspenso" }}
  </BaseBadge>
</template>

<script setup lang="ts">
const props = defineProps<{ active: boolean }>();
</script>
