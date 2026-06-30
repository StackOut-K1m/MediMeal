import axios from 'axios'

const api = axios.create({ baseURL: '/api' })

export function getDiet(userId, date) {
  return api.get(`/diets/${userId}`, { params: { date } })
}

export function getRecentFoods(userId, limit = 8) {
  return api.get(`/diets/${userId}/recent-foods`, { params: { limit } })
}

export function recordRecentFood(userId, payload) {
  return api.post(`/diets/${userId}/recent-foods`, payload)
}

export function deleteRecentFood(userId, id) {
  return api.delete(`/diets/${userId}/recent-foods/${id}`)
}

export function getRecentMedications(userId, limit = 8) {
  return api.get(`/diets/${userId}/recent-medications`, { params: { limit } })
}

export function recordRecentMedication(userId, payload) {
  return api.post(`/diets/${userId}/recent-medications`, payload)
}

export function deleteRecentMedication(userId, id) {
  return api.delete(`/diets/${userId}/recent-medications/${id}`)
}

export function addDietFood(userId, food) {
  return api.post(`/diets/${userId}/foods`, food)
}

export function updateDietFood(userId, entryId, payload) {
  return api.put(`/diets/${userId}/foods/${entryId}`, payload)
}

export function deleteDietFood(userId, entryId, date) {
  return api.delete(`/diets/${userId}/foods/${entryId}`, { params: { date } })
}

export function getDietMedicationRecords(userId, year, month) {
  return api.get(`/diets/${userId}/medication-records`, { params: { year, month } })
}

export function addDietMedication(userId, medication) {
  return api.post(`/diets/${userId}/medications`, medication)
}

export function updateDietMedication(userId, entryId, payload) {
  return api.put(`/diets/${userId}/medications/${entryId}`, payload)
}

export function updateScheduledMedicationStatus(userId, payload) {
  return api.put(`/diets/${userId}/scheduled-medication-status`, payload)
}

export function deleteDietMedication(userId, entryId, date) {
  return api.delete(`/diets/${userId}/medications/${entryId}`, { params: { date } })
}

export function syncDietMedications(userId, date) {
  return api.post(`/diets/${userId}/medications/sync`, null, { params: { date } })
}

export function syncDietFoods(userId, date) {
  return api.post(`/diets/${userId}/foods/sync`, null, { params: { date } })
}
