import { Link } from 'react-router-dom'
import { DropdownMenu } from 'radix-ui'
import { Bell } from 'lucide-react'
import useOpenNotification from '@/hooks/useOpenNotification'
import useNotificationStore from '@/store/notificationSlice'
import NotificationItem from './NotificationItem'

function NotificationMenu() {
  const items = useNotificationStore((s) => s.items)
  const unreadCount = useNotificationStore((s) => s.unreadCount)
  const fetchFirstPage = useNotificationStore((s) => s.fetchFirstPage)
  const markAllAsRead = useNotificationStore((s) => s.markAllAsRead)
  const open = useOpenNotification()

  return (
    <DropdownMenu.Root onOpenChange={(next) => next && fetchFirstPage()}>
      <DropdownMenu.Trigger
        aria-label={`Thông báo, ${unreadCount} chưa đọc`}
        className="relative grid size-10 place-items-center rounded-full bg-white/10 text-white outline-none transition-colors hover:bg-white/15 focus-visible:ring-2 focus-visible:ring-brand"
      >
        <Bell size={20} fill="currentColor" />
        {unreadCount > 0 && (
          <span className="absolute -top-1 -right-1 grid h-[18px] min-w-[18px] place-items-center rounded-full bg-danger px-1 text-[10px] font-bold">
            {unreadCount > 99 ? '99+' : unreadCount}
          </span>
        )}
      </DropdownMenu.Trigger>
      <DropdownMenu.Portal>
        <DropdownMenu.Content align="end" sideOffset={8} className="z-40 max-h-[70vh] w-[340px] max-w-[calc(100vw-16px)] overflow-y-auto rounded-lg border border-line bg-app p-2">
          <div className="flex items-center justify-between px-2 py-1">
            <span className="text-sm font-semibold">Thông báo</span>
            {unreadCount > 0 && (
              <button type="button" onClick={() => markAllAsRead().catch(() => {})} className="text-xs font-semibold text-brand hover:underline">
                Đánh dấu đã đọc
              </button>
            )}
          </div>
          {items.length === 0 && <p className="px-2 py-6 text-center text-sm text-muted">Chưa có thông báo nào.</p>}
          {items.slice(0, 8).map((notification) => (
            <DropdownMenu.Item
              key={notification.id}
              onSelect={() => open(notification)}
              className="flex cursor-pointer items-start gap-3 rounded-lg p-2 outline-none data-highlighted:bg-white/10"
            >
              <NotificationItem notification={notification} />
            </DropdownMenu.Item>
          ))}
          <DropdownMenu.Item asChild className="mt-1 block cursor-pointer rounded-lg p-2 text-center text-xs font-semibold text-muted outline-none data-highlighted:bg-white/10">
            <Link to="/notifications">Xem tất cả</Link>
          </DropdownMenu.Item>
        </DropdownMenu.Content>
      </DropdownMenu.Portal>
    </DropdownMenu.Root>
  )
}

export default NotificationMenu
