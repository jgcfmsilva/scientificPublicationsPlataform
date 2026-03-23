<template>
  <div class="app-root surface-grid">
    <div class="mx-auto flex min-h-screen max-w-6xl items-center px-4 py-10 sm:px-6 sm:py-12">
      <div class="grid w-full gap-12 lg:grid-cols-[1.1fr,0.9fr]">
        <div class="flex flex-col justify-center">
          <p class="text-xs uppercase tracking-[0.3em] text-ink-500">Centro de Investigacao</p>
          <h1 class="mt-4 font-heading text-4xl font-semibold text-ink-900">
            Plataforma de Gestão de Publicações Científicas
          </h1>
          <p class="mt-6 text-base text-ink-600">
            Acompanhe a produção científica, colabore com pares e mantenha o rigor académico
            em cada etapa da avaliação.
          </p>
          <div class="mt-10 grid gap-4 md:grid-cols-2">
            <div class="rounded-3xl border border-ink-200 bg-ink-100/70 px-5 py-4">
              <p class="text-sm font-semibold text-ink-900">Repositório vivo</p>
              <p class="mt-2 text-xs text-ink-500">
                Arquive, categorize e partilhe o conhecimento institucional.
              </p>
            </div>
            <div class="rounded-3xl border border-ink-200 bg-ink-100/70 px-5 py-4">
              <p class="text-sm font-semibold text-ink-900">Curadoria responsável</p>
              <p class="mt-2 text-xs text-ink-500">
                Moderação, tags e revisões com rastreabilidade completa.
              </p>
            </div>
          </div>
        </div>
        <div class="glass-panel rounded-[32px] px-6 py-8 shadow-lift">
          <slot />
        </div>
      </div>
    </div>
    <ToastStack />
  </div>
</template>
