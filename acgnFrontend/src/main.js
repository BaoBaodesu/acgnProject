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
import '@/assets/styles/tailwind.css'
import "@/assets/styles/global.css"


// 新增：认证与请求工具、用户仓库
import request from "@/api/request";
import { isTokenValid, clearAuth, scheduleAutoLogout } from "@/js/auth";
import { useUserStore } from "@/js/user";
import { ElMessage } from "element-plus";

const app = createApp(App);
const pinia = createPinia();

app.use(router);
app.use(pinia);
dayjs.locale("zh-cn");
app.use(ElementPlus, { locale: zhCn });

// 启动时自检登录态：本地没 token 或已过期 => 直接退出；有 token => 向后端 /user/info 校验
async function validateLoginOnBoot() {
    // 本地无效直接清理并跳登录
    if (!isTokenValid()) {
        clearAuth();
        // if (router.currentRoute.value.name !== "LoginRegister") {
        //     await router.replace({
        //         name: "LoginRegister",
        //         query: { redirect: router.currentRoute.value.fullPath },
        //     });
        // }
        return;
    }

    // 有 token，请求后端确认（后端重启会返回 401）
    try {
        const res = await request.get("/user/info");
        if (res.code === 200) {
            const store = useUserStore();
            store.setUser(res.data);
            // 到期自动退出
            scheduleAutoLogout(() => {
                ElMessage.error("登录已过期，请重新登录");
                clearAuth();
                store.clear();
                // router.replace({
                //     name: "LoginRegister",
                //     query: { redirect: router.currentRoute.value.fullPath },
                // });
                // 路由守卫关闭时不再强制跳转登录页
            });
        } else {
            const store = useUserStore();
            clearAuth();
            store.clear();
            // await router.replace({
            //     name: "LoginRegister",
            //     query: { redirect: router.currentRoute.value.fullPath },
            // });
        }
    } catch {
        const store = useUserStore();
        clearAuth();
        store.clear();
        // await router.replace({
        //     name: "LoginRegister",
        //     query: { redirect: router.currentRoute.value.fullPath },
        // });
    }
}

// 先等路由就绪，做一次校验，再挂载
router.isReady().then(async () => {
    await validateLoginOnBoot();
    app.mount("#app");
});
