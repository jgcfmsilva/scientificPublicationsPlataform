import { defineStore } from "pinia";

type Toast = {
  id: string;
  title: string;
  message?: string;
  tone?: "success" | "error" | "info";
};

export const useUiStore = defineStore("ui", () => {
  const toasts = ref<Toast[]>([]);

  const pushToast = (toast: Omit<Toast, "id">) => {
    const id = crypto.randomUUID();
    toasts.value = [...toasts.value, { ...toast, id }];
    setTimeout(() => {
      toasts.value = toasts.value.filter((item) => item.id !== id);
    }, 5000);
  };

  const removeToast = (id: string) => {
    toasts.value = toasts.value.filter((item) => item.id !== id);
  };

  return { toasts, pushToast, removeToast };
});
