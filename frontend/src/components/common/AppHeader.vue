<template>
  <header class="site-header">
    <RouterLink class="brand" to="/">
      <span class="brand-mark">M</span>
      <span>MediMeal</span>
    </RouterLink>
    <nav class="site-nav">
      <RouterLink to="/community">게시판</RouterLink>
      <RouterLink to="/diet">식단</RouterLink>
      <RouterLink to="/medications">약물</RouterLink>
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

import { logoutLocal } from '../../api/authApi'
import { currentUser, logout } from '../../composables/useAuth'

const router = useRouter()

async function handleLogout() {
  try {
    await logoutLocal()
  } catch {
    // 로컬 로그아웃은 네트워크 상태와 무관하게 진행한다.
  }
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
