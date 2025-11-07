<!-- src/App.vue -->
<template>
  <div id="app">
    <Navbar v-if="!$route.meta.hideNavbar" />
    <Breadcrumb v-if="!$route.meta.hideBreadcrumb" />
    <router-view />
    <Footer v-if="!$route.meta.hideFooter" />
  </div>
</template>

<script setup>
import Navbar from "./components/Navbar.vue"
import Footer from "./components/Footer.vue"
import Breadcrumb from "./components/common/Breadcrumb.vue"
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
</style>
