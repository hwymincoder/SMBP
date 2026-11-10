import axiosClient from './axiosClient'

export const createPost = ({ content, visibility, mediaIds }) =>
  axiosClient.post('/api/v1/posts', { content, visibility, mediaIds })

export const getPost = (postId) => axiosClient.get(`/api/v1/posts/${postId}`)

export const getPostsByAuthor = ({ authorId, cursor, limit = 20 }) =>
  axiosClient.get('/api/v1/posts', { params: { authorId, cursor, limit } })

export const updatePost = (postId, { content, visibility, mediaIds }) =>
  axiosClient.put(`/api/v1/posts/${postId}`, { content, visibility, mediaIds })

export const deletePost = (postId) => axiosClient.delete(`/api/v1/posts/${postId}`)
