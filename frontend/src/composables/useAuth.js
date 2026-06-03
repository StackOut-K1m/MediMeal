import { ref } from 'vue'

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
