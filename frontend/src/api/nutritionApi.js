import axios from 'axios'

const api = axios.create({ baseURL: '/api' })

export function getNutritionGoal(userId) {
  return api.get(`/users/${userId}/nutrition-goal`)
}

export function saveNutritionGoal(userId, goal) {
  return api.put(`/users/${userId}/nutrition-goal`, goal)
}
