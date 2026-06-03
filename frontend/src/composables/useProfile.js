import { ref } from 'vue'
import { getMyProfile, updateMyProfile } from '../api/userApi.js'

// 모듈 레벨 싱글턴 — ProfileView와 ProfileEditView가 같은 상태 공유
const profile = ref(null)
const loading = ref(false)
const error   = ref(null)

export function useProfile() {
  async function fetchProfile(userId) {
    loading.value = true
    error.value   = null
    try {
      const res     = await getMyProfile(userId)
      profile.value = res.data
    } catch {
      error.value = '프로필을 불러오지 못했습니다.'
    } finally {
      loading.value = false
    }
  }

  async function saveProfile(userId, formData) {
    loading.value = true
    error.value   = null
    try {
      const res     = await updateMyProfile(userId, formData)
      profile.value = res.data
      return true
    } catch {
      error.value = '프로필 수정에 실패했습니다.'
      return false
    } finally {
      loading.value = false
    }
  }

  return { profile, loading, error, fetchProfile, saveProfile }
}
