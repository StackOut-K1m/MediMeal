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
import { provide } from 'vue'
import { RouterView } from 'vue-router'

import AppFooter from './components/common/AppFooter.vue'
import AppHeader from './components/common/AppHeader.vue'
import { currentUser, logout, setCurrentUser, updateName } from './composables/useAuth.js'

// 하위 컴포넌트에서 inject('auth')로 사용 가능
provide('auth', { currentUser, logout, setCurrentUser, updateName })
</script>
