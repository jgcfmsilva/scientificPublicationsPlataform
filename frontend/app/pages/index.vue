<template>
  <div class="space-y-8">
    <div class="flex flex-col gap-3">
      <h1 class="font-heading text-3xl font-semibold text-[color:var(--text)]">
        Bem-vindo, {{ auth.user?.name || auth.user?.username || "Colaborador" }}
      </h1>
      <p class="text-sm text-[color:var(--text-muted)]">
        Veja um resumo rápido das suas atividades e atalhos para tarefas frequentes.
      </p>
    </div>

    <div class="grid gap-4 md:grid-cols-2 xl:grid-cols-4">
      <NuxtLink v-for="shortcut in shortcuts" :key="shortcut.key" :to="shortcut.to"
        class="rounded-3xl border border-[color:var(--border)] bg-[color:var(--surface)]/70 px-5 py-4 shadow-soft transition-all duration-200 hover:-translate-y-1 hover:shadow-lift">
        <p class="text-xs uppercase tracking-[0.3em] text-[color:var(--text-muted)]">
          {{ shortcut.eyebrow }}
        </p>
        <p class="mt-2 text-lg font-semibold text-[color:var(--text)]">{{ shortcut.label }}</p>
        <p class="mt-3 text-xs text-[color:var(--text-muted)]">{{ shortcut.description }}</p>
      </NuxtLink>
    </div>

    <div class="grid gap-6 lg:grid-cols-[1.4fr,1fr]">
      <BaseCard variant="glass" padding="lg">
        <div class="flex items-center justify-between">
          <div>
            <h2 class="font-heading text-xl font-semibold text-[color:var(--text)]">Novas publicações</h2>
            <p class="mt-2 text-sm text-[color:var(--text-muted)]">
              Últimas adições no repositório público .
            </p>
          </div>
          <NuxtLink :to="ROUTE_LINKS.publications" class="text-xs font-semibold text-[color:var(--primary)]">
            Ver todas
          </NuxtLink>
        </div>
        <div class="mt-6 space-y-3">
          <NuxtLink
            v-for="item in recentPublications"
            :key="item.id"
            :to="`${ROUTE_LINKS.publications}/${item.id}`"
            class="block rounded-2xl border border-[color:var(--border)] bg-[color:var(--surface)]/60 px-4 py-3 transition hover:bg-[color:var(--surface)]"
          >
            <p class="text-sm font-semibold text-[color:var(--text)]">{{ item.title }}</p>
            <p class="text-xs text-[color:var(--text)]">{{ item.meta }}</p>
          </NuxtLink>
          <p v-if="!recentPublications.length" class="text-xs text-[color:var(--text-muted)]">
            Sem publicações recentes.
          </p>
        </div>
      </BaseCard>

      <BaseCard variant="glass" padding="lg">
        <h2 class="font-heading text-xl font-semibold text-[color:var(--text)]">
          Recomendadas pelas suas tags
        </h2>
        <p class="mt-2 text-sm text-[color:var(--text-muted)]">
          Conteúdos alinhados com as suas subscrições.
        </p>
        <div class="mt-6 space-y-3">
          <NuxtLink
            v-for="item in recommendedPublications"
            :key="item.id"
            :to="`${ROUTE_LINKS.publications}/${item.id}`"
            class="block rounded-2xl border border-[color:var(--border)] bg-[color:var(--surface)]/60 px-4 py-3 transition hover:bg-[color:var(--surface)]"
          >
            <p class="text-sm font-semibold text-[color:var(--text)]">{{ item.title }}</p>
            <p class="text-xs text-[color:var(--text)]">{{ item.meta }}</p>
          </NuxtLink>
          <p v-if="!recommendedPublications.length" class="text-xs text-[color:var(--text-muted)]">
            Sem recomendações por agora.
          </p>
        </div>
      </BaseCard>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ROUTE_LINKS } from "@/router";
import { formatDateTime } from "@/utils/date";

definePageMeta({ title: "Início" });

const auth = useAuthStore();
const publications = usePublicationsStore();
const tags = useTagsStore();

const adminShortcuts = [
  {
    key: "users",
    eyebrow: "Gestão",
    label: "Gerir Utilizadores",
    description: "Criar, editar e desativar utilizadores.",
    to: ROUTE_LINKS.users,
  },
  {
    key: "tags",
    eyebrow: "Gestão",
    label: "Gerir Tags",
    description: "Criar e gerir tags do sistema.",
    to: ROUTE_LINKS.tags,
  },
  {
    key: "processes",
    eyebrow: "Processos",
    label: "Ver Processos",
    description: "Acompanhar processos pendentes.",
    to: ROUTE_LINKS.moderationPublications,
  },
  {
    key: "publications",
    eyebrow: "Publicações",
    label: "Gerir Publicações",
    description: "Ver e gerir publicações.",
    to: ROUTE_LINKS.publications,
  },
  {
    key: "user-activity",
    eyebrow: "Histórico",
    label: "Histórico de atividade",
    description: "Ver o histórico de atividade de utilizadores",
    to: ROUTE_LINKS.adminActivity,
  }
];

const responsavelShortcuts = [
  {
    key: "tags",
    eyebrow: "Tags",
    label: "Gerir Tags",
    description: "Gerir tags e subscrições.",
    to: ROUTE_LINKS.tags,
  },
  {
    key: "processes",
    eyebrow: "Processos",
    label: "Ver Processos",
    description: "Acompanhar processos pendentes.",
    to: ROUTE_LINKS.moderationPublications,
  },
  {
    key: "publications",
    eyebrow: "Publicações",
    label: "Gerir Publicações",
    description: "Ver e gerir publicações.",
    to: ROUTE_LINKS.publications,
  }
];

const defaultShortcuts = [
  {
    key: "explore",
    eyebrow: "Explorar",
    label: "Explorar Publicações",
    description: "Pesquisar e filtrar publicações disponíveis.",
    to: ROUTE_LINKS.publications,
  },
  {
    key: "submit",
    eyebrow: "Submeter",
    label: "Submeter Publicação",
    description: "Publicar um novo artigo no repositório.",
    to: ROUTE_LINKS.publicationsSubmit,
  },
  {
    key: "my-publications",
    eyebrow: "Gestão",
    label: "As minhas Publicações",
    description: "Editar, ver histórico e estado das suas submissões.",
    to: ROUTE_LINKS.myPublications,
  },
  {
    key: "tags",
    eyebrow: "Tags",
    label: "Ver Tags",
    description: "Controlar as suas subscrições de tags.",
    to: ROUTE_LINKS.tags,
  },
];

const shortcuts = computed(() => {
  const role = String(auth.role || "").toUpperCase();
  if (role === "ADMIN") return adminShortcuts;
  if (role === "RESPONSAVEL") return responsavelShortcuts;
  return defaultShortcuts;
});

const formatMeta = (publication: { createdAt?: string; scientificArea?: string }) => {
  const date = formatDateTime(publication.createdAt);
  const area = publication.scientificArea || "Área não definida";
  return date ? `${date} · ${area}` : area;
};

const recentPublications = computed(() =>
  publications.items.slice(0, 5).map((item) => ({
    id: item.id,
    title: item.title,
    meta: formatMeta(item),
  }))
);

const subscribedTags = computed(() =>
  tags.items.filter((tag) => tags.isSubscribed(tag)).map((tag) => tag.name)
);

const recommendedPublications = computed(() => {
  const fallback = publications.items.slice(0, 3);
  if (!subscribedTags.value.length) {
    return fallback.map((item) => ({
      id: item.id,
      title: item.title,
      meta: item.scientificArea || "Tag: sem subscrições",
    }));
  }
  const matches = publications.items.filter((item) =>
    item.tags?.some((tag) => subscribedTags.value.includes(tag))
  );
  const source = matches.length ? matches : fallback;
  return source.slice(0, 3).map((item) => ({
    id: item.id,
    title: item.title,
    meta: item.scientificArea || "Tag: recomendada",
  }));
});

onMounted(async () => {
  await Promise.all([publications.fetchPublications(), tags.fetchTags()]);
});
</script>
