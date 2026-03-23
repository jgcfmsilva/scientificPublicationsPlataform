<template>
  <div class="overflow-x-auto rounded-3xl border border-ink-200 bg-ink-100 shadow-soft">
    <table class="min-w-[640px] w-full border-collapse text-left text-sm">
      <thead class="bg-ink-200 text-ink-900">
        <slot name="head" />
      </thead>
      <tbody>
        <slot />
      </tbody>
    </table>
  </div>
</template>
