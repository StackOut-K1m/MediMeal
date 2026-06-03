<template>
  <div class="edit-page">
    <div class="edit-header">
      <button class="btn-back" @click="goBack">← 내 정보</button>
      <h1 class="page-title">정보 수정</h1>
    </div>

    <div v-if="loading && !profile" class="status-msg">불러오는 중...</div>

    <template v-else-if="editTarget">
      <ProfileEditForm
        :initial="editTarget"
        :errorMsg="saveError"
        @save="handleSave"
        @cancel="goBack"
      />
      <div v-if="saveError" class="status-msg error">{{ saveError }}</div>
    </template>
  </div>
</template>

<script setup>
import { ref, computed, inject, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import ProfileEditForm from '../components/profile/ProfileEditForm.vue'
import { useProfile } from '../composables/useProfile.js'

const auth   = inject('auth')
const router = useRouter()
const { profile, loading, error, fetchProfile, saveProfile } = useProfile()

const saveError = ref('')

// 싱글턴 profile이 없으면 다시 불러옴
onMounted(() => {
  if (!profile.value) {
    const userId = auth.currentUser.value?.userId
    if (userId) fetchProfile(userId)
  }
})

const editTarget = computed(() => {
  if (profile.value) return profile.value
  const u = auth.currentUser.value
  if (!u) return null
  return { name: u.name, email: u.email, provider: u.provider }
})

async function handleSave(formData) {
  saveError.value = ''
  const userId = profile.value?.id
  if (!userId) {
    saveError.value = '사용자 정보를 불러온 후 수정해주세요.'
    return
  }
  const ok = await saveProfile(userId, formData)
  if (ok) {
    if (formData.name) auth.updateName(formData.name)
    router.push('/profile')
  } else {
    saveError.value = error.value ?? '저장에 실패했습니다.'
  }
}

function goBack() { router.push('/profile') }
</script>

<style scoped>
.edit-page { max-width: 520px; margin: 2rem auto; padding: 0 1.2rem; }

.edit-header {
  display: flex;
  align-items: center;
  gap: 1rem;
  margin-bottom: 1.5rem;
}

.btn-back {
  background: none; border: none;
  color: #2f7d51; font-size: 0.95rem;
  font-weight: 600; cursor: pointer; padding: 0;
}
.btn-back:hover { text-decoration: underline; }

.page-title { font-size: 1.4rem; font-weight: 700; color: #253033; margin: 0; }

.status-msg       { text-align: center; padding: 1rem; font-size: 0.95rem; color: #6b7a7d; }
.status-msg.error { color: #c0392b; font-weight: 600; }
</style>
