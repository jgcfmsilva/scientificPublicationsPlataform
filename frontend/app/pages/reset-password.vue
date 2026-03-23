<template>
  <div class="space-y-8">
    <div>
      <p class="text-xs uppercase tracking-[0.3em] text-ink-500">Redefinir</p>
      <h2 class="mt-3 font-heading text-3xl font-semibold text-ink-900">Definir nova password</h2>
      <p class="mt-2 text-sm text-ink-600">
        Defina uma nova password segura para a sua conta.
      </p>
    </div>
    <BaseCard v-if="tokenStatus === 'loading'" variant="glass" padding="lg">
      <div class="flex items-center gap-3">
        <BaseSpinner />
        <p class="text-sm text-ink-600">A validar o link de redefinicao...</p>
      </div>
    </BaseCard>
    <BaseCard v-else-if="tokenStatus === 'invalid'" variant="glass" padding="lg">
      <div class="space-y-2">
        <p class="text-xs uppercase tracking-[0.3em] text-ink-500">Sem acesso</p>
        <h3 class="font-heading text-2xl font-semibold text-ink-900">Link expirado ou incorreto</h3>
        <p class="text-sm text-ink-600">
          Este link de redefinicao falhou. Solicite um novo email.
        </p>
        <p class="text-xs text-ink-500">A redirecionar para o login...</p>
      </div>
    </BaseCard>
    <form v-else class="space-y-5" @submit.prevent="submit">
      <BaseInput
        v-model="password"
        :type="passwordType"
        label="Nova password"
        placeholder="Pelo menos 8 caracteres"
      >
        <template #action>
          <button
            type="button"
            class="rounded-full p-1 transition hover:text-ink-800 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[color:var(--ring)]"
            :aria-label="showPasswords ? 'Esconder password' : 'Mostrar password'"
            @click="togglePasswords"
          >
            <svg
              v-if="showPasswords"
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
      <BaseInput
        v-model="confirmPassword"
        :type="confirmPasswordType"
        label="Confirmar password"
        placeholder="Repita a nova password"
      >
        <template #action>
          <button
            type="button"
            class="rounded-full p-1 transition hover:text-ink-800 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[color:var(--ring)]"
            :aria-label="showPasswords ? 'Esconder password' : 'Mostrar password'"
            @click="togglePasswords"
          >
            <svg
              v-if="showPasswords"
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
      <div class="flex items-center justify-between">
        <NuxtLink :to="ROUTE_LINKS.login" class="text-xs font-semibold text-ink-500">Voltar ao login</NuxtLink>
        <BaseButton type="submit" :loading="loading">Atualizar</BaseButton>
      </div>
    </form>
  </div>
</template>

<script setup lang="ts">
import { ROUTE_LINKS } from "@/router";
import { authService } from "@/services/auth/auth.service";
import { useUiStore } from "@/stores/ui";
import { isStrongPassword, STRONG_PASSWORD_MESSAGE } from "@/utils/password";

definePageMeta({ title: "Atualizar password" });

const token = ref("");
const password = ref("");
const confirmPassword = ref("");
const showPasswords = ref(false);
const tokenStatus = ref<"loading" | "valid" | "invalid">("loading");
const loading = ref(false);
const ui = useUiStore();
const route = useRoute();
const router = useRouter();
let redirectTimer: ReturnType<typeof setTimeout> | null = null;

const scheduleRedirect = () => {
  if (redirectTimer) {
    clearTimeout(redirectTimer);
  }
  redirectTimer = setTimeout(() => {
    router.push(ROUTE_LINKS.login);
  }, 3000);
};

const markInvalid = () => {
  tokenStatus.value = "invalid";
  scheduleRedirect();
};

onMounted(async () => {
  const queryToken = route.query.token;
  if (typeof queryToken !== "string" || !queryToken) {
    markInvalid();
    return;
  }

  token.value = queryToken;
  tokenStatus.value = "loading";
  try {
    await authService.validateResetToken({ token: token.value });
    tokenStatus.value = "valid";
  } catch {
    markInvalid();
  }
});

onBeforeUnmount(() => {
  if (redirectTimer) {
    clearTimeout(redirectTimer);
  }
});

const submit = async () => {
  if (tokenStatus.value !== "valid" || !token.value) {
    return;
  }
  if (!password.value || !confirmPassword.value) {
    ui.pushToast({
      title: "Campos em falta",
      message: "Preencha e confirme a nova password.",
      tone: "error",
    });
    return;
  }
  if (password.value !== confirmPassword.value) {
    ui.pushToast({
      title: "Passwords diferentes",
      message: "As passwords diferem. Volte a escrever.",
      tone: "error",
    });
    return;
  }
  if (!isStrongPassword(password.value)) {
    ui.pushToast({
      title: "Password fraca",
      message: STRONG_PASSWORD_MESSAGE,
      tone: "error",
    });
    return;
  }

  loading.value = true;
  try {
    await authService.resetPassword({ token: token.value, newPassword: password.value });
    ui.pushToast({
      title: "Password atualizada",
      message: "Pode iniciar login com a nova password.",
      tone: "success",
    });
    await router.push(ROUTE_LINKS.login);
  } catch {
    ui.pushToast({
      title: "Falha ao atualizar",
      message: "O link pode ter expirado. Solicite um novo email.",
      tone: "error",
    });
  } finally {
    loading.value = false;
  }
};

const togglePasswords = () => {
  showPasswords.value = !showPasswords.value;
};
const passwordType = computed(() => (showPasswords.value ? "text" : "password"));
const confirmPasswordType = computed(() => (showPasswords.value ? "text" : "password"));
</script>
