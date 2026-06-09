<template>
  <section class="auth-section">
    <div class="auth-layout">
      <!-- 왼쪽 브랜딩 패널 -->
      <div class="auth-left">
        <div class="auth-left-deco2"></div>
        <div class="auth-left-deco"></div>

        <div class="auth-left-brand">
          <span class="auth-left-mark">M</span>
          <span class="auth-left-name">MediMeal</span>
        </div>

        <h2 class="auth-left-headline">건강한 하루의 시작,<br>MediMeal과 함께</h2>
        <p class="auth-left-desc">식단 관리부터 약 복용 알림까지,<br>나만의 건강 루틴을 한 곳에서 관리하세요.</p>

        <ul class="auth-left-features">
          <li>식단 기록 및 영양소 분석</li>
          <li>복약 일정 및 알림 관리</li>
        </ul>
      </div>

      <!-- 오른쪽 폼 패널 -->
      <div class="auth-right">
        <div class="auth-panel">
          <template v-if="naverSignupToken">
            <p class="auth-eyebrow">네이버 회원가입 확인</p>
            <h1>이 네이버 계정으로<br>회원가입하시겠습니까?</h1>
            <p class="completion-text">{{ naverSignupName }} 계정으로 MediMeal 회원가입을 진행합니다.</p>
            <div class="confirm-actions">
              <button class="primary-button full" type="button" @click="handleNaverSignupConfirm">회원가입하기</button>
              <button class="secondary-button full" type="button" @click="goToLogin">취소</button>
            </div>
            <p v-if="authMessage" class="auth-message">{{ authMessage }}</p>
          </template>

          <template v-else-if="emailSent">
            <p class="auth-eyebrow">이메일 인증</p>
            <h1>메일함을 확인해주세요</h1>
            <p class="completion-text">
              <strong>{{ emailSentAddress }}</strong>으로 인증 링크를 발송했습니다.<br>
              메일의 <strong>이메일 인증하기</strong> 버튼을 클릭하면 회원가입이 완료됩니다.
            </p>
            <button class="secondary-button full" type="button" @click="goToLogin">로그인 화면으로</button>
          </template>

          <template v-else-if="signupComplete">
            <p class="auth-eyebrow">회원가입 완료</p>
            <h1>환영합니다! 🎉</h1>
            <p class="completion-text">{{ signupCompleteProvider }}로 회원가입이 성공적으로 완료되었습니다.<br>이제 로그인하여 MediMeal을 시작해보세요.</p>
            <button class="primary-button full" type="button" @click="goToLogin">로그인 하러 가기</button>
          </template>

          <template v-else>
            <p class="auth-eyebrow">계정</p>
            <h1>{{ authMode === 'signup' ? '회원가입' : '로그인' }}</h1>

            <div class="tab-list">
              <button :class="{ active: authMode === 'login' }" type="button" @click="setAuthMode('login')">로그인</button>
              <button :class="{ active: authMode === 'signup' }" type="button" @click="setAuthMode('signup')">회원가입</button>
            </div>

            <form v-if="authMode === 'login'" class="auth-form" novalidate @submit.prevent="login">
              <label>
                이메일
                <input v-model="loginForm.email" type="email" placeholder="example@email.com" autocomplete="email" required>
              </label>
              <label>
                비밀번호
                <input v-model="loginForm.password" type="password" placeholder="비밀번호를 입력하세요" autocomplete="current-password" required>
              </label>
              <button class="primary-button full" type="submit">로그인</button>
              <div style="text-align:right;margin-top:-4px;">
                <router-link to="/forgot-password" style="font-size:13px;color:#2f7d51;font-weight:600;">비밀번호를 잊으셨나요?</router-link>
              </div>
            </form>

            <div v-else>
              <div class="signup-methods">
                <button class="method-button" type="button" @click="signupMethod = 'local'">사이트 계정으로 회원가입</button>
                <button class="kakao-button" type="button" @click="signupWithKakao">
                  <span class="social-icon">💬</span> 카카오로 회원가입
                </button>
                <button class="naver-button" type="button" @click="signupWithNaver">
                  <span class="social-icon" style="font-weight:900;font-style:normal;">N</span> 네이버로 회원가입
                </button>
                <button class="google-button" type="button" @click="signupWithGoogle">
                  <span class="social-icon">G</span> 구글로 회원가입
                </button>
              </div>

              <form v-if="signupMethod === 'local'" class="auth-form method-form" novalidate @submit.prevent="signup">
                <label>
                  이름 또는 닉네임
                  <input v-model="signupForm.name" type="text" placeholder="홍길동" autocomplete="name" required>
                </label>
                <label>
                  이메일
                  <input v-model="signupForm.email" type="email" placeholder="example@email.com" autocomplete="email" required>
                </label>
                <label>
                  비밀번호
                  <input v-model="signupForm.password" type="password" placeholder="8자 이상 입력하세요" autocomplete="new-password" minlength="8" required>
                </label>
                <label>
                  비밀번호 확인
                  <input v-model="signupForm.passwordConfirm" type="password" placeholder="비밀번호를 다시 입력하세요" autocomplete="new-password" minlength="8" required>
                </label>
                <label class="check-label">
                  <input v-model="signupForm.agree" type="checkbox" required>
                  약관과 개인정보 수집에 동의합니다.
                </label>
                <button class="primary-button full" type="submit">사이트 계정 만들기</button>
              </form>
            </div>

            <template v-if="authMode === 'login'">
              <div class="social-divider"><span>또는 소셜 계정으로 로그인</span></div>
              <button class="kakao-button" type="button" @click="loginWithKakao">
                <span class="social-icon">💬</span> 카카오로 로그인
              </button>
              <button class="naver-button" type="button" @click="loginWithNaver">
                <span class="social-icon" style="font-weight:900;font-style:normal;">N</span> 네이버로 로그인
              </button>
              <button class="google-button" type="button" @click="loginWithGoogle">
                <span class="social-icon">G</span> 구글로 로그인
              </button>
            </template>

            <p v-if="authMessage" class="auth-message">{{ authMessage }}</p>
          </template>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup>
import { ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'

import { confirmNaverSignup, loginLocal, signupLocal } from '../api/authApi'
import { homeMessage, setCurrentUser, setTokens } from '../composables/useAuth'

const route = useRoute()
const router = useRouter()
const authMode = ref('login')
const authMessage = ref('')
const signupMethod = ref('')
const signupComplete = ref(false)
const signupCompleteProvider = ref('')
const emailSent = ref(false)
const emailSentAddress = ref('')
const naverSignupToken = ref('')
const naverSignupName = ref('')
const loginForm = ref({
  email: '',
  password: '',
})
const signupForm = ref({
  name: '',
  email: '',
  password: '',
  passwordConfirm: '',
  agree: false,
})

function syncRoute() {
  signupComplete.value = Boolean(route.query.signupComplete) || route.query.verified === 'success'
  signupCompleteProvider.value = route.query.signupComplete || (route.query.verified === 'success' ? '사이트 계정' : '')
  naverSignupToken.value = route.query.naverSignupToken || ''
  naverSignupName.value = route.query.naverName || '네이버'
  authMode.value = route.query.mode === 'signup' ? 'signup' : 'login'

  if (route.query.verified === 'expired') {
    authMessage.value = '인증 링크가 만료되었습니다. 다시 회원가입을 진행해주세요.'
  } else if (route.query.verified === 'duplicate') {
    authMessage.value = '이미 가입된 이메일입니다. 로그인을 이용해주세요.'
  } else if (route.query.passwordReset === 'success') {
    authMessage.value = '비밀번호가 재설정되었습니다. 새 비밀번호로 로그인해주세요.'
  } else {
    authMessage.value = route.query.kakao || route.query.naver || route.query.google || ''
  }
}

function setAuthMode(mode) {
  signupMethod.value = ''
  router.push(`/login?mode=${mode}`)
}

async function signup() {
  if (!signupForm.value.name || !signupForm.value.email || !signupForm.value.password || !signupForm.value.passwordConfirm) {
    authMessage.value = '회원가입 정보를 모두 입력해주세요.'
    return
  }

  if (!signupForm.value.email.includes('@')) {
    authMessage.value = '올바른 이메일 주소를 입력해주세요.'
    return
  }

  if (signupForm.value.password.length < 8) {
    authMessage.value = '비밀번호는 8자 이상 입력해주세요.'
    return
  }

  if (signupForm.value.password !== signupForm.value.passwordConfirm) {
    authMessage.value = '비밀번호가 서로 다릅니다.'
    return
  }

  if (!signupForm.value.agree) {
    authMessage.value = '약관과 개인정보 수집에 동의해주세요.'
    return
  }

  try {
    const result = await signupLocal(signupForm.value)

    if (result.message === '인증 메일을 발송했습니다. 메일함을 확인해주세요.') {
      emailSent.value = true
      emailSentAddress.value = signupForm.value.email
    } else {
      authMessage.value = result.message
    }
  } catch (error) {
    authMessage.value = '백엔드 서버 또는 DB 연결을 확인해주세요.'
  }
}

async function login() {
  if (!loginForm.value.email || !loginForm.value.password) {
    authMessage.value = '이메일과 비밀번호를 입력해주세요.'
    return
  }

  try {
    const result = await loginLocal(loginForm.value)

    authMessage.value = result.message
    if (result.authenticated === 'true') {
      setCurrentUser({
        name:     result.name,
        email:    result.email,
        provider: result.provider,
        userId:   result.userId ? Number(result.userId) : null,
        role:     result.role || 'USER',
      })
      setTokens(result.accessToken, result.refreshToken)
      homeMessage.value = result.message
      router.push('/')
    }
  } catch (error) {
    authMessage.value = '백엔드 서버 또는 DB 연결을 확인해주세요.'
  }
}

function loginWithKakao() {
  window.location.href = 'http://localhost:8080/oauth2/authorization/kakao?flow=login'
}

function loginWithNaver() {
  window.location.href = 'http://localhost:8080/oauth2/authorization/naver?flow=login'
}

function loginWithGoogle() {
  window.location.href = 'http://localhost:8080/oauth2/authorization/google?flow=login'
}

function signupWithKakao() {
  window.location.href = 'http://localhost:8080/oauth2/authorization/kakao?flow=signup'
}

function signupWithNaver() {
  window.location.href = 'http://localhost:8080/oauth2/authorization/naver?flow=signup'
}

function signupWithGoogle() {
  window.location.href = 'http://localhost:8080/oauth2/authorization/google?flow=signup'
}

async function handleNaverSignupConfirm() {
  try {
    const result = await confirmNaverSignup(naverSignupToken.value)

    if (result.message === '네이버로 회원가입이 성공적으로 이루어졌습니다.') {
      router.push(`/login?signupComplete=${encodeURIComponent('네이버')}`)
      return
    }

    authMessage.value = result.message
  } catch (error) {
    authMessage.value = '백엔드 서버 또는 DB 연결을 확인해주세요.'
  }
}

function goToLogin() {
  signupComplete.value = false
  signupCompleteProvider.value = ''
  emailSent.value = false
  emailSentAddress.value = ''
  naverSignupToken.value = ''
  naverSignupName.value = ''
  router.push('/login')
}

watch(() => route.fullPath, syncRoute, { immediate: true })
</script>
