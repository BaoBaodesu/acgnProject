// src/router/index.js
import { createRouter, createWebHistory } from "vue-router";

// 页面组件
import LoginRegister from "@/views/LoginRegister.vue";
import AdminLogin from "@/views/AdminLogin.vue";

const routes = [
  {
    path: "/",
    redirect: "/login", // 默认跳转到用户登录
  },
  {
    path: "/login",
    name: "LoginRegister",
    component: LoginRegister,
    meta: { hideNavbar: true, hideFooter: true }
  },
  {
    path: "/admin-login",
    name: "AdminLogin",
    component: AdminLogin,
      meta: { hideNavbar: true, hideFooter: true }
  },

  {
    path: "/home",
    name: "Home",
    component: () => import("@/views/Home.vue"), // 占位，登录成功后跳转
  },
  {
    path: "/admin",
    name: "Admin",
    component: () => import("@/views/Admin.vue"), // 管理员后台占位
    meta: { hideNavbar: true, hideFooter: true }
  },
  {
    path: "/anime",
    name: "Anime",
    component: () => import("@/views/Anime.vue"), // 管理员后台占位
  },

];

const router = createRouter({
  history: createWebHistory(),
  routes,
});

export default router;
