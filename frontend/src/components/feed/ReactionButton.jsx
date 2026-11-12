import { useState } from 'react'
import { ThumbsUp } from 'lucide-react'
import * as reactionApi from '@/api/reactionApi'
import { REACTIONS, applyReaction, reactionOf } from '@/utils/reactions'
import { cn } from '@/lib/utils'

function ReactionButton({ targetType, targetId, summary, onChange, compact = false }) {
  const [saving, setSaving] = useState(false)
  const current = reactionOf(summary.viewerReaction)

  const choose = async (type) => {
    if (saving) {
      return
    }
    const next = summary.viewerReaction === type ? null : type
    const previous = summary
    onChange(applyReaction(summary, next))
    setSaving(true)
    try {
      await reactionApi.react({ targetType, targetId, reactionType: type })
    } catch {
      onChange(previous)
    } finally {
      setSaving(false)
    }
  }

  return (
    <div className={cn('group relative', !compact && 'flex-1')}>
      <div
        role="menu"
        aria-label="Chọn cảm xúc"
        className={cn(
          'invisible absolute bottom-full z-10 flex gap-1 rounded-full border border-line bg-surface p-1 shadow-xl opacity-0 transition-opacity group-focus-within:visible group-focus-within:opacity-100 group-hover:visible group-hover:opacity-100',
          compact ? 'left-0' : 'left-2',
        )}
      >
        {REACTIONS.map((reaction) => (
          <button
            key={reaction.type}
            type="button"
            role="menuitem"
            aria-label={reaction.label}
            title={reaction.label}
            onClick={(event) => {
              event.currentTarget.blur()
              choose(reaction.type)
            }}
            className={cn('grid place-items-center rounded-full transition-transform hover:scale-125', compact ? 'size-7 text-base' : 'size-9 text-xl')}
          >
            {reaction.emoji}
          </button>
        ))}
      </div>
      {compact ? (
        <button
          type="button"
          aria-pressed={Boolean(current)}
          onClick={() => choose(summary.viewerReaction ?? 'LIKE')}
          className={cn('hover:underline', current && 'text-brand')}
        >
          {current?.label ?? 'Thích'}
        </button>
      ) : (
        <button
          type="button"
          aria-pressed={Boolean(current)}
          onClick={() => choose(summary.viewerReaction ?? 'LIKE')}
          className={cn(
            'flex h-10 w-full items-center justify-center gap-2 rounded-lg text-sm font-semibold transition-colors hover:bg-hover',
            current ? 'text-brand' : 'text-muted hover:text-ink',
          )}
        >
          {current ? <span className="text-base">{current.emoji}</span> : <ThumbsUp size={16} />}
          {current?.label ?? 'Thích'}
        </button>
      )}
    </div>
  )
}

export default ReactionButton
