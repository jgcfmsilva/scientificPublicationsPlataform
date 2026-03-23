<template>
  <div v-if="user" class="space-y-8">
    <div class="flex flex-wrap items-start justify-between gap-4">
      <div>
        <p class="text-xs uppercase tracking-[0.3em] text-ink-800">Utilizador</p>
        <h2 class="mt-2 font-heading text-3xl font-semibold text-ink-900">{{ user.name }}</h2>
        <p class="mt-2 text-sm text-ink-800">@{{ user.username }} • {{ user.email }}</p>
      </div>
      <NuxtLink :to="{ path: ROUTE_LINKS.adminActivity, query: { username: user.username } }"
        class="text-xs font-semibold text-ocean-500">
        <BaseButton size="sm" variant="primary">Ver histórico</BaseButton>
      </NuxtLink>
    </div>

    <BaseCard>
      <form class="space-y-4" @submit.prevent="save">
        <BaseInput v-model="form.name" label="Nome" />
        <BaseInput v-model="form.email" type="email" label="Email" />
        <label class="flex flex-col gap-2 text-sm text-ink-600">
          <span class="font-semibold text-ink-800">Foto</span>
          <input
            ref="avatarInput"
            type="file"
            accept="image/*"
            class="w-full rounded-md border border-ink-300 bg-ink-100 px-3 py-2 text-sm text-ink-800"
            @change="onAvatarChange"
          />
          <span v-if="form.avatarFile" class="text-xs text-ink-500">Ficheiro: {{ form.avatarFile.name }}</span>
        </label>
        <div v-if="avatarPreview" class="flex items-center gap-3 rounded-xl border border-ink-200 bg-ink-50 p-3">
          <img :src="avatarPreview" alt="Preview da foto" class="h-14 w-14 rounded-full object-cover" />
          <span class="text-xs text-ink-600">Preview da foto</span>
        </div>
        <BaseInput v-model="form.password" :type="passwordFieldType" label="Password">
          <template #action>
            <button
              type="button"
              class="rounded-full p-1 transition hover:text-ink-800 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[color:var(--ring)]"
              :aria-label="showPassword ? 'Esconder password' : 'Mostrar password'"
              @click="togglePassword"
            >
              <svg
                v-if="showPassword"
                class="h-5 w-5"
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                stroke-width="1.8"
                stroke-linecap="round"
                stroke-linejoin="round"
              >
                <path d="M3 3l18 18" />
                <path
                  d="M10.6 5.4a9.9 9.9 0 0 1 1.4-.1c6 0 9.5 6 9.5 6a18.1 18.1 0 0 1-4 4.8"
                />
                <path
                  d="M6.2 6.2A18.5 18.5 0 0 0 2.5 11s3.5 6 9.5 6c1.5 0 2.9-.3 4.1-.8"
                />
                <path d="M9.9 9.9a3 3 0 0 0 4.2 4.2" />
              </svg>
              <svg
                v-else
                class="h-5 w-5"
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                stroke-width="1.8"
                stroke-linecap="round"
                stroke-linejoin="round"
              >
                <path d="M2.5 12s3.5-6 9.5-6 9.5 6 9.5 6-3.5 6-9.5 6-9.5-6-9.5-6z" />
                <circle cx="12" cy="12" r="3" />
              </svg>
            </button>
          </template>
        </BaseInput>
        <BaseInput v-model="form.passwordConfirm" :type="confirmPasswordFieldType" label="Confirmar password">
          <template #action>
            <button
              type="button"
              class="rounded-full p-1 transition hover:text-ink-800 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[color:var(--ring)]"
              :aria-label="showPassword ? 'Esconder password' : 'Mostrar password'"
              @click="togglePassword"
            >
              <svg
                v-if="showPassword"
                class="h-5 w-5"
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                stroke-width="1.8"
                stroke-linecap="round"
                stroke-linejoin="round"
              >
                <path d="M3 3l18 18" />
                <path
                  d="M10.6 5.4a9.9 9.9 0 0 1 1.4-.1c6 0 9.5 6 9.5 6a18.1 18.1 0 0 1-4 4.8"
                />
                <path
                  d="M6.2 6.2A18.5 18.5 0 0 0 2.5 11s3.5 6 9.5 6c1.5 0 2.9-.3 4.1-.8"
                />
                <path d="M9.9 9.9a3 3 0 0 0 4.2 4.2" />
              </svg>
              <svg
                v-else
                class="h-5 w-5"
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                stroke-width="1.8"
                stroke-linecap="round"
                stroke-linejoin="round"
              >
                <path d="M2.5 12s3.5-6 9.5-6 9.5 6 9.5 6-3.5 6-9.5 6-9.5-6-9.5-6z" />
                <circle cx="12" cy="12" r="3" />
              </svg>
            </button>
          </template>
        </BaseInput>
        <p v-if="passwordError" class="text-xs font-semibold text-[color:var(--danger)]">
          {{ passwordError }}
        </p>
        <BaseSelect v-model="form.role" label="Role">
          <option :value="Role.COLABORADOR">Colaborador</option>
          <option :value="Role.RESPONSAVEL">Responsavel</option>
          <option :value="Role.ADMINISTRADOR">Administrador</option>
        </BaseSelect>
        <div class="flex items-center gap-3 text-sm text-ink-800">
          <BaseToggle v-model="form.active" />
          Conta ativa
        </div>
        <div class="flex justify-end">
          <BaseButton type="submit">Guardar Alterações</BaseButton>
        </div>
      </form>
    </BaseCard>
  </div>

  <div v-else class="py-12">
    <BaseSpinner />
  </div>
</template>

<script setup lang="ts">
import { Role } from "@/enums/Role";
import { ROUTE_LINKS } from "@/router";
import { isStrongPassword, STRONG_PASSWORD_MESSAGE } from "@/utils/password";

definePageMeta({ title: "Detalhe do utilizador", subtitle: "Gestão de perfil" });

const route = useRoute();
const users = useUsersStore();
const ui = useUiStore();

const user = computed(() => users.selected);
const form = reactive({
  name: "",
  email: "",
  password: "",
  passwordConfirm: "",
  avatarFile: null as File | null,
  role: Role.COLABORADOR,
  active: true,
});

const load = async () => {
  const data = await users.fetchUser(String(route.params.id));
  Object.assign(form, {
    name: data.name,
    email: data.email,
    password: "",
    passwordConfirm: "",
    avatarFile: null,
    role: data.role as any || Role.COLABORADOR,
    active: data.active,
  });
  clearAvatarInput();
  avatarPreview.value = data.avatarUrl || null;
  showPassword.value = false;
  passwordAttempted.value = false;
};

const save = async () => {
  if (!user.value) return;
  passwordAttempted.value = true;
  if (passwordError.value) {
    ui.pushToast({ title: "Password invalida", message: passwordError.value, tone: "error" });
    return;
  }
  await users.updateUser(user.value.username, {
    name: form.name,
    email: form.email,
    password: form.password || undefined,
    role: form.role as any,
    active: form.active,
  });
  if (form.avatarFile) {
    const updated = await users.uploadAvatar(user.value.username, form.avatarFile);
    avatarPreview.value = updated.avatarUrl || null;
  }
  clearAvatarInput();
  form.password = "";
  form.passwordConfirm = "";
  passwordAttempted.value = false;
  ui.pushToast({ title: "Utilizador atualizado", tone: "success" });
};

const avatarInput = ref<HTMLInputElement | null>(null);
const avatarPreview = ref<string | null>(null);
const avatarPreviewObjectUrl = ref<string | null>(null);
const showPassword = ref(false);
const passwordAttempted = ref(false);

const clearAvatarInput = () => {
  if (avatarInput.value) {
    avatarInput.value.value = "";
  }
  form.avatarFile = null;
  if (avatarPreviewObjectUrl.value) {
    URL.revokeObjectURL(avatarPreviewObjectUrl.value);
    avatarPreviewObjectUrl.value = null;
  }
};

const onAvatarChange = (event: Event) => {
  const target = event.target as HTMLInputElement;
  form.avatarFile = target.files?.[0] || null;
  if (form.avatarFile && form.avatarFile.size > 2 * 1024 * 1024) {
    ui.pushToast({
      title: "Foto demasiado grande",
      message: "O tamanho maximo permitido e 2 MB.",
      tone: "error",
    });
    form.avatarFile = null;
    if (target) target.value = "";
  }
  if (avatarPreviewObjectUrl.value) {
    URL.revokeObjectURL(avatarPreviewObjectUrl.value);
    avatarPreviewObjectUrl.value = null;
  }
  if (form.avatarFile) {
    const url = URL.createObjectURL(form.avatarFile);
    avatarPreviewObjectUrl.value = url;
    avatarPreview.value = url;
  } else {
    avatarPreview.value = user.value?.avatarUrl || null;
  }
};

const togglePassword = () => {
  showPassword.value = !showPassword.value;
};

const passwordFieldType = computed(() => (showPassword.value ? "text" : "password"));
const confirmPasswordFieldType = computed(() => (showPassword.value ? "text" : "password"));

const passwordError = computed(() => {
  const shouldValidate = passwordAttempted.value || form.password || form.passwordConfirm;
  if (!shouldValidate) return "";
  if (!form.password && !form.passwordConfirm) {
    return "";
  }
  if (!form.password || !form.passwordConfirm) {
    return "Preencha e confirme a password.";
  }
  if (form.password !== form.passwordConfirm) {
    return "As passwords não coincidem.";
  }
  if (!isStrongPassword(form.password)) {
    return STRONG_PASSWORD_MESSAGE;
  }
  return "";
});

onMounted(load);
</script>
