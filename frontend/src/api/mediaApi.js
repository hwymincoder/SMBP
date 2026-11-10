import axiosClient from './axiosClient'

export const uploadMedia = (file) => {
  const form = new FormData()
  form.append('file', file)
  return axiosClient.post('/api/v1/media', form)
}
