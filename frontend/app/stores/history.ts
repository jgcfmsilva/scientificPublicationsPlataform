import { defineStore } from "pinia";
import type { HistoryEvent } from "@/types/history";
import { historyService, type HistoryQuery } from "@/services/history/history.service";

export const useHistoryStore = defineStore("history", () => {
  const events = ref<HistoryEvent[]>([]);
  const loading = ref(false);
  const supported = historyService.supported;

  const fetchOwn = async (params?: HistoryQuery) => {
    if (!supported) {
      events.value = [];
      return;
    }
    loading.value = true;
    try {
      events.value = await historyService.listOwn(params);
    } finally {
      loading.value = false;
    }
  };

  const fetchByUser = async (username: string, params?: HistoryQuery) => {
    if (!supported) {
      events.value = [];
      return;
    }
    loading.value = true;
    try {
      events.value = await historyService.listByUser(username, params);
    } finally {
      loading.value = false;
    }
  };

  const fetchAll = async (params?: HistoryQuery) => {
    if (!supported) {
      events.value = [];
      return;
    }
    loading.value = true;
    try {
      events.value = await historyService.listAll(params);
    } finally {
      loading.value = false;
    }
  };

  return { events, loading, supported, fetchOwn, fetchByUser, fetchAll };
});
