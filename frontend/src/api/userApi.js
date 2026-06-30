import axios from 'axios'

export const api = axios.create({ baseURL: '/api' })

export function getMyProfile(userId) {
  return api.get('/user/me', { params: { userId } })
}

// 회원탈퇴: confirmation 에 "{이름}/탈퇴하겠습니다" 를 담아 보내야 서버에서 삭제한다.
export function deleteAccount(userId, confirmation) {
  return api.delete('/user/me', { data: { userId, confirmation } })
}

export function updateMyProfile(userId, formData) {
  // 빈 문자열은 null로 변환 (빈 날짜 등 타입 파싱 오류 방지)
  const sanitized = Object.fromEntries(
    Object.entries(formData).map(([k, v]) => [k, v === '' ? null : v])
  )
  return api.put('/user/me', { userId, ...sanitized })
}

export function uploadProfileImage(userId, image) {
  const formData = new FormData()
  formData.append('image', image)
  return api.put('/user/me/profile-image', formData, { params: { userId } })
}

export function resetProfileImage(userId) {
  return api.delete('/user/me/profile-image', { params: { userId } })
}
