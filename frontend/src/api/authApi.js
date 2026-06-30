export async function signupLocal(signupForm) {
  const response = await fetch('/api/auth/signup', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    body: JSON.stringify({
      name: signupForm.name,
      email: signupForm.email,
      password: signupForm.password,
    }),
  })

  return response.json()
}

export async function loginLocal(loginForm) {
  const response = await fetch('/api/auth/login', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    body: JSON.stringify({
      email: loginForm.email,
      password: loginForm.password,
    }),
  })

  return response.json()
}

export async function requestPasswordReset(name, email) {
  const response = await fetch('/api/auth/forgot-password', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ name, email }),
  })
  return response.json()
}

export async function resetPassword(token, newPassword) {
  const response = await fetch('/api/auth/reset-password', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ token, newPassword }),
  })
  return response.json()
}

export async function changePassword(userId, currentPassword, newPassword) {
  const response = await fetch('/api/auth/change-password', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ userId, currentPassword, newPassword }),
  })

  const result = await response.json()
  if (!response.ok) {
    throw new Error(result.message || '비밀번호 변경 요청을 처리하지 못했습니다.')
  }
  return result
}

// 계정 수정 진입 게이트: 현재 비밀번호 확인
export async function verifyPassword(userId, currentPassword) {
  const response = await fetch('/api/auth/verify-password', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ userId, currentPassword }),
  })
  const result = await response.json()
  if (!response.ok) {
    throw new Error('비밀번호 확인 요청을 처리하지 못했습니다.')
  }
  return result.valid === true
}

export async function logoutLocal() {
  const response = await fetch('/api/auth/logout', {
    method: 'POST',
  })
  return response.ok
}

export async function fetchAuthSession() {
  const response = await fetch('/api/auth/me')
  if (!response.ok) return null
  return response.json()
}

export async function confirmSocialSignup(payload) {
  const response = await fetch('/api/auth/social/signup/confirm', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  const result = await response.json()
  if (!response.ok) throw new Error(result.message || '소셜 회원가입에 실패했습니다.')
  return result
}
