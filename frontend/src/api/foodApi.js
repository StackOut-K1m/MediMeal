import axios from 'axios'

const api = axios.create({ baseURL: '/api' })

export function searchFoods(keyword, page = 1, size = 10) {
  return api.get('/foods/search', { params: { keyword, page, size } })
}

export function getFoodDetail(foodId) {
  return api.get(`/foods/${foodId}`)
}

export function getFoodCalendar(userId, year, month) {
  return api.get(`/foods/${userId}/calendar`, { params: { year, month } })
}

export function getUserFoods(userId) {
  return api.get(`/users/${userId}/foods`)
}

export function registerUserFood(userId, payload) {
  return api.post(`/users/${userId}/foods`, payload)
}

export function updateFoodSchedule(userId, userFoodId, schedule) {
  return api.put(`/users/${userId}/foods/${userFoodId}/schedule`, schedule)
}

export function clearFoodSchedule(userId, userFoodId) {
  return api.delete(`/users/${userId}/foods/${userFoodId}/schedule`)
}

export function deleteUserFood(userId, userFoodId) {
  return api.delete(`/users/${userId}/foods/${userFoodId}`)
}
