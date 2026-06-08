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

export async function refreshTokens(refreshToken) {
  const response = await fetch('/api/auth/refresh', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ refreshToken }),
  })
  return response.json()
}

export async function logoutLocal(refreshToken) {
  const response = await fetch('/api/auth/logout', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ refreshToken }),
  })
  return response.json()
}

export async function confirmNaverSignup(token) {
  const response = await fetch(`/api/auth/naver/signup/confirm?token=${encodeURIComponent(token)}`, {
    method: 'POST',
  })

  return response.json()
}
