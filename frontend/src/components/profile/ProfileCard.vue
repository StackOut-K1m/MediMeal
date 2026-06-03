<template>
  <div class="profile-card">
    <!-- 아바타 + 기본 정보 -->
    <div class="profile-top">
      <div class="profile-avatar">
        <img v-if="user.profileImageUrl" :src="user.profileImageUrl" :alt="user.name" class="avatar-img" />
        <div v-else class="avatar-placeholder" :style="avatarStyle">{{ displayName?.[0]?.toUpperCase() }}</div>
      </div>
      <div class="profile-info">
        <h2 class="profile-name">{{ displayName }}</h2>
        <p class="profile-email">{{ user.email }}</p>
        <span class="provider-badge" :style="badgeStyle">{{ providerLabel }}</span>
      </div>
    </div>

    <!-- 건강 통계 (값이 있는 항목만 표시) -->
    <ul v-if="hasStats" class="stats-list">
      <li v-if="user.birthDate">
        <span class="stat-label">생년월일</span>
        <span class="stat-value">{{ user.birthDate }}</span>
      </li>
      <li v-if="user.gender">
        <span class="stat-label">성별</span>
        <span class="stat-value">{{ genderLabel }}</span>
      </li>
      <li v-if="user.height">
        <span class="stat-label">키</span>
        <span class="stat-value">{{ user.height }} cm</span>
      </li>
      <li v-if="user.weight">
        <span class="stat-label">몸무게</span>
        <span class="stat-value">{{ user.weight }} kg</span>
      </li>
      <li v-if="user.activityLevel">
        <span class="stat-label">활동량</span>
        <span class="stat-value">{{ activityLabel }}</span>
      </li>
      <li v-if="user.healthGoal">
        <span class="stat-label">목표</span>
        <span class="stat-value">{{ goalLabel }}</span>
      </li>
      <li v-if="user.phone">
        <span class="stat-label">전화번호</span>
        <span class="stat-value">{{ user.phone }}</span>
      </li>
      <li v-if="user.allergy">
        <span class="stat-label">알레르기</span>
        <span class="stat-value">{{ user.allergy }}</span>
      </li>
    </ul>

    <!-- actions 슬롯 -->
    <div class="profile-actions">
      <slot name="actions" />
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  user: { type: Object, required: true }
})

const displayName = computed(() => props.user.nickname || props.user.name)

const providerLabel = computed(() => ({
  KAKAO: '카카오', NAVER: '네이버', GOOGLE: '구글', LOCAL: '사이트 계정'
})[props.user.provider] ?? '사이트 계정')

const providerTheme = {
  KAKAO:  { bg: '#fee500',                              text: '#3c1e1e' },
  NAVER:  { bg: '#03c75a',                              text: '#ffffff' },
  GOOGLE: { bg: '#4285f4',                              text: '#ffffff' },
  LOCAL:  { bg: 'linear-gradient(135deg,#2f7d51,#4caf7d)', text: '#ffffff' },
}

const theme = computed(() => providerTheme[props.user.provider] ?? providerTheme.LOCAL)

const avatarStyle = computed(() => ({
  background: theme.value.bg,
  color: theme.value.text,
}))

const badgeStyle = computed(() => ({
  background: theme.value.bg,
  color: theme.value.text,
}))

const genderLabel = computed(() => ({
  MALE: '남성', FEMALE: '여성', OTHER: '기타'
})[props.user.gender] ?? '')

const activityLabel = computed(() => ({
  LOW: '낮음', NORMAL: '보통', HIGH: '높음', VERY_HIGH: '매우 높음'
})[props.user.activityLevel] ?? '')

const goalLabel = computed(() => ({
  DIET: '체중 감량', MAINTAIN: '체중 유지', MUSCLE: '근육 증가'
})[props.user.healthGoal] ?? '')

const hasStats = computed(() =>
  props.user.birthDate || props.user.gender || props.user.height ||
  props.user.weight || props.user.activityLevel || props.user.healthGoal ||
  props.user.phone || props.user.allergy
)
</script>

<style scoped>
.profile-card {
  background: #fff;
  border-radius: 16px;
  box-shadow: 0 2px 12px rgba(47, 125, 81, 0.10);
  padding: 2rem;
  max-width: 480px;
  margin: 0 auto;
  display: flex;
  flex-direction: column;
  gap: 1.4rem;
}

.profile-top {
  display: flex;
  align-items: center;
  gap: 1.2rem;
}

.avatar-img {
  width: 72px;
  height: 72px;
  border-radius: 50%;
  object-fit: cover;
}

.avatar-placeholder {
  width: 72px;
  height: 72px;
  border-radius: 50%;
  font-size: 1.8rem;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.profile-info {
  display: flex;
  flex-direction: column;
  gap: 0.25rem;
}

.profile-name  { font-size: 1.3rem; font-weight: 700; color: #253033; margin: 0; }
.profile-email { font-size: 0.9rem; color: #6b7a7d; margin: 0; }

.provider-badge {
  display: inline-block;
  padding: 0.18rem 0.7rem;
  border-radius: 20px;
  font-size: 0.8rem;
  font-weight: 600;
  width: fit-content;
}

.stats-list {
  list-style: none;
  margin: 0;
  padding: 0;
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0.6rem 1rem;
  background: #f7faf5;
  border-radius: 10px;
  padding: 1rem;
}

.stats-list li {
  display: flex;
  flex-direction: column;
  gap: 0.15rem;
}

.stat-label { font-size: 0.78rem; color: #6b7a7d; }
.stat-value { font-size: 0.95rem; font-weight: 600; color: #253033; }

.profile-actions {
  display: flex;
  justify-content: center;
}
</style>
