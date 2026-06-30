import axios from 'axios'

const api = axios.create({ baseURL: '/api' })

export function sendChatMessage({ userId, date, message }) {
  return api.post('/chat', { userId, date, message })
}
