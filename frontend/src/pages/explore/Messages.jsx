import { useEffect, useRef, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { ArrowLeft, Bell, BellOff, ChevronDown, Ellipsis, Info, Phone, Search, SquarePen, ThumbsUp, UserRound, Video } from 'lucide-react'
import { Composer, ConversationRow, PresenceAvatar, Thread } from '@/components/chat/ChatParts'
import { roundIcon, statusText } from '@/components/chat/chatUtils'
import { SHARED_MEDIA } from '@/data/messages'
import useConversations from '@/hooks/useConversations'
import useChatStore from '@/store/chatSlice'
import { comingSoon } from '@/store/toastSlice'
import { cn } from '@/lib/utils'

const TABS = [
  { value: 'all', label: 'Tất cả' },
  { value: 'unread', label: 'Chưa đọc' },
  { value: 'groups', label: 'Nhóm' },
]

/* ------------------------------------------------------------------ danh sách đoạn chat */

function ConversationList({ conversations, activeId, onSelect, className }) {
  const [query, setQuery] = useState('')
  const [tab, setTab] = useState('all')

  const q = query.trim().toLowerCase()
  const shown = tab === 'groups'
    ? []
    : conversations.filter((c) => (tab !== 'unread' || c.unread) && (!q || c.profile?.displayName?.toLowerCase().includes(q)))

  return (
    <aside className={cn('flex min-h-0 flex-col border-r border-line bg-surface', className)}>
      <div className="flex items-center justify-between px-4 pt-4 pb-2">
        <h1 className="text-2xl font-bold">Đoạn chat</h1>
        <div className="flex gap-2">
          <button type="button" aria-label="Tùy chọn" onClick={() => comingSoon('Tùy chọn đoạn chat')} className="icon-btn size-9"><Ellipsis size={18} /></button>
          <button type="button" aria-label="Tin nhắn mới" onClick={() => comingSoon('Tin nhắn mới')} className="icon-btn size-9"><SquarePen size={17} /></button>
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

      <div className="flex gap-1 px-4 pb-2" role="tablist" aria-label="Lọc đoạn chat">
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
      </div>

      <ul className="scroll-thin min-h-0 flex-1 overflow-y-auto px-2 pb-2">
        {conversations.length === 0 && tab !== 'groups' && (
          <li className="px-4 py-10 text-center text-sm text-muted">
            Kết bạn để bắt đầu trò chuyện.
            <Link to="/users/search" className="mt-2 block font-semibold text-brand hover:underline">Tìm bạn bè</Link>
          </li>
        )}
        {tab === 'groups' && <li className="px-4 py-10 text-center text-sm text-muted">Bạn chưa tham gia nhóm chat nào.</li>}
        {tab !== 'groups' && conversations.length > 0 && shown.length === 0 && (
          <li className="px-4 py-10 text-center text-sm text-muted">{q ? 'Không tìm thấy đoạn chat nào.' : 'Không có tin nhắn chưa đọc.'}</li>
        )}
        {shown.map((conversation) => (
          <li key={conversation.userId}>
            <ConversationRow conversation={conversation} active={activeId === conversation.userId} onClick={() => onSelect(conversation.userId)} />
          </li>
        ))}
      </ul>
    </aside>
  )
}

/* ------------------------------------------------------------------ khung chat */

function ChatPanel({ conversation, onSend, onBack, infoOpen, onToggleInfo, className }) {
  const scroller = useRef(null)
  const userId = conversation?.userId
  const count = conversation?.messages.length

  useEffect(() => {
    scroller.current?.scrollTo({ top: scroller.current.scrollHeight })
  }, [userId, count])

  if (!conversation) {
    return (
      <section className={cn('flex items-center justify-center bg-surface text-center', className)}>
        <p className="text-muted">Chọn một đoạn chat để bắt đầu.</p>
      </section>
    )
  }

  const { profile, messages } = conversation

  return (
    <section className={cn('flex min-h-0 min-w-0 flex-col bg-surface', className)}>
      <header className="flex h-16 shrink-0 items-center gap-2 px-2 shadow-[0_1px_2px_rgb(0_0_0/0.1)] sm:px-3">
        <button type="button" aria-label="Quay lại danh sách" onClick={onBack} className={cn(roundIcon, 'md:hidden')}><ArrowLeft size={20} /></button>
        <Link to={`/users/${userId}`} className="flex min-w-0 flex-1 items-center gap-2.5 rounded-lg p-1 transition-colors hover:bg-hover">
          <PresenceAvatar userId={userId} profile={profile} size={40} />
          <span className="min-w-0">
            <span className="block truncate text-[15px] font-semibold">{profile?.displayName ?? 'Người dùng'}</span>
            <span className="block text-xs text-muted">{statusText(userId)}</span>
          </span>
        </Link>
        <button type="button" aria-label="Gọi thoại" onClick={() => comingSoon('Gọi thoại')} className={roundIcon}><Phone size={20} /></button>
        <button type="button" aria-label="Gọi video" onClick={() => comingSoon('Gọi video')} className={roundIcon}><Video size={21} /></button>
        <button
          type="button"
          aria-label="Thông tin về đoạn chat"
          aria-pressed={infoOpen}
          onClick={onToggleInfo}
          className={cn(roundIcon, 'hidden xl:grid', infoOpen && 'bg-brand-soft')}
        >
          <Info size={20} />
        </button>
      </header>

      <div ref={scroller} className="scroll-thin min-h-0 flex-1 overflow-y-auto">
        <Thread messages={messages} theirProfile={profile} theirId={userId} />
      </div>

      <Composer onSend={onSend} />
    </section>
  )
}

/* ------------------------------------------------------------------ thông tin đoạn chat */

function InfoSection({ title, children, defaultOpen = false }) {
  return (
    <details open={defaultOpen} className="group">
      <summary className="flex h-11 cursor-pointer list-none items-center justify-between rounded-lg px-2 text-[15px] font-semibold transition-colors hover:bg-hover [&::-webkit-details-marker]:hidden">
        {title}
        <ChevronDown size={18} className="text-muted transition-transform group-open:rotate-180" />
      </summary>
      <div className="pb-2">{children}</div>
    </details>
  )
}

function InfoRow({ children, onClick, danger }) {
  return (
    <button type="button" onClick={onClick} className={cn('flex h-10 w-full items-center gap-3 rounded-lg px-2 text-left text-[15px] font-medium transition-colors hover:bg-hover', danger && 'text-danger')}>
      {children}
    </button>
  )
}

function InfoPanel({ conversation }) {
  const { userId, profile } = conversation
  const [muted, setMuted] = useState(false)

  return (
    <aside className="scroll-thin hidden min-h-0 w-[320px] shrink-0 overflow-y-auto border-l border-line bg-surface px-2 xl:block">
      <div className="flex flex-col items-center px-2 pt-6 pb-4 text-center">
        <PresenceAvatar userId={userId} profile={profile} size={72} />
        <p className="mt-3 text-[17px] font-bold">{profile?.displayName ?? 'Người dùng'}</p>
        <p className="text-[13px] text-muted">{statusText(userId)}</p>

        <div className="mt-4 flex gap-6">
          <Link to={`/users/${userId}`} className="flex w-16 flex-col items-center gap-1 text-xs">
            <span className="icon-btn size-9"><UserRound size={17} /></span>
            Trang cá nhân
          </Link>
          <button type="button" onClick={() => setMuted(!muted)} aria-pressed={muted} className="flex w-16 flex-col items-center gap-1 text-xs">
            <span className="icon-btn size-9">{muted ? <BellOff size={17} /> : <Bell size={17} />}</span>
            {muted ? 'Bật âm' : 'Tắt âm'}
          </button>
          <button type="button" onClick={() => comingSoon('Tìm kiếm trong đoạn chat')} className="flex w-16 flex-col items-center gap-1 text-xs">
            <span className="icon-btn size-9"><Search size={17} /></span>
            Tìm kiếm
          </button>
        </div>
      </div>

      <InfoSection title="Thông tin về đoạn chat">
        <InfoRow onClick={() => comingSoon('Tin nhắn đã ghim')}>Xem tin nhắn đã ghim</InfoRow>
      </InfoSection>
      <InfoSection title="Tùy chỉnh đoạn chat">
        <InfoRow onClick={() => comingSoon('Đổi chủ đề')}><span className="size-5 rounded-full bg-brand" /> Đổi chủ đề</InfoRow>
        <InfoRow onClick={() => comingSoon('Biểu tượng cảm xúc nhanh')}><ThumbsUp size={18} className="text-brand" fill="currentColor" /> Thay đổi biểu tượng cảm xúc</InfoRow>
        <InfoRow onClick={() => comingSoon('Biệt danh')}><span className="w-5 text-center font-bold">Aa</span> Chỉnh sửa biệt danh</InfoRow>
      </InfoSection>
      <InfoSection title="File phương tiện" defaultOpen>
        <div className="grid grid-cols-3 gap-1 px-2">
          {SHARED_MEDIA.map((src) => (
            <button key={src} type="button" onClick={() => comingSoon('Xem ảnh')} className="overflow-hidden rounded-md">
              <img src={src} alt="" loading="lazy" className="aspect-square w-full object-cover transition-transform hover:scale-105" />
            </button>
          ))}
        </div>
      </InfoSection>
      <InfoSection title="Quyền riêng tư và hỗ trợ">
        <InfoRow onClick={() => comingSoon('Hạn chế')}>Hạn chế</InfoRow>
        <InfoRow onClick={() => comingSoon('Chặn')}>Chặn</InfoRow>
        <InfoRow onClick={() => comingSoon('Báo cáo')} danger>Báo cáo</InfoRow>
      </InfoSection>
    </aside>
  )
}

/* ------------------------------------------------------------------ trang */

function Messages() {
  const conversations = useConversations()
  const send = useChatStore((s) => s.send)
  const markRead = useChatStore((s) => s.markRead)
  const closeAll = useChatStore((s) => s.closeAll)
  const [params, setParams] = useSearchParams()
  const requested = params.get('c')
  const [mobileChat, setMobileChat] = useState(Boolean(requested))
  const [infoOpen, setInfoOpen] = useState(true)

  const activeId = conversations.some((c) => c.userId === requested) ? requested : conversations[0]?.userId
  const active = conversations.find((c) => c.userId === activeId)

  // Vào trang Tin nhắn thì đóng các cửa sổ chat nổi; đoạn chat đang mở coi như đã đọc.
  useEffect(() => {
    closeAll()
  }, [closeAll])

  useEffect(() => {
    if (activeId) markRead(activeId)
  }, [activeId, markRead])

  const select = (userId) => {
    setParams({ c: userId }, { replace: true })
    setMobileChat(true)
  }

  return (
    <div className="flex h-[calc(100dvh-64px-80px)] lg:h-[calc(100dvh-64px)]">
      <ConversationList
        conversations={conversations}
        activeId={activeId}
        onSelect={select}
        className={cn('w-full md:w-[340px] md:shrink-0 xl:w-[360px]', mobileChat && 'hidden md:flex')}
      />
      <ChatPanel
        conversation={active}
        onSend={(text) => send(activeId, text)}
        onBack={() => setMobileChat(false)}
        infoOpen={infoOpen}
        onToggleInfo={() => setInfoOpen(!infoOpen)}
        className={cn('flex-1', !mobileChat && 'hidden md:flex')}
      />
      {active && infoOpen && <InfoPanel conversation={active} />}
    </div>
  )
}

export default Messages
