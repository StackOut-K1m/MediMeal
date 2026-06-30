import axios from 'axios'

const api = axios.create({ baseURL: '/api' })

export function getNotifications(userId) {
  return api.get(`/users/${userId}/notifications`)
}

export function markNotificationRead(userId, notificationId) {
  return api.put(`/users/${userId}/notifications/${notificationId}/read`)
}

export function markAllNotificationsRead(userId) {
  return api.put(`/users/${userId}/notifications/read-all`)
}

export function getNotificationSettings(userId) {
  return api.get(`/users/${userId}/notifications/settings`)
}

export function updateNotificationSettings(userId, settings) {
  return api.put(`/users/${userId}/notifications/settings`, settings)
}

export function deleteReadNotifications(userId) {
  return api.delete(`/users/${userId}/notifications/read`)
}
