import { useEffect, useMemo } from 'react'
import { isUnread, sampleThread } from '@/data/messages'
import useChatStore from '@/store/chatSlice'
import useFriendStore from '@/store/friendSlice'
import useProfileStore from '@/store/profileSlice'

// Danh sách đoạn chat = bạn bè thật + tin nhắn mẫu + tin vừa gửi trong phiên, mới nhất lên đầu.
function useConversations() {
  const friends = useFriendStore((s) => s.friends)
  const fetchFriends = useFriendStore((s) => s.fetchFriends)
  const profiles = useProfileStore((s) => s.profiles)
  const ensureProfiles = useProfileStore((s) => s.ensureProfiles)
  const sent = useChatStore((s) => s.sent)
  const read = useChatStore((s) => s.read)

  useEffect(() => {
    if (friends.length === 0) fetchFriends().catch(() => {})
  }, [friends.length, fetchFriends])

  useEffect(() => {
    ensureProfiles(friends.map((friend) => friend.userId))
  }, [friends, ensureProfiles])

  return useMemo(
    () =>
      friends
        .map(({ userId }) => {
          const messages = [...sampleThread(userId), ...(sent[userId] ?? [])]
          const last = messages[messages.length - 1]
          return {
            userId,
            profile: profiles[userId],
            messages,
            last,
            unread: !last.mine && isUnread(userId) && !read[userId],
          }
        })
        .sort((a, b) => b.last.sentAt - a.last.sentAt),
    [friends, profiles, sent, read],
  )
}

export default useConversations
