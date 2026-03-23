<template>
  <div class="space-y-8">
    <BaseCard variant="glass" padding="lg">
      <div class="flex flex-wrap items-center gap-4">
        <div class="flex h-14 w-14 items-center justify-center overflow-hidden rounded-2xl">
          <img :src="getAvatarUrl(auth.user?.avatarUrl)" alt="Avatar" class="h-full w-full object-cover" />
        </div>
        <div>
          <p class="text-xs uppercase tracking-[0.3em] text-[color:var(--text-muted)]">Perfil</p>
          <h1 class="mt-2 font-heading text-2xl font-semibold text-[color:var(--text)]">Dados pessoais</h1>
          <p class="mt-1 text-sm text-[color:var(--text-muted)]">
            Atualize a sua foto de perfil.
          </p>
        </div>
        <div class="ml-auto">
          <BaseBadge tone="info">{{ roleLabel }}</BaseBadge>
        </div>
      </div>
    </BaseCard>

    <BaseCard variant="glass" padding="lg">
      <AlertBanner tone="info">
        Para alterar os seus dados pessoais, contacte um administrador.
      </AlertBanner>
      <form class="space-y-6" @submit.prevent="saveAvatar">
        <div class="grid gap-4 md:grid-cols-2">
          <BaseInput v-model="profile.username" label="Utilizador" disabled />
          <BaseInput v-model="roleLabel" label="Role" disabled />
        </div>
        <div class="grid gap-4 md:grid-cols-2">
          <BaseInput v-model="profile.name" label="Nome" placeholder="Nome completo" disabled />
          <BaseInput v-model="profile.email" label="Email" placeholder="Email institucional" disabled />
        </div>
        <label class="flex flex-col gap-2 text-sm text-ink-600">
          <span class="font-semibold text-ink-800">Foto</span>
          <input
            ref="avatarInput"
            type="file"
            accept="image/*"
            class="w-full rounded-md border border-ink-300 bg-ink-100 px-3 py-2 text-sm text-ink-800"
            @change="onAvatarChange"
          />
          <span v-if="avatarFile" class="text-xs text-ink-500">Ficheiro: {{ avatarFile.name }}</span>
        </label>
        <div v-if="avatarPreview" class="flex items-center gap-3 rounded-xl border border-ink-200 bg-ink-50 p-3">
          <img :src="avatarPreview" alt="Preview da foto" class="h-14 w-14 rounded-full object-cover" />
          <span class="text-xs text-ink-600">Preview da foto</span>
        </div>
        <div class="flex justify-end">
          <BaseButton type="submit" :loading="loading" :disabled="!avatarFile">
            Guardar foto
          </BaseButton>
        </div>
      </form>
    </BaseCard>
  </div>
</template>

<script setup lang="ts">
import { getRoleLabel } from "@/config/roles";
import { getAvatarUrl } from "@/utils/avatar";
import { getApiErrorMessage, isApiError } from "@/utils/api-error";

definePageMeta({ title: "Perfil" });

const auth = useAuthStore();
const ui = useUiStore();
const loading = ref(false);
const avatarFile = ref<File | null>(null);
const avatarInput = ref<HTMLInputElement | null>(null);
const avatarPreview = ref<string | null>(null);
const avatarPreviewObjectUrl = ref<string | null>(null);

const profile = reactive({
  username: auth.user?.username || "",
  name: auth.user?.name || "",
  email: auth.user?.email || "",
});

const roleLabel = computed(() => getRoleLabel(auth.role));

watch(
  () => auth.user,
  (value) => {
    if (!value) return;
    profile.username = value.username;
    profile.name = value.name;
    profile.email = value.email;
    avatarPreview.value = value.avatarUrl || null;
  },
  { immediate: true }
);

onMounted(() => {
  if (!auth.user?.email) {
    auth.fetchProfile();
  }
});

const clearAvatarInput = () => {
  if (avatarInput.value) {
    avatarInput.value.value = "";
  }
  avatarFile.value = null;
  if (avatarPreviewObjectUrl.value) {
    URL.revokeObjectURL(avatarPreviewObjectUrl.value);
    avatarPreviewObjectUrl.value = null;
  }
  avatarPreview.value = auth.user?.avatarUrl || null;
};

const onAvatarChange = (event: Event) => {
  const target = event.target as HTMLInputElement;
  const file = target.files?.[0] || null;
  if (file && file.size > 2 * 1024 * 1024) {
    ui.pushToast({
      title: "Foto demasiado grande",
      message: "O tamanho maximo permitido e 2 MB.",
      tone: "error",
    });
    if (target) target.value = "";
    avatarFile.value = null;
    avatarPreview.value = auth.user?.avatarUrl || null;
    return;
  }
  avatarFile.value = file;
  if (avatarPreviewObjectUrl.value) {
    URL.revokeObjectURL(avatarPreviewObjectUrl.value);
    avatarPreviewObjectUrl.value = null;
  }
  if (file) {
    const url = URL.createObjectURL(file);
    avatarPreviewObjectUrl.value = url;
    avatarPreview.value = url;
  } else {
    avatarPreview.value = auth.user?.avatarUrl || null;
  }
};

const saveAvatar = async () => {
  if (!avatarFile.value) return;
  loading.value = true;
  try {
    const updated = await auth.uploadAvatar(avatarFile.value);
    avatarPreview.value = updated?.avatarUrl || null;
    clearAvatarInput();
    ui.pushToast({ title: "Foto atualizada", tone: "success" });
  } catch (error) {
    const message = isApiError(error) ? getApiErrorMessage(error) : "Nao foi possivel atualizar a foto.";
    ui.pushToast({ title: "Falha ao guardar", message, tone: "error" });
  } finally {
    loading.value = false;
  }
};
</script>
