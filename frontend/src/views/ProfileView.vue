<template>
  <div class="profile-page">
    <h1 class="page-title">내 정보</h1>

    <div v-if="loading" class="status-msg">불러오는 중...</div>
    <div v-else-if="error && !displayProfile" class="status-msg error">{{ error }}</div>

    <template v-else-if="displayProfile">
      <!-- 상단: 아바타 + 이름 + 뱃지 -->
      <div class="profile-header">
        <div class="avatar" :style="avatarStyle">
          <img v-if="displayProfile.profileImageUrl" :src="displayProfile.profileImageUrl" class="avatar-img" />
          <span v-else>{{ displayName?.[0]?.toUpperCase() }}</span>
        </div>
        <div class="header-info">
          <p class="user-name">{{ displayName }}</p>
          <p v-if="displayProfile.email" class="user-email">{{ displayProfile.email }}</p>
          <span class="provider-badge" :style="badgeStyle">{{ providerLabel }}</span>
        </div>
      </div>

      <!-- 정보 섹션들 -->
      <div class="info-sections">

        <section class="info-section">
          <h3 class="section-title">기본 정보</h3>
          <dl class="info-list">
            <div class="info-row">
              <dt>닉네임</dt>
              <dd>{{ displayProfile.nickname || '-' }}</dd>
            </div>
            <div class="info-row">
              <dt>전화번호</dt>
              <dd>{{ displayProfile.phone || '-' }}</dd>
            </div>
            <div class="info-row">
              <dt>인증 이메일</dt>
              <dd>{{ displayProfile.contactEmail || '-' }}</dd>
            </div>
          </dl>
        </section>

        <section class="info-section">
          <h3 class="section-title">건강 정보</h3>
          <dl class="info-list">
            <div class="info-row">
              <dt>생년월일</dt>
              <dd>{{ displayProfile.birthDate || '-' }}</dd>
            </div>
            <div class="info-row">
              <dt>성별</dt>
              <dd>{{ genderLabel || '-' }}</dd>
            </div>
            <div class="info-row">
              <dt>키</dt>
              <dd>{{ displayProfile.height ? displayProfile.height + ' cm' : '-' }}</dd>
            </div>
            <div class="info-row">
              <dt>몸무게</dt>
              <dd>{{ displayProfile.weight ? displayProfile.weight + ' kg' : '-' }}</dd>
            </div>
          </dl>
        </section>

        <section class="info-section">
          <h3 class="section-title">목표 설정</h3>
          <dl class="info-list">
            <div class="info-row">
              <dt>활동량</dt>
              <dd>{{ activityLabel || '-' }}</dd>
            </div>
            <div class="info-row">
              <dt>건강 목표</dt>
              <dd>{{ goalLabel || '-' }}</dd>
            </div>
            <div class="info-row">
              <dt>알레르기</dt>
              <dd>{{ displayProfile.allergy || '-' }}</dd>
            </div>
          </dl>
        </section>

      </div>

      <div class="action-area">
        <button class="btn-edit" @click="goToEdit">수정하기</button>
      </div>
    </template>
  </div>
</template>

<script setup>
import { computed, inject, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useProfile } from '../composables/useProfile.js'

const auth   = inject('auth')
const router = useRouter()
const { profile, loading, error, fetchProfile } = useProfile()

const displayProfile = computed(() => {
  if (profile.value) return profile.value
  const u = auth.currentUser.value
  if (!u) return null
  return { name: u.name, email: u.email, provider: u.provider, profileImageUrl: null }
})

onMounted(() => {
  const userId = auth.currentUser.value?.userId
  if (userId) fetchProfile(userId)
})

const displayName   = computed(() => displayProfile.value?.nickname || displayProfile.value?.name)
const providerLabel = computed(() => ({ KAKAO: '카카오', NAVER: '네이버', GOOGLE: '구글', LOCAL: '사이트 계정' })[displayProfile.value?.provider] ?? '사이트 계정')
const genderLabel   = computed(() => ({ MALE: '남성', FEMALE: '여성', OTHER: '기타' })[displayProfile.value?.gender] ?? '')
const activityLabel = computed(() => ({ LOW: '낮음', NORMAL: '보통', HIGH: '높음', VERY_HIGH: '매우 높음' })[displayProfile.value?.activityLevel] ?? '')
const goalLabel     = computed(() => ({ DIET: '체중 감량', MAINTAIN: '체중 유지', MUSCLE: '근육 증가' })[displayProfile.value?.healthGoal] ?? '')

const providerTheme = { KAKAO: { bg: '#fee500', text: '#3c1e1e' }, NAVER: { bg: '#03c75a', text: '#fff' }, GOOGLE: { bg: '#4285f4', text: '#fff' }, LOCAL: { bg: 'linear-gradient(135deg,#2f7d51,#4caf7d)', text: '#fff' } }
const theme       = computed(() => providerTheme[displayProfile.value?.provider] ?? providerTheme.LOCAL)
const avatarStyle = computed(() => ({ background: theme.value.bg, color: theme.value.text }))
const badgeStyle  = computed(() => ({ background: theme.value.bg, color: theme.value.text }))

function goToEdit() { router.push('/profile/edit') }
</script>

<style scoped>
.profile-page { max-width: 520px; margin: 3rem auto; padding: 0 1.2rem; }

.page-title { text-align: center; font-size: 1.6rem; font-weight: 700; color: #253033; margin-bottom: 2rem; }

.status-msg       { text-align: center; padding: 1rem; font-size: 0.95rem; color: #6b7a7d; }
.status-msg.error { color: #c0392b; }

/* 상단 헤더 */
.profile-header {
  display: flex;
  align-items: center;
  gap: 1.2rem;
  background: #fff;
  border-radius: 16px;
  padding: 1.5rem;
  box-shadow: 0 2px 12px rgba(47,125,81,.08);
  margin-bottom: 1.2rem;
}

.avatar {
  width: 68px; height: 68px;
  border-radius: 50%;
  display: flex; align-items: center; justify-content: center;
  font-size: 1.7rem; font-weight: 700; flex-shrink: 0;
}
.avatar-img { width: 68px; height: 68px; border-radius: 50%; object-fit: cover; }

.header-info { display: flex; flex-direction: column; gap: 0.25rem; }
.user-name   { font-size: 1.2rem; font-weight: 700; color: #253033; margin: 0; }
.user-email  { font-size: 0.88rem; color: #6b7a7d; margin: 0; }

.provider-badge {
  display: inline-block;
  padding: 0.15rem 0.65rem;
  border-radius: 20px;
  font-size: 0.78rem; font-weight: 600;
  width: fit-content;
}

/* 섹션 */
.info-sections { display: flex; flex-direction: column; gap: 1rem; }

.info-section {
  background: #fff;
  border-radius: 14px;
  padding: 1.2rem 1.4rem;
  box-shadow: 0 2px 8px rgba(47,125,81,.06);
}

.section-title {
  font-size: 0.82rem; font-weight: 700;
  color: #2f7d51; text-transform: uppercase;
  letter-spacing: 0.05em;
  margin: 0 0 0.9rem;
}

.info-list { margin: 0; padding: 0; display: flex; flex-direction: column; gap: 0.65rem; }

.info-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 0.93rem;
}

.info-row dt { color: #6b7a7d; font-weight: 500; }
.info-row dd { color: #253033; font-weight: 600; margin: 0; text-align: right; }

/* 수정 버튼 */
.action-area { margin-top: 1.5rem; display: flex; justify-content: center; }

.btn-edit {
  padding: 0.7rem 2.5rem;
  border: none; border-radius: 10px;
  background: #2f7d51; color: #fff;
  font-size: 1rem; font-weight: 600; cursor: pointer;
}
.btn-edit:hover { background: #256641; }
</style>
