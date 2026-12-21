// Các mảnh giao diện chat dùng chung cho popup trên header, cửa sổ chat nổi và trang Tin nhắn.
import { useState } from 'react'
import { Link } from 'react-router-dom'
import { Image as ImageIcon, PlusCircle, SendHorizontal, Smile, Sticker, ThumbsUp } from 'lucide-react'
import UserAvatar from '@/components/common/UserAvatar'
import { comingSoon } from '@/store/toastSlice'
import { formatRelative } from '@/utils/formatDate'
import { isOnline } from '@/utils/mockProfile'
import { cn } from '@/lib/utils'
import { roundIcon } from './chatUtils'

const GROUP_GAP_MS = 5 * 60_000 // cùng người gửi, cách nhau dưới 5 phút -> chung một cụm bong bóng
const SEPARATOR_GAP_MS = 30 * 60_000 // cách nhau trên 30 phút -> chèn mốc thời gian
const timeFormat = new Intl.DateTimeFormat('vi-VN', { hour: '2-digit', minute: '2-digit' })
const dayFormat = new Intl.DateTimeFormat('vi-VN', { day: 'numeric', month: 'numeric', year: 'numeric' })

function separatorLabel(date) {
  const today = new Date()
  const yesterday = new Date(today.getTime() - 86_400_000)
  const sameDay = (a, b) => a.toDateString() === b.toDateString()
  if (sameDay(date, today)) return `Hôm nay ${timeFormat.format(date)}`
  if (sameDay(date, yesterday)) return `Hôm qua ${timeFormat.format(date)}`
  return `${dayFormat.format(date)} ${timeFormat.format(date)}`
}

const isEmojiOnly = (text) => /^\p{Extended_Pictographic}{1,3}$/u.test(text.trim())

export function PresenceAvatar({ userId, profile, size = 56 }) {
  const dot = Math.max(10, Math.round(size / 4.5))
  return (
    <span className="relative shrink-0">
      <UserAvatar name={profile?.displayName} src={profile?.avatarUrl} size={size} />
      {isOnline(userId) && (
        <span style={{ width: dot, height: dot }} className="absolute right-0 bottom-0 rounded-full bg-online ring-[3px] ring-surface" />
      )}
    </span>
  )
}

// Một dòng trong danh sách đoạn chat: ảnh, tên, "Bạn: ..." · thời gian, chấm chưa đọc hoặc ảnh "đã xem".
export function ConversationRow({ conversation, active, onClick }) {
  const { userId, profile, last, unread } = conversation
  return (
    <button
      type="button"
      onClick={onClick}
      className={cn('flex w-full items-center gap-3 rounded-lg p-2 text-left transition-colors', active ? 'bg-brand-soft' : 'hover:bg-hover')}
    >
      <PresenceAvatar userId={userId} profile={profile} />
      <span className="min-w-0 flex-1">
        <span className={cn('block truncate text-[15px]', unread ? 'font-bold' : 'font-medium')}>{profile?.displayName ?? 'Người dùng'}</span>
        <span className={cn('flex gap-1 text-[13px]', unread ? 'font-semibold text-ink' : 'text-muted')}>
          <span className="truncate">{last ? `${last.mine ? 'Bạn: ' : ''}${last.text}` : ''}</span>
          <span className="shrink-0">· {formatRelative(last?.sentAt)}</span>
        </span>
      </span>
      {unread ? (
        <span aria-label="Chưa đọc" className="size-3 shrink-0 rounded-full bg-brand" />
      ) : (
        last?.mine && <UserAvatar name={profile?.displayName} src={profile?.avatarUrl} size={16} className="text-[8px] opacity-80" />
      )}
    </button>
  )
}

function Bubble({ message, position, theirProfile, showAvatar, compact }) {
  const emoji = isEmojiOnly(message.text)
  // Bo góc kiểu cụm: góc phía người gửi nhỏ lại ở giữa cụm để các bong bóng liền nhau.
  const corners = message.mine
    ? { single: '', first: 'rounded-br-[4px]', middle: 'rounded-r-[4px]', last: 'rounded-tr-[4px]' }
    : { single: '', first: 'rounded-bl-[4px]', middle: 'rounded-l-[4px]', last: 'rounded-tl-[4px]' }

  return (
    <div className={cn('flex items-end gap-2', message.mine ? 'justify-end' : 'justify-start')}>
      {!message.mine && (
        <span className="w-7 shrink-0">
          {showAvatar && <UserAvatar name={theirProfile?.displayName} src={theirProfile?.avatarUrl} size={28} />}
        </span>
      )}
      {emoji ? (
        <span title={timeFormat.format(message.sentAt)} className={cn('px-1 leading-none', compact ? 'text-[32px]' : 'text-[40px]')}>
          {message.text}
        </span>
      ) : (
        <p
          title={timeFormat.format(message.sentAt)}
          className={cn(
            'rounded-[18px] px-3 py-2 text-[15px] leading-5 break-words whitespace-pre-wrap',
            compact ? 'max-w-[75%]' : 'max-w-[min(75%,520px)]',
            message.mine ? 'bg-brand text-white' : 'bg-surface-2 text-ink',
            corners[position],
          )}
        >
          {message.text}
        </p>
      )}
    </div>
  )
}

// Khung tin nhắn: phần mở đầu, mốc thời gian, cụm bong bóng, dấu "đã xem".
export function Thread({ messages, theirProfile, theirId, compact = false }) {
  const rows = []
  messages.forEach((message, index) => {
    const prev = messages[index - 1]
    const next = messages[index + 1]
    if (!prev || message.sentAt - prev.sentAt > SEPARATOR_GAP_MS) {
      rows.push({ separator: separatorLabel(message.sentAt), key: `sep-${message.id}` })
    }
    const joinsPrev = prev && prev.mine === message.mine && message.sentAt - prev.sentAt < GROUP_GAP_MS
    const joinsNext = next && next.mine === message.mine && next.sentAt - message.sentAt < GROUP_GAP_MS
    const position = joinsPrev && joinsNext ? 'middle' : joinsPrev ? 'last' : joinsNext ? 'first' : 'single'
    rows.push({ message, position, showAvatar: !joinsNext, key: message.id, gapBefore: !joinsPrev })
  })
  const last = messages[messages.length - 1]

  return (
    <div className={cn('flex flex-col gap-0.5 pb-2', compact ? 'px-2' : 'px-4')}>
      <div className={cn('flex flex-col items-center text-center', compact ? 'py-5' : 'py-8')}>
        <UserAvatar name={theirProfile?.displayName} src={theirProfile?.avatarUrl} size={compact ? 52 : 64} />
        <p className="mt-2 text-[17px] font-bold">{theirProfile?.displayName ?? 'Người dùng'}</p>
        <p className="text-[13px] text-muted">Các bạn là bạn bè trên SMBP</p>
        {!compact && (
          <Link to={`/users/${theirId}`} className="mt-3 rounded-md bg-soft px-3 py-1.5 text-[13px] font-semibold transition-colors hover:bg-line">
            Xem trang cá nhân
          </Link>
        )}
      </div>

      {rows.map((row) =>
        row.separator ? (
          <p key={row.key} className="py-3 text-center text-xs font-medium text-muted">{row.separator}</p>
        ) : (
          <div key={row.key} className={row.gapBefore ? 'mt-1.5' : undefined}>
            <Bubble message={row.message} position={row.position} theirProfile={theirProfile} showAvatar={row.showAvatar} compact={compact} />
          </div>
        ),
      )}

      {last?.mine && (
        <div className="mt-1 flex justify-end pr-0.5" aria-label="Đã xem">
          <UserAvatar name={theirProfile?.displayName} src={theirProfile?.avatarUrl} size={14} className="text-[7px]" />
        </div>
      )}
    </div>
  )
}

// Ô nhập tin: trống thì nút bên phải là 👍, có chữ thì thành nút gửi.
export function Composer({ onSend, compact = false, autoFocus = false }) {
  const [text, setText] = useState('')

  const send = (value) => {
    const trimmed = value.trim()
    if (!trimmed) return
    onSend(trimmed)
    setText('')
  }

  const icon = compact ? 'size-8' : undefined
  const iconSize = compact ? 18 : 20

  return (
    <form
      onSubmit={(event) => {
        event.preventDefault()
        send(text)
      }}
      className={cn('flex items-center gap-0.5', compact ? 'px-1.5 py-2' : 'gap-1 px-3 py-3')}
    >
      <button type="button" aria-label="Thêm" onClick={() => comingSoon('Đính kèm')} className={cn(roundIcon, icon)}><PlusCircle size={iconSize} /></button>
      <button type="button" aria-label="Gửi ảnh" onClick={() => comingSoon('Gửi ảnh')} className={cn(roundIcon, icon, !compact && 'hidden sm:grid')}><ImageIcon size={iconSize} /></button>
      <button type="button" aria-label="Nhãn dán" onClick={() => comingSoon('Nhãn dán')} className={cn(roundIcon, icon, compact ? 'hidden' : 'hidden sm:grid')}><Sticker size={iconSize} /></button>

      <label className="ml-1 flex h-9 min-w-0 flex-1 items-center rounded-full bg-surface-2 pr-1 pl-3">
        <input
          value={text}
          onChange={(event) => setText(event.target.value)}
          placeholder="Aa"
          aria-label="Nhập tin nhắn"
          autoFocus={autoFocus}
          className="h-full min-w-0 flex-1 bg-transparent text-[15px] text-ink outline-none placeholder:text-muted"
        />
        <button type="button" aria-label="Biểu tượng cảm xúc" onClick={() => comingSoon('Biểu tượng cảm xúc')} className="grid size-7 place-items-center rounded-full text-brand hover:bg-hover">
          <Smile size={19} />
        </button>
      </label>

      {text.trim() ? (
        <button type="submit" aria-label="Gửi" className={cn(roundIcon, icon)}><SendHorizontal size={iconSize} /></button>
      ) : (
        <button type="button" aria-label="Gửi lượt thích" onClick={() => send('👍')} className={cn(roundIcon, icon)}>
          <ThumbsUp size={iconSize} fill="currentColor" />
        </button>
      )}
    </form>
  )
}
