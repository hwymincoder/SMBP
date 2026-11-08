import axiosClient from './axiosClient'

export const getNotifications = ({ cursor, limit = 20 } = {}) =>
  axiosClient.get('/api/v1/notifications', { params: { cursor, limit } })

export const getUnreadCount = () => axiosClient.get('/api/v1/notifications/unread-count')

export const markNotificationRead = (id) => axiosClient.patch(`/api/v1/notifications/${id}/read`)

export const markAllNotificationsRead = () => axiosClient.patch('/api/v1/notifications/read-all')
