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
          <component :is="Component" :key="rootRouteKey(route)" />
        </transition>
        <component
          v-else
          :is="Component"
          :key="rootRouteKey(route)"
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

function rootRouteKey(r) {
  if (r.matched && r.matched.length > 0) return r.matched[0].path
  return r.fullPath
}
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

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s ease;
}
.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
</style>
