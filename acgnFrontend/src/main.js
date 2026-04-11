// src/main.js
import { createApp } from "vue";
import App from "./App.vue";
import router from "./router";
import ElementPlus from "element-plus";
import zhCn from "element-plus/dist/locale/zh-cn.mjs";
import "element-plus/dist/index.css";
import dayjs from "dayjs";
import "dayjs/locale/zh-cn";
import { createPinia } from "pinia";
import "@/assets/styles/responsive.css";
import "@/assets/styles/tailwind.css";
import "@/assets/styles/global.css";

import request from "@/api/request";
import { isSessionValid, clearAuth, scheduleAutoLogout } from "@/js/auth";
import { useUserStore } from "@/js/user";
import { ElMessage } from "element-plus";

const app = createApp(App);
const pinia = createPinia();

app.use(router);
app.use(pinia);
dayjs.locale("zh-cn");
app.use(ElementPlus, { locale: zhCn });

// Check local session first, then validate with backend /user/info.
async function validateLoginOnBoot() {
  if (!isSessionValid()) {
    clearAuth();
    return;
  }

  try {
    const res = await request.get("/user/info");
    if (res.code === 200) {
      const store = useUserStore();
      store.setUser(res.data);
      scheduleAutoLogout(() => {
        ElMessage.error("登录已过期，请重新登录");
        clearAuth();
        store.clear();
      });
    } else {
      const store = useUserStore();
      clearAuth();
      store.clear();
    }
  } catch {
    const store = useUserStore();
    clearAuth();
    store.clear();
  }
}

// Mount app after router is ready and auth bootstrap check is done.
router.isReady().then(async () => {
  await validateLoginOnBoot();
  app.mount("#app");
});
