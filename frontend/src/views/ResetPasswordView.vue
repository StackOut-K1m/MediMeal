<template>
  <section class="auth-section">
    <div class="auth-layout">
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

      <div class="auth-right">
        <div class="auth-panel">
          <template v-if="!token">
            <p class="auth-eyebrow">비밀번호 재설정</p>
            <h1>유효하지 않은 링크</h1>
            <p class="completion-text">비밀번호 재설정 링크가 올바르지 않습니다.<br>비밀번호 찾기를 다시 시도해 주세요.</p>
            <router-link to="/forgot-password" class="primary-button full" style="display:flex;align-items:center;justify-content:center;">비밀번호 찾기</router-link>
          </template>

          <template v-else>
            <p class="auth-eyebrow">비밀번호 재설정</p>
            <h1>새 비밀번호 설정</h1>

            <form class="auth-form" novalidate @submit.prevent="submit">
              <label>
                새 비밀번호
                <input v-model="form.newPassword" type="password" placeholder="8자 이상 입력하세요" autocomplete="new-password" minlength="8" required>
              </label>
              <label>
                새 비밀번호 확인
                <input v-model="form.newPasswordConfirm" type="password" placeholder="비밀번호를 다시 입력하세요" autocomplete="new-password" minlength="8" required>
              </label>
              <button class="primary-button full" type="submit">비밀번호 변경</button>
            </form>

            <p v-if="message" :class="['auth-message', messageIsError ? 'error' : '']">{{ message }}</p>
          </template>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup>
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { resetPassword } from '../api/authApi'

const route = useRoute()
const router = useRouter()

const token = route.query.token || ''
const form = ref({ newPassword: '', newPasswordConfirm: '' })
const message = ref('')
const messageIsError = ref(false)

async function submit() {
  message.value = ''

  if (!form.value.newPassword || !form.value.newPasswordConfirm) {
    message.value = '비밀번호를 모두 입력해 주세요.'
    messageIsError.value = true
    return
  }

  if (form.value.newPassword.length < 8) {
    message.value = '비밀번호는 8자 이상 입력해 주세요.'
    messageIsError.value = true
    return
  }

  if (form.value.newPassword !== form.value.newPasswordConfirm) {
    message.value = '비밀번호가 서로 다릅니다.'
    messageIsError.value = true
    return
  }

  try {
    const result = await resetPassword(token, form.value.newPassword)
    if (result.success === 'true') {
      router.push('/login?passwordReset=success')
    } else {
      message.value = result.message
      messageIsError.value = true
    }
  } catch {
    message.value = '비밀번호 변경 요청을 처리하지 못했습니다. 잠시 후 다시 시도해 주세요.'
    messageIsError.value = true
  }
}
</script>
