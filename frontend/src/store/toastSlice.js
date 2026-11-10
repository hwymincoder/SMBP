import { create } from 'zustand'

const DURATION_MS = 2600

let timer = null

const useToastStore = create((set) => ({
  message: null,

  show: (message) => {
    clearTimeout(timer)
    set({ message })
    timer = setTimeout(() => set({ message: null }), DURATION_MS)
  },
}))

export const comingSoon = (feature) => useToastStore.getState().show(`${feature} đang được phát triển.`)

export default useToastStore
