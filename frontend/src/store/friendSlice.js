import { create } from 'zustand'
import * as friendApi from '@/api/friendApi'
import useAuthStore from '@/store/authSlice'

const PAGE_SIZE = 50
const EMPTY = { friends: [], friendsCursor: null, incoming: [], outgoing: [], blocked: [] }

const removeRequest = (requests, requestId) => requests.filter((r) => r.requestId !== requestId)

const useFriendStore = create((set, get) => ({
  ...EMPTY,

  fetchFriends: async () => {
    const { data } = await friendApi.getFriends({ limit: PAGE_SIZE })
    set({ friends: data.items, friendsCursor: data.nextCursor })
  },

  fetchMoreFriends: async () => {
    const { friendsCursor } = get()
    if (!friendsCursor) {
      return
    }
    const { data } = await friendApi.getFriends({ cursor: friendsCursor, limit: PAGE_SIZE })
    set((state) => ({ friends: [...state.friends, ...data.items], friendsCursor: data.nextCursor }))
  },

  fetchRequests: async () => {
    const [incoming, outgoing] = await Promise.all([
      friendApi.getRequests({ direction: 'INCOMING', limit: PAGE_SIZE }),
      friendApi.getRequests({ direction: 'OUTGOING', limit: PAGE_SIZE }),
    ])
    set({ incoming: incoming.data.items, outgoing: outgoing.data.items })
  },

  fetchBlocked: async () => {
    const { data } = await friendApi.getBlockedUsers()
    set({ blocked: data.items })
  },

  send: async (toUserId) => {
    const { data } = await friendApi.sendRequest(toUserId)
    set((state) => ({ outgoing: [data, ...state.outgoing] }))
    return data
  },

  accept: async (requestId) => {
    await friendApi.acceptRequest(requestId)
    set((state) => ({ incoming: removeRequest(state.incoming, requestId) }))
    useAuthStore.getState().refreshUserType().catch(() => {})
    await get().fetchFriends()
  },

  decline: async (requestId) => {
    await friendApi.declineRequest(requestId)
    set((state) => ({ incoming: removeRequest(state.incoming, requestId) }))
  },

  cancel: async (requestId) => {
    await friendApi.cancelRequest(requestId)
    set((state) => ({ outgoing: removeRequest(state.outgoing, requestId) }))
  },

  unfriend: async (friendId) => {
    await friendApi.unfriend(friendId)
    set((state) => ({ friends: state.friends.filter((f) => f.userId !== friendId) }))
  },

  block: async (userId) => {
    await friendApi.blockUser(userId)
    set((state) => ({
      friends: state.friends.filter((f) => f.userId !== userId),
      incoming: state.incoming.filter((r) => r.fromUserId !== userId),
      outgoing: state.outgoing.filter((r) => r.toUserId !== userId),
    }))
    await get().fetchBlocked()
  },

  unblock: async (userId) => {
    await friendApi.unblockUser(userId)
    set((state) => ({ blocked: state.blocked.filter((b) => b.userId !== userId) }))
  },

  reset: () => set(EMPTY),
}))

useAuthStore.subscribe((state, previous) => {
  if (previous.userId && state.userId !== previous.userId) {
    useFriendStore.getState().reset()
  }
})

export default useFriendStore
