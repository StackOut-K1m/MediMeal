<template>
  <section class="error-page">
    <div class="error-card">
      <div class="error-badge">{{ code }}</div>
      <p class="error-eyebrow">{{ eyebrow }}</p>
      <h1>{{ title }}</h1>
      <p class="error-message">{{ message }}</p>
      <div class="error-actions">
        <button type="button" class="primary" @click="goHome">홈으로 이동</button>
        <button type="button" class="secondary" @click="goBack">이전 페이지</button>
      </div>
    </div>
    <div class="error-glow error-glow-left"></div>
    <div class="error-glow error-glow-right"></div>
  </section>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'

const route = useRoute()
const router = useRouter()

const configs = {
  400: {
    eyebrow: 'Bad Request',
    title: '요청을 처리할 수 없습니다.',
    message: '입력값이나 요청 형식을 다시 확인해 주세요.',
  },
  403: {
    eyebrow: 'Forbidden',
    title: '접근 권한이 없습니다.',
    message: '이 페이지나 기능은 현재 계정으로 사용할 수 없습니다.',
  },
  404: {
    eyebrow: 'Not Found',
    title: '페이지를 찾을 수 없습니다.',
    message: '주소가 변경되었거나 존재하지 않는 경로입니다.',
  },
  500: {
    eyebrow: 'Server Error',
    title: '서버 오류가 발생했습니다.',
    message: '잠시 후 다시 시도해 주세요. 문제가 계속되면 운영진에게 문의해 주세요.',
  },
}

const code = computed(() => {
  const value = Number(route.params.code || route.query.code || 404)
  return configs[value] ? value : 404
})

const eyebrow = computed(() => configs[code.value].eyebrow)
const title = computed(() => configs[code.value].title)
const message = computed(() => configs[code.value].message)

function goHome() {
  router.push('/')
}

function goBack() {
  if (window.history.length > 1) {
    router.back()
    return
  }
  router.push('/')
}
</script>

<style scoped>
.error-page {
  position: relative;
  min-height: 100vh;
  overflow: hidden;
  display: grid;
  place-items: center;
  padding: var(--space-16) var(--space-10);
  background:
    radial-gradient(circle at top left, rgba(255, 210, 118, 0.34), transparent 32%),
    radial-gradient(circle at bottom right, rgba(41, 129, 88, 0.22), transparent 36%),
    linear-gradient(160deg, #f7fbf8 0%, var(--color-surface-green) 48%, #f9f5ea 100%);
}

.error-card {
  position: relative;
  z-index: 1;
  width: min(100%, 560px);
  padding: var(--space-20) 34px;
  border: 1px solid rgba(33, 66, 52, 0.08);
  border-radius: var(--radius-6xl);
  background: rgba(255, 255, 255, 0.88);
  box-shadow: 0 22px 60px rgba(39, 74, 57, 0.14);
  text-align: center;
  backdrop-filter: blur(12px);
}

.error-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 88px;
  height: 44px;
  padding: 0 var(--space-9);
  margin-bottom: var(--space-8);
  border-radius: var(--radius-pill);
  background: #2f8a57;
  color: var(--color-white);
  font-size: 1rem;
  font-weight: var(--font-weight-extrabold);
  letter-spacing: 0.08em;
}

.error-eyebrow {
  margin: 0 0 var(--space-5);
  color: #6f8a79;
  font-size: 0.88rem;
  font-weight: var(--font-weight-bold);
  text-transform: uppercase;
  letter-spacing: 0.12em;
}

.error-card h1 {
  margin: 0;
  color: #1f3528;
  font-size: clamp(1.8rem, 3vw, 2.6rem);
  line-height: 1.2;
}

.error-message {
  margin: var(--space-7) 0 0;
  color: #54685b;
  font-size: 1rem;
  line-height: 1.7;
}

.error-actions {
  display: flex;
  justify-content: center;
  gap: var(--space-6);
  margin-top: var(--space-14);
  flex-wrap: wrap;
}

.error-actions button {
  min-width: 146px;
  height: 48px;
  padding: 0 var(--space-9);
  border-radius: var(--radius-xl);
  font-size: 0.95rem;
  font-weight: var(--font-weight-bold);
  cursor: pointer;
  transition: transform var(--duration-normal) ease, box-shadow var(--duration-normal) ease, background-color var(--duration-normal) ease;
}

.error-actions button:hover {
  transform: translateY(-1px);
}

.error-actions .primary {
  border: none;
  background: #2f8a57;
  color: var(--color-white);
  box-shadow: 0 12px 24px rgba(47, 138, 87, 0.24);
}

.error-actions .secondary {
  border: 1px solid rgba(47, 138, 87, 0.22);
  background: rgba(255, 255, 255, 0.88);
  color: #285b3f;
}

.error-glow {
  position: absolute;
  width: 280px;
  height: 280px;
  border-radius: var(--radius-round);
  filter: blur(20px);
  opacity: 0.56;
}

.error-glow-left {
  top: 10%;
  left: 8%;
  background: rgba(255, 208, 126, 0.48);
}

.error-glow-right {
  right: 10%;
  bottom: 12%;
  background: rgba(67, 160, 113, 0.32);
}

@media (max-width: 640px) {
  .error-card {
    padding: 34px var(--space-11);
    border-radius: var(--radius-5xl);
  }

  .error-actions {
    flex-direction: column;
  }

  .error-actions button {
    width: 100%;
  }
}
</style>
