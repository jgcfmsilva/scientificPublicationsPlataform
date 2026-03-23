const TOKEN_KEY = 'token';

const readCookie = (name: string): string | null => {
  if (!process.client) return null;
  const match = document.cookie.match(new RegExp(`(?:^|; )${name}=([^;]*)`));
  return match ? decodeURIComponent(match[1]) : null;
};

const writeCookie = (name: string, value: string) => {
  if (!process.client) return;
  document.cookie = `${name}=${encodeURIComponent(value)}; Path=/; SameSite=Lax`;
};

const deleteCookie = (name: string) => {
  if (!process.client) return;
  document.cookie = `${name}=; Path=/; Max-Age=0; SameSite=Lax`;
};

export const getToken = (): string | null =>
  readCookie(TOKEN_KEY);

export const setToken = (token: string) =>
  writeCookie(TOKEN_KEY, token);

export const clearToken = () =>
  deleteCookie(TOKEN_KEY);
