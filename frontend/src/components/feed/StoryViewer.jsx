import { useState } from 'react'
import { Dialog } from 'radix-ui'
import { ChevronLeft, ChevronRight, Trash2, X } from 'lucide-react'
import UserAvatar from '@/components/common/UserAvatar'
import { visibilityOf } from '@/data/visibility'
import { formatRelative } from '@/utils/formatDate'

function StoryViewer({ group, profile, isOwner, onDelete, onClose }) {
  const [index, setIndex] = useState(0)
  const story = group.items[index]
  const visibility = visibilityOf(story.visibility)
  const hasPrevious = index > 0
  const hasNext = index < group.items.length - 1

  return (
    <Dialog.Root open onOpenChange={(open) => !open && onClose()}>
      <Dialog.Portal>
        <Dialog.Overlay className="fixed inset-0 z-50 bg-black/90" />
        <Dialog.Content className="fixed top-1/2 left-1/2 z-50 aspect-9/16 h-[min(90vh,720px)] max-w-[calc(100vw-16px)] -translate-x-1/2 -translate-y-1/2 overflow-hidden rounded-2xl bg-black text-white">
          <Dialog.Title className="sr-only">Tin của {profile?.displayName ?? 'người dùng'}</Dialog.Title>
          <Dialog.Description className="sr-only">{story.caption ?? 'Tin dạng ảnh'}</Dialog.Description>
          <img src={story.media?.url} alt={story.caption ?? ''} className="size-full object-contain" />

          <div className="absolute inset-x-0 top-0 flex items-center gap-3 bg-linear-to-b from-black/70 to-transparent p-3">
            <UserAvatar name={profile?.displayName} src={profile?.avatarUrl} />
            <div className="min-w-0 flex-1">
              <p className="truncate text-sm font-semibold">{profile?.displayName ?? 'Người dùng'}</p>
              <p className="flex items-center gap-1 text-xs text-muted">
                {formatRelative(story.createdAt)} · <visibility.icon size={12} aria-label={visibility.label} />
              </p>
            </div>
            {isOwner && (
              <button type="button" aria-label="Xóa tin" onClick={() => onDelete(story.storyId)} className="rounded-full p-2 hover:bg-hover">
                <Trash2 size={18} />
              </button>
            )}
            <Dialog.Close aria-label="Đóng" className="rounded-full p-2 hover:bg-hover"><X size={18} /></Dialog.Close>
          </div>

          {story.caption && <p className="absolute inset-x-0 bottom-0 bg-black/60 p-3 text-center text-sm">{story.caption}</p>}

          {hasPrevious && (
            <button type="button" aria-label="Tin trước" onClick={() => setIndex(index - 1)} className="absolute top-1/2 left-2 -translate-y-1/2 rounded-full bg-black/50 p-2">
              <ChevronLeft size={20} />
            </button>
          )}
          {hasNext && (
            <button type="button" aria-label="Tin sau" onClick={() => setIndex(index + 1)} className="absolute top-1/2 right-2 -translate-y-1/2 rounded-full bg-black/50 p-2">
              <ChevronRight size={20} />
            </button>
          )}
        </Dialog.Content>
      </Dialog.Portal>
    </Dialog.Root>
  )
}

export default StoryViewer
