<template>
  <header class="site-header">
    <RouterLink class="brand" to="/">
      <span class="brand-mark">M</span>
      <span>MediMeal</span>
    </RouterLink>
    <nav class="site-nav">
      <template v-if="currentUser">
        <span class="user-name">{{ currentUser.name }}님</span>
        <button class="logout-button" type="button" @click="handleLogout">로그아웃</button>
      </template>
      <template v-else>
        <RouterLink to="/login">로그인</RouterLink>
        <RouterLink class="nav-button" to="/login?mode=signup">회원가입</RouterLink>
      </template>
    </nav>
  </header>
</template>

<script setup>
import { useRouter } from 'vue-router'

import { currentUser, logout } from '../../composables/useAuth'

const router = useRouter()

function handleLogout() {
  logout()
  router.push('/')
}
</script>
