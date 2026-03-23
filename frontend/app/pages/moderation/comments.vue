<template>
  <div class="space-y-8">
    <div>
      <p class="text-xs uppercase tracking-[0.3em] text-[color:var(--text-muted)]">Moderação</p>
      <h1 class="font-heading text-3xl font-semibold text-[color:var(--text)]">Comentários</h1>
      <p class="mt-2 text-sm text-[color:var(--text-muted)]">
        Acompanhe e avalie comentários pendentes de moderação.
      </p>
    </div>
    <AlertBanner tone="info">Sem comentários para moderar neste momento.</AlertBanner>
  </div>
</template>

<script setup lang="ts">
definePageMeta({ title: "Moderação de comentários" });
</script>
