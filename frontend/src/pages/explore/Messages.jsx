import { useEffect, useState } from 'react'
import { Image as ImageIcon, Phone, Search, SendHorizontal, Smile, SquarePen, Video } from 'lucide-react'
import UserAvatar from '@/components/common/UserAvatar'
import { SAMPLE_MESSAGES } from '@/data/features'
import useFriendStore from '@/store/friendSlice'
import useProfileStore from '@/store/profileSlice'
import { comingSoon } from '@/store/toastSlice'
import { cn } from '@/lib/utils'
import { isOnline } from '@/utils/mockProfile'

const THREAD = [
  { mine: false, text: 'Hôm nay làm xong phần giao diện chưa?' },
  { mine: true, text: 'Xong rồi nè, đang test lại với dữ liệu mẫu 😄' },
  { mine: false, text: 'Nghe xịn đó, gửi mình link xem thử nha' },
  { mine: true, text: 'Ok để tối mình gửi' },
]

function PresenceAvatar({ userId, profile, size = 48 }) {
  return (
    <span className="relative shrink-0">
      <UserAvatar name={profile?.displayName} src={profile?.avatarUrl} size={size} />
      {isOnline(userId) && <span className="absolute right-0 bottom-0 size-3 rounded-full bg-online ring-2 ring-surface" />}
    </span>
  )
}

function Messages() {
  const friends = useFriendStore((s) => s.friends)
  const fetchFriends = useFriendStore((s) => s.fetchFriends)
  const profiles = useProfileStore((s) => s.profiles)
  const ensureProfiles = useProfileStore((s) => s.ensureProfiles)
  const [selected, setSelected] = useState(null)

  useEffect(() => {
    fetchFriends().catch(() => {})
  }, [fetchFriends])

  useEffect(() => {
    ensureProfiles(friends.map((friend) => friend.userId))
  }, [friends, ensureProfiles])

  const activeId = selected ?? friends[0]?.userId
  const active = profiles[activeId]

  return (
    <div className="mx-auto flex h-[calc(100vh-56px)] w-full max-w-[1100px] gap-4 p-4">
      <aside className="card flex w-full flex-col overflow-hidden md:w-[340px] md:shrink-0">
        <div className="flex items-center justify-between p-4 pb-2">
          <h1 className="text-2xl font-bold">Đoạn chat</h1>
          <button type="button" aria-label="Tin nhắn mới" onClick={() => comingSoon('Tin nhắn')} className="grid size-9 place-items-center rounded-full bg-white/10 hover:bg-white/15">
            <SquarePen size={18} />
          </button>
        </div>
        <div className="px-4 pb-2">
          <div className="flex h-9 items-center gap-2 rounded-full bg-surface-2 px-3 text-muted">
            <Search size={15} />
            <span className="text-sm">Tìm kiếm trên Messenger</span>
          </div>
        </div>
        <ul className="scroll-thin flex-1 overflow-y-auto p-2">
          {friends.length === 0 && <li className="p-4 text-center text-sm text-muted">Kết bạn để bắt đầu trò chuyện.</li>}
          {friends.map((friend, index) => {
            const profile = profiles[friend.userId]
            return (
              <li key={friend.userId}>
                <button
                  type="button"
                  onClick={() => setSelected(friend.userId)}
                  className={cn('flex w-full items-center gap-3 rounded-lg p-2 text-left transition-colors hover:bg-hover', activeId === friend.userId && 'bg-brand/15')}
                >
                  <PresenceAvatar userId={friend.userId} profile={profile} />
                  <span className="min-w-0 flex-1">
                    <span className="block truncate font-semibold">{profile?.displayName ?? 'Người dùng'}</span>
                    <span className="block truncate text-sm text-muted">
                      {SAMPLE_MESSAGES[index % SAMPLE_MESSAGES.length]} · {index + 1} giờ
                    </span>
                  </span>
                </button>
              </li>
            )
          })}
        </ul>
      </aside>

      <section className="card hidden min-w-0 flex-1 flex-col overflow-hidden md:flex">
        <header className="flex items-center gap-3 border-b border-line p-3">
          <PresenceAvatar userId={activeId} profile={active} size={40} />
          <div className="min-w-0 flex-1">
            <p className="truncate font-semibold">{active?.displayName ?? 'Chọn một đoạn chat'}</p>
            <p className="text-xs text-muted">{isOnline(activeId) ? 'Đang hoạt động' : 'Hoạt động 2 giờ trước'}</p>
          </div>
          <button type="button" aria-label="Gọi thoại" onClick={() => comingSoon('Gọi thoại')} className="grid size-9 place-items-center rounded-full text-brand hover:bg-hover"><Phone size={18} /></button>
          <button type="button" aria-label="Gọi video" onClick={() => comingSoon('Gọi video')} className="grid size-9 place-items-center rounded-full text-brand hover:bg-hover"><Video size={18} /></button>
        </header>

        <div className="scroll-thin flex flex-1 flex-col justify-end gap-2 overflow-y-auto p-4">
          {THREAD.map((message) => (
            <p
              key={message.text}
              className={cn('max-w-[70%] rounded-2xl px-3 py-2', message.mine ? 'self-end bg-brand text-white' : 'self-start bg-surface-2')}
            >
              {message.text}
            </p>
          ))}
        </div>

        <footer className="flex items-center gap-2 p-3">
          <button type="button" aria-label="Gửi ảnh" onClick={() => comingSoon('Gửi ảnh')} className="grid size-9 place-items-center rounded-full text-brand hover:bg-hover"><ImageIcon size={18} /></button>
          <button type="button" aria-label="Biểu tượng cảm xúc" onClick={() => comingSoon('Biểu tượng cảm xúc')} className="grid size-9 place-items-center rounded-full text-brand hover:bg-hover"><Smile size={18} /></button>
          <button type="button" onClick={() => comingSoon('Tin nhắn')} className="h-9 flex-1 rounded-full bg-surface-2 px-4 text-left text-sm text-muted">Aa</button>
          <button type="button" aria-label="Gửi" onClick={() => comingSoon('Tin nhắn')} className="grid size-9 place-items-center rounded-full text-brand hover:bg-hover"><SendHorizontal size={18} /></button>
        </footer>
      </section>
    </div>
  )
}

export default Messages
