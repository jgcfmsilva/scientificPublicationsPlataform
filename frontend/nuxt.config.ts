import { fileURLToPath } from "node:url";
import { dirname, resolve } from "node:path";

const rootDir = dirname(fileURLToPath(import.meta.url));

export default defineNuxtConfig({
  srcDir: "app",
  alias: {
    "@": resolve(rootDir, "app"),
    "~": resolve(rootDir, "app"),
  },
  modules: ["@pinia/nuxt", "pinia-plugin-persistedstate/nuxt", "@nuxtjs/tailwindcss"],
  css: ["~/styles/theme.css"],
  components: [
    {
      path: "~/components",
      pathPrefix: false,
    },
  ],

  tailwindcss: {
    cssPath: "~/styles/tailwind.css",
  },

  imports: {
    dirs: ["stores"],
  },

  runtimeConfig: {
    public: {
      apiBase: process.env.NUXT_PUBLIC_API_BASE || "http://localhost:8080/dae_project/api",
      apiTimeout: Number(process.env.NUXT_PUBLIC_API_TIMEOUT || 10000),
      authRefreshEndpoint: process.env.NUXT_PUBLIC_AUTH_REFRESH || "",
    },
  },

  app: {
    head: {
      title: "Plataforma de Publicações Científicas",
      meta: [{ name: "viewport", content: "width=device-width, initial-scale=1" }],
      link: [
        {
          rel: "stylesheet",
          href: "https://fonts.googleapis.com/css2?family=Literata:wght@300;400;500;600;700&family=Manrope:wght@300;400;500;600;700&display=swap",
        },
      ],
    },
  },

  compatibilityDate: "2026-01-10",
});
