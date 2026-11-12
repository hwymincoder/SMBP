import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { Popover } from 'radix-ui'
import { Ellipsis, Maximize2, MessageCircle, Search, SquarePen } from 'lucide-react'
import useConversations from '@/hooks/useConversations'
import useChatStore from '@/store/chatSlice'
import { comingSoon } from '@/store/toastSlice'
import { cn } from '@/lib/utils'
import { ConversationRow } from './ChatParts'
import { isSmallScreen } from './chatUtils'

const TABS = [
  { value: 'all', label: 'Tất cả' },
  { value: 'unread', label: 'Chưa đọc' },
  { value: 'groups', label: 'Nhóm' },
]

// Popup "Đoạn chat" trên header. Chỉ khi bấm "Xem tất cả" mới sang trang Tin nhắn đầy đủ.
function ChatMenu() {
  const conversations = useConversations()
  const openChat = useChatStore((s) => s.openChat)
  const navigate = useNavigate()
  const [open, setOpen] = useState(false)
  const [tab, setTab] = useState('all')
  const [query, setQuery] = useState('')

  const unreadCount = conversations.filter((c) => c.unread).length
  const q = query.trim().toLowerCase()
  const shown = tab === 'groups'
    ? []
    : conversations.filter((c) => (tab !== 'unread' || c.unread) && (!q || c.profile?.displayName?.toLowerCase().includes(q)))

  const pick = (userId) => {
    setOpen(false)
    if (isSmallScreen()) {
      navigate(`/messages?c=${userId}`)
    } else {
      openChat(userId)
    }
  }

  const goToMessages = () => setOpen(false)

  return (
    <Popover.Root open={open} onOpenChange={setOpen}>
      <Popover.Trigger
        aria-label={`Tin nhắn${unreadCount ? `, ${unreadCount} chưa đọc` : ''}`}
        title="Tin nhắn"
        className={cn('icon-btn relative', open && 'bg-brand-soft text-brand hover:bg-brand-soft')}
      >
        <MessageCircle size={20} fill={open ? 'currentColor' : 'none'} />
        {unreadCount > 0 && (
          <span className="absolute -top-0.5 -right-0.5 grid h-[18px] min-w-[18px] place-items-center rounded-full bg-danger px-1 text-[11px] font-bold text-white">
            {unreadCount > 9 ? '9+' : unreadCount}
          </span>
        )}
      </Popover.Trigger>

      <Popover.Portal>
        <Popover.Content
          align="end"
          sideOffset={8}
          collisionPadding={8}
          className="pop z-40 flex max-h-[calc(100vh-80px)] w-[360px] max-w-[calc(100vw-16px)] flex-col animate-in fade-in zoom-in-95"
        >
          <div className="flex items-center justify-between px-4 pt-3 pb-2">
            <h2 className="text-2xl font-bold">Đoạn chat</h2>
            <div className="flex items-center text-muted">
              <button type="button" aria-label="Tùy chọn" onClick={() => comingSoon('Tùy chọn đoạn chat')} className="grid size-8 place-items-center rounded-full hover:bg-hover"><Ellipsis size={18} /></button>
              <Link to="/messages" onClick={goToMessages} aria-label="Mở trang Tin nhắn" title="Xem tất cả trong Tin nhắn" className="grid size-8 place-items-center rounded-full hover:bg-hover"><Maximize2 size={16} /></Link>
              <button type="button" aria-label="Tin nhắn mới" onClick={() => comingSoon('Tin nhắn mới')} className="grid size-8 place-items-center rounded-full hover:bg-hover"><SquarePen size={17} /></button>
            </div>
          </div>

          <div className="px-4 pb-2">
            <label className="flex h-9 items-center gap-2 rounded-full bg-surface-2 px-3 text-muted focus-within:ring-2 focus-within:ring-brand/40">
              <Search size={16} className="shrink-0" />
              <input
                value={query}
                onChange={(event) => setQuery(event.target.value)}
                placeholder="Tìm kiếm đoạn chat"
                aria-label="Tìm kiếm đoạn chat"
                className="w-full bg-transparent text-[15px] text-ink outline-none placeholder:text-muted"
              />
            </label>
          </div>

          <div className="flex items-center gap-1 px-4 pb-2" role="tablist" aria-label="Lọc đoạn chat">
            {TABS.map(({ value, label }) => (
              <button
                key={value}
                type="button"
                role="tab"
                aria-selected={tab === value}
                onClick={() => setTab(value)}
                className={cn('h-9 rounded-full px-3 text-[15px] font-semibold transition-colors', tab === value ? 'bg-brand-soft text-brand-ink' : 'text-ink hover:bg-hover')}
              >
                {label}
              </button>
            ))}
            <button type="button" aria-label="Bộ lọc khác" onClick={() => comingSoon('Bộ lọc đoạn chat')} className="grid size-9 place-items-center rounded-full text-ink hover:bg-hover">
              <Ellipsis size={18} />
            </button>
          </div>

          <ul className="scroll-thin min-h-0 flex-1 overflow-y-auto px-2 pb-1">
            {conversations.length === 0 && tab !== 'groups' && (
              <li className="px-4 py-8 text-center text-sm text-muted">Kết bạn để bắt đầu trò chuyện.</li>
            )}
            {tab === 'groups' && <li className="px-4 py-8 text-center text-sm text-muted">Bạn chưa tham gia nhóm chat nào.</li>}
            {tab !== 'groups' && conversations.length > 0 && shown.length === 0 && (
              <li className="px-4 py-8 text-center text-sm text-muted">{q ? 'Không tìm thấy đoạn chat nào.' : 'Không có tin nhắn chưa đọc.'}</li>
            )}
            {shown.map((conversation) => (
              <li key={conversation.userId}>
                <ConversationRow conversation={conversation} onClick={() => pick(conversation.userId)} />
              </li>
            ))}
          </ul>

          <Link
            to="/messages"
            onClick={goToMessages}
            className="block border-t border-line py-3 text-center text-[15px] font-semibold text-brand hover:underline"
          >
            Xem tất cả trong Tin nhắn
          </Link>
        </Popover.Content>
      </Popover.Portal>
    </Popover.Root>
  )
}

export default ChatMenu
