import axiosClient from './axiosClient'

export const createComment = (postId, { content, mentionedUserIds, media }) =>
  axiosClient.post(`/api/v1/posts/${postId}/comments`, { content, mentionedUserIds, media })

export const getComments = (postId, { cursor, limit = 20 } = {}) =>
  axiosClient.get(`/api/v1/posts/${postId}/comments`, { params: { cursor, limit } })

export const getCommentCount = (postId) => axiosClient.get(`/api/v1/posts/${postId}/comments/count`)

export const getCommentLocation = (commentId) => axiosClient.get(`/api/v1/comments/${commentId}`)

export const createReply = (commentId, { content, mentionedUserIds, media }) =>
  axiosClient.post(`/api/v1/comments/${commentId}/replies`, { content, mentionedUserIds, media })

export const getReplies = (commentId, { cursor, limit = 20 } = {}) =>
  axiosClient.get(`/api/v1/comments/${commentId}/replies`, { params: { cursor, limit } })

export const updateComment = (commentId, { content, mentionedUserIds }) =>
  axiosClient.put(`/api/v1/comments/${commentId}`, { content, mentionedUserIds })

export const deleteComment = (commentId) => axiosClient.delete(`/api/v1/comments/${commentId}`)
