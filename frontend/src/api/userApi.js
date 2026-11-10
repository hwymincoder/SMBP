import axiosClient from './axiosClient'

export const getMyProfile = () => axiosClient.get('/api/v1/users/me')

export const updateMyProfile = ({ displayName, bio }) =>
  axiosClient.put('/api/v1/users/me/profile', { displayName, bio })

export const uploadAvatar = (file) => {
  const form = new FormData()
  form.append('file', file)
  return axiosClient.post('/api/v1/users/me/avatar', form)
}

export const getUser = (userId) => axiosClient.get(`/api/v1/users/${userId}`)

export const getUsers = (userIds) => axiosClient.post('/api/v1/users/profiles', { userIds })

export const searchUsers = ({ q, cursor, limit = 20 }) =>
  axiosClient.get('/api/v1/users/search', { params: { q, cursor, limit } })
