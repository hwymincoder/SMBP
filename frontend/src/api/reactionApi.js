import axiosClient from './axiosClient'

export const REACTION_TYPES = ['LIKE', 'LOVE', 'HAHA', 'WOW', 'SAD', 'ANGRY']

export const react = ({ targetType, targetId, reactionType }) =>
  axiosClient.put('/api/v1/reactions', { targetType, targetId, reactionType })

export const getReactionSummary = (targets) =>
  axiosClient.post('/api/v1/reactions/summary', { targets })

export const getReactions = ({ targetType, targetId, type, cursor, limit = 20 }) =>
  axiosClient.get('/api/v1/reactions', { params: { targetType, targetId, type, cursor, limit } })
