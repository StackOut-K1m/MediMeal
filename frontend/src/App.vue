<template>
  <div v-if="isStandalonePage" class="auth-page">
    <div class="auth-content">
      <RouterView />
    </div>
    <AppFooter />
  </div>
  <div v-else class="app-shell">
    <AppSidebar :open="sidebarOpen" />
    <div class="app-body">
      <AppTopbar :sidebar-open="sidebarOpen" @toggle-sidebar="toggleSidebar" />
      <main class="app-main">
        <RouterView v-slot="{ Component }">
          <transition name="page" mode="out-in">
            <component :is="Component" />
          </transition>
        </RouterView>
      </main>
      <AppFooter />
    </div>
    <ChatWidget />
  </div>
</template>

<script setup>
import { computed, onMounted, provide, ref } from 'vue'
import { RouterView, useRoute } from 'vue-router'

import AppSidebar from './components/common/AppSidebar.vue'
import AppTopbar from './components/common/AppTopbar.vue'
import AppFooter from './components/common/AppFooter.vue'
import ChatWidget from './components/common/ChatWidget.vue'
import { currentUser, logout, refreshSession, setCurrentUser, updateName } from './composables/useAuth.js'

// 하위 컴포넌트에서 inject('auth')로 사용 가능
provide('auth', { currentUser, logout, refreshSession, setCurrentUser, updateName })

const route = useRoute()
const sidebarOpen = ref(true)
const AUTH_ROUTES = ['login', 'forgot-password', 'reset-password']
const isAuthPage = computed(() => AUTH_ROUTES.includes(route.name))
const isStandalonePage = computed(() => isAuthPage.value || route.name === 'error')

function toggleSidebar() {
  sidebarOpen.value = !sidebarOpen.value
}

onMounted(() => {
  if (currentUser.value || route.query.login === 'success') refreshSession()
})
</script>

<style>
.app-shell {
  display: flex;
  align-items: flex-start;
  min-height: 100vh;
  background: var(--color-page);
}

.app-body {
  flex: 1;
  min-width: 0;
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.auth-page {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  background: var(--color-page);
}

.auth-content {
  flex: 1;
}

.app-main {
  flex: 1;
  min-width: 0;
}

/* 페이지 전환 애니메이션 */
.page-enter-active,
.page-leave-active {
  transition: opacity 0.32s ease, transform 0.32s cubic-bezier(0.22, 1, 0.36, 1);
}

.page-enter-from {
  opacity: 0;
  transform: translateY(14px);
}

.page-leave-to {
  opacity: 0;
  transform: translateY(-8px);
}

@media (prefers-reduced-motion: reduce) {
  .page-enter-active,
  .page-leave-active {
    transition: none;
  }
}

@media (max-width: 760px) {
  .app-shell {
    flex-direction: column;
  }
}
</style>
