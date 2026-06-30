<template>
  <div class="profile" :style="{ '--accent': accentColor }">
    <!-- 배경 블롭 -->
    <div class="bg-blobs" aria-hidden="true">
      <span class="blob blob-1"></span>
      <span class="blob blob-2"></span>
    </div>

    <div v-if="error && !displayProfile" class="status-msg error">{{ error }}</div>

    <template v-else-if="displayProfile">
      <!-- 히어로 배너 -->
      <section class="profile-hero">
        <div class="hero-left">
          <div class="avatar-wrap">
            <div class="avatar">
              <img v-if="displayProfile.profileImageUrl" :src="displayProfile.profileImageUrl" class="avatar-img" alt="프로필 이미지" />
              <span v-else>{{ displayName?.[0]?.toUpperCase() }}</span>
            </div>
            <input
              ref="imageInput"
              class="image-input"
              type="file"
              accept="image/jpeg,image/png"
              @change="handleImageChange"
            />
            <button
              type="button"
              class="avatar-upload"
              aria-label="프로필 이미지 변경"
              :disabled="imageUploading"
              @click="imageInput?.click()"
            >
              <AppIcon name="camera" :size="14" />
            </button>
          </div>
          <div class="hero-info">
            <span class="provider-badge">
              <span class="pb-dot" :style="{ background: accentColor }"></span>
              {{ providerLabel }}
            </span>
            <p class="user-name">{{ displayName }}</p>
            <p v-if="displayProfile.email" class="user-email">{{ displayProfile.email }}</p>
            <p v-if="imageMessage" :class="['image-message', { error: imageError }]">{{ imageMessage }}</p>
          </div>
        </div>
        <div class="hero-edit-group">
          <button v-if="displayProfile.profileImageUrl" class="hero-edit" :disabled="imageUploading" @click="resetImage">
            <span>↺</span> 기본 이미지로
          </button>
          <button class="hero-edit" @click="goToAccount">
            <span>🔒</span> 계정 수정하기
          </button>
          <button class="hero-edit" @click="goToEdit">
            <span>✎</span> 프로필 수정하기
          </button>
        </div>
      </section>

      <!-- 빠른 지표 칩 -->
      <section class="quick-stats reveal">
        <div class="qstat">
          <span class="qs-icon"><AppIcon name="calendar" :size="18" /></span>
          <div>
            <small>생년월일</small>
            <strong>{{ displayProfile.birthDate || '-' }}</strong>
          </div>
        </div>
        <div class="qstat">
          <span class="qs-icon"><AppIcon name="ruler" :size="18" /></span>
          <div>
            <small>키</small>
            <strong>{{ displayProfile.height ? displayProfile.height + ' cm' : '-' }}</strong>
          </div>
        </div>
        <div class="qstat">
          <span class="qs-icon"><AppIcon name="scale" :size="18" /></span>
          <div>
            <small>몸무게</small>
            <strong>{{ displayProfile.weight ? displayProfile.weight + ' kg' : '-' }}</strong>
          </div>
        </div>
        <div class="qstat">
          <span class="qs-icon"><AppIcon name="target" :size="18" /></span>
          <div>
            <small>건강 목표</small>
            <strong>{{ goalLabel || '-' }}</strong>
          </div>
        </div>
      </section>

      <!-- 정보 카드 그리드 -->
      <div class="info-grid">
        <section class="info-card reveal" style="--d: 0ms">
          <header class="card-head">
            <span class="ch-icon" style="background: var(--color-primary-tint); color: var(--color-primary)"><AppIcon name="user" :size="18" /></span>
            <h3>기본 정보</h3>
          </header>
          <dl class="info-list">
            <div class="info-row"><dt>닉네임</dt><dd>{{ displayProfile.nickname || '-' }}</dd></div>
            <div class="info-row"><dt>전화번호</dt><dd>{{ displayProfile.phone || '-' }}</dd></div>
            <div class="info-row"><dt>인증 이메일</dt><dd>{{ displayProfile.contactEmail || '-' }}</dd></div>
          </dl>
        </section>

        <section class="info-card reveal" style="--d: 90ms">
          <header class="card-head">
            <span class="ch-icon" style="background: var(--color-feature-green-tint-strong); color: var(--color-feature-green)"><AppIcon name="heart-pulse" :size="18" /></span>
            <h3>건강 정보</h3>
          </header>
          <dl class="info-list">
            <div class="info-row"><dt>생년월일</dt><dd>{{ displayProfile.birthDate || '-' }}</dd></div>
            <div class="info-row"><dt>성별</dt><dd>{{ genderLabel || '-' }}</dd></div>
            <div class="info-row"><dt>키</dt><dd>{{ displayProfile.height ? displayProfile.height + ' cm' : '-' }}</dd></div>
            <div class="info-row"><dt>몸무게</dt><dd>{{ displayProfile.weight ? displayProfile.weight + ' kg' : '-' }}</dd></div>
            <div class="info-row"><dt>목표 몸무게</dt><dd>{{ displayProfile.targetWeight ? displayProfile.targetWeight + ' kg' : '-' }}</dd></div>
          </dl>
        </section>

        <section class="info-card reveal" style="--d: 180ms">
          <header class="card-head">
            <span class="ch-icon" style="background: var(--color-feature-amber-tint-strong); color: var(--color-feature-amber)"><AppIcon name="target" :size="18" /></span>
            <h3>목표 설정</h3>
          </header>
          <dl class="info-list">
            <div class="info-row"><dt>활동량</dt><dd>{{ activityLabel || '-' }}</dd></div>
            <div class="info-row"><dt>건강 목표</dt><dd>{{ goalLabel || '-' }}</dd></div>
            <div class="info-row"><dt>목표 몸무게</dt><dd>{{ displayProfile.targetWeight ? displayProfile.targetWeight + ' kg' : '-' }}</dd></div>
            <div class="info-row"><dt>알레르기</dt><dd>{{ displayProfile.allergy || '-' }}</dd></div>
          </dl>
        </section>
      </div>

      <!-- 하루 영양 목표 (강조 카드) -->
      <section v-if="goal" class="goal-card reveal">
        <header class="card-head between">
          <div class="ch-row">
            <span class="ch-icon" style="background: var(--color-primary-tint); color: var(--color-primary)"><AppIcon name="utensils" :size="18" /></span>
            <h3>하루 영양 목표</h3>
          </div>
          <span class="goal-tag">{{ goal.custom ? '직접 설정' : '자동 계산' }}</span>
        </header>
        <div class="goal-body">
          <div class="cal-block">
            <strong class="cal-num">{{ animatedCalories.toLocaleString('ko-KR') }}</strong>
            <span class="cal-unit">kcal / 일</span>
          </div>

          <div class="macro-block">
            <div class="macro-bar">
              <span v-for="m in macroBars" :key="m.key" :style="{ width: m.width + '%', background: m.color }"></span>
            </div>
            <ul class="macro-legend">
              <li v-for="m in macroBars" :key="m.key">
                <span class="dot" :style="{ background: m.color }"></span>
                {{ m.label }} <em>{{ m.grams }}g</em>
              </li>
            </ul>
          </div>
        </div>

        <div class="goal-extra">
          <div class="ge-item"><dt>나트륨</dt><dd>{{ round(goal.sodium) }} mg</dd></div>
        </div>

        <p v-if="!goal.custom" class="goal-hint">키·몸무게·활동량을 입력하면 더 정확하게 계산돼요. 목표는 식단 화면에서 직접 수정할 수 있습니다.</p>
      </section>
    </template>
    <ProfileImageCropModal
      v-if="cropFile"
      :file="cropFile"
      @save="uploadCroppedImage"
      @cancel="cropFile = null"
    />
  </div>
</template>

<script setup>
import { computed, inject, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import AppIcon from '../components/common/AppIcon.vue'
import ProfileImageCropModal from '../components/profile/ProfileImageCropModal.vue'
import { useProfile } from '../composables/useProfile.js'
import { getNutritionGoal } from '../api/nutritionApi.js'
import { resetProfileImage, uploadProfileImage } from '../api/userApi.js'

const auth   = inject('auth')
const router = useRouter()
const { profile, error, fetchProfile } = useProfile()

const goal = ref(null)
const imageInput = ref(null)
const imageUploading = ref(false)
const imageMessage = ref('')
const imageError = ref(false)
const cropFile = ref(null)

function round(value) {
  return Math.round(Number(value) || 0)
}

const displayProfile = computed(() => {
  if (profile.value) return profile.value
  const u = auth.currentUser.value
  if (!u) return null
  return { name: u.name, email: u.email, provider: u.provider, profileImageUrl: u.profileImageUrl || null }
})

onMounted(async () => {
  requestAnimationFrame(() => setupReveal())
  const userId = auth.currentUser.value?.userId
  if (!userId) return
  await fetchProfile(userId)
  if (profile.value) {
    auth.setCurrentUser({ ...auth.currentUser.value, profileImageUrl: profile.value.profileImageUrl || null })
  }
  try {
    const { data } = await getNutritionGoal(userId)
    goal.value = data
  } catch {
    goal.value = null
  }
})

const displayName   = computed(() => displayProfile.value?.nickname || displayProfile.value?.name)
const providerLabel = computed(() => ({ KAKAO: '카카오', NAVER: '네이버', GOOGLE: '구글', LOCAL: '사이트 계정' })[displayProfile.value?.provider] ?? '사이트 계정')
const genderLabel   = computed(() => ({ MALE: '남성', FEMALE: '여성', OTHER: '기타' })[displayProfile.value?.gender] ?? '')
const activityLabel = computed(() => ({ LOW: '낮음', NORMAL: '보통', HIGH: '높음', VERY_HIGH: '매우 높음' })[displayProfile.value?.activityLevel] ?? '')
const goalLabel     = computed(() => ({ DIET: '체중 감량', MAINTAIN: '체중 유지', MUSCLE: '근육 증가' })[displayProfile.value?.healthGoal] ?? '')

// provider별 포인트 색(채도 낮춘 은은한 톤). 기본 틀(초록 히어로·흰 카드)은 고정, 포인트만 이 색으로.
const accentByProvider = {
  KAKAO: 'var(--color-provider-kakao)',
  NAVER: 'var(--color-provider-naver)',
  GOOGLE: 'var(--color-provider-google)',
  LOCAL: 'var(--color-primary)',
}
const accentColor = computed(() => accentByProvider[displayProfile.value?.provider] ?? accentByProvider.LOCAL)

function goToEdit() { router.push('/profile/edit') }
function goToAccount() { router.push('/profile/account') }

async function handleImageChange(event) {
  const file = event.target.files?.[0]
  event.target.value = ''
  if (!file) return

  imageMessage.value = ''
  imageError.value = false
  if (!['image/jpeg', 'image/png'].includes(file.type)) {
    imageError.value = true
    imageMessage.value = 'JPG 또는 PNG 이미지만 선택해 주세요.'
    return
  }
  if (file.size > 5 * 1024 * 1024) {
    imageError.value = true
    imageMessage.value = '프로필 이미지는 5MB 이하만 업로드할 수 있습니다.'
    return
  }

  cropFile.value = file
}

async function uploadCroppedImage(file) {
  const userId = auth.currentUser.value?.userId
  if (!userId || !file) return
  cropFile.value = null
  imageUploading.value = true
  imageMessage.value = '이미지를 업로드하고 있습니다.'
  try {
    const { data } = await uploadProfileImage(userId, file)
    profile.value = data
    auth.setCurrentUser({ ...auth.currentUser.value, profileImageUrl: data.profileImageUrl })
    imageMessage.value = '프로필 이미지를 변경했습니다.'
  } catch (uploadError) {
    imageError.value = true
    imageMessage.value = uploadError.response?.data?.message || '프로필 이미지 업로드에 실패했습니다.'
  } finally {
    imageUploading.value = false
  }
}

async function resetImage() {
  const userId = auth.currentUser.value?.userId
  if (!userId || imageUploading.value || !window.confirm('업로드한 프로필 이미지를 기본 이미지로 변경할까요?')) return
  imageUploading.value = true
  imageError.value = false
  imageMessage.value = ''
  try {
    const { data } = await resetProfileImage(userId)
    profile.value = data
    auth.setCurrentUser({ ...auth.currentUser.value, profileImageUrl: null })
    imageMessage.value = '기본 이미지로 변경했습니다.'
  } catch (resetError) {
    imageError.value = true
    imageMessage.value = resetError.response?.data?.message || '기본 이미지로 변경하지 못했습니다.'
  } finally {
    imageUploading.value = false
  }
}

/* ── 탄·단·지 스택 바 ── */
const macroBars = computed(() => {
  if (!goal.value) return []
  const carb = round(goal.value.carbohydrate)
  const protein = round(goal.value.protein)
  const fat = round(goal.value.fat)
  const carbCal = carb * 4
  const proCal = protein * 4
  const fatCal = fat * 9
  const total = carbCal + proCal + fatCal || 1
  return [
    { key: 'carb', label: '탄수화물', grams: carb, color: 'var(--color-visual-green)', width: (carbCal / total) * 100 },
    { key: 'protein', label: '단백질', grams: protein, color: 'var(--color-visual-coral)', width: (proCal / total) * 100 },
    { key: 'fat', label: '지방', grams: fat, color: 'var(--color-warm)', width: (fatCal / total) * 100 },
  ]
})

/* ── 칼로리 카운트업 ── */
const animatedCalories = ref(0)
function animateCalories(target) {
  const duration = 1200
  const start = performance.now()
  function frame(now) {
    const p = Math.min((now - start) / duration, 1)
    const eased = 1 - Math.pow(1 - p, 3)
    animatedCalories.value = Math.round(target * eased)
    if (p < 1) requestAnimationFrame(frame)
  }
  requestAnimationFrame(frame)
}

watch(goal, (g) => {
  if (g) {
    animateCalories(round(g.calories))
    // goal은 비동기로 도착해 카드가 뒤늦게 DOM에 추가되므로, 이때 reveal 관찰을 다시 걸어준다.
    // (안 그러면 카드가 opacity:0인 채 남아 새로고침해야 보이는 문제가 생긴다)
    requestAnimationFrame(() => setupReveal())
  }
})

/* ── 스크롤 진입 페이드인 ── */
let observer = null
watch(displayProfile, (val) => {
  if (val) requestAnimationFrame(() => setupReveal())
})

function setupReveal() {
  const els = document.querySelectorAll('.reveal:not(.is-visible)')
  if (!('IntersectionObserver' in window)) {
    els.forEach((el) => el.classList.add('is-visible'))
    return
  }
  if (!observer) {
    observer = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (entry.isIntersecting) {
            entry.target.classList.add('is-visible')
            observer.unobserve(entry.target)
          }
        })
      },
      { threshold: 0.12 },
    )
  }
  els.forEach((el) => observer.observe(el))
}

onBeforeUnmount(() => {
  if (observer) observer.disconnect()
})
</script>

<style scoped>
.profile {
  position: relative;
  width: min(100%, 860px);
  margin: 0 auto;
  padding: clamp(var(--space-12), 4vw, var(--space-24)) var(--space-10) var(--space-36);
  /* 배경 블롭이 컬럼 밖으로 자연스럽게 번진 뒤 잘리도록(좌우 경계선 제거). 가로 스크롤은 막힘 */
  overflow: clip;
  overflow-clip-margin: 200px;
}

.status-msg       { text-align: center; padding: 2rem; font-size: 0.95rem; color: var(--color-text-secondary); }
.status-msg.error { color: var(--color-danger); }

/* 배경 블롭 */
.bg-blobs { position: absolute; inset: 0; z-index: 0; pointer-events: none; }
.blob { position: absolute; border-radius: var(--radius-round); filter: blur(60px); opacity: 0.4; }
.blob-1 {
  width: 320px; height: 320px; top: -80px; right: -60px;
  background: radial-gradient(circle, #7fb069, transparent 70%);
  animation: drift 16s ease-in-out infinite;
}
.blob-2 {
  width: 280px; height: 280px; bottom: 60px; left: -100px;
  background: radial-gradient(circle, var(--color-warm), transparent 70%);
  animation: drift 20s ease-in-out infinite reverse;
}
@keyframes drift {
  0%, 100% { transform: translate(0, 0) scale(1); }
  50% { transform: translate(20px, -24px) scale(1.08); }
}

/* 히어로 배너 */
.profile-hero {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-8);
  padding: clamp(var(--space-8), 3vw, 23px);
  border-radius: var(--radius-3xl);
  background: linear-gradient(135deg, var(--color-primary) 0%, var(--color-primary-strong) 100%);
  box-shadow: 0 18px 40px rgb(47 125 81 / 26%);
  flex-wrap: wrap;
}

.hero-left { display: flex; align-items: center; gap: var(--space-7); }

.avatar-wrap {
  position: relative;
  flex-shrink: 0;
}

.avatar {
  width: 58px; height: 58px;
  border-radius: var(--radius-round);
  display: grid; place-items: center;
  font-size: 1.5rem; font-weight: var(--font-weight-extrabold);
  flex-shrink: 0;
  background: var(--color-white);
  color: var(--color-primary);
  border: 2px solid rgba(255, 255, 255, 0.55);
  /* provider 포인트 색 링 (은은하게) */
  box-shadow: 0 0 0 3px var(--accent, var(--color-primary)), 0 6px 16px rgb(0 0 0 / 18%);
  overflow: hidden;
}
.avatar-img { width: 100%; height: 100%; border-radius: var(--radius-round); object-fit: cover; }

.image-input { display: none; }

.avatar-upload {
  position: absolute;
  right: -5px;
  bottom: -5px;
  display: grid;
  place-items: center;
  width: 27px;
  height: 27px;
  padding: 0;
  border: 2px solid var(--color-white);
  border-radius: var(--radius-round);
  background: #263f33;
  color: var(--color-white);
  cursor: pointer;
  box-shadow: 0 4px 10px rgb(0 0 0 / 22%);
}

.avatar-upload:hover { background: #172a20; }
.avatar-upload:disabled { opacity: 0.6; cursor: wait; }

.image-message {
  margin: 1px 0 0;
  color: rgba(255, 255, 255, 0.88);
  font-size: 0.72rem;
}

.image-message.error { color: #ffe1dc; }

.hero-info { display: flex; flex-direction: column; gap: var(--space-2); }
/* 이름 칩이 글자 길이에 맞게 (전역 .user-name 칩 스타일이 full-width로 늘어나는 것 방지) */
.user-name { font-size: 1.3rem; font-weight: var(--font-weight-extrabold); color: var(--color-text); margin: 0; width: fit-content; max-width: 100%; }
.user-email { font-size: 0.9rem; color: rgba(255, 255, 255, 0.82); margin: 0; }

.provider-badge {
  display: inline-flex;
  align-items: center;
  gap: var(--space-3);
  padding: 0.18rem 0.7rem;
  border-radius: var(--radius-pill);
  font-size: 0.74rem; font-weight: var(--font-weight-bold);
  width: fit-content;
  color: var(--color-white);
  background: rgba(255, 255, 255, 0.18);
  border: 1px solid rgba(255, 255, 255, 0.32);
}

.pb-dot {
  width: 8px;
  height: 8px;
  border-radius: var(--radius-round);
  flex-shrink: 0;
}

.hero-edit {
  display: inline-flex;
  align-items: center;
  gap: var(--space-3);
  padding: 0.6rem 1.2rem;
  border: 1px solid rgba(255, 255, 255, 0.45);
  border-radius: var(--radius-md);
  background: rgba(255, 255, 255, 0.14);
  color: var(--color-white);
  font-size: 0.9rem; font-weight: var(--font-weight-bold);
  cursor: pointer;
  transition: background var(--duration-normal) ease, transform var(--duration-normal) ease;
}
.hero-edit:hover { background: rgba(255, 255, 255, 0.26); transform: translateY(-1px); }
.hero-edit-group { display: flex; gap: var(--space-4); flex-wrap: wrap; }

/* 빠른 지표 */
.quick-stats {
  position: relative;
  z-index: 1;
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: var(--space-6);
  margin-top: var(--space-8);
}

.qstat {
  display: flex;
  align-items: center;
  gap: var(--space-5);
  padding: var(--space-7);
  border: 1px solid var(--color-border-card);
  border-radius: var(--radius-xl);
  background: var(--color-white);
  transition: transform var(--duration-moderate) ease, box-shadow var(--duration-moderate) ease;
}
.qstat:hover { transform: translateY(-4px); box-shadow: 0 14px 30px rgb(37 48 51 / 10%); }

.qs-icon {
  display: grid; place-items: center;
  width: 38px; height: 38px;
  border-radius: var(--radius-11);
  /* provider 포인트 색으로 은은하게 틴트 (기본 틀은 흰 카드 유지) */
  background: color-mix(in srgb, var(--accent, var(--color-primary)) 12%, var(--color-white));
  color: var(--accent, var(--color-primary));
  font-size: var(--font-size-lg);
  flex-shrink: 0;
}
.qstat small { display: block; font-size: var(--font-size-2xs); color: var(--color-text-dim); }
.qstat strong { font-size: var(--font-size-md); color: var(--color-text-heading); font-weight: var(--font-weight-bold); }

/* 정보 카드 그리드 */
.info-grid {
  position: relative;
  z-index: 1;
  display: grid;
  /* 기본 정보 : 건강 정보 : 목표 설정 = 4 : 3 : 3 */
  grid-template-columns: 4fr 3fr 3fr;
  gap: var(--space-8);
  margin-top: var(--space-8);
}

.info-card,
.goal-card {
  border: 1px solid var(--color-border-card);
  border-radius: var(--radius-2xl);
  background: var(--color-white);
  padding: var(--space-10);
  transition: transform var(--duration-slow) ease, box-shadow var(--duration-slow) ease, border-color var(--duration-slow) ease;
  transition-delay: var(--d, 0ms);
}
.info-card:hover {
  transform: translateY(-6px);
  border-color: var(--color-border-form);
  box-shadow: 0 18px 40px rgb(37 48 51 / 10%);
}

.card-head { display: flex; align-items: center; gap: var(--space-5); margin-bottom: var(--space-8); }
.card-head.between { justify-content: space-between; }
.ch-row { display: flex; align-items: center; gap: var(--space-5); }

.ch-icon {
  display: grid; place-items: center;
  width: 38px; height: 38px;
  border-radius: var(--radius-11);
  font-size: var(--font-size-lg);
}
.card-head h3 { margin: 0; font-size: var(--font-size-base-sm); font-weight: var(--font-weight-extrabold); color: var(--color-text-heading); }

.info-list { margin: 0; padding: 0; display: flex; flex-direction: column; gap: 11px; }
.info-row { display: flex; justify-content: space-between; align-items: center; font-size: 13.5px; }
.info-row dt { color: var(--color-text-secondary); font-weight: var(--font-weight-medium); }
.info-row dd { color: var(--color-text); font-weight: var(--font-weight-bold); margin: 0; text-align: right; }

/* 영양 목표 카드 */
.goal-card {
  position: relative;
  z-index: 1;
  margin-top: var(--space-8);
  overflow: hidden;
}

/* 호버 시 떠오르는 효과 (정보 카드와 동일 톤) */
.goal-card:hover {
  transform: translateY(-6px);
  border-color: var(--color-border-form);
  box-shadow: 0 18px 40px rgb(37 48 51 / 10%);
}

/* 호버 시 뒤에서 은은하게 움직이는 그라데이션 */
.goal-card::before {
  content: '';
  position: absolute;
  inset: -40%;
  z-index: 0;
  background:
    radial-gradient(circle at 72% 70%, rgba(242, 204, 143, 0.09), transparent 55%);
  opacity: 0;
  transition: opacity 0.45s ease;
  pointer-events: none;
}
.goal-card:hover::before {
  opacity: 1;
  animation: goalDrift 6s ease-in-out infinite;
}

/* 내용은 그라데이션 위에 오도록 */
.goal-card > * {
  position: relative;
  z-index: 1;
}

@keyframes goalDrift {
  0%, 100% { transform: translate(0, 0) scale(1); }
  50%      { transform: translate(6%, -6%) scale(1.12); }
}

.goal-tag {
  padding: 0.18rem 0.6rem;
  border-radius: var(--radius-pill);
  background: var(--color-surface-green);
  color: var(--color-primary);
  font-size: 0.72rem; font-weight: var(--font-weight-extrabold);
}

.goal-body {
  display: flex;
  align-items: center;
  gap: clamp(var(--space-8), 4vw, var(--space-20));
  flex-wrap: wrap;
}

.cal-block { display: flex; flex-direction: column; }
.cal-num { font-size: clamp(32px, 5vw, 46px); font-weight: var(--font-weight-extrabold); color: var(--color-primary); line-height: 1; }
.cal-unit { font-size: var(--font-size-sm); color: var(--color-text-dim); font-weight: var(--font-weight-semibold); margin-top: var(--space-2); }

.macro-block { flex: 1; min-width: 240px; }

.macro-bar {
  display: flex;
  height: 14px;
  border-radius: var(--radius-pill);
  overflow: hidden;
  background: #eef2ee;
}
.macro-bar span {
  height: 100%;
  transition: width 0.8s ease;
}

.macro-legend {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-7);
  margin: var(--space-6) 0 0;
  padding: 0;
  list-style: none;
}
.macro-legend li { display: flex; align-items: center; gap: var(--space-3); font-size: var(--font-size-sm); color: #5b6b70; }
.macro-legend em { font-style: normal; font-weight: var(--font-weight-extrabold); color: var(--color-text-heading); }
.macro-legend .dot { width: 10px; height: 10px; border-radius: var(--radius-round); }

.goal-extra {
  display: flex;
  gap: var(--space-12);
  margin-top: var(--space-9);
  padding-top: var(--space-8);
  border-top: 1px solid #edf2ea;
}
.ge-item { display: flex; align-items: baseline; gap: var(--space-4); }
.ge-item dt { color: var(--color-text-secondary); font-size: var(--font-size-sm); font-weight: var(--font-weight-semibold); }
.ge-item dd { margin: 0; color: var(--color-text-heading); font-weight: var(--font-weight-extrabold); font-size: var(--font-size-md); }

.goal-hint { margin: var(--space-7) 0 0; color: var(--color-text-soft); font-size: 12.5px; line-height: 1.5; }

/* 스크롤 진입 애니메이션 */
.reveal { opacity: 0; transform: translateY(24px); transition: opacity 0.55s ease, transform 0.55s ease; }
.reveal.is-visible { opacity: 1; transform: translateY(0); }

@media (prefers-reduced-motion: reduce) {
  .reveal { opacity: 1; transform: none; transition: none; }
  .blob { animation: none; }
  .goal-card:hover::before { animation: none; }
}

/* 반응형 */
/* 사이드바(202px)가 폭을 먹는 구간에서 카드가 눌리지 않도록 미리 단을 줄인다. */
@media (max-width: 1024px) {
  .info-grid { grid-template-columns: repeat(2, 1fr); }
}

@media (max-width: 960px) {
  .quick-stats { grid-template-columns: repeat(2, 1fr); }
}

@media (max-width: 760px) {
  .quick-stats { grid-template-columns: repeat(2, 1fr); }
  .info-grid { grid-template-columns: 1fr; }
}

@media (max-width: 460px) {
  .quick-stats { grid-template-columns: 1fr; }
  .profile-hero { flex-direction: column; align-items: flex-start; }
}
</style>
