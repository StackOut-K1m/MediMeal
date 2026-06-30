<template>
  <DashboardHome v-if="currentUser" />
  <div v-else class="landing">
    <!-- 배경 블롭 -->
    <div class="bg-blobs" aria-hidden="true">
      <span class="blob blob-1"></span>
      <span class="blob blob-2"></span>
      <span class="blob blob-3"></span>
    </div>

    <!-- 히어로 -->
    <section class="hero reveal">
      <div class="hero-copy">
        <p class="eyebrow">
          <span class="dot"></span>
          {{ currentUser ? `${currentUser.name}님, 다시 오셨네요` : '식단 · 약 · 건강 기록을 한 곳에서' }}
        </p>

        <h1 class="hero-title">
          <span class="rotating" :key="rotatingWord">{{ rotatingWord }}</span>까지<br />
          알아서 정리되는 <span class="accent">건강 루틴</span>
        </h1>

        <p class="hero-text">
          MediMeal은 끼니별 식사 기록과 복약 일정, 영양 요약을 한눈에 모아주고
          AI 챗봇이 내 기록을 바탕으로 건강 루틴을 도와주는 개인 건강 관리 서비스입니다.
        </p>

        <div class="hero-actions">
          <template v-if="currentUser">
            <RouterLink class="primary-button" to="/diet">건강 기록 시작하기</RouterLink>
            <RouterLink class="secondary-button" to="/profile">내 정보 보기</RouterLink>
            <button class="text-button" type="button" @click="handleLogout">로그아웃</button>
          </template>
          <template v-else>
            <RouterLink class="primary-button" to="/login?mode=signup">무료로 시작하기</RouterLink>
            <RouterLink class="secondary-button" to="/login">로그인</RouterLink>
          </template>
        </div>

        <p v-if="homeMessage" class="auth-message">{{ homeMessage }}</p>
      </div>

      <!-- 떠다니는 미리보기 카드 -->
      <div class="hero-visual" aria-label="식단·복약 관리 미리보기">
        <div class="float-card card-diet">
          <div class="fc-head">
            <span class="fc-icon"><AppIcon name="utensils" :size="18" /></span>
            <div>
              <strong>오늘 아침</strong>
              <small>3가지 · 520 kcal</small>
            </div>
          </div>
          <ul class="fc-list">
            <li><span>현미밥</span><em>210 kcal</em></li>
            <li><span>계란말이</span><em>180 kcal</em></li>
            <li><span>채소 샐러드</span><em>130 kcal</em></li>
          </ul>
        </div>

        <div class="float-card card-pill">
          <span class="fc-icon"><AppIcon name="pill" :size="18" /></span>
          <div class="pill-body">
            <strong>복약 알림</strong>
            <small>오메가3 · 08:00</small>
          </div>
          <span class="pill-check"><AppIcon name="check" :size="13" :stroke-width="3" /></span>
        </div>

        <div class="float-card card-ring">
          <div class="ring" :style="ringStyle">
            <div class="ring-center">
              <strong>{{ ringPercent }}%</strong>
              <small>오늘 목표</small>
            </div>
          </div>
          <span class="ring-label">영양 균형</span>
        </div>
      </div>
    </section>

    <!-- 통계 스트립 -->
    <section class="stats reveal">
      <div v-for="stat in stats" :key="stat.label" class="stat">
        <strong>{{ stat.display }}{{ stat.suffix }}</strong>
        <span>{{ stat.label }}</span>
      </div>
    </section>

    <!-- 기능 카드 -->
    <section class="features">
      <header class="section-head reveal">
        <p class="eyebrow"><span class="dot"></span>이렇게 정리해드려요</p>
        <h2>기록은 간단하게, 관리는 똑똑하게</h2>
      </header>

      <div class="feature-grid">
        <RouterLink
          v-for="(f, i) in features"
          :key="f.title"
          :to="f.to"
          class="feature-card reveal"
          :style="{ '--d': `${i * 90}ms` }"
        >
          <span class="feat-icon" :style="{ background: f.tint, color: f.color }"><AppIcon :name="f.icon" :size="24" /></span>
          <h3>{{ f.title }}</h3>
          <p>{{ f.desc }}</p>
          <span class="feat-go">바로가기 →</span>
        </RouterLink>
      </div>
    </section>

    <!-- 마무리 CTA -->
    <section class="cta reveal">
      <h2>오늘 한 끼부터, 가볍게 기록해 볼까요?</h2>
      <p>설치 없이 바로. 식단과 약을 한 곳에 모으면 건강 루틴이 보입니다.</p>
      <div class="hero-actions center">
        <RouterLink class="primary-button" :to="currentUser ? '/diet' : '/login?mode=signup'">
          {{ currentUser ? '건강 기록 시작하기' : '무료로 시작하기' }}
        </RouterLink>
      </div>
    </section>
  </div>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'

import AppIcon from '../components/common/AppIcon.vue'
import DashboardHome from '../components/dashboard/DashboardHome.vue'
import { logoutLocal } from '../api/authApi'
import { currentUser, homeMessage, logout, providerLabel, refreshSession } from '../composables/useAuth'

const route = useRoute()
const router = useRouter()

/* ── 로그인 리다이렉트 동기화 (기존 로직 유지) ── */
async function syncLoginQuery() {
  if (route.query.login !== 'success') {
    return
  }

  const user = await refreshSession()
  homeMessage.value = user ? `${user.name}님, 로그인이 완료되었습니다.` : '로그인 상태를 확인하지 못했습니다.'
  router.replace('/')
}

async function handleLogout() {
  try {
    await logoutLocal()
  } catch {
    // 로컬 로그아웃은 네트워크 상태와 무관하게 진행한다.
  }
  logout()
  router.push('/')
}

watch(() => route.fullPath, syncLoginQuery, { immediate: true })

// 로그아웃하면 랜딩(.reveal)이 새로 렌더되지만 컴포넌트는 재마운트되지 않으므로,
// currentUser 변화 시 reveal 관찰을 다시 걸어준다(안 그러면 opacity:0인 채 안 보임).
watch(currentUser, () => {
  requestAnimationFrame(() => setupReveal())
})

// providerLabel는 템플릿에서 쓰지 않더라도 기존 import 유지 (호환성)
void providerLabel

/* ── 헤드라인 단어 회전 ── */
const rotatingWords = ['식단', '복약', '건강 기록', '영양 요약']
const rotatingWord = ref(rotatingWords[0])
let rotateTimer = null

/* ── 영양 링 게이지 ── */
const ringPercent = ref(0)
const ringStyle = ref({ background: 'conic-gradient(var(--color-primary) 0deg, var(--color-ring-track) 0deg)' })

/* ── 통계 카운트업 ── */
const stats = ref([
  { label: '식품 영양 데이터', target: 282296, suffix: '+', display: '0' },
  { label: '끼니별 기록', target: 4, suffix: '끼', display: '0' },
  { label: 'AI 챗봇 상담', target: 24, suffix: '/7', display: '0' },
])

const features = [
  {
    icon: 'utensils', color: 'var(--color-feature-green)', title: '식단 기록', to: '/diet', tint: 'var(--color-feature-green-tint)',
    desc: '아침·점심·저녁·간식을 수량과 메모로 남기면 하루 영양 합계를 자동 정리해요.',
  },
  {
    icon: 'pill', color: 'var(--color-feature-coral)', title: '복약 관리', to: '/medications', tint: 'var(--color-feature-coral-tint)',
    desc: '내 약 등록과 정기 복용 설정, 오늘 복약 체크까지 한 화면에서 관리합니다.',
  },
  {
    icon: 'search', color: 'var(--color-feature-amber)', title: '식품·약품 검색', to: '/foods', tint: 'var(--color-feature-amber-tint)',
    desc: '공공 데이터 기반 영양성분과 약 정보를 빠르게 찾아요.',
  },
  {
    icon: 'bot', color: 'var(--color-primary)', title: 'AI 챗봇 상담', to: '/diet', tint: 'var(--color-primary-tint)',
    desc: '내 기록을 바탕으로 건강 루틴을 상담해주는 읽기 전용 AI 도우미가 함께해요.',
  },
]

function formatNumber(n) {
  return Math.round(n).toLocaleString('ko-KR')
}

function animateCount() {
  const duration = 1400
  const start = performance.now()
  function frame(now) {
    const p = Math.min((now - start) / duration, 1)
    const eased = 1 - Math.pow(1 - p, 3)
    stats.value = stats.value.map((s) => ({ ...s, display: formatNumber(s.target * eased) }))
    if (p < 1) requestAnimationFrame(frame)
  }
  requestAnimationFrame(frame)
}

function animateRing() {
  const targetPct = 78
  const duration = 1500
  const start = performance.now()
  function frame(now) {
    const p = Math.min((now - start) / duration, 1)
    const eased = 1 - Math.pow(1 - p, 3)
    const pct = Math.round(targetPct * eased)
    ringPercent.value = pct
    ringStyle.value = {
      background: `conic-gradient(var(--color-primary) ${pct * 3.6}deg, var(--color-ring-track) ${pct * 3.6}deg)`,
    }
    if (p < 1) requestAnimationFrame(frame)
  }
  requestAnimationFrame(frame)
}

/* ── 스크롤 진입 페이드인 ── */
let observer = null
function setupReveal() {
  // 로그인/로그아웃으로 랜딩이 뒤늦게 나타날 때 다시 호출되므로, 기존 관찰자는 정리한다.
  if (observer) observer.disconnect()
  const els = document.querySelectorAll('.reveal:not(.is-visible)')
  if (!('IntersectionObserver' in window)) {
    els.forEach((el) => el.classList.add('is-visible'))
    return
  }
  observer = new IntersectionObserver(
    (entries) => {
      entries.forEach((entry) => {
        if (entry.isIntersecting) {
          entry.target.classList.add('is-visible')
          observer.unobserve(entry.target)
        }
      })
    },
    { threshold: 0.15 },
  )
  els.forEach((el) => observer.observe(el))
}

onMounted(() => {
  rotateTimer = setInterval(() => {
    const next = (rotatingWords.indexOf(rotatingWord.value) + 1) % rotatingWords.length
    rotatingWord.value = rotatingWords[next]
  }, 1900)

  animateCount()
  animateRing()
  setupReveal()
})

onBeforeUnmount(() => {
  if (rotateTimer) clearInterval(rotateTimer)
  if (observer) observer.disconnect()
})
</script>

<style scoped>
.landing {
  position: relative;
  width: min(100%, 1120px);
  margin: 0 auto;
  padding: clamp(var(--space-14), 5vw, var(--space-28)) var(--space-10) 80px;
  /* 배경 블롭이 컬럼 밖으로 자연스럽게 번진 뒤 잘리도록(좌우 경계선 제거). 가로 스크롤은 막힘 */
  overflow: clip;
  overflow-clip-margin: 200px;
}

/* 배경 블롭 */
.bg-blobs {
  position: absolute;
  inset: 0;
  z-index: 0;
  pointer-events: none;
}

.blob {
  position: absolute;
  border-radius: var(--radius-round);
  filter: blur(60px);
  opacity: 0.5;
}

.blob-1 {
  width: 380px;
  height: 380px;
  top: -90px;
  right: -60px;
  background: radial-gradient(circle, #7fb069, transparent 70%);
  animation: drift 14s ease-in-out infinite;
}

.blob-2 {
  width: 320px;
  height: 320px;
  top: 240px;
  left: -120px;
  background: radial-gradient(circle, var(--color-warm), transparent 70%);
  animation: drift 18s ease-in-out infinite reverse;
}

.blob-3 {
  width: 300px;
  height: 300px;
  bottom: 40px;
  right: 10%;
  background: radial-gradient(circle, #ef6f61, transparent 70%);
  opacity: 0.32;
  animation: drift 20s ease-in-out infinite;
}

@keyframes drift {
  0%, 100% { transform: translate(0, 0) scale(1); }
  50% { transform: translate(24px, -28px) scale(1.08); }
}

/* 히어로 */
.hero {
  position: relative;
  z-index: 1;
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(300px, 420px);
  gap: clamp(var(--space-14), 5vw, var(--space-32));
  align-items: center;
  min-height: 460px;
}

.eyebrow {
  display: inline-flex;
  align-items: center;
  gap: var(--space-4);
  margin: 0 0 var(--space-7);
  color: var(--color-primary);
  font-size: var(--font-size-md);
  font-weight: var(--font-weight-extrabold);
}

.dot {
  width: 8px;
  height: 8px;
  border-radius: var(--radius-round);
  background: var(--color-primary);
  box-shadow: 0 0 0 4px rgb(47 125 81 / 18%);
  animation: pulse 1.8s ease-in-out infinite;
}

@keyframes pulse {
  0%, 100% { box-shadow: 0 0 0 4px rgb(47 125 81 / 18%); }
  50% { box-shadow: 0 0 0 8px rgb(47 125 81 / 6%); }
}

.hero-title {
  margin: 0;
  font-size: clamp(34px, 4.6vw, 58px);
  line-height: 1.12;
  font-weight: var(--font-weight-extrabold);
  color: var(--color-text-heading);
  letter-spacing: -0.5px;
}

.rotating {
  display: inline-block;
  color: var(--color-primary);
  animation: swap 1.9s ease;
}

.accent {
  background: linear-gradient(120deg, var(--color-primary), #7fb069);
  -webkit-background-clip: text;
  background-clip: text;
  -webkit-text-fill-color: transparent;
}

@keyframes swap {
  0% { transform: translateY(14px); opacity: 0; }
  18% { transform: translateY(0); opacity: 1; }
}

.hero-text {
  max-width: 540px;
  margin: var(--space-10) 0 var(--space-14);
  color: #5b6b70;
  font-size: 17px;
  line-height: 1.75;
}

.hero-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-6);
}

.hero-actions.center {
  justify-content: center;
}

.text-button {
  border: none;
  background: none;
  color: var(--color-text-legacy);
  font-weight: var(--font-weight-bold);
  font-size: var(--font-size-md);
  cursor: pointer;
  text-decoration: underline;
  text-underline-offset: 3px;
}

.text-button:hover {
  color: var(--color-text);
}

.auth-message {
  margin: var(--space-8) 0 0;
  color: var(--color-primary);
  font-weight: var(--font-weight-bold);
  font-size: var(--font-size-md);
}

/* 떠다니는 카드 */
.hero-visual {
  position: relative;
  height: 420px;
}

.float-card {
  position: absolute;
  border: 1px solid var(--color-border-option-soft);
  border-radius: var(--radius-2xl);
  background: var(--color-white);
  box-shadow: 0 22px 50px rgb(37 48 51 / 12%);
}

.card-diet {
  top: 12px;
  left: 8px;
  width: 250px;
  padding: var(--space-9);
  animation: floaty 6s ease-in-out infinite;
}

.card-pill {
  top: 196px;
  right: 0;
  display: flex;
  align-items: center;
  gap: var(--space-6);
  width: 232px;
  padding: var(--space-7) var(--space-8);
  animation: floaty 6s ease-in-out infinite 1.2s;
}

.card-ring {
  bottom: 0;
  left: 26px;
  display: flex;
  align-items: center;
  gap: var(--space-7);
  padding: var(--space-7) var(--space-9);
  animation: floaty 7s ease-in-out infinite 0.6s;
}

@keyframes floaty {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-14px); }
}

.fc-head {
  display: flex;
  align-items: center;
  gap: var(--space-5);
  margin-bottom: var(--space-6);
}

.fc-icon {
  display: grid;
  place-items: center;
  width: 38px;
  height: 38px;
  border-radius: var(--radius-11);
  background: rgba(127, 176, 105, 0.16);
  color: var(--color-primary);
  font-size: var(--font-size-lg);
}

.fc-head strong {
  display: block;
  font-size: var(--font-size-base-sm);
  color: var(--color-text-heading);
}

.fc-head small {
  color: var(--color-text-dim);
  font-size: var(--font-size-xs);
}

.fc-list {
  margin: 0;
  padding: 0;
  list-style: none;
  display: grid;
  gap: var(--space-4);
}

.fc-list li {
  display: flex;
  justify-content: space-between;
  font-size: var(--font-size-sm);
  color: #4a5a55;
}

.fc-list em {
  font-style: normal;
  font-weight: var(--font-weight-bold);
  color: var(--color-primary);
}

.pill-body {
  flex: 1;
}

.pill-body strong {
  display: block;
  font-size: var(--font-size-md);
  color: var(--color-text-heading);
}

.pill-body small {
  color: var(--color-text-dim);
  font-size: var(--font-size-xs);
}

.pill-check {
  display: grid;
  place-items: center;
  width: 26px;
  height: 26px;
  border-radius: var(--radius-round);
  background: var(--color-primary);
  color: var(--color-white);
  font-size: var(--font-size-sm);
  font-weight: var(--font-weight-extrabold);
}

.ring {
  display: grid;
  place-items: center;
  width: 76px;
  height: 76px;
  border-radius: var(--radius-round);
}

.ring-center {
  display: grid;
  place-items: center;
  width: 58px;
  height: 58px;
  border-radius: var(--radius-round);
  background: var(--color-white);
  text-align: center;
}

.ring-center strong {
  font-size: var(--font-size-base);
  color: var(--color-primary);
  line-height: 1;
}

.ring-center small {
  font-size: 9px;
  color: var(--color-text-dim);
}

.ring-label {
  font-size: var(--font-size-sm);
  font-weight: var(--font-weight-bold);
  color: #4a5a55;
}

/* 통계 */
.stats {
  position: relative;
  z-index: 1;
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: var(--space-8);
  margin-top: clamp(var(--space-20), 6vw, var(--space-36));
  padding: 26px;
  border: 1px solid var(--color-border-option-soft);
  border-radius: var(--radius-3xl);
  background: rgba(255, 255, 255, 0.7);
  backdrop-filter: blur(6px);
}

.stat {
  text-align: center;
}

.stat strong {
  display: block;
  font-size: clamp(24px, 3vw, 34px);
  font-weight: var(--font-weight-extrabold);
  color: var(--color-text-heading);
}

.stat span {
  font-size: var(--font-size-sm);
  color: var(--color-text-legacy);
  font-weight: var(--font-weight-semibold);
}

/* 기능 */
.features {
  position: relative;
  z-index: 1;
  margin-top: clamp(var(--space-28), 8vw, 96px);
}

.section-head {
  text-align: center;
  margin-bottom: var(--space-16);
}

.section-head h2 {
  margin: var(--space-4) 0 0;
  font-size: clamp(24px, 3.4vw, 36px);
  font-weight: var(--font-weight-extrabold);
  color: var(--color-text-heading);
}

.section-head .eyebrow {
  justify-content: center;
}

.feature-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: var(--space-9);
}

.feature-card {
  display: flex;
  flex-direction: column;
  gap: var(--space-5);
  padding: var(--space-12) var(--space-10);
  border: 1px solid var(--color-border-option-soft);
  border-radius: var(--radius-2xl);
  background: var(--color-white);
  text-decoration: none;
  transition: transform var(--duration-slow) ease, box-shadow var(--duration-slow) ease, border-color var(--duration-slow) ease;
  transition-delay: var(--d, 0ms);
}

.feature-card:hover {
  transform: translateY(-8px);
  border-color: var(--color-border-form);
  box-shadow: 0 20px 44px rgb(37 48 51 / 12%);
}

.feat-icon {
  display: grid;
  place-items: center;
  width: 48px;
  height: 48px;
  border-radius: var(--radius-xl);
  font-size: 22px;
}

.feature-card h3 {
  margin: var(--space-2) 0 0;
  font-size: 17px;
  color: var(--color-text-heading);
}

.feature-card p {
  margin: 0;
  flex: 1;
  font-size: 13.5px;
  line-height: 1.65;
  color: #5b6b70;
}

.feat-go {
  margin-top: var(--space-2);
  font-size: var(--font-size-sm);
  font-weight: var(--font-weight-bold);
  color: var(--color-primary);
  opacity: 0;
  transform: translateX(-6px);
  transition: opacity var(--duration-moderate) ease, transform var(--duration-moderate) ease;
}

.feature-card:hover .feat-go {
  opacity: 1;
  transform: translateX(0);
}

/* CTA */
.cta {
  position: relative;
  z-index: 1;
  margin-top: clamp(var(--space-28), 8vw, 96px);
  padding: clamp(var(--space-18), 6vw, 60px) var(--space-14);
  text-align: center;
  border-radius: var(--radius-22);
  background: linear-gradient(135deg, var(--color-primary) 0%, var(--color-primary-strong) 100%);
  box-shadow: 0 24px 60px rgb(47 125 81 / 30%);
}

.cta h2 {
  margin: 0 0 var(--space-5);
  font-size: clamp(22px, 3.2vw, 32px);
  color: var(--color-white);
  font-weight: var(--font-weight-extrabold);
}

.cta p {
  margin: 0 0 var(--space-12);
  color: rgba(255, 255, 255, 0.86);
  font-size: var(--font-size-base);
}

.cta .primary-button {
  background: var(--color-white);
  color: var(--color-primary-strong);
  box-shadow: 0 8px 20px rgb(0 0 0 / 16%);
}

.cta .primary-button:hover {
  background: var(--color-surface-green-strong);
  transform: translateY(-1px);
}

/* 스크롤 진입 애니메이션 */
.reveal {
  opacity: 0;
  transform: translateY(28px);
  transition: opacity 0.6s ease, transform 0.6s ease;
}

.reveal.is-visible {
  opacity: 1;
  transform: translateY(0);
}

@media (prefers-reduced-motion: reduce) {
  .reveal { opacity: 1; transform: none; transition: none; }
  .blob, .card-diet, .card-pill, .card-ring, .dot, .rotating { animation: none; }
}

/* 반응형 */
@media (max-width: 920px) {
  .hero {
    grid-template-columns: 1fr;
  }

  .hero-visual {
    height: 360px;
    margin-top: var(--space-6);
  }

  .feature-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 560px) {
  .stats {
    grid-template-columns: 1fr;
    gap: var(--space-9);
  }

  .feature-grid {
    grid-template-columns: 1fr;
  }

  .hero-visual {
    height: 320px;
  }

  .card-diet { width: 220px; }
  .card-pill { width: 200px; right: auto; left: 40px; }
}
</style>
