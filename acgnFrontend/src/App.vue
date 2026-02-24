<!-- src/App.vue -->
<template>
  <div id="app" class="app-root">
    <Navbar v-if="!$route.meta.hideNavbar" />
    <Breadcrumb v-if="!$route.meta.hideBreadcrumb" />

    <main class="app-main">
      <router-view v-slot="{ Component, route }">
        <transition
          appear
          v-if="shouldTransition"
          name="fade"
          mode="out-in"
        >
          <component :is="Component" :key="route.fullPath" />
        </transition>
        <component
          v-else
          :is="Component"
          :key="route.fullPath"
        />
      </router-view>
    </main>

    <Footer v-if="!$route.meta.hideFooter" />
  </div>
</template>

<script setup>
import { computed } from "vue"
import { useRoute } from "vue-router"
import Navbar from "./components/Navbar.vue"
import Footer from "./components/Footer.vue"
import Breadcrumb from "./components/common/Breadcrumb.vue"

const route = useRoute()

// 管理端路由不使用全局淡入淡出，避免切换时整页短暂空白
const shouldTransition = computed(() => {
  if (route.path.startsWith("/admin")) return false
  return route.meta.pageTransition !== false
})
</script>

<style>
html,
body,
#app {
  margin: 0;
  padding: 0;
  height: 100%;
  font-family: "Segoe UI", "Helvetica Neue", Arial, sans-serif;
  background-color: #f5f7fa;
}

.app-root {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.app-main {
  flex: 1 0 auto;
  display: flex;
  flex-direction: column;
}

/* 全局页面淡入淡出过渡，复用音乐模块的定义 */
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s ease;
}
.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
</style>
