<template>
  <div class="auth-wrap">
    <!-- 왼쪽 브랜딩 패널 -->
    <aside class="auth-brand">
      <div class="brand-blobs" aria-hidden="true">
        <span class="blob blob-1"></span>
        <span class="blob blob-2"></span>
      </div>

      <RouterLink to="/" class="brand-logo">
        <span class="brand-mark">✦</span>
        <span class="brand-name">MediMeal</span>
      </RouterLink>

      <div class="brand-copy">
        <h2 class="brand-headline">건강한 하루의 시작,<br />MediMeal과 함께</h2>
        <p class="brand-desc">식단 기록부터 복약 관리까지,<br />나만의 건강 루틴을 한 곳에서 정리하세요.</p>
      </div>

      <div class="brand-cards">
        <div class="bc-card bc-diet">
          <span class="bc-icon"><AppIcon name="utensils" :size="20" /></span>
          <div>
            <strong>오늘 아침</strong>
            <small>3가지 · 520 kcal</small>
          </div>
        </div>
        <div class="bc-card bc-pill">
          <span class="bc-icon"><AppIcon name="pill" :size="20" /></span>
          <div>
            <strong>복약 알림</strong>
            <small>오메가3 · 08:00</small>
          </div>
          <span class="bc-check"><AppIcon name="check" :size="13" :stroke-width="3" /></span>
        </div>
      </div>

      <ul class="brand-features">
        <li><span><AppIcon name="check" :size="12" :stroke-width="3" /></span>식단 기록 및 영양소 분석</li>
        <li><span><AppIcon name="check" :size="12" :stroke-width="3" /></span>복약 일정 및 알림 관리</li>
        <li><span><AppIcon name="check" :size="12" :stroke-width="3" /></span>AI 챗봇 건강 상담</li>
      </ul>
    </aside>

    <!-- 오른쪽 폼 패널 -->
    <main class="auth-form-area">
      <div class="auth-card">
        <RouterLink to="/" class="mobile-logo">
          <span class="brand-mark">✦</span> MediMeal
        </RouterLink>

        <template v-if="socialSignupToken">
          <p class="eyebrow">소셜 회원가입 확인</p>
          <h1>{{ socialProviderLabel }} 계정으로<br />회원가입하시겠습니까?</h1>
          <p class="lead">인증한 {{ socialProviderLabel }} 계정으로 MediMeal 회원가입을 진행합니다.</p>
          <form class="form consent-form" @submit.prevent="handleSocialSignupConfirm">
            <label v-if="contactEmailRequired" class="field">
              <span class="field-label">알림·계정 안내용 이메일</span>
              <input v-model="socialContactEmail" type="email" placeholder="example@email.com" required />
            </label>
            <label class="consent-item">
              <input v-model="socialConsents.terms" type="checkbox" />
              <div><strong>[필수] 이용약관 동의</strong><p>MediMeal 서비스 이용약관에 동의합니다.</p></div>
            </label>
            <label class="consent-item">
              <input v-model="socialConsents.privacy" type="checkbox" />
              <div><strong>[필수] 개인정보 수집 동의</strong><p>회원가입과 서비스 제공에 필요한 정보 수집에 동의합니다.</p></div>
            </label>
            <div class="consent-actions">
              <button class="btn-ghost" type="button" @click="goToLogin">취소</button>
              <button class="btn-primary" type="submit" :disabled="socialSubmitting">
                {{ socialSubmitting ? '가입 처리 중...' : '회원가입하기' }}
              </button>
            </div>
          </form>
          <p v-if="authMessage" class="auth-message">{{ authMessage }}</p>
        </template>

        <!-- 이메일 인증 안내 -->
        <template v-else-if="emailSent">
          <div class="state-icon"><AppIcon name="mail" :size="44" :stroke-width="1.6" /></div>
          <p class="eyebrow">이메일 인증</p>
          <h1>메일함을 확인해 주세요</h1>
          <p class="lead">
            <strong>{{ emailSentAddress }}</strong>으로 인증 링크를 발송했습니다.<br />
            메일의 <strong>이메일 인증하기</strong> 버튼을 누르면 회원가입이 완료됩니다.
          </p>
          <button class="btn-ghost" type="button" @click="goToLogin">로그인 화면으로</button>
        </template>

        <!-- 회원가입 완료 -->
        <template v-else-if="signupComplete">
          <div class="state-icon"><AppIcon name="party-popper" :size="44" :stroke-width="1.6" /></div>
          <p class="eyebrow">회원가입 완료</p>
          <h1>환영합니다!</h1>
          <p class="lead">{{ signupCompleteProvider }}로 회원가입이 완료되었습니다.<br />이제 로그인하여 MediMeal을 시작해 보세요.</p>
          <button class="btn-primary" type="button" @click="goToLogin">로그인 하러 가기</button>
        </template>

        <!-- 로그인 / 회원가입 -->
        <template v-else>
          <div class="card-head">
            <p class="eyebrow">{{ authMode === 'signup' ? '환영합니다' : '다시 오신 걸 환영해요' }}</p>
            <h1>{{ authMode === 'signup' ? '회원가입' : '로그인' }}</h1>
          </div>

          <div class="tabs">
            <button :class="{ active: authMode === 'login' }" type="button" @click="setAuthMode('login')">로그인</button>
            <button :class="{ active: authMode === 'signup' }" type="button" @click="setAuthMode('signup')">회원가입</button>
            <span class="tab-slider" :class="authMode"></span>
          </div>

          <!-- 로그인 폼 -->
          <form v-if="authMode === 'login'" class="form" novalidate @submit.prevent="login">
            <label class="field">
              <span class="field-label">이메일</span>
              <input v-model="loginForm.email" type="email" placeholder="example@email.com" autocomplete="email" required />
            </label>
            <label class="field">
              <span class="field-label">비밀번호</span>
              <input v-model="loginForm.password" type="password" placeholder="비밀번호를 입력하세요" autocomplete="current-password" required />
            </label>
            <div class="form-aux">
              <RouterLink to="/forgot-password">비밀번호를 잊으셨나요?</RouterLink>
            </div>
            <button class="btn-primary" type="submit">로그인</button>
          </form>

          <!-- 회원가입 -->
          <div v-else>
            <div class="social-stack">
              <button class="social-btn local" type="button" @click="signupMethod = 'local'; signupStep = 'form'">
                <span class="social-ic"><AppIcon name="mail" :size="17" /></span> 사이트 계정으로 회원가입
              </button>
              <button class="social-btn kakao" type="button" @click="signupWithKakao">
                <span class="social-ic">💬</span> 카카오로 회원가입
              </button>
              <button class="social-btn naver" type="button" @click="signupWithNaver">
                <span class="social-ic naver-n">N</span> 네이버로 회원가입
              </button>
              <button class="social-btn google" type="button" @click="signupWithGoogle">
                <span class="social-ic">G</span> 구글로 회원가입
              </button>
            </div>

            <form v-if="signupMethod === 'local' && signupStep === 'form'" class="form signup-form" novalidate @submit.prevent="goToConsentStep">
              <label class="field">
                <span class="field-label">이름 또는 닉네임</span>
                <input v-model="signupForm.name" type="text" placeholder="홍길동" autocomplete="name" required />
              </label>
              <label class="field">
                <span class="field-label">이메일</span>
                <input v-model="signupForm.email" type="email" placeholder="example@email.com" autocomplete="email" required />
              </label>
              <label class="field">
                <span class="field-label">비밀번호</span>
                <input v-model="signupForm.password" type="password" placeholder="8자 이상 입력하세요" autocomplete="new-password" minlength="8" required />
              </label>
              <label class="field">
                <span class="field-label">비밀번호 확인</span>
                <input v-model="signupForm.passwordConfirm" type="password" placeholder="비밀번호를 다시 입력하세요" autocomplete="new-password" minlength="8" required />
              </label>
              <label class="check-label">
                <input v-model="signupForm.agree" type="checkbox" required />
                약관과 개인정보 수집에 동의합니다.
              </label>
              <button class="btn-primary" type="submit">사이트 계정 만들기</button>
            </form>

            <form v-if="signupMethod === 'local' && signupStep === 'consent'" class="form signup-form consent-form" novalidate @submit.prevent="signup">
              <div class="consent-head">
                <p class="consent-step">STEP 2</p>
                <strong>약관 및 동의</strong>
                <span>필수 항목에 동의한 뒤 회원가입을 진행합니다.</span>
              </div>

              <label class="consent-all">
                <input :checked="allConsentsChecked" type="checkbox" @change="toggleAllConsents" />
                <div>
                  <strong>전체 동의</strong>
                  <span>이용약관, 개인정보 수집, 광고성 정보 수신 항목을 모두 선택합니다.</span>
                </div>
              </label>

              <div class="consent-list">
                <label class="consent-item">
                  <input v-model="signupConsents.terms" type="checkbox" />
                  <div>
                    <strong>[필수] 이용약관 동의</strong>
                    <p>MediMeal 서비스 이용을 위한 기본 약관에 동의합니다.</p>
                  </div>
                </label>

                <label class="consent-item">
                  <input v-model="signupConsents.privacy" type="checkbox" />
                  <div>
                    <strong>[필수] 개인정보 수집 및 이용 동의</strong>
                    <p>회원가입과 서비스 제공을 위해 필요한 개인정보 수집에 동의합니다.</p>
                  </div>
                </label>

                <label class="consent-item optional">
                  <input v-model="signupConsents.marketing" type="checkbox" />
                  <div>
                    <strong>[선택] 광고성 정보 수신 동의</strong>
                    <p>이벤트와 혜택 안내를 위한 메시지 수신에 동의합니다.</p>
                  </div>
                </label>
              </div>

              <div class="consent-actions">
                <button class="btn-ghost" type="button" @click="goToSignupForm">이전 정보 수정</button>
                <button class="btn-primary" type="submit">사이트 계정 만들기</button>
              </div>
            </form>
          </div>

          <!-- 로그인 소셜 -->
          <template v-if="authMode === 'login'">
            <div class="divider"><span>또는 소셜 계정으로 로그인</span></div>
            <div class="social-stack">
              <button class="social-btn kakao" type="button" @click="loginWithKakao">
                <span class="social-ic">💬</span> 카카오로 로그인
              </button>
              <button class="social-btn naver" type="button" @click="loginWithNaver">
                <span class="social-ic naver-n">N</span> 네이버로 로그인
              </button>
              <button class="social-btn google" type="button" @click="loginWithGoogle">
                <span class="social-ic">G</span> 구글로 로그인
              </button>
            </div>
          </template>

          <p v-if="authMessage" class="auth-message">{{ authMessage }}</p>
        </template>
      </div>
    </main>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'

import AppIcon from '../components/common/AppIcon.vue'
import { confirmSocialSignup, loginLocal, signupLocal } from '../api/authApi'
import { homeMessage, setCurrentUser } from '../composables/useAuth'

const route = useRoute()
const router = useRouter()
const authMode = ref('login')
const authMessage = ref('')
const signupMethod = ref('')
const signupComplete = ref(false)
const signupCompleteProvider = ref('')
const emailSent = ref(false)
const emailSentAddress = ref('')
const socialSignupToken = ref('')
const socialProvider = ref('')
const socialContactEmail = ref('')
const contactEmailRequired = ref(false)
const socialSubmitting = ref(false)
const socialConsents = ref({ terms: false, privacy: false })
const socialProviderLabel = computed(() => ({ KAKAO: '카카오', NAVER: '네이버', GOOGLE: '구글' }[socialProvider.value] || '소셜'))
const loginForm = ref({
  email: '',
  password: '',
})
const signupStep = ref('form')
const signupForm = ref({
  name: '',
  email: '',
  password: '',
  passwordConfirm: '',
  agree: false,
})
const signupConsents = ref({
  terms: false,
  privacy: false,
  marketing: false,
})
const allRequiredConsentsChecked = computed(() => signupConsents.value.terms && signupConsents.value.privacy)
const allConsentsChecked = computed(() =>
  signupConsents.value.terms && signupConsents.value.privacy && signupConsents.value.marketing
)

function syncRoute() {
  signupComplete.value = Boolean(route.query.signupComplete) || route.query.verified === 'success'
  signupCompleteProvider.value = route.query.signupComplete || (route.query.verified === 'success' ? '사이트 계정' : '')
	 socialSignupToken.value = route.query.socialSignupToken || ''
	 socialProvider.value = route.query.socialProvider || ''
	 contactEmailRequired.value = route.query.contactEmailRequired === 'true'
  authMode.value = route.query.mode === 'signup' ? 'signup' : 'login'

  if (route.query.verified === 'expired') {
    authMessage.value = '인증 링크가 만료되었습니다. 다시 회원가입을 진행해 주세요.'
  } else if (route.query.verified === 'duplicate') {
    authMessage.value = '이미 가입된 이메일입니다. 로그인을 이용해 주세요.'
  } else if (route.query.passwordReset === 'success') {
    authMessage.value = '비밀번호가 재설정되었습니다. 새 비밀번호로 로그인해 주세요.'
  } else if (route.query.withdraw === 'success') {
    authMessage.value = '탈퇴가 완료되었습니다. 그동안 이용해 주셔서 감사합니다.'
  } else {
    authMessage.value = route.query.kakao || route.query.naver || route.query.google || ''
  }
}

function setAuthMode(mode) {
  signupMethod.value = ''
  signupStep.value = 'form'
  router.push(`/login?mode=${mode}`)
}

function goToConsentStep() {
  if (!signupForm.value.name || !signupForm.value.email || !signupForm.value.password || !signupForm.value.passwordConfirm) {
    authMessage.value = '회원가입 정보를 모두 입력해 주세요.'
    return
  }

  if (!signupForm.value.email.includes('@')) {
    authMessage.value = '올바른 이메일 주소를 입력해 주세요.'
    return
  }

  if (signupForm.value.password.length < 8) {
    authMessage.value = '비밀번호는 8자 이상 입력해 주세요.'
    return
  }

  if (signupForm.value.password !== signupForm.value.passwordConfirm) {
    authMessage.value = '비밀번호가 서로 다릅니다.'
    return
  }

  authMessage.value = ''
  signupStep.value = 'consent'
}

function goToSignupForm() {
  signupStep.value = 'form'
  authMessage.value = ''
}

function toggleAllConsents(event) {
  const checked = event.target.checked
  signupConsents.value = {
    terms: checked,
    privacy: checked,
    marketing: checked,
  }
}

async function signup() {
  if (!signupForm.value.name || !signupForm.value.email || !signupForm.value.password || !signupForm.value.passwordConfirm) {
    authMessage.value = '회원가입 정보를 모두 입력해 주세요.'
    return
  }

  if (!signupForm.value.email.includes('@')) {
    authMessage.value = '올바른 이메일 주소를 입력해 주세요.'
    return
  }

  if (signupForm.value.password.length < 8) {
    authMessage.value = '비밀번호는 8자 이상 입력해 주세요.'
    return
  }

  if (signupForm.value.password !== signupForm.value.passwordConfirm) {
    authMessage.value = '비밀번호가 서로 다릅니다.'
    return
  }

  signupForm.value.agree = allRequiredConsentsChecked.value
  if (!signupForm.value.agree) {
    authMessage.value = '약관과 개인정보 수집에 동의해 주세요.'
    return
  }

  try {
    const result = await signupLocal(signupForm.value)

    if (result.message === '인증 메일을 발송했습니다. 메일함을 확인해 주세요.') {
      emailSent.value = true
      emailSentAddress.value = signupForm.value.email
    } else {
      authMessage.value = result.message
    }
  } catch (error) {
    authMessage.value = '회원가입 요청을 처리하지 못했습니다. 잠시 후 다시 시도해 주세요.'
  }
}

async function login() {
  if (!loginForm.value.email || !loginForm.value.password) {
    authMessage.value = '이메일과 비밀번호를 입력해 주세요.'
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
        profileImageUrl: result.profileImageUrl || null,
      })
      homeMessage.value = result.message
      router.push('/')
    }
  } catch (error) {
    authMessage.value = '로그인 요청을 처리하지 못했습니다. 잠시 후 다시 시도해 주세요.'
  }
}

function loginWithKakao() {
	startSocial('kakao', 'login')
}

function loginWithNaver() {
	startSocial('naver', 'login')
}

function loginWithGoogle() {
	startSocial('google', 'login')
}

function signupWithKakao() {
	startSocial('kakao', 'signup')
}

function signupWithNaver() {
	startSocial('naver', 'signup')
}

function signupWithGoogle() {
	startSocial('google', 'signup')
}

function startSocial(provider, flow) {
	const baseUrl = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080'
	window.location.href = `${baseUrl}/oauth2/authorization/${provider}?flow=${flow}`
}

async function handleSocialSignupConfirm() {
	if (!socialConsents.value.terms || !socialConsents.value.privacy) {
		authMessage.value = '필수 약관에 동의해 주세요.'
		return
	}
	if (contactEmailRequired.value && !socialContactEmail.value.includes('@')) {
		authMessage.value = '올바른 이메일 주소를 입력해 주세요.'
		return
	}
	socialSubmitting.value = true
	try {
		await confirmSocialSignup({ token: socialSignupToken.value, termsAccepted: socialConsents.value.terms,
			privacyAccepted: socialConsents.value.privacy, contactEmail: socialContactEmail.value })
		router.push(`/login?signupComplete=${encodeURIComponent(socialProviderLabel.value)}`)
	} catch (error) {
		authMessage.value = error.message || '소셜 회원가입 요청을 처리하지 못했습니다.'
	} finally {
		socialSubmitting.value = false
	}
}

function goToLogin() {
  signupComplete.value = false
  signupCompleteProvider.value = ''
  emailSent.value = false
  emailSentAddress.value = ''
	 socialSignupToken.value = ''
	 socialProvider.value = ''
	 socialContactEmail.value = ''
  signupStep.value = 'form'
  router.push('/login')
}

watch(() => route.fullPath, syncRoute, { immediate: true })
</script>

<style scoped>
.auth-wrap {
  display: grid;
  grid-template-columns: 1.05fr 1fr;
  min-height: 100vh;
  background: var(--color-page);
}

/* 왼쪽 브랜딩 */
.auth-brand {
  position: relative;
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: var(--space-14);
  padding: clamp(var(--space-20), 6vw, var(--space-36));
  overflow: hidden;
  background: linear-gradient(150deg, var(--color-primary) 0%, #1e5c3b 100%);
  color: var(--color-white);
}

.brand-blobs { position: absolute; inset: 0; pointer-events: none; }
.brand-blobs .blob { position: absolute; border-radius: var(--radius-round); filter: blur(60px); opacity: 0.4; }
.blob-1 {
  width: 360px; height: 360px; top: -100px; right: -80px;
  background: radial-gradient(circle, #7fb069, transparent 70%);
  animation: drift 16s ease-in-out infinite;
}
.blob-2 {
  width: 300px; height: 300px; bottom: -60px; left: -60px;
  background: radial-gradient(circle, var(--color-warm), transparent 70%);
  opacity: 0.28;
  animation: drift 20s ease-in-out infinite reverse;
}
@keyframes drift {
  0%, 100% { transform: translate(0, 0) scale(1); }
  50% { transform: translate(22px, -26px) scale(1.1); }
}

.brand-logo {
  position: relative;
  z-index: 1;
  display: inline-flex;
  align-items: center;
  gap: var(--space-5);
  color: var(--color-white);
  text-decoration: none;
  font-weight: var(--font-weight-extrabold);
  font-size: 1.15rem;
  width: fit-content;
}
.brand-mark {
  display: grid; place-items: center;
  width: 34px; height: 34px;
  border: 0;
  border-radius: 11px;
  background: var(--gradient-brand);
  box-shadow: 0 8px 18px rgb(36 125 80 / 22%);
  color: var(--color-white);
  font-size: 14px;
  font-weight: var(--font-weight-black);
}

.brand-copy { position: relative; z-index: 1; }
.brand-headline { margin: 0; font-size: clamp(26px, 3vw, 38px); font-weight: var(--font-weight-extrabold); line-height: 1.2; letter-spacing: -0.5px; }
.brand-desc { margin: var(--space-7) 0 0; font-size: 1rem; line-height: 1.7; color: rgba(255, 255, 255, 0.85); }

.brand-cards { position: relative; z-index: 1; display: flex; flex-direction: column; gap: var(--space-7); max-width: 290px; }
.bc-card {
  display: flex;
  align-items: center;
  gap: var(--space-6);
  padding: var(--space-7) var(--space-8);
  border-radius: var(--radius-xl);
  background: rgba(255, 255, 255, 0.14);
  border: 1px solid rgba(255, 255, 255, 0.22);
  backdrop-filter: blur(8px);
}
.bc-diet { animation: floaty 6s ease-in-out infinite; }
.bc-pill { margin-left: var(--space-18); animation: floaty 6s ease-in-out infinite 1.2s; }
@keyframes floaty { 0%, 100% { transform: translateY(0); } 50% { transform: translateY(-9px); } }

.bc-icon {
  display: grid; place-items: center;
  width: 40px; height: 40px;
  border-radius: var(--radius-11);
  background: rgba(255, 255, 255, 0.2);
  font-size: var(--font-size-lg);
  flex-shrink: 0;
}
.bc-card strong { display: block; font-size: var(--font-size-md); }
.bc-card small { font-size: var(--font-size-xs); color: rgba(255, 255, 255, 0.8); }
.bc-check {
  margin-left: auto;
  display: grid; place-items: center;
  width: 24px; height: 24px;
  border-radius: var(--radius-round);
  background: var(--color-white);
  color: var(--color-primary);
  font-weight: var(--font-weight-extrabold);
  font-size: var(--font-size-xs);
}

.brand-features {
  position: relative;
  z-index: 1;
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-5);
}
.brand-features li { display: flex; align-items: center; gap: var(--space-5); font-size: 0.92rem; color: rgba(255, 255, 255, 0.92); }
.brand-features span {
  display: grid; place-items: center;
  width: 20px; height: 20px;
  border-radius: var(--radius-round);
  background: rgba(255, 255, 255, 0.22);
  font-size: var(--font-size-2xs);
  font-weight: var(--font-weight-extrabold);
}

/* 오른쪽 폼 */
.auth-form-area {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: clamp(var(--space-14), 4vw, var(--space-28)) var(--space-10);
}

.auth-card {
  width: 100%;
  max-width: 400px;
}

.mobile-logo {
  display: none;
  align-items: center;
  gap: var(--space-4);
  margin-bottom: var(--space-12);
  color: var(--color-primary);
  font-weight: var(--font-weight-extrabold);
  font-size: 1.1rem;
  text-decoration: none;
}
.mobile-logo .brand-mark { width: 30px; height: 30px; border-radius: 10px; }

.eyebrow { margin: 0 0 var(--space-3); color: var(--color-primary); font-size: var(--font-size-sm); font-weight: var(--font-weight-extrabold); }
.card-head h1, h1 { margin: 0 0 var(--space-2); font-size: clamp(26px, 3vw, 32px); font-weight: var(--font-weight-extrabold); color: var(--color-text-heading); line-height: 1.2; }

.lead { margin: var(--space-7) 0 var(--space-11); color: #5b6b70; font-size: 0.95rem; line-height: 1.65; }
.lead strong { color: var(--color-primary); }

.state-icon { color: var(--color-primary); margin-bottom: var(--space-4); line-height: 1; }

/* 탭 */
.tabs {
  position: relative;
  display: grid;
  grid-template-columns: 1fr 1fr;
  margin: var(--space-11) 0;
  padding: var(--space-2);
  border-radius: var(--radius-lg);
  background: #eef3ef;
}
.tabs button {
  position: relative;
  z-index: 1;
  padding: 9px 0;
  border: 0;
  background: transparent;
  font-size: 0.9rem;
  font-weight: var(--font-weight-bold);
  color: var(--color-text-secondary);
  cursor: pointer;
  transition: color var(--duration-moderate);
}
.tabs button.active { color: var(--color-primary); }
.tab-slider {
  position: absolute;
  top: 4px;
  bottom: 4px;
  left: 4px;
  width: calc(50% - 4px);
  border-radius: var(--radius-9);
  background: var(--color-white);
  box-shadow: 0 2px 8px rgb(37 48 51 / 10%);
  transition: transform 0.55s cubic-bezier(0.22, 1, 0.36, 1);
}
.tab-slider.login { transform: translateX(0); }
.tab-slider.signup { transform: translateX(100%); }

/* 폼 */
.form { display: flex; flex-direction: column; gap: var(--space-7); }
.signup-form { margin-top: var(--space-8); padding-top: var(--space-8); border-top: 1px dashed #dce7df; }

.field { display: flex; flex-direction: column; gap: var(--space-3); }
.field-label { font-size: 0.82rem; font-weight: var(--font-weight-bold); color: #3a4a44; }
.field input {
  padding: 0.7rem 0.9rem;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  font-size: 0.95rem;
  background: var(--color-white);
  outline: none;
  transition: border-color var(--duration-normal), box-shadow var(--duration-normal);
}
.field input:focus {
  border-color: var(--color-primary);
  box-shadow: var(--shadow-focus-primary);
}

.form-aux { text-align: right; margin-top: -4px; }
.form-aux a { font-size: var(--font-size-sm); color: var(--color-primary); font-weight: var(--font-weight-bold); text-decoration: none; }
.form-aux a:hover { text-decoration: underline; }

.check-label {
  display: none;
  align-items: center;
  gap: var(--space-4);
  font-size: 0.85rem;
  color: #5b6b70;
}
.check-label input { width: 16px; height: 16px; accent-color: var(--color-primary); }

.consent-form {
  gap: var(--space-8);
}

.consent-head {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  padding: var(--space-8) var(--space-9);
  border-radius: var(--radius-2xl);
  background: linear-gradient(135deg, #f2f8f4 0%, var(--color-surface-green) 100%);
  border: 1px solid #dce8df;
}

.consent-step {
  margin: 0;
  color: var(--color-primary);
  font-size: 0.74rem;
  font-weight: var(--font-weight-extrabold);
  letter-spacing: 0.12em;
}

.consent-head strong {
  color: var(--color-text-heading);
  font-size: 1rem;
}

.consent-head span {
  color: #5b6b70;
  font-size: 0.86rem;
  line-height: 1.6;
}

.consent-all,
.consent-item {
  display: flex;
  align-items: flex-start;
  gap: var(--space-6);
  padding: 15px var(--space-8);
  border-radius: var(--radius-xl);
  border: 1px solid #d9e4dc;
  background: var(--color-white);
}

.consent-all input,
.consent-item input {
  width: 18px;
  height: 18px;
  margin-top: var(--space-1);
  accent-color: var(--color-primary);
  flex-shrink: 0;
}

.consent-all strong,
.consent-item strong {
  display: block;
  color: #23352c;
  font-size: 0.92rem;
}

.consent-all span,
.consent-item p {
  margin: var(--space-2) 0 0;
  color: #607169;
  font-size: 0.82rem;
  line-height: 1.6;
}

.consent-list {
  display: flex;
  flex-direction: column;
  gap: var(--space-5);
}

.consent-item.optional {
  background: #fcfdfb;
}

.consent-actions {
  display: flex;
  flex-direction: column;
  gap: var(--space-5);
}

/* 버튼 */
.btn-primary {
  width: 100%;
  padding: 0.8rem;
  border: none;
  border-radius: var(--radius-md);
  background: linear-gradient(135deg, var(--color-primary) 0%, var(--color-primary-strong) 100%);
  color: var(--color-white);
  font-size: 0.95rem;
  font-weight: var(--font-weight-bold);
  cursor: pointer;
  box-shadow: 0 2px 10px rgb(47 125 81 / 24%);
  transition: all var(--duration-normal);
}
.btn-primary:hover {
  background: linear-gradient(135deg, var(--color-primary-strong) 0%, #1a4a30 100%);
  box-shadow: 0 6px 18px rgb(47 125 81 / 34%);
  transform: translateY(-1px);
}

.btn-ghost {
  width: 100%;
  padding: 0.8rem;
  border: 1px solid #cdddd2;
  border-radius: var(--radius-md);
  background: var(--color-white);
  color: var(--color-primary);
  font-size: 0.95rem;
  font-weight: var(--font-weight-bold);
  cursor: pointer;
  transition: all var(--duration-normal);
}
.btn-ghost:hover { background: var(--color-surface-green-strong); border-color: var(--color-primary); }

.stack { display: flex; flex-direction: column; gap: var(--space-5); }

/* 소셜 버튼 */
.social-stack { display: flex; flex-direction: column; gap: var(--space-5); }
.social-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 9px;
  width: 100%;
  padding: 0.72rem;
  border: 1px solid transparent;
  border-radius: var(--radius-md);
  font-size: 0.9rem;
  font-weight: var(--font-weight-bold);
  cursor: pointer;
  transition: transform var(--duration-fast), box-shadow var(--duration-fast), background var(--duration-fast);
}
.social-btn:hover { transform: translateY(-1px); box-shadow: 0 4px 12px rgb(37 48 51 / 12%); }
.social-ic { font-size: 1.05rem; line-height: 1; }
.naver-n { font-weight: var(--font-weight-black); font-style: normal; }

.social-btn.local  { background: var(--color-white); color: var(--color-primary); border-color: #cdddd2; }
.social-btn.local:hover { background: var(--color-surface-green-strong); }
.social-btn.kakao  { background: #fee500; color: #3c1e1e; }
.social-btn.naver  { background: #03c75a; color: var(--color-white); }
.social-btn.google { background: var(--color-white); color: #3c4043; border-color: #dadce0; }

/* 구분선 */
.divider {
  display: flex;
  align-items: center;
  gap: var(--space-6);
  margin: var(--space-11) 0 var(--space-8);
  color: #9aa7a2;
  font-size: 0.8rem;
}
.divider::before,
.divider::after {
  content: '';
  flex: 1;
  height: 1px;
  background: #e1e8e4;
}

.auth-message {
  margin: var(--space-8) 0 0;
  padding: var(--space-5) var(--space-7);
  border-radius: var(--radius-md);
  background: var(--color-surface-green);
  color: var(--color-primary);
  font-size: 0.85rem;
  font-weight: var(--font-weight-semibold);
  text-align: center;
}

/* 반응형 */
@media (max-width: 860px) {
  .auth-wrap { grid-template-columns: 1fr; }
  .auth-brand { display: none; }
  .mobile-logo { display: inline-flex; }
}
</style>
