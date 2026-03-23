<template>
  <div class="mx-auto w-full max-w-sm space-y-8">
    <div>
      <h2 class="mt-3 font-heading text-3xl font-semibold text-ink-900">Iniciar Sessão</h2>
      <p class="mt-2 text-sm text-ink-600">Aceda à sua conta institucional.</p>
    </div>

    <ClientOnly>
      <form class="space-y-6" @submit.prevent="submit">
        <div>
          <label for="username" class="block text-sm font-medium text-[color:var(--text)]">
            Utilizador
          </label>
          <div class="mt-2">
            <input id="username" v-model="form.username" name="username" type="text" autocomplete="username"
              class="block w-full rounded-md border border-[color:var(--border)] bg-[color:var(--surface)]/70 px-3 py-2 text-sm text-[color:var(--text)] outline-none transition focus:border-[color:var(--primary)] focus:ring-4 focus:ring-[color:var(--ring)]" />
          </div>
        </div>

        <div>
          <div class="flex items-center justify-between">
            <label for="password" class="block text-sm font-medium text-[color:var(--text)]">Password</label>
            <div class="text-sm">
              <NuxtLink :to="ROUTE_LINKS.forgotPassword"
                class="font-semibold text-[color:var(--primary)] hover:opacity-80">
                Recuperar palavra-passe
              </NuxtLink>
            </div>
          </div>
          <div class="mt-2">
            <div class="relative">
              <input
                id="password"
                v-model="form.password"
                name="password"
                :type="passwordInputType"
                autocomplete="current-password"
                class="block w-full rounded-md border border-[color:var(--border)] bg-[color:var(--surface)]/70 px-3 py-2 pr-10 text-sm text-[color:var(--text)] outline-none transition focus:border-[color:var(--primary)] focus:ring-4 focus:ring-[color:var(--ring)]"
              />
              <button
                type="button"
                class="absolute right-2 top-1/2 -translate-y-1/2 rounded-full p-1 text-ink-500 transition hover:text-ink-800 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[color:var(--ring)]"
                :aria-label="showPassword ? 'Esconder password' : 'Mostrar password'"
                @click="showPassword = !showPassword"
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
            </div>
          </div>
        </div>

        <div class="min-h-[44px] rounded-md border px-3 py-2 text-xs font-semibold transition-opacity duration-200"
          :class="error
            ? 'border-[color:var(--danger)]/40 bg-[color:var(--danger)]/10 text-[color:var(--danger)] opacity-100'
            : 'border-transparent bg-transparent text-transparent opacity-0'
            " role="alert" aria-live="polite">
          {{ error || "placeholder" }}
        </div>

        <div>
          <button type="submit"
            class="flex w-full justify-center rounded-md bg-[color:var(--primary)] px-3 py-2 text-sm font-semibold text-[color:var(--primary-contrast)] shadow-soft transition hover:opacity-90 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-[color:var(--primary)]">
            <span v-if="auth.loading"
              class="h-4 w-4 animate-spin rounded-full border-2 border-current/40 border-t-current" />
            <span v-else>Entrar</span>
          </button>
        </div>
      </form>
      <template #fallback>
        <div class="space-y-6">
          <div class="h-10 rounded-md bg-[color:var(--panel)]/40"></div>
          <div class="h-10 rounded-md bg-[color:var(--panel)]/40"></div>
          <div class="h-9 rounded-md bg-[color:var(--primary)]/20"></div>
        </div>
      </template>
    </ClientOnly>

    <p class="text-xs font-medium text-ink-700">Precisas de acesso? Contacte o administrador.</p>
  </div>
</template>

<script setup lang="ts">
import { ROUTE_LINKS } from "@/router";

definePageMeta({ title: "Login" });

const auth = useAuthStore();
const ui = useUiStore();
const error = ref("");

const form = reactive({
  username: "",
  password: "",
});
const showPassword = ref(false);
const passwordInputType = computed(() => (showPassword.value ? "text" : "password"));

const getLoginErrorMessage = (err: any) => {
  const rawMessage = String(err?.message || "").toLowerCase();
  if (rawMessage.includes("password reset required")) {
    return "Conta criada por um administrador. Altere a password pelo link enviado por email.";
  }
  if (rawMessage.includes("conta criada por um administrador")) {
    return "Conta criada por um administrador. Altere a password pelo link enviado por email.";
  }
  if (rawMessage.includes("invalid credentials")) {
    return "Credenciais inválidas.";
  }
  if (rawMessage.includes("credenciais invalidas")) {
    return "Credenciais inválidas.";
  }
  if (err?.message) {
    return err.message;
  }
  const status = err?.response?.status ?? err?.statusCode ?? err?.status;
  if (status === 401) {
    return "Credenciais inválidas.";
  }
  if (status === 403) {
    return "Acesso bloqueado. Verifique se necessita de redefinir a password.";
  }
  if (status === 429) {
    return "Muitas tentativas. Aguarde um pouco e tente novamente.";
  }
  if (status && status >= 500) {
    return "Serviço temporariamente indisponível. Tente novamente em instantes.";
  }
  return "Não foi possível iniciar sessão. Tente novamente.";
};

const submit = async () => {
  error.value = "";
  try {
    await auth.login(form.username, form.password);
    navigateTo(ROUTE_LINKS.home);
  } catch (err: any) {
    const message = getLoginErrorMessage(err);
    ui.pushToast({
      title: "Não foi possível iniciar sessão",
      message,
      tone: "error",
    });
  }
};
</script>
