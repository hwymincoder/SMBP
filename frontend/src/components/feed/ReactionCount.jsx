import { useState } from 'react'
import { topReactions } from '@/utils/reactions'
import { cn } from '@/lib/utils'
import ReactionsDialog from './ReactionsDialog'

function ReactionCount({ targetType, targetId, summary, className }) {
  const [open, setOpen] = useState(false)

  if (summary.total === 0) {
    return null
  }
  return (
    <>
      <button
        type="button"
        aria-label={`Xem ${summary.total} người đã bày tỏ cảm xúc`}
        onClick={() => setOpen(true)}
        className={cn('flex items-center gap-1 hover:underline', className)}
      >
        {topReactions(summary.counts).map((reaction) => <span key={reaction.type}>{reaction.emoji}</span>)}
        {summary.total}
      </button>
      {open && <ReactionsDialog targetType={targetType} targetId={targetId} summary={summary} onClose={() => setOpen(false)} />}
    </>
  )
}

export default ReactionCount
