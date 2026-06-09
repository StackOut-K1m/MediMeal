<template>
  <header class="site-header">
    <RouterLink class="brand" to="/">
      <span class="brand-mark">M</span>
      <span>MediMeal</span>
    </RouterLink>
    <nav class="site-nav">
      <RouterLink class="nav-link" to="/community">커뮤니티</RouterLink>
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
import { currentUser, getRefreshToken, logout } from '../../composables/useAuth'

const router = useRouter()

async function handleLogout() {
  const refreshToken = getRefreshToken()
  if (refreshToken) {
    try {
      await logoutLocal(refreshToken) // 서버 DB의 refresh 토큰 무효화
    } catch {
      // 네트워크 오류 등은 무시하고 로컬 로그아웃은 진행
    }
  }
  logout()
  router.push('/')
}
</script>

<style scoped>
.nav-link {
  color: inherit;
  text-decoration: none;
  font-weight: 600;
}
.nav-link:hover {
  text-decoration: underline;
}
.nav-profile {
  color: inherit;
  text-decoration: none;
  font-weight: 600;
}
.nav-profile:hover {
  text-decoration: underline;
}
</style>
