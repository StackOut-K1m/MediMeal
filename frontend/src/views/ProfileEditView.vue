<template>
  <div class="edit-page">
    <!-- 배경 블롭 -->
    <div class="bg-blobs" aria-hidden="true">
      <span class="blob blob-1"></span>
      <span class="blob blob-2"></span>
    </div>

    <!-- 히어로 배너 -->
    <section class="edit-hero">
      <div class="hero-row">
        <h1 class="page-title">프로필 수정</h1>
        <div v-if="stepTotal" class="hero-dots">
          <button
            v-for="i in stepTotal"
            :key="i"
            type="button"
            :class="[
              'hero-dot',
              { active: i - 1 === stepIndex, done: i - 1 < stepIndex },
            ]"
            :aria-label="`${i}단계로 이동`"
            @click="formRef?.goStep(i - 1)"
          ></button>
        </div>
      </div>
    </section>

    <template v-if="editTarget">
      <ProfileEditForm
        ref="formRef"
        :initial="editTarget"
        :errorMsg="saveError"
        @save="handleSave"
        @cancel="goBack"
        @step-change="onStepChange"
      />
      <div v-if="saveError" class="status-msg error">{{ saveError }}</div>
    </template>
  </div>
</template>

<script setup>
import { ref, computed, inject, onMounted } from "vue";
import { useRouter } from "vue-router";
import ProfileEditForm from "../components/profile/ProfileEditForm.vue";
import { useProfile } from "../composables/useProfile.js";

const auth = inject("auth");
const router = useRouter();
const { profile, error, fetchProfile, saveProfile } = useProfile();

const saveError = ref("");

// 단계 상태 (ProfileEditForm에서 전달받아 히어로에 표시)
const formRef = ref(null);
const stepIndex = ref(0);
const stepTotal = ref(0);

function onStepChange({ index, total }) {
  stepIndex.value = index;
  stepTotal.value = total;
}

// 싱글턴 profile이 없으면 다시 불러옴
onMounted(() => {
  if (!profile.value) {
    const userId = auth.currentUser.value?.userId;
    if (userId) fetchProfile(userId);
  }
});

const editTarget = computed(() => {
  if (profile.value) return profile.value;
  const u = auth.currentUser.value;
  if (!u) return null;
  return { name: u.name, email: u.email, provider: u.provider };
});

async function handleSave(formData) {
  saveError.value = "";
  const userId = profile.value?.id;
  if (!userId) {
    saveError.value = "사용자 정보를 불러온 후 수정해 주세요.";
    return;
  }
  const ok = await saveProfile(userId, formData);
  if (ok) {
    if (formData.name) auth.updateName(formData.name);
    router.push("/profile");
  } else {
    saveError.value = error.value ?? "저장에 실패했습니다.";
  }
}

function goBack() {
  router.push("/profile");
}
</script>

<style scoped>
.edit-page {
  position: relative;
  width: min(100%, 680px);
  margin: 0 auto;
  padding: clamp(var(--space-12), 4vw, var(--space-24)) var(--space-10) var(--space-36);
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
  opacity: 0.4;
}
.blob-1 {
  width: 300px;
  height: 300px;
  top: -80px;
  right: -60px;
  background: radial-gradient(circle, #7fb069, transparent 70%);
  animation: drift 16s ease-in-out infinite;
}
.blob-2 {
  width: 260px;
  height: 260px;
  bottom: 60px;
  left: -90px;
  background: radial-gradient(circle, var(--color-warm), transparent 70%);
  animation: drift 20s ease-in-out infinite reverse;
}
@keyframes drift {
  0%,
  100% {
    transform: translate(0, 0) scale(1);
  }
  50% {
    transform: translate(18px, -22px) scale(1.08);
  }
}

/* 히어로 배너 (컴팩트 단일 행) */
.edit-hero {
  position: relative;
  z-index: 1;
  /* 아래 슬라이드 너비에 맞춰 좌우 인셋 (화살표 36px + gap 8px = 44px) */
  margin: 0 44px;
  padding: 0.7rem 1rem;
  border-radius: var(--radius-xl);
  background: linear-gradient(135deg, var(--color-primary) 0%, var(--color-primary-strong) 100%);
  box-shadow: 0 12px 28px rgb(47 125 81 / 24%);
  animation: fadeUp 0.5s ease both;
}

.hero-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  row-gap: var(--space-4);
  gap: var(--space-5);
}

.page-title {
  font-size: 1.15rem;
  font-weight: var(--font-weight-extrabold);
  color: var(--color-white);
  margin: 0;
  white-space: nowrap;
}

/* 단계 점 인디케이터 (우측 정렬) */
.hero-dots {
  display: flex;
  align-items: center;
  gap: 7px;
  margin-left: auto;
}

.hero-dot {
  width: 9px;
  height: 9px;
  padding: 0;
  border: 0;
  border-radius: var(--radius-pill);
  background: rgba(255, 255, 255, 0.4);
  cursor: pointer;
  transition: width var(--duration-moderate),
    background 0.2s;
}

.hero-dot.done {
  background: rgba(255, 255, 255, 0.7);
}

.hero-dot.active {
  width: 24px;
  background: var(--color-white);
}

.status-msg {
  text-align: center;
  padding: 1rem;
  font-size: 0.95rem;
  color: var(--color-text-secondary);
}
.status-msg.error {
  color: var(--color-danger);
  font-weight: var(--font-weight-semibold);
}

@keyframes fadeUp {
  from {
    opacity: 0;
    transform: translateY(20px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@media (prefers-reduced-motion: reduce) {
  .edit-hero {
    animation: none;
  }
  .blob {
    animation: none;
  }
}
</style>
