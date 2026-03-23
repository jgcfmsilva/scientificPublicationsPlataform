import { registerRouterGuards } from "@/router";

export default defineNuxtPlugin(() => {
  const router = useRouter();
  registerRouterGuards(router);
});
