import { useEffect, useState } from 'react'
import StatusMessage from '@/components/common/StatusMessage'
import NotificationItem from '@/components/layout/NotificationItem'
import PageColumns from '@/components/layout/PageColumns'
import { Button } from '@/components/ui/button'
import useLoadOnScroll from '@/hooks/useLoadOnScroll'
import useOpenNotification from '@/hooks/useOpenNotification'
import useNotificationStore from '@/store/notificationSlice'
import { getErrorMessage } from '@/utils/apiError'
import { cn } from '@/lib/utils'

function Notifications() {
  const items = useNotificationStore((s) => s.items)
  const nextCursor = useNotificationStore((s) => s.nextCursor)
  const unreadCount = useNotificationStore((s) => s.unreadCount)
  const loading = useNotificationStore((s) => s.loading)
  const error = useNotificationStore((s) => s.error)
  const fetchFirstPage = useNotificationStore((s) => s.fetchFirstPage)
  const fetchNextPage = useNotificationStore((s) => s.fetchNextPage)
  const markAllAsRead = useNotificationStore((s) => s.markAllAsRead)
  const open = useOpenNotification()
  const [unreadOnly, setUnreadOnly] = useState(false)
  const sentinel = useLoadOnScroll(Boolean(nextCursor), fetchNextPage)

  useEffect(() => {
    fetchFirstPage()
  }, [fetchFirstPage])

  const visible = unreadOnly ? items.filter((item) => !item.read) : items

  return (
    <PageColumns>
      <div className="flex items-center justify-between gap-3">
        <h1 className="text-2xl font-bold">Thông báo</h1>
        {unreadCount > 0 && (
          <Button size="sm" variant="secondary" onClick={() => markAllAsRead().catch(() => {})}>Đánh dấu tất cả đã đọc</Button>
        )}
      </div>

      <div className="flex gap-2">
        {[[false, 'Tất cả'], [true, 'Chưa đọc']].map(([value, label]) => (
          <button
            key={label}
            type="button"
            onClick={() => setUnreadOnly(value)}
            className={cn('h-9 rounded-full px-4 text-sm font-semibold transition-colors', unreadOnly === value ? 'bg-brand/20 text-brand' : 'bg-surface hover:bg-hover')}
          >
            {label}
          </button>
        ))}
      </div>

      <StatusMessage
        loading={loading && items.length === 0}
        error={error && getErrorMessage(error)}
        empty={!loading && items.length === 0 && 'Chưa có thông báo nào.'}
      />

      {visible.length > 0 && (
        <ul className="card overflow-hidden">
          {visible.map((notification) => (
            <li key={notification.id}>
              <button type="button" onClick={() => open(notification)} className="flex w-full items-start gap-3 p-4 transition-colors hover:bg-white/5">
                <NotificationItem notification={notification} />
              </button>
            </li>
          ))}
        </ul>
      )}

      <div ref={sentinel} />
    </PageColumns>
  )
}

export default Notifications
