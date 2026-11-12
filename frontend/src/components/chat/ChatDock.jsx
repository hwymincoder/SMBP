import { useEffect, useRef } from 'react'
import { Link, useLocation } from 'react-router-dom'
import { Minus, Phone, Video, X } from 'lucide-react'
import UserAvatar from '@/components/common/UserAvatar'
import useConversations from '@/hooks/useConversations'
import useChatStore from '@/store/chatSlice'
import { comingSoon } from '@/store/toastSlice'
import { cn } from '@/lib/utils'
import { Composer, PresenceAvatar, Thread } from './ChatParts'
import { roundIcon, statusText } from './chatUtils'

const windowIcon = cn(roundIcon, 'size-8')

function ChatWindow({ conversation }) {
  const { userId, profile, messages } = conversation
  const minimize = useChatStore((s) => s.minimizeChat)
  const close = useChatStore((s) => s.closeChat)
  const send = useChatStore((s) => s.send)
  const scroller = useRef(null)

  useEffect(() => {
    scroller.current?.scrollTo({ top: scroller.current.scrollHeight })
  }, [messages.length])

  return (
    <section
      aria-label={`Đoạn chat với ${profile?.displayName ?? 'người dùng'}`}
      className="pop flex h-[455px] w-[328px] flex-col overflow-hidden rounded-b-none animate-in fade-in slide-in-from-bottom-4"
    >
      <header className="flex h-12 shrink-0 items-center gap-1 px-1.5 shadow-[0_1px_2px_rgb(0_0_0/0.1)]">
        <Link to={`/users/${userId}`} className="flex min-w-0 flex-1 items-center gap-2 rounded-md p-1 transition-colors hover:bg-hover">
          <PresenceAvatar userId={userId} profile={profile} size={32} />
          <span className="min-w-0">
            <span className="block truncate text-[15px] leading-tight font-semibold">{profile?.displayName ?? 'Người dùng'}</span>
            <span className="block text-xs text-muted">{statusText(userId)}</span>
          </span>
        </Link>
        <button type="button" aria-label="Gọi thoại" onClick={() => comingSoon('Gọi thoại')} className={windowIcon}><Phone size={17} /></button>
        <button type="button" aria-label="Gọi video" onClick={() => comingSoon('Gọi video')} className={windowIcon}><Video size={18} /></button>
        <button type="button" aria-label="Thu nhỏ" onClick={() => minimize(userId)} className={windowIcon}><Minus size={20} /></button>
        <button type="button" aria-label="Đóng đoạn chat" onClick={() => close(userId)} className={windowIcon}><X size={20} /></button>
      </header>

      <div ref={scroller} className="scroll-thin min-h-0 flex-1 overflow-y-auto">
        <Thread messages={messages} theirProfile={profile} theirId={userId} compact />
      </div>

      <Composer compact autoFocus onSend={(text) => send(userId, text)} />
    </section>
  )
}

function MinimizedBubble({ conversation }) {
  const { userId, profile, unread } = conversation
  const openChat = useChatStore((s) => s.openChat)
  const close = useChatStore((s) => s.closeChat)

  return (
    <div className="group relative animate-in fade-in zoom-in-75">
      <button
        type="button"
        onClick={() => openChat(userId)}
        aria-label={`Mở đoạn chat với ${profile?.displayName ?? 'người dùng'}`}
        title={profile?.displayName}
        className="block rounded-full shadow-[0_2px_8px_rgb(0_0_0/0.25)] outline-none focus-visible:ring-2 focus-visible:ring-brand"
      >
        <UserAvatar name={profile?.displayName} src={profile?.avatarUrl} size={48} />
        {unread && <span className="absolute top-0 right-0 size-3 rounded-full bg-danger ring-2 ring-surface" />}
      </button>
      <button
        type="button"
        onClick={() => close(userId)}
        aria-label={`Đóng đoạn chat với ${profile?.displayName ?? 'người dùng'}`}
        className="absolute -top-1 -left-1 grid size-5 place-items-center rounded-full bg-surface text-muted opacity-0 shadow ring-1 ring-line transition-opacity group-hover:opacity-100 hover:text-ink focus-visible:opacity-100"
      >
        <X size={12} />
      </button>
    </div>
  )
}

// Cửa sổ chat nổi ở góc dưới phải (chỉ màn hình từ md trở lên, ẩn trên trang Tin nhắn).
function ChatDock() {
  const { pathname } = useLocation()
  const windows = useChatStore((s) => s.windows)
  const conversations = useConversations()

  if (pathname.startsWith('/messages') || windows.length === 0) {
    return null
  }

  const byId = Object.fromEntries(conversations.map((c) => [c.userId, c]))
  const open = windows.filter((w) => !w.minimized && byId[w.userId])
  const minimized = windows.filter((w) => w.minimized && byId[w.userId])

  return (
    <div className="pointer-events-none fixed right-4 bottom-0 z-40 hidden items-end gap-3 md:flex">
      <div className="pointer-events-auto flex flex-row-reverse items-end gap-3">
        {open.map((w) => <ChatWindow key={w.userId} conversation={byId[w.userId]} />)}
      </div>
      {minimized.length > 0 && (
        <div className="pointer-events-auto mb-4 flex flex-col-reverse gap-3">
          {minimized.map((w) => <MinimizedBubble key={w.userId} conversation={byId[w.userId]} />)}
        </div>
      )}
    </div>
  )
}

export default ChatDock
