import axiosClient from './axiosClient'
import { normalizeFeedItem } from '@/utils/feed'

export const getFeed = async ({ cursor, limit = 20 } = {}) => {
  const { data } = await axiosClient.get('/api/v1/feed', { params: { cursor, limit } })
  return { items: data.items.map(normalizeFeedItem), nextCursor: data.nextCursor }
}
