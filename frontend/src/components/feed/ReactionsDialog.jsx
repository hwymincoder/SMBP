import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { Dialog } from 'radix-ui'
import { X } from 'lucide-react'
import * as reactionApi from '@/api/reactionApi'
import UserAvatar from '@/components/common/UserAvatar'
import useProfileStore from '@/store/profileSlice'
import { getErrorMessage } from '@/utils/apiError'
import { REACTIONS, reactionOf } from '@/utils/reactions'
import { cn } from '@/lib/utils'

const PAGE_SIZE = 20

function FilterTab({ active, onClick, children }) {
  return (
    <button
      type="button"
      role="tab"
      aria-selected={active}
      onClick={onClick}
      className={cn(
        'relative h-10 shrink-0 rounded-t-lg px-3 text-sm font-semibold transition-colors hover:bg-hover',
        active ? 'text-brand after:absolute after:inset-x-1 after:bottom-0 after:h-[3px] after:rounded-t after:bg-brand' : 'text-muted',
      )}
    >
      {children}
    </button>
  )
}

function ReactionsDialog({ targetType, targetId, summary, onClose }) {
  const profiles = useProfileStore((s) => s.profiles)
  const ensureProfiles = useProfileStore((s) => s.ensureProfiles)
  const [filter, setFilter] = useState(null)
  const [page, setPage] = useState({ filter: undefined, items: [], nextCursor: null })
  const [error, setError] = useState(null)

  useEffect(() => {
    let active = true
    reactionApi.getReactions({ targetType, targetId, type: filter ?? undefined, limit: PAGE_SIZE })
      .then(({ data }) => {
        if (active) {
          setPage({ filter, items: data.items, nextCursor: data.nextCursor })
          ensureProfiles(data.items.map((item) => item.userId))
        }
      })
      .catch((loadError) => active && setError(getErrorMessage(loadError)))
    return () => {
      active = false
    }
  }, [targetType, targetId, filter, ensureProfiles])

  const loadMore = async () => {
    try {
      const { data } = await reactionApi.getReactions({ targetType, targetId, type: filter ?? undefined, cursor: page.nextCursor, limit: PAGE_SIZE })
      setPage((current) => ({ ...current, items: [...current.items, ...data.items], nextCursor: data.nextCursor }))
      ensureProfiles(data.items.map((item) => item.userId))
    } catch (loadError) {
      setError(getErrorMessage(loadError))
    }
  }

  const loading = page.filter !== filter && !error
  const available = REACTIONS.filter((reaction) => summary.counts[reaction.type] > 0)

  return (
    <Dialog.Root open onOpenChange={(open) => !open && onClose()}>
      <Dialog.Portal>
        <Dialog.Overlay className="fixed inset-0 z-50 bg-black/50 animate-in fade-in" />
        <Dialog.Content className="fixed top-1/2 left-1/2 z-50 flex max-h-[min(80vh,560px)] w-[calc(100%-32px)] max-w-md -translate-x-1/2 -translate-y-1/2 flex-col pop animate-in fade-in zoom-in-95">
          <div className="flex items-center justify-between px-4 pt-3">
            <Dialog.Title className="text-base font-semibold">Cảm xúc</Dialog.Title>
            <Dialog.Close aria-label="Đóng" className="rounded-full p-2 text-muted hover:bg-hover"><X size={18} /></Dialog.Close>
          </div>
          <Dialog.Description className="sr-only">Những người đã bày tỏ cảm xúc</Dialog.Description>

          <div role="tablist" aria-label="Lọc theo cảm xúc" className="scroll-thin flex gap-1 overflow-x-auto border-b border-line px-3">
            <FilterTab active={filter === null} onClick={() => setFilter(null)}>Tất cả {summary.total}</FilterTab>
            {available.map((reaction) => (
              <FilterTab key={reaction.type} active={filter === reaction.type} onClick={() => setFilter(reaction.type)}>
                <span aria-label={reaction.label}>{reaction.emoji}</span> {summary.counts[reaction.type]}
              </FilterTab>
            ))}
          </div>

          <div className="scroll-thin flex-1 overflow-y-auto p-2">
            {error && <p role="alert" className="p-2 text-sm text-danger">{error}</p>}
            {loading && <p className="p-4 text-center text-sm text-muted">Đang tải...</p>}
            {!loading && !error && page.items.length === 0 && <p className="p-4 text-center text-sm text-muted">Chưa có ai bày tỏ cảm xúc.</p>}
            {!loading && page.items.map((item) => {
              const profile = profiles[item.userId]
              return (
                <Link key={item.userId} to={`/users/${item.userId}`} className="flex items-center gap-3 rounded-lg p-2 hover:bg-hover">
                  <span className="relative">
                    <UserAvatar name={profile?.displayName} src={profile?.avatarUrl} />
                    <span className="absolute -right-1 -bottom-1 text-sm">{reactionOf(item.reactionType)?.emoji}</span>
                  </span>
                  <span className="min-w-0 truncate text-sm font-semibold">{profile?.displayName ?? 'Người dùng'}</span>
                </Link>
              )
            })}
            {!loading && page.nextCursor && (
              <button type="button" onClick={loadMore} className="w-full rounded-lg p-2 text-sm font-semibold text-muted hover:bg-hover">Xem thêm</button>
            )}
          </div>
        </Dialog.Content>
      </Dialog.Portal>
    </Dialog.Root>
  )
}

export default ReactionsDialog
