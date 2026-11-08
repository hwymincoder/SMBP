import { create } from 'zustand'
import * as userApi from '@/api/userApi'
import useAuthStore from '@/store/authSlice'

const MAX_BATCH = 100
const inFlight = new Set()

const useProfileStore = create((set, get) => ({
  profiles: {},

  ensureProfiles: async (userIds) => {
    const missing = [...new Set(userIds)].filter(
      (id) => id && !get().profiles[id] && !inFlight.has(id),
    )
    if (missing.length === 0) {
      return
    }
    missing.forEach((id) => inFlight.add(id))

    const batches = []
    for (let start = 0; start < missing.length; start += MAX_BATCH) {
      batches.push(missing.slice(start, start + MAX_BATCH))
    }
    const results = await Promise.allSettled(batches.map((ids) => userApi.getUsers(ids)))
    missing.forEach((id) => inFlight.delete(id))

    const loaded = {}
    results.forEach((result) => {
      if (result.status === 'fulfilled') {
        result.value.data.profiles.forEach((profile) => {
          loaded[profile.id] = profile
        })
      }
    })
    set((state) => ({ profiles: { ...state.profiles, ...loaded } }))
  },

  put: (profile) => set((state) => ({ profiles: { ...state.profiles, [profile.id]: profile } })),

  reset: () => set({ profiles: {} }),
}))

useAuthStore.subscribe((state, previous) => {
  if (previous.userId && state.userId !== previous.userId) {
    useProfileStore.getState().reset()
  }
})

export default useProfileStore
