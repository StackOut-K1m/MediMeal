import axios from 'axios'

const api = axios.create({ baseURL: '/api' })

export function searchFoods(keyword, page = 1, size = 10) {
  return api.get('/foods/search', { params: { keyword, page, size } })
}

export function getDiet(userId, date) {
  return api.get(`/diets/${userId}`, { params: { date } })
}

export function addDietFood(userId, food) {
  return api.post(`/diets/${userId}/foods`, food)
}

export function deleteDietFood(userId, entryId, date) {
  return api.delete(`/diets/${userId}/foods/${entryId}`, { params: { date } })
}
