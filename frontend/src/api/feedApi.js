import axiosClient from './axiosClient'
import { normalizeFeedItem } from '@/utils/feed'

export const getFeed = async ({ cursor, limit = 20 } = {}) => {
  const { data } = await axiosClient.get('/api/v1/feed', { params: { cursor, limit } })
  return { items: data.items.map(normalizeFeedItem), nextCursor: data.nextCursor, sessionId: data.sessionId ?? null }
}

export const sendSignals = (sessionId, events) => axiosClient.post('/api/v1/feed/signals', { sessionId, events })

export const hidePost = (postId) => axiosClient.post(`/api/v1/feed/posts/${postId}/hide`)

export const unhidePost = (postId) => axiosClient.delete(`/api/v1/feed/posts/${postId}/hide`)

export const reportPost = (postId) => axiosClient.post(`/api/v1/feed/posts/${postId}/report`)

export const snoozeAuthor = (authorId) => axiosClient.post(`/api/v1/feed/authors/${authorId}/snooze`)

export const unsnoozeAuthor = (authorId) => axiosClient.delete(`/api/v1/feed/authors/${authorId}/snooze`)

export const getExplanation = (postId) => axiosClient.get(`/api/v1/feed/posts/${postId}/explanation`)
