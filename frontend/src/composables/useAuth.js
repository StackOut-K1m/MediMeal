import { ref } from 'vue'

const ACCESS_TOKEN_KEY = 'medimealAccessToken'
const REFRESH_TOKEN_KEY = 'medimealRefreshToken'

export const currentUser = ref(JSON.parse(localStorage.getItem('medimealCurrentUser') || 'null'))
export const homeMessage = ref('')

export function setCurrentUser(user) {
  currentUser.value = user
  localStorage.setItem('medimealCurrentUser', JSON.stringify(user))
}

// JWT 토큰 저장 (사이트 로그인 시 발급받은 access/refresh)
export function setTokens(accessToken, refreshToken) {
  if (accessToken) {
    localStorage.setItem(ACCESS_TOKEN_KEY, accessToken)
  }
  if (refreshToken) {
    localStorage.setItem(REFRESH_TOKEN_KEY, refreshToken)
  }
}

export function getAccessToken() {
  return localStorage.getItem(ACCESS_TOKEN_KEY)
}

export function getRefreshToken() {
  return localStorage.getItem(REFRESH_TOKEN_KEY)
}

export function clearTokens() {
  localStorage.removeItem(ACCESS_TOKEN_KEY)
  localStorage.removeItem(REFRESH_TOKEN_KEY)
}

export function logout() {
  currentUser.value = null
  homeMessage.value = ''
  localStorage.removeItem('medimealCurrentUser')
  clearTokens()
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
