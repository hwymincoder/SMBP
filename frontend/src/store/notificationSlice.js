import { create } from 'zustand'
import * as notificationApi from '@/api/notificationApi'

const useNotificationStore = create((set, get) => ({
  items: [],
  nextCursor: null,
  unreadCount: 0,
  loading: false,
  error: null,

  fetchFirstPage: async () => {
    set({ loading: true, error: null })
    try {
      const { data } = await notificationApi.getNotifications()
      set({ items: data.items, nextCursor: data.nextCursor })
    } catch (error) {
      set({ error })
    } finally {
      set({ loading: false })
    }
  },

  fetchNextPage: async () => {
    const { nextCursor, loading } = get()
    if (!nextCursor || loading) {
      return
    }
    set({ loading: true, error: null })
    try {
      const { data } = await notificationApi.getNotifications({ cursor: nextCursor })
      set((state) => ({ items: [...state.items, ...data.items], nextCursor: data.nextCursor }))
    } catch (error) {
      set({ error })
    } finally {
      set({ loading: false })
    }
  },

  fetchUnreadCount: async () => {
    try {
      const { data } = await notificationApi.getUnreadCount()
      set({ unreadCount: data.unread })
    } catch (error) {
      set({ error })
    }
  },

  receive: (notification) => {
    set((state) => ({
      items: [notification, ...state.items.filter((n) => n.id !== notification.id)],
    }))
    get().fetchUnreadCount()
  },

  markAsRead: async (id) => {
    const target = get().items.find((n) => n.id === id)
    if (!target || target.read) {
      return
    }
    const setRead = (read) =>
      set((state) => ({
        items: state.items.map((n) => (n.id === id ? { ...n, read } : n)),
        unreadCount: Math.max(0, state.unreadCount + (read ? -1 : 1)),
      }))

    setRead(true)
    try {
      await notificationApi.markNotificationRead(id)
    } catch (error) {
      setRead(false)
      throw error
    }
  },

  markAllAsRead: async () => {
    await notificationApi.markAllNotificationsRead()
    set((state) => ({
      items: state.items.map((n) => ({ ...n, read: true })),
      unreadCount: 0,
    }))
  },

  reset: () => set({ items: [], nextCursor: null, unreadCount: 0, loading: false, error: null }),
}))

export default useNotificationStore
