import axios from 'axios'

import { clearTokens, getAccessToken, getRefreshToken, setTokens } from '../composables/useAuth.js'
import { refreshTokens } from './authApi.js'

// 공유 axios 인스턴스 — 인증 헤더 자동 첨부 + 401 refresh 재시도 인터셉터를 그대로 재사용
export const api = axios.create({ baseURL: '/api' })

// 모든 요청에 access token 을 Authorization 헤더로 자동 첨부
api.interceptors.request.use((config) => {
  const token = getAccessToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

// access token 만료(401) 시 refresh 토큰으로 한 번 재발급 후 재시도
let refreshing = null
api.interceptors.response.use(
  (response) => response,
  async (error) => {
    const original = error.config
    if (error.response?.status === 401 && original && !original._retry) {
      original._retry = true
      const refreshToken = getRefreshToken()
      if (!refreshToken) {
        clearTokens()
        return Promise.reject(error)
      }
      try {
        if (!refreshing) {
          refreshing = refreshTokens(refreshToken)
        }
        const result = await refreshing
        refreshing = null
        if (result.success === 'true' && result.accessToken) {
          setTokens(result.accessToken, result.refreshToken)
          original.headers.Authorization = `Bearer ${result.accessToken}`
          return api(original)
        }
        clearTokens()
      } catch {
        refreshing = null
        clearTokens()
      }
    }
    return Promise.reject(error)
  },
)

export function getMyProfile(userId) {
  return api.get('/user/me', { params: { userId } })
}

export function updateMyProfile(userId, formData) {
  // 빈 문자열은 null로 변환 (빈 날짜 등 타입 파싱 오류 방지)
  const sanitized = Object.fromEntries(
    Object.entries(formData).map(([k, v]) => [k, v === '' ? null : v])
  )
  return api.put('/user/me', { userId, ...sanitized })
}
