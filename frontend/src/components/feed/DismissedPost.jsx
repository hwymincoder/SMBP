import { EyeOff, Flag, Clock } from 'lucide-react'
import { Button } from '@/components/ui/button'

const CONTENT = {
  HIDDEN: { icon: EyeOff, title: 'Đã ẩn bài viết', text: 'Bạn sẽ thấy ít bài viết như thế này hơn.' },
  REPORTED: { icon: Flag, title: 'Cảm ơn bạn đã báo cáo', text: 'Bài viết đã được ẩn khỏi bảng tin của bạn.' },
  SNOOZED: { icon: Clock, title: 'Đã tạm ẩn trong 30 ngày', text: 'Bạn sẽ không thấy bài viết của người này trong 30 ngày.' },
}

function DismissedPost({ kind, authorName, busy, onUndo, onSnooze }) {
  const content = CONTENT[kind]
  const Icon = content.icon
  const title = kind === 'SNOOZED' ? `Đã tạm ẩn ${authorName ?? 'người này'} trong 30 ngày` : content.title

  return (
    <article role="status" className="card flex flex-col gap-3 px-4 py-3 text-sm">
      <div className="flex items-start gap-3">
        <Icon size={18} className="mt-0.5 shrink-0 text-muted" />
        <div className="min-w-0 flex-1">
          <p className="font-semibold">{title}</p>
          <p className="text-xs text-muted">{content.text}</p>
        </div>
        {onUndo && <Button size="sm" variant="secondary" disabled={busy} onClick={onUndo}>Hoàn tác</Button>}
      </div>
      {onSnooze && (
        <button type="button" disabled={busy} onClick={onSnooze} className="self-start text-xs font-semibold text-brand hover:underline">
          Tạm ẩn {authorName ?? 'người này'} trong 30 ngày
        </button>
      )}
    </article>
  )
}

export default DismissedPost
