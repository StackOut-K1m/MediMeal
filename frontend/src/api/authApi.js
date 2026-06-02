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

export async function confirmNaverSignup(token) {
  const response = await fetch(`/api/auth/naver/signup/confirm?token=${encodeURIComponent(token)}`, {
    method: 'POST',
  })

  return response.json()
}
