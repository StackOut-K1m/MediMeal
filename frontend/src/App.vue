<template>
  <div class="page">
    <AppHeader />
    <main>
      <RouterView />
    </main>
    <AppFooter />
  </div>
</template>

<script setup>
import { RouterView } from 'vue-router'

import AppFooter from './components/common/AppFooter.vue'
import AppHeader from './components/common/AppHeader.vue'
</script>
