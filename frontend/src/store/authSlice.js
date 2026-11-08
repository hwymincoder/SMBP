import { create } from 'zustand'
import * as authApi from '@/api/authApi'
import * as userApi from '@/api/userApi'
import { refreshTokens } from '@/api/axiosClient'
import useNotificationStore from '@/store/notificationSlice'
import { decodeJwt, tokenStorage } from '@/lib/tokenStorage'

const NEW_USER = 'NEW'
const USER_TYPE_POLL_ATTEMPTS = 8
const USER_TYPE_POLL_DELAY_MS = 750

const delay = (ms) => new Promise((resolve) => setTimeout(resolve, ms))

function readSession() {
  const accessToken = tokenStorage.getAccess()
  const payload = accessToken ? decodeJwt(accessToken) : null
  return {
    accessToken,
    userId: payload?.sub ?? null,
    userType: payload?.user_type ?? null,
  }
}

const useAuthStore = create((set, get) => ({
  ...readSession(),
  user: null,
  initialized: false,
  loading: false,

  initialize: async () => {
    if (tokenStorage.getRefresh()) {
      try {
        await get().fetchProfile()
      } catch {
        set({ user: null })
      }
    }
    set({ initialized: true })
  },

  login: async (email, password, deviceId) => {
    set({ loading: true })
    try {
      const { data } = await authApi.login(email, password, deviceId)
      tokenStorage.set(data)
      await get().fetchProfile()
    } finally {
      set({ loading: false })
    }
  },

  logout: async () => {
    const refreshToken = tokenStorage.getRefresh()
    try {
      if (refreshToken) {
        await authApi.logout(refreshToken)
      }
    } finally {
      tokenStorage.clear()
    }
  },

  fetchProfile: async () => {
    const { data } = await userApi.getMyProfile()
    set({ user: data })
    return data
  },

  updateProfile: async (payload) => {
    const { data } = await userApi.updateMyProfile(payload)
    set({ user: data })
    return data
  },

  uploadAvatar: async (file) => {
    const { data } = await userApi.uploadAvatar(file)
    set({ user: data })
    return data
  },

  refreshUserType: async () => {
    if (get().userType !== NEW_USER) {
      return
    }
    for (let attempt = 0; attempt < USER_TYPE_POLL_ATTEMPTS; attempt += 1) {
      const user = await get().fetchProfile()
      if (user.userType !== NEW_USER) {
        await refreshTokens()
        return
      }
      await delay(USER_TYPE_POLL_DELAY_MS)
    }
  },
}))

tokenStorage.subscribe(() => {
  const session = readSession()
  if (session.accessToken) {
    useAuthStore.setState(session)
  } else {
    useAuthStore.setState({ ...session, user: null })
    useNotificationStore.getState().reset()
  }
})

export default useAuthStore
