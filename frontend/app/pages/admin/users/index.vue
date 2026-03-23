<template>
  <div class="space-y-8">
    <div class="flex flex-wrap items-center justify-between gap-4">
      <div>
        <p class="text-xs uppercase tracking-[0.3em] text-[color:var(--text-muted)]">Utilizadores</p>
        <h1 class="font-heading text-3xl font-semibold text-[color:var(--text)]">Gestão de Utilizadores</h1>
        <p class="mt-2 text-sm text-[color:var(--text-muted)]">
          Gestão completa de contas e roles
        </p>
      </div>
      <BaseButton @click="openCreate">Novo utilizador</BaseButton>
    </div>

    <div v-if="users.loading" class="py-12">
      <BaseSpinner />
    </div>

    <BaseTable v-else>
      <template #head>
        <tr>
          <th class="px-4 py-3 text-xs uppercase tracking-[0.2em]">Utilizador</th>
          <th class="px-4 py-3 text-xs uppercase tracking-[0.2em]">Email</th>
          <th class="px-4 py-3 text-xs uppercase tracking-[0.2em]">Role</th>
          <th class="px-4 py-3 text-xs uppercase tracking-[0.2em]">Estado</th>
          <th class="px-4 py-3 text-xs uppercase tracking-[0.2em]">Acoes</th>
        </tr>
      </template>
      <tr
        v-for="user in users.items"
        :key="user.username"
        class="border-b border-ink-100 cursor-pointer transition hover:bg-ink-50"
        @click="openDetails(user)"
      >
        <td class="px-4 py-4">
          <div class="flex items-center gap-3">
            <div class="h-10 w-10 overflow-hidden rounded-full border border-ink-200 bg-ink-100">
              <img :src="getAvatarUrl(user.avatarUrl)" alt="Avatar" class="h-full w-full object-cover" />
            </div>
            <div>
              <div class="text-sm font-semibold text-ink-900">{{ user.name }}</div>
              <div class="text-xs text-ink-700">@{{ user.username }}</div>
            </div>
          </div>
        </td>
        <td class="px-4 py-4 text-sm text-ink-800">{{ user.email }}</td>
        <td class="px-4 py-4">
          <span class="rounded-full bg-ink-100 px-3 py-1 text-xs font-semibold text-ink-700">
            {{ toUserRole(user.role) || "N/A" }}
          </span>
        </td>
        <td class="px-4 py-4">
          <UserStatusBadge :active="user.active" />
        </td>
        <td class="px-4 py-4">
          <div class="flex flex-wrap gap-2">
            <BaseButton size="sm" variant="success" @click.stop="openEdit(user)">Editar</BaseButton>
            <BaseButton size="sm" variant="danger" @click.stop="toggleActive(user)">
              {{ user.active ? "Suspender" : "Ativar" }}
            </BaseButton>
            <BaseButton size="sm" class="bg-red-500" @click.stop="remove(user)">Remover</BaseButton>
          </div>
        </td>
      </tr>
    </BaseTable>

    <BaseModal v-if="modalOpen" :open="modalOpen" :title="editing ? 'Editar utilizador' : 'Novo utilizador'"
       @close="closeModal">
      <form class="space-y-4" @submit.prevent="saveUser">
        <BaseInput v-model="form.username" label="Username" :disabled="Boolean(editing)" />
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
        <div v-if="editing" class="flex items-center gap-3 text-sm text-ink-800">
          <BaseToggle v-model="form.active" />
          Conta ativa
        </div>
        <div class="flex justify-end gap-3">
          <BaseButton variant="ghost" type="button" @click="closeModal">Cancelar</BaseButton>
          <BaseButton type="submit">Guardar</BaseButton>
        </div>
      </form>
    </BaseModal>

    <BaseModal
      v-if="detailsOpen && detailsUser"
      :open="detailsOpen"
      title="Detalhe do utilizador"
      subtitle="Informacao geral"
      @close="closeDetails"
    >
      <div class="space-y-5 text-sm text-ink-700">
        <div class="flex items-center gap-3">
          <div class="h-12 w-12 overflow-hidden rounded-full border border-ink-200">
            <img :src="getAvatarUrl(detailsUser.avatarUrl)" alt="Avatar" class="h-full w-full object-cover" />
          </div>
          <div>
            <div class="text-sm font-semibold text-ink-900">{{ detailsUser.name }}</div>
            <div class="text-xs text-ink-600">@{{ detailsUser.username }}</div>
          </div>
        </div>
        <div class="grid gap-3 md:grid-cols-2">
          <div class="rounded-xl border border-ink-200 bg-ink-50 p-3">
            <p class="text-xs uppercase tracking-[0.2em] text-ink-600">ID</p>
            <p class="text-sm text-ink-900">{{ detailsUser.id ?? "—" }}</p>
          </div>
          <div class="rounded-xl border border-ink-200 bg-ink-50 p-3">
            <p class="text-xs uppercase tracking-[0.2em] text-ink-600">Email</p>
            <p class="text-sm text-ink-900">{{ detailsUser.email }}</p>
          </div>
          <div class="rounded-xl border border-ink-200 bg-ink-50 p-3">
            <p class="text-xs uppercase tracking-[0.2em] text-ink-600">Role</p>
            <p class="text-sm text-ink-900">{{ toUserRole(detailsUser.role) || "N/A" }}</p>
          </div>
          <div class="rounded-xl border border-ink-200 bg-ink-50 p-3">
            <p class="text-xs uppercase tracking-[0.2em] text-ink-600">Estado</p>
            <div class="mt-1">
              <UserStatusBadge :active="detailsUser.active" />
            </div>
          </div>
          <div class="rounded-xl border border-ink-200 bg-ink-50 p-3">
            <p class="text-xs uppercase tracking-[0.2em] text-ink-600">Reset obrigatório</p>
            <p class="text-sm text-ink-900">{{ detailsUser.mustChangePassword ? "Sim" : "Não" }}</p>
          </div>
          <div class="rounded-xl border border-ink-200 bg-ink-50 p-3">
            <p class="text-xs uppercase tracking-[0.2em] text-ink-600">Criado em</p>
            <p class="text-sm text-ink-900">{{ formatDate(detailsUser.createdAt) }}</p>
          </div>
        </div>
      </div>
    </BaseModal>
  </div>
</template>

<script setup lang="ts">
import type { User } from "@/types/user";
import { Role } from "@/enums/Role";
import { isStrongPassword, STRONG_PASSWORD_MESSAGE } from "@/utils/password";
import { getAvatarUrl } from "@/utils/avatar";

definePageMeta({ title: "Gerir utilizadores" });

const users = useUsersStore();
const ui = useUiStore();

const modalOpen = ref(false);
const editing = ref<User | null>(null);
const detailsOpen = ref(false);
const detailsUser = ref<User | null>(null);

const form = reactive({
  username: "",
  name: "",
  email: "",
  password: "",
  passwordConfirm: "",
  avatarFile: null as File | null,
  role: Role.COLABORADOR,
  active: true,
});

const openCreate = () => {
  editing.value = null;
  Object.assign(form, {
    username: "",
    name: "",
    email: "",
    password: "",
    passwordConfirm: "",
    avatarFile: null,
    role: Role.COLABORADOR,
    active: true,
  });
  clearAvatarInput();
  avatarPreview.value = null;
  showPassword.value = false;
  passwordAttempted.value = false;
  modalOpen.value = true;
};

const toUserRole = (role: string | { value: string }) => {
  switch (role || (role as any).value) {
    case Role.ADMINISTRADOR:
      return "Administrador";
    case Role.RESPONSAVEL:
      return "Responsável";
    case Role.COLABORADOR:
      return "Colaborador";
    default:
      return null;
  }
};

const openEdit = (user: User) => {
  editing.value = user;
  Object.assign(form, {
    username: user.username,
    name: user.name,
    email: user.email,
    password: "",
    passwordConfirm: "",
    avatarFile: null,
    role: (user.role as any) || Role.COLABORADOR,
    active: user.active,
  });
  clearAvatarInput();
  avatarPreview.value = user.avatarUrl || null;
  showPassword.value = false;
  passwordAttempted.value = false;
  modalOpen.value = true;
};

const openDetails = (user: User) => {
  detailsUser.value = user;
  detailsOpen.value = true;
};

const closeDetails = () => {
  detailsOpen.value = false;
  detailsUser.value = null;
};

const closeModal = () => {
  modalOpen.value = false;
  clearAvatarInput();
  avatarPreview.value = null;
  showPassword.value = false;
  passwordAttempted.value = false;
};

const saveUser = async () => {
  passwordAttempted.value = true;
  if (passwordError.value) {
    ui.pushToast({ title: "Password invalida", message: passwordError.value, tone: "error" });
    return;
  }
  let updatedUser: User | null = null;
  if (editing.value) {
    updatedUser = await users.updateUser(editing.value.username, {
      name: form.name,
      email: form.email,
      password: form.password || undefined,
      role: form.role as any,
      active: form.active,
    });
    if (form.avatarFile) {
      updatedUser = await users.uploadAvatar(editing.value.username, form.avatarFile);
    }
    ui.pushToast({ title: "Utilizador atualizado", tone: "success" });
  } else {
    updatedUser = await users.createUser({
      username: form.username,
      name: form.name,
      email: form.email,
      password: form.password,
      role: form.role as any,
      active: form.active,
    });
    if (updatedUser && form.avatarFile) {
      updatedUser = await users.uploadAvatar(updatedUser.username, form.avatarFile);
    }
    ui.pushToast({ title: "Utilizador criado", tone: "success" });
  }
  closeModal();
};

const toggleActive = async (user: User) => {
  await users.updateUser(user.username, { active: !user.active });
};

const remove = async (user: User) => {
  const confirmed = await useConfirm().ask({
    title: "Remover utilizador",
    message: `Deseja remover ${user.username}?`,
    confirmText: "Remover",
    cancelText: "Cancelar",
    tone: "danger",
  });
  if (!confirmed) return;
  await users.removeUser(user.username);
  ui.pushToast({ title: "Utilizador removido", tone: "info" });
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
    avatarPreview.value = editing.value?.avatarUrl || null;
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
  if (editing.value && !form.password && !form.passwordConfirm) {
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

const formatDate = (value?: string) => {
  if (!value) return "—";
  const parsed = new Date(value);
  if (Number.isNaN(parsed.getTime())) return "—";
  return parsed.toLocaleString("pt-PT", { dateStyle: "medium", timeStyle: "short" });
};

onMounted(users.fetchUsers);
</script>
