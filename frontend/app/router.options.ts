import type { RouterConfig } from "@nuxt/schema";
import type { RouteRecordRaw } from "vue-router";
import { ROUTE_META_BY_PATH } from "@/router";

const applyRouteMeta = (routes: RouteRecordRaw[]) =>
  routes.map((route) => {
    const meta = ROUTE_META_BY_PATH.get(route.path);
    if (meta) {
      route.meta = { ...(route.meta || {}), ...meta };
    }
    if (route.children?.length) {
      route.children = applyRouteMeta(route.children);
    }
    return route;
  });

export default <RouterConfig>{
  routes: (routes) => applyRouteMeta(routes),
};
