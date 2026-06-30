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
          <template v-if="emailSent">
            <p class="auth-eyebrow">비밀번호 찾기</p>
            <h1>메일함을 확인해 주세요</h1>
            <p class="completion-text">
              입력하신 이메일 주소로 비밀번호 재설정 링크를 발송했습니다.<br>
              메일의 <strong>비밀번호 재설정하기</strong> 버튼을 클릭해 주세요.<br>
              <span style="color:var(--color-placeholder-legacy);font-size:var(--font-size-sm);">링크는 30분간 유효합니다.</span>
            </p>
            <router-link to="/login" class="secondary-button full" style="display:flex;align-items:center;justify-content:center;">로그인 화면으로</router-link>
          </template>

          <template v-else>
            <p class="auth-eyebrow">비밀번호 찾기</p>
            <h1>비밀번호 재설정</h1>
            <p class="completion-text">가입 시 등록한 이름과 이메일을 입력하면<br>비밀번호 재설정 링크를 보내드립니다.</p>

            <form class="auth-form" novalidate @submit.prevent="submit">
              <label>
                이름
                <input v-model="form.name" type="text" placeholder="가입 시 등록한 이름" autocomplete="name" required>
              </label>
              <label>
                이메일
                <input v-model="form.email" type="email" placeholder="example@email.com" autocomplete="email" required>
              </label>
              <button class="primary-button full" type="submit">재설정 링크 받기</button>
            </form>

            <p v-if="errorMessage" class="auth-message error">{{ errorMessage }}</p>

            <div style="margin-top:20px;text-align:center;">
              <router-link to="/login" style="font-size:var(--font-size-sm);color:var(--color-text-legacy);font-weight:var(--font-weight-semibold);">로그인으로 돌아가기</router-link>
            </div>
          </template>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup>
import { ref } from 'vue'
import { requestPasswordReset } from '../api/authApi'

const form = ref({ name: '', email: '' })
const emailSent = ref(false)
const errorMessage = ref('')

async function submit() {
  errorMessage.value = ''

  if (!form.value.name || !form.value.email) {
    errorMessage.value = '이름과 이메일을 모두 입력해 주세요.'
    return
  }

  if (!form.value.email.includes('@')) {
    errorMessage.value = '올바른 이메일 주소를 입력해 주세요.'
    return
  }

  try {
    await requestPasswordReset(form.value.name, form.value.email)
    emailSent.value = true
  } catch {
    errorMessage.value = '재설정 요청을 처리하지 못했습니다. 잠시 후 다시 시도해 주세요.'
  }
}
</script>
