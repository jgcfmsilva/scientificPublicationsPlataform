export const STRONG_PASSWORD_MESSAGE =
  "A password deve ter pelo menos 8 caracteres, 1 maiuscula, 1 numero e 1 especial.";

export const isStrongPassword = (value: string): boolean => {
  return /^(?=.*[A-Z])(?=.*\d)(?=.*[^A-Za-z0-9]).{8,}$/.test(value);
};
