import axios from 'axios'

export const api = axios.create({ baseURL: '/api' })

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
