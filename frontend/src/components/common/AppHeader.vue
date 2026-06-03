<template>
  <header class="site-header">
    <RouterLink class="brand" to="/">
      <span class="brand-mark">M</span>
      <span>MediMeal</span>
    </RouterLink>
    <nav class="site-nav">
      <template v-if="currentUser">
        <RouterLink class="nav-profile" to="/profile">{{ currentUser.name }}님</RouterLink>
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

<style scoped>
.nav-profile {
  color: inherit;
  text-decoration: none;
  font-weight: 600;
}
.nav-profile:hover {
  text-decoration: underline;
}
</style>
