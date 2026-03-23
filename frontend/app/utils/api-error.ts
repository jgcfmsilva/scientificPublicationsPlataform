import axios, { type AxiosError } from "axios";

type ApiErrorPayload = {
  message?: string;
  error?: string;
};

export const getApiErrorMessage = (error: AxiosError): string => {
  const data = error.response?.data as ApiErrorPayload | undefined;
  if (data?.message) return data.message;
  if (data?.error) return data.error;

  const status = error.response?.status;
  if (status === 401) return "Login expirado. Autentique-se novamente.";
  if (status === 403) return "Acesso negado.";
  if (status === 404) return "Recurso inexistente.";
  if (status === 409) return "Conflito de dados. Verifique e tente novamente.";
  if (status === 413) return "Ficheiro demasiado grande.";
  if (status === 422) return "Dados incorretos. Verifique e tente novamente.";
  if (status === 500) return "Erro interno no servidor. Tente novamente.";
  if (error.code === "ECONNABORTED") return "Timeout a contactar o servidor.";
  if (error.code === "ERR_NETWORK") return "Falha de rede ao contactar o servidor.";

  return "Erro inesperado ao comunicar com o servidor.";
};

export const isApiError = (error: unknown): error is AxiosError => {
  return axios.isAxiosError(error);
};
