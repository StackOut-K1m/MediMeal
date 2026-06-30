import { ref } from 'vue'
import { fetchAuthSession } from '../api/authApi.js'

// 모듈 레벨 ref를 모든 화면이 공유한다. localStorage 값은 UI 복원용이며 서버 인증 자체를 대신하지 않는다.
export const currentUser = ref(JSON.parse(localStorage.getItem('medimealCurrentUser') || 'null'))
export const homeMessage = ref('')

export function setCurrentUser(user) {
  currentUser.value = user
  localStorage.setItem('medimealCurrentUser', JSON.stringify(user))
}

export function logout() {
  currentUser.value = null
  homeMessage.value = ''
  localStorage.removeItem('medimealCurrentUser')
}

export function updateName(name) {
  if (currentUser.value) {
    currentUser.value = { ...currentUser.value, name }
    localStorage.setItem('medimealCurrentUser', JSON.stringify(currentUser.value))
  }
}

export async function refreshSession() {
  try {
    const user = await fetchAuthSession()
    if (!user?.authenticated) {
      logout()
      return null
    }
    setCurrentUser(user)
    return user
  } catch {
    logout()
    return null
  }
}

export function providerLabel(provider) {
  if (provider === 'KAKAO') {
    return '카카오'
  }

  if (provider === 'NAVER') {
    return '네이버'
  }

  if (provider === 'GOOGLE') {
    return '구글'
  }

  return '사이트 계정'
}
