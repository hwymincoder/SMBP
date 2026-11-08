import axiosClient from './axiosClient'

export const sendRequest = (toUserId) =>
  axiosClient.post('/api/v1/friends/requests', { toUserId })

export const getRequests = ({ direction = 'INCOMING', cursor, limit = 20 } = {}) =>
  axiosClient.get('/api/v1/friends/requests', { params: { direction, cursor, limit } })

export const acceptRequest = (requestId) =>
  axiosClient.post(`/api/v1/friends/requests/${requestId}/accept`)

export const declineRequest = (requestId) =>
  axiosClient.post(`/api/v1/friends/requests/${requestId}/decline`)

export const cancelRequest = (requestId) =>
  axiosClient.delete(`/api/v1/friends/requests/${requestId}`)

export const getFriends = ({ userId, cursor, limit = 20 } = {}) =>
  axiosClient.get('/api/v1/friends', { params: { userId, cursor, limit } })

export const getRelationships = (userIds) =>
  axiosClient.post('/api/v1/friends/relationships', { userIds })

export const unfriend = (friendId) => axiosClient.delete(`/api/v1/friends/${friendId}`)

export const getBlockedUsers = () => axiosClient.get('/api/v1/blocks')

export const blockUser = (userId) => axiosClient.post(`/api/v1/blocks/${userId}`)

export const unblockUser = (userId) => axiosClient.delete(`/api/v1/blocks/${userId}`)
