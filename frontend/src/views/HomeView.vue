<template>
  <section class="hero-section">
    <div class="hero-copy">
      <p class="eyebrow">{{ currentUser ? '로그인 완료' : '개인 맞춤 식단 관리' }}</p>
      <h1>{{ currentUser ? `${currentUser.name}님, 식단 관리를 시작해볼까요?` : '내 몸에 맞는 식단 기록을 더 쉽게' }}</h1>
      <p class="hero-text">
        {{ currentUser ? '프로필과 식사 기록 기능을 연결하면 나만의 식단 관리를 이어갈 수 있습니다.' : 'MediMeal은 식사 기록, 영양 요약, 건강 목표 관리를 한 곳에서 이어가는 개인 식단 관리 서비스입니다.' }}
      </p>
      <div v-if="!currentUser" class="hero-actions">
        <RouterLink class="primary-button" to="/login?mode=signup">시작하기</RouterLink>
        <RouterLink class="secondary-button" to="/login">로그인</RouterLink>
      </div>
    </div>

    <div v-if="!currentUser" class="meal-preview" aria-label="식단 관리 미리보기">
      <div class="plate-visual">
        <span class="grain"></span>
        <span class="protein"></span>
        <span class="greens"></span>
        <span class="tomato"></span>
      </div>
    </div>

    <div v-else class="account-card">
      <strong>내 계정</strong>
      <dl>
        <div>
          <dt>로그인 방식</dt>
          <dd>{{ providerLabel(currentUser.provider) }}</dd>
        </div>
        <div>
          <dt>이름</dt>
          <dd>{{ currentUser.name }}</dd>
        </div>
        <div v-if="currentUser.email">
          <dt>이메일</dt>
          <dd>{{ currentUser.email }}</dd>
        </div>
      </dl>
      <p v-if="homeMessage" class="auth-message">{{ homeMessage }}</p>
      <button class="secondary-button full" type="button" @click="handleLogout">로그아웃</button>
    </div>
  </section>
</template>

<script setup>
import { watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'

import { logoutLocal } from '../api/authApi'
import { currentUser, getRefreshToken, homeMessage, logout, providerLabel, setCurrentUser, setTokens } from '../composables/useAuth'

const route = useRoute()
const router = useRouter()

function syncLoginQuery() {
  if (route.query.login !== 'success') {
    return
  }

  setCurrentUser({
    name:     route.query.name     || '사용자',
    email:    route.query.email    || '',
    provider: route.query.provider || 'LOCAL',
    userId:   route.query.userId   ? Number(route.query.userId) : null,
    role:     route.query.role     || 'USER',
  })
  // 소셜 로그인 리다이렉트로 전달된 JWT 토큰 저장
  if (route.query.accessToken) {
    setTokens(route.query.accessToken, route.query.refreshToken)
  }
  homeMessage.value = route.query.message || ''
  router.replace('/')
}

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

watch(() => route.fullPath, syncLoginQuery, { immediate: true })
</script>
