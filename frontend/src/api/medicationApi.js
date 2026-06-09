import axios from 'axios'

const api = axios.create({ baseURL: '/api' })

export function searchMedications(itemName, page = 1, size = 10) {
  return api.get('/medications/search', { params: { itemName, page, size } })
}

export function getMedicationDetail(itemSeq) {
  return api.get(`/medications/${itemSeq}`)
}

export function getUserMedications(userId) {
  return api.get(`/users/${userId}/medications`)
}

export function registerUserMedication(userId, medication) {
  return api.post(`/users/${userId}/medications`, medication)
}

export function deleteUserMedication(userId, userMedicationId) {
  return api.delete(`/users/${userId}/medications/${userMedicationId}`)
}
