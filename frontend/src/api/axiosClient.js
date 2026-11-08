import axios from 'axios'
import { tokenStorage } from '@/lib/tokenStorage'

export const apiBaseUrl = import.meta.env.DEV ? '' : import.meta.env.VITE_API_BASE_URL || ''

const AUTH_PATH = '/api/v1/auth/'
const REFRESH_LOCK = 'smbp-token-refresh'

const axiosClient = axios.create({ baseURL: apiBaseUrl })
const refreshClient = axios.create({ baseURL: apiBaseUrl })

let refreshing = null

async function exchangeRefreshToken(staleToken) {
  const refreshToken = tokenStorage.getRefresh()
  if (!refreshToken) {
    throw new Error('no refresh token')
  }
  if (refreshToken !== staleToken) {
    return tokenStorage.getAccess()
  }
  try {
    const { data } = await refreshClient.post(`${AUTH_PATH}refresh`, { refreshToken })
    tokenStorage.set(data)
    return data.accessToken
  } catch (error) {
    if (error.response?.status === 401) {
      tokenStorage.clear()
    }
    throw error
  }
}

function withRefreshLock(task) {
  return navigator.locks ? navigator.locks.request(REFRESH_LOCK, task) : task()
}

export function refreshTokens() {
  if (!refreshing) {
    const staleToken = tokenStorage.getRefresh()
    refreshing = withRefreshLock(() => exchangeRefreshToken(staleToken)).finally(() => {
      refreshing = null
    })
  }
  return refreshing
}

axiosClient.interceptors.request.use((config) => {
  const token = tokenStorage.getAccess()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

axiosClient.interceptors.response.use(
  (response) => response,
  async (error) => {
    const { config, response } = error
    const canRefresh =
      response?.status === 401 &&
      config &&
      !config.retriedAfterRefresh &&
      !config.url?.startsWith(AUTH_PATH) &&
      tokenStorage.getRefresh()
    if (!canRefresh) {
      return Promise.reject(error)
    }

    config.retriedAfterRefresh = true
    try {
      await refreshTokens()
    } catch {
      return Promise.reject(error)
    }
    return axiosClient(config)
  },
)

export default axiosClient
