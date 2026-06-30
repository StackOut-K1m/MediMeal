<template>
  <div class="account-page">
    <section class="edit-hero">
      <div class="hero-row">
        <h1 class="page-title">계정 수정</h1>
        <RouterLink to="/profile" class="hero-back">‹ 내 정보</RouterLink>
      </div>
    </section>

    <!-- 1) 비밀번호 게이트 (사이트 계정만) -->
    <section v-if="locked" class="gate-card">
      <h2>🔒 비밀번호 확인</h2>
      <p>계정 정보를 수정하려면 현재 비밀번호를 입력해 주세요.</p>
      <form class="gate-form" @submit.prevent="unlock">
        <input
          v-model="gatePassword"
          type="password"
          autocomplete="current-password"
          placeholder="현재 비밀번호"
          required
        />
        <p v-if="gateError" class="feedback error">{{ gateError }}</p>
        <button type="submit" class="primary-btn" :disabled="gateChecking">
          {{ gateChecking ? "확인 중..." : "확인" }}
        </button>
      </form>
    </section>

    <!-- 2) 잠금 해제 후 본문 -->
    <template v-else>
      <!-- 기본 정보 -->
      <section class="card">
        <h2>👤 기본 정보</h2>
        <div class="field"><label>이름</label>
          <input v-model="basic.name" type="text" maxlength="50" placeholder="이름" />
        </div>
        <div class="field"><label>닉네임</label>
          <input v-model="basic.nickname" type="text" maxlength="50" placeholder="닉네임 (선택)" />
        </div>
        <div class="field"><label>전화번호</label>
          <input v-model="basic.phone" type="tel" maxlength="20" placeholder="010-0000-0000 (선택)" />
        </div>
        <div class="field"><label>인증 이메일</label>
          <input v-model="basic.contactEmail" type="email" maxlength="255" placeholder="비밀번호 찾기·알림 수신용 이메일" />
        </div>
        <p v-if="basicError" class="feedback error">{{ basicError }}</p>
        <p v-else-if="basicMessage" class="feedback success">{{ basicMessage }}</p>
        <button type="button" class="primary-btn" :disabled="basicSaving" @click="saveBasic">
          {{ basicSaving ? "저장 중..." : "기본 정보 저장" }}
        </button>
      </section>

      <section class="card">
        <h2>🔗 소셜 계정 연결</h2>
        <p class="note">현재 계정에 소셜 로그인을 추가하면 다음부터 해당 계정으로도 로그인할 수 있어요.</p>
        <div class="social-links">
          <button v-for="item in socialProviders" :key="item.value" type="button" class="social-link-btn"
            :disabled="linkedProviders.includes(item.value)" @click="startSocialLink(item.value.toLowerCase())">
            {{ linkedProviders.includes(item.value) ? `${item.label} 연결됨` : `${item.label} 연결` }}
          </button>
        </div>
        <p v-if="socialLinkMessage" class="feedback success">{{ socialLinkMessage }}</p>
      </section>

      <!-- 비밀번호 수정 -->
      <section class="card">
        <h2>🔑 비밀번호 수정</h2>
        <template v-if="isLocalAccount">
          <div class="field"><label>현재 비밀번호</label>
            <input v-model="pwForm.currentPassword" type="password" autocomplete="current-password" placeholder="현재 비밀번호" />
          </div>
          <div class="field"><label>새 비밀번호</label>
            <input v-model="pwForm.newPassword" type="password" autocomplete="new-password" minlength="8" placeholder="8자 이상" />
          </div>
          <div class="field"><label>새 비밀번호 확인</label>
            <input v-model="pwForm.newPasswordConfirm" type="password" autocomplete="new-password" minlength="8" placeholder="새 비밀번호 다시 입력" />
          </div>
          <p v-if="passwordError" class="feedback error">{{ passwordError }}</p>
          <p v-else-if="passwordMessage" class="feedback success">{{ passwordMessage }}</p>
          <button type="button" class="primary-btn" :disabled="passwordSubmitting" @click="changePasswordSubmit">
            {{ passwordSubmitting ? "변경 중..." : "비밀번호 변경" }}
          </button>
        </template>
        <p v-else class="note">소셜 로그인 계정은 각 소셜 서비스에서 비밀번호를 관리합니다.</p>
      </section>

      <!-- 회원 탈퇴 -->
      <section class="card danger-zone">
        <h2>회원 탈퇴</h2>
        <p>탈퇴하면 프로필, 식단·복약 기록, 작성한 글이 모두 삭제되며 되돌릴 수 없어요.</p>
        <button type="button" class="danger-btn" @click="openDeleteModal">회원 탈퇴</button>
      </section>
    </template>

    <!-- 탈퇴 확인 모달 -->
    <div v-if="deleteModalOpen" class="delete-backdrop" @click.self="closeDeleteModal">
      <section class="delete-modal">
        <h3>정말 탈퇴하시겠어요?</h3>
        <p>아래 문구를 그대로 입력하면 탈퇴가 진행됩니다. 이 작업은 되돌릴 수 없어요.</p>
        <p class="confirm-phrase">{{ deleteExpected }}</p>
        <input v-model="deleteConfirm" type="text" :placeholder="deleteExpected" autocomplete="off"
          @keyup.enter="canDelete && handleDeleteAccount()" />
        <p v-if="deleteError" class="feedback error">{{ deleteError }}</p>
        <div class="delete-actions">
          <button type="button" class="btn-cancel" :disabled="deleting" @click="closeDeleteModal">취소</button>
          <button type="button" class="btn-delete" :disabled="!canDelete || deleting" @click="handleDeleteAccount">
            {{ deleting ? "탈퇴 처리 중..." : "탈퇴하기" }}
          </button>
        </div>
      </section>
    </div>

    <AlertModal :open="withdrawDone" title="탈퇴가 완료되었습니다" message="그동안 이용해 주셔서 감사합니다." @close="finishWithdraw" />
  </div>
</template>

<script setup>
import { computed, inject, onMounted, reactive, ref } from "vue";
import { RouterLink, useRoute, useRouter } from "vue-router";
import AlertModal from "../components/common/AlertModal.vue";
import { useProfile } from "../composables/useProfile.js";
import { changePassword, verifyPassword } from "../api/authApi.js";
import { deleteAccount } from "../api/userApi.js";

const auth = inject("auth");
const router = useRouter();
const route = useRoute();
const { profile, fetchProfile, saveProfile, error } = useProfile();

const userId = computed(() => profile.value?.id || auth.currentUser.value?.userId);
const provider = computed(() => profile.value?.provider || auth.currentUser.value?.provider);
const isLocalAccount = computed(() => (provider.value || "LOCAL") === "LOCAL");
const socialProviders = [
  { value: "KAKAO", label: "카카오" },
  { value: "NAVER", label: "네이버" },
  { value: "GOOGLE", label: "구글" },
];
const linkedProviders = computed(() => auth.currentUser.value?.linkedProviders || []);
const socialLinkMessage = ref(route.query.socialLink === "success" ? "소셜 계정이 연결되었습니다." : "");

// 게이트: 사이트 계정만 비밀번호 확인 후 진입, 소셜은 바로 열림
const locked = ref(true);
const gatePassword = ref("");
const gateError = ref("");
const gateChecking = ref(false);

const basic = reactive({ name: "", nickname: "", phone: "", contactEmail: "" });
const basicError = ref("");
const basicMessage = ref("");
const basicSaving = ref(false);

const pwForm = reactive({ currentPassword: "", newPassword: "", newPasswordConfirm: "" });
const passwordError = ref("");
const passwordMessage = ref("");
const passwordSubmitting = ref(false);

const deleteModalOpen = ref(false);
const deleteConfirm = ref("");
const deleteError = ref("");
const deleting = ref(false);
const withdrawDone = ref(false);
const deleteName = computed(() => profile.value?.name || auth.currentUser.value?.name || "");
const deleteExpected = computed(() => `${deleteName.value}/탈퇴하겠습니다`);
const canDelete = computed(() => deleteConfirm.value.trim() === deleteExpected.value && !!deleteName.value);

onMounted(async () => {
	await auth.refreshSession?.();
  if (!profile.value && userId.value) await fetchProfile(userId.value);
  fillBasic();
  // 소셜 계정은 비밀번호가 없으므로 게이트 없이 바로 진입
  if (!isLocalAccount.value) locked.value = false;
});

function fillBasic() {
  basic.name = profile.value?.name || auth.currentUser.value?.name || "";
  basic.nickname = profile.value?.nickname || "";
  basic.phone = profile.value?.phone || "";
  basic.contactEmail = profile.value?.contactEmail || "";
}

async function unlock() {
  gateError.value = "";
  if (!userId.value) {
    gateError.value = "사용자 정보를 확인한 뒤 다시 시도해 주세요.";
    return;
  }
  gateChecking.value = true;
  try {
    const ok = await verifyPassword(userId.value, gatePassword.value);
    if (ok) {
      locked.value = false;
      gatePassword.value = "";
      fillBasic();
    } else {
      gateError.value = "비밀번호가 일치하지 않습니다.";
    }
  } catch {
    gateError.value = "비밀번호 확인에 실패했습니다.";
  } finally {
    gateChecking.value = false;
  }
}

// 기본 정보만 수정하되, 다른 필드(건강·목표)가 지워지지 않게 전체 프로필을 함께 전송한다.
async function saveBasic() {
  basicError.value = "";
  basicMessage.value = "";
  if (!userId.value) {
    basicError.value = "사용자 정보를 확인한 뒤 다시 시도해 주세요.";
    return;
  }
  if (!String(basic.name).trim()) {
    basicError.value = "이름을 입력해 주세요.";
    return;
  }
  basicSaving.value = true;
  const payload = {
    ...(profile.value || {}),
    name: basic.name,
    nickname: basic.nickname,
    phone: basic.phone,
    contactEmail: basic.contactEmail,
  };
  const ok = await saveProfile(userId.value, payload);
  basicSaving.value = false;
  if (ok) {
    basicMessage.value = "기본 정보를 저장했습니다.";
    if (basic.name) auth.updateName(basic.name);
  } else {
    basicError.value = error.value || "저장에 실패했습니다.";
  }
}

async function changePasswordSubmit() {
  passwordError.value = "";
  passwordMessage.value = "";
  if (!pwForm.currentPassword || !pwForm.newPassword || !pwForm.newPasswordConfirm) {
    passwordError.value = "비밀번호를 모두 입력해 주세요.";
    return;
  }
  if (pwForm.newPassword.length < 8) {
    passwordError.value = "비밀번호는 8자 이상 입력해 주세요.";
    return;
  }
  if (pwForm.newPassword !== pwForm.newPasswordConfirm) {
    passwordError.value = "새 비밀번호가 서로 다릅니다.";
    return;
  }
  passwordSubmitting.value = true;
  try {
    const result = await changePassword(userId.value, pwForm.currentPassword, pwForm.newPassword);
    passwordMessage.value = result.message || "비밀번호가 변경되었습니다.";
    pwForm.currentPassword = "";
    pwForm.newPassword = "";
    pwForm.newPasswordConfirm = "";
  } catch (requestError) {
    passwordError.value = requestError.message || "비밀번호 변경 요청을 처리하지 못했습니다.";
  } finally {
    passwordSubmitting.value = false;
  }
}

function openDeleteModal() {
  deleteConfirm.value = "";
  deleteError.value = "";
  deleteModalOpen.value = true;
}
function closeDeleteModal() {
  if (deleting.value) return;
  deleteModalOpen.value = false;
}
async function handleDeleteAccount() {
  if (!canDelete.value || deleting.value) return;
  if (!userId.value) {
    deleteError.value = "사용자 정보를 불러온 후 다시 시도해 주세요.";
    return;
  }
  deleting.value = true;
  deleteError.value = "";
  try {
    await deleteAccount(userId.value, deleteConfirm.value.trim());
    deleteModalOpen.value = false;
    withdrawDone.value = true;
  } catch (requestError) {
    deleteError.value =
      requestError.response?.data?.message || requestError.message || "회원 탈퇴에 실패했습니다.";
  } finally {
    deleting.value = false;
  }
}
function finishWithdraw() {
  withdrawDone.value = false;
  auth.logout();
  router.push("/login?withdraw=success");
}

function startSocialLink(socialProvider) {
  const baseUrl = import.meta.env.VITE_API_BASE_URL || "http://localhost:8080";
  window.location.href = `${baseUrl}/oauth2/authorization/${socialProvider}?flow=link`;
}
</script>

<style scoped>
.account-page {
  width: min(100%, 680px);
  margin: 0 auto;
  padding: clamp(var(--space-12), 4vw, var(--space-24)) var(--space-10) var(--space-36);
}
.edit-hero {
  padding: 0.7rem 1rem;
  border-radius: var(--radius-xl);
  background: linear-gradient(135deg, var(--color-primary) 0%, var(--color-primary-strong) 100%);
  box-shadow: 0 12px 28px rgb(47 125 81 / 24%);
  margin-bottom: var(--space-9);
}
.hero-row { display: flex; align-items: center; justify-content: space-between; gap: var(--space-5); }
.page-title { font-size: 1.15rem; font-weight: var(--font-weight-extrabold); color: var(--color-white); margin: 0; }
.hero-back { color: var(--color-white); text-decoration: none; font-size: 0.82rem; font-weight: var(--font-weight-bold); opacity: 0.9; }

.gate-card, .card {
  border: 1px solid var(--color-border-card);
  border-radius: var(--radius-2xl);
  background: var(--color-white);
  padding: var(--space-10);
  margin-bottom: var(--space-8);
}
.gate-card h2, .card h2 { margin: 0 0 var(--space-3); font-size: 1rem; font-weight: var(--font-weight-extrabold); color: var(--color-text-heading); }
.gate-card p, .card > p.note { margin: 0 0 var(--space-6); font-size: 0.85rem; color: var(--color-text-secondary); line-height: 1.5; }
.gate-form { display: flex; flex-direction: column; gap: var(--space-5); }

.field { margin-bottom: var(--space-6); }
.field label { display: block; margin-bottom: 5px; font-size: 0.82rem; font-weight: var(--font-weight-bold); color: var(--color-option-text); }
.field input, .gate-form input, .delete-modal input {
  width: 100%;
  padding: 0.6rem 0.8rem;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  font-size: 0.92rem;
  outline: none;
  transition: border-color var(--duration-normal), box-shadow var(--duration-normal);
}
.field input:focus, .gate-form input:focus, .delete-modal input:focus {
  border-color: var(--color-primary);
  box-shadow: var(--shadow-focus-primary);
}
.feedback { margin: var(--space-3) 0 0; font-size: 0.82rem; }
.feedback.error { color: var(--color-danger); }
.feedback.success { color: var(--color-primary); }

.primary-btn {
  margin-top: var(--space-5);
  padding: 0.6rem 1.1rem;
  border: 0;
  border-radius: var(--radius-md);
  background: var(--color-primary);
  color: var(--color-white);
  font-size: 0.9rem;
  font-weight: var(--font-weight-bold);
  cursor: pointer;
}
.primary-btn:disabled { opacity: 0.6; cursor: not-allowed; }

.social-links { display: grid; grid-template-columns: repeat(3, 1fr); gap: var(--space-4); margin-top: var(--space-6); }
.social-link-btn { min-height: 42px; border: 1px solid var(--color-border); border-radius: var(--radius-md); background: var(--color-white); color: var(--color-primary); font-weight: var(--font-weight-bold); cursor: pointer; }
.social-link-btn:disabled { background: var(--color-surface-green); color: var(--color-text-secondary); cursor: default; }

/* 회원 탈퇴 */
.danger-zone { border-color: #f0c8c2; background: #fdf5f4; }
.danger-zone h2 { color: var(--color-danger); }
.danger-zone p { color: #8a6a66; font-size: 0.82rem; margin: 0 0 var(--space-7); line-height: 1.5; }
.danger-btn {
  padding: 0.55rem 1.1rem;
  border: 1px solid var(--color-danger-soft);
  border-radius: var(--radius-md);
  background: var(--color-white);
  color: var(--color-danger);
  font-size: 0.86rem;
  font-weight: var(--font-weight-bold);
  cursor: pointer;
}
.danger-btn:hover { background: var(--color-danger-soft); color: var(--color-white); }

/* 탈퇴 모달 */
.delete-backdrop {
  position: fixed; inset: 0; z-index: 60;
  display: flex; align-items: center; justify-content: center;
  padding: 1rem; background: rgb(16 24 32 / 46%);
}
.delete-modal {
  width: min(420px, 100%); padding: var(--space-11); border-radius: var(--radius-2xl); background: var(--color-white);
  box-shadow: var(--shadow-popover);
}
.delete-modal h3 { margin: 0 0 var(--space-4); font-size: 1.05rem; font-weight: var(--font-weight-extrabold); color: #1f2d24; }
.delete-modal > p { margin: 0 0 var(--space-6); font-size: 0.84rem; color: var(--color-text-secondary); line-height: 1.5; }
.confirm-phrase {
  margin: 0 0 var(--space-5) !important; padding: var(--space-5) var(--space-6); border-radius: var(--radius-md); background: var(--color-page);
  color: var(--color-danger); font-weight: var(--font-weight-extrabold); font-size: 0.9rem; text-align: center; user-select: all;
}
.delete-actions { display: flex; gap: var(--space-5); margin-top: var(--space-8); }
.delete-actions button { flex: 1; padding: 0.6rem; border-radius: var(--radius-md); font-size: 0.88rem; font-weight: var(--font-weight-bold); cursor: pointer; }
.btn-cancel { border: 1px solid var(--color-border); background: var(--color-white); color: #4a5b55; }
.btn-delete { border: 1px solid var(--color-danger-soft); background: var(--color-danger-soft); color: var(--color-white); }
.btn-delete:disabled { background: var(--color-danger-border); border-color: var(--color-danger-border); cursor: not-allowed; }
</style>
