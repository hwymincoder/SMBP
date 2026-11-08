import axiosClient from './axiosClient'

export const createStory = ({ caption, mediaId, visibility }) =>
  axiosClient.post('/api/v1/stories', { caption, mediaId, visibility })

export const getActiveStories = () => axiosClient.get('/api/v1/stories')

export const deleteStory = (storyId) => axiosClient.delete(`/api/v1/stories/${storyId}`)
