import axios from 'axios'

const api = axios.create({ baseURL: '/api' })

export function getDashboard(userId, date) {
  return api.get(`/users/${userId}/dashboard`, { params: { date } })
}

export function generateDashboardAdvice(userId, date) {
  return api.post(`/users/${userId}/dashboard/ai-advice`, null, { params: { date } })
}
