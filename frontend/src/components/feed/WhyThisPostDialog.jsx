import { useEffect, useState } from 'react'
import { Dialog } from 'radix-ui'
import { X } from 'lucide-react'
import * as feedApi from '@/api/feedApi'
import { getErrorMessage } from '@/utils/apiError'
import { FEATURE_LABELS, HEAD_LABELS, reasonText } from '@/utils/feedReasons'
import { cn } from '@/lib/utils'

const percent = (value) => `${Math.round(value * 100)}%`

function WhyThisPostDialog({ postId, authorName, onClose }) {
  const [explanation, setExplanation] = useState(null)
  const [error, setError] = useState(null)

  useEffect(() => {
    let active = true
    feedApi.getExplanation(postId)
      .then(({ data }) => active && setExplanation(data))
      .catch((loadError) => active && setError(getErrorMessage(loadError)))
    return () => {
      active = false
    }
  }, [postId])

  const reasons = (explanation?.reasons ?? []).map((reason) => reasonText(reason, authorName)).filter(Boolean)
  const factors = explanation?.factors ?? []
  const strongest = Math.max(...factors.map((factor) => Math.abs(factor.impact)), 1e-6)

  return (
    <Dialog.Root open onOpenChange={(open) => !open && onClose()}>
      <Dialog.Portal>
        <Dialog.Overlay className="fixed inset-0 z-50 bg-black/50 animate-in fade-in" />
        <Dialog.Content className="scroll-thin fixed top-1/2 left-1/2 z-50 max-h-[min(85vh,640px)] w-[calc(100%-32px)] max-w-md -translate-x-1/2 -translate-y-1/2 overflow-y-auto pop animate-in fade-in zoom-in-95 p-4">
          <div className="flex items-center justify-between">
            <Dialog.Title className="text-base font-semibold">Tại sao bạn thấy bài viết này?</Dialog.Title>
            <Dialog.Close aria-label="Đóng" className="rounded-full p-2 text-muted hover:bg-hover"><X size={18} /></Dialog.Close>
          </div>
          <Dialog.Description className="mt-1 text-xs text-muted">
            Bảng tin được sắp xếp theo dự đoán bạn sẽ làm gì với từng bài viết. Dự đoán học từ cách bạn tương tác.
          </Dialog.Description>

          {error && <p role="alert" className="mt-4 text-sm text-danger">{error}</p>}
          {!error && !explanation && <p role="status" className="mt-4 text-sm text-muted">Đang tải...</p>}

          {explanation && (
            <>
              <ul aria-label="Lý do" className="mt-4 flex flex-col gap-2 text-sm">
                {reasons.map((text) => (
                  <li key={text} className="rounded-lg bg-surface-2 px-3 py-2">{text}</li>
                ))}
              </ul>

              <h3 className="mt-5 text-sm font-semibold">Khả năng bạn sẽ</h3>
              <dl className="mt-2 grid grid-cols-2 gap-2 text-sm">
                {Object.entries(explanation.probabilities).map(([head, value]) => (
                  <div key={head} className="rounded-lg border border-line px-3 py-2">
                    <dt className="text-xs text-muted">{HEAD_LABELS[head] ?? head}</dt>
                    <dd className="font-semibold">{percent(value)}</dd>
                  </div>
                ))}
              </dl>

              {factors.length > 0 && (
                <>
                  <h3 className="mt-5 text-sm font-semibold">Yếu tố ảnh hưởng nhiều nhất</h3>
                  <ul aria-label="Yếu tố ảnh hưởng" className="mt-2 flex flex-col gap-2">
                    {factors.map((factor) => (
                      <li key={factor.feature} className="text-xs">
                        <div className="flex justify-between gap-2">
                          <span>{FEATURE_LABELS[factor.feature] ?? factor.feature}</span>
                          <span className={factor.impact >= 0 ? 'text-emerald-400' : 'text-danger'}>
                            {factor.impact >= 0 ? 'Đẩy lên' : 'Kéo xuống'}
                          </span>
                        </div>
                        <div className="mt-1 h-1.5 rounded-full bg-surface-2">
                          <div
                            className={cn('h-full rounded-full', factor.impact >= 0 ? 'bg-emerald-400' : 'bg-red-400')}
                            style={{ width: `${Math.max(4, (Math.abs(factor.impact) / strongest) * 100)}%` }}
                          />
                        </div>
                      </li>
                    ))}
                  </ul>
                </>
              )}

              <p className="mt-5 text-xs text-muted">
                Ẩn bài viết hoặc tạm ẩn một người sẽ giúp bảng tin hiện ít nội dung tương tự hơn.
              </p>
            </>
          )}
        </Dialog.Content>
      </Dialog.Portal>
    </Dialog.Root>
  )
}

export default WhyThisPostDialog
