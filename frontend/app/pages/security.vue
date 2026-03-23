<template>
  <div class="space-y-8">
    <BaseCard variant="glass" padding="lg">
      <div>
        <p class="text-xs uppercase tracking-[0.3em] text-[color:var(--text-muted)]">Seguranca</p>
        <h1 class="mt-2 font-heading text-2xl font-semibold text-[color:var(--text)]">Alterar password</h1>
        <p class="mt-1 text-sm text-[color:var(--text-muted)]">
          Use uma password forte e diferente das anteriores.
        </p>
      </div>
    </BaseCard>

    <BaseCard variant="glass" padding="lg">
      <form class="space-y-4" @submit.prevent="changePassword">
        <BaseInput v-model="currentPassword" :type="currentPasswordType" label="Password atual" placeholder="Password atual">
          <template #action>
            <button
              type="button"
              class="rounded-full p-1 transition hover:text-ink-800 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[color:var(--ring)]"
              :aria-label="showCurrentPassword ? 'Esconder password' : 'Mostrar password'"
              @click="toggleCurrentPassword"
            >
              <svg
                v-if="showCurrentPassword"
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
        <BaseInput v-model="newPassword" :type="newPasswordType" label="Nova password" placeholder="Minimo 8 caracteres">
          <template #action>
            <button
              type="button"
              class="rounded-full p-1 transition hover:text-ink-800 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[color:var(--ring)]"
              :aria-label="showNewPasswords ? 'Esconder password' : 'Mostrar password'"
              @click="toggleNewPasswords"
            >
              <svg
                v-if="showNewPasswords"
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
        <BaseInput v-model="confirmPassword" :type="confirmPasswordType" label="Confirmar password"
          placeholder="Repita a nova password">
          <template #action>
            <button
              type="button"
              class="rounded-full p-1 transition hover:text-ink-800 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[color:var(--ring)]"
              :aria-label="showNewPasswords ? 'Esconder password' : 'Mostrar password'"
              @click="toggleNewPasswords"
            >
              <svg
                v-if="showNewPasswords"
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
        <div class="flex justify-end">
          <BaseButton type="submit" :loading="loading">Atualizar password</BaseButton>
        </div>
      </form>
    </BaseCard>
  </div>
</template>

<script setup lang="ts">
import { ROUTE_LINKS } from "@/router";
import { getApiErrorMessage, isApiError } from "@/utils/api-error";
import { isStrongPassword, STRONG_PASSWORD_MESSAGE } from "@/utils/password";

definePageMeta({ title: "Alterar password" });

const auth = useAuthStore();
const ui = useUiStore();
const loading = ref(false);
const router = useRouter();

const currentPassword = ref("");
const newPassword = ref("");
const confirmPassword = ref("");
const showCurrentPassword = ref(false);
const showNewPasswords = ref(false);

const toggleCurrentPassword = () => {
  showCurrentPassword.value = !showCurrentPassword.value;
};

const toggleNewPasswords = () => {
  showNewPasswords.value = !showNewPasswords.value;
};

const passwordError = computed(() => {
  if (!currentPassword.value && !newPassword.value && !confirmPassword.value) return "";
  if (!currentPassword.value) return "Indique a password atual.";
  if (confirmPassword.value && newPassword.value !== confirmPassword.value) {
    return "As passwords diferem.";
  }
  if (newPassword.value && !isStrongPassword(newPassword.value)) {
    return STRONG_PASSWORD_MESSAGE;
  }
  return "";
});

const currentPasswordType = computed(() => (showCurrentPassword.value ? "text" : "password"));
const newPasswordType = computed(() => (showNewPasswords.value ? "text" : "password"));
const confirmPasswordType = computed(() => (showNewPasswords.value ? "text" : "password"));

const changePassword = async () => {
  if (passwordError.value) return;
  if (!newPassword.value) return;
  loading.value = true;
  try {
    await auth.changePassword(currentPassword.value, newPassword.value);
    currentPassword.value = "";
    newPassword.value = "";
    confirmPassword.value = "";
    ui.pushToast({ title: "Password atualizada", tone: "success" });
    auth.logout();
    await router.push(ROUTE_LINKS.login);
  } catch (error) {
    const message = isApiError(error) ? getApiErrorMessage(error) : "Nao foi possivel atualizar a password.";
    ui.pushToast({ title: "Falha ao atualizar", message, tone: "error" });
  } finally {
    loading.value = false;
  }
};
</script>
