<template>
  <div class="space-y-8">
    <div>
      <p class="text-xs uppercase tracking-[0.3em] text-ink-500">Recuperar</p>
      <h2 class="mt-3 font-heading text-3xl font-semibold text-ink-900">Recuperar password</h2>
      <p class="mt-2 text-sm text-ink-600">Enviamos um link para redefinir a password no seu email.</p>
    </div>
    <form class="space-y-5" @submit.prevent="submit">
      <BaseInput v-model="email" type="email" label="Email" placeholder="email@instituicao.pt" />
      <div class="flex items-center justify-between">
        <NuxtLink :to="ROUTE_LINKS.login" class="text-xs font-semibold text-ink-500">Voltar ao login</NuxtLink>
        <BaseButton type="submit" :loading="loading">Enviar link</BaseButton>
      </div>
    </form>
  </div>
</template>

<script setup lang="ts">
import { ROUTE_LINKS } from "@/router";
import { authService } from "@/services/auth/auth.service";
import { useUiStore } from "@/stores/ui";

definePageMeta({ title: "Recuperar password" });

const email = ref("");
const loading = ref(false);
const ui = useUiStore();

const submit = async () => {
  loading.value = true;
  try {
    await authService.forgotPassword({ email: email.value });
    ui.pushToast({
      title: "Email enviado",
      message: "Enviamos um link para redefinir a password no seu email.",
      tone: "success",
    });
    await navigateTo(ROUTE_LINKS.login);
  } catch {
    ui.pushToast({
      title: "Falha ao enviar o email",
      message: "Verifique o email e tente novamente.",
      tone: "error",
    });
  } finally {
    loading.value = false;
  }
};
</script>
