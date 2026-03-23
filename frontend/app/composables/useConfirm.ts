export type ConfirmPayload = {
  title: string;
  message: string;
  confirmText?: string;
  cancelText?: string;
  tone?: "default" | "danger";
};

export const useConfirm = () => {
  const dialog = useState<ConfirmPayload | null>("confirm_dialog", () => null);
  const resolver = useState<((value: boolean) => void) | null>(
    "confirm_resolver",
    () => null
  );

  const ask = (payload: ConfirmPayload) =>
    new Promise<boolean>((resolve) => {
      dialog.value = payload;
      resolver.value = resolve;
    });

  const confirm = () => {
    resolver.value?.(true);
    dialog.value = null;
    resolver.value = null;
  };

  const cancel = () => {
    resolver.value?.(false);
    dialog.value = null;
    resolver.value = null;
  };

  return { dialog, ask, confirm, cancel };
};
