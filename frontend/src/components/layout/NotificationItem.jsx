import UserAvatar from '@/components/common/UserAvatar'
import { formatRelative } from '@/utils/formatDate'
import { cn } from '@/lib/utils'

function NotificationItem({ notification }) {
  return (
    <>
      <UserAvatar name={notification.actorName} src={notification.actorAvatarUrl} size={48} />
      <span className="min-w-0 flex-1 text-left">
        <span className={cn('block text-sm', notification.read ? 'text-muted' : 'text-white')}>{notification.text}</span>
        <span className={cn('text-xs', notification.read ? 'text-white/40' : 'text-brand')}>{formatRelative(notification.updatedAt)}</span>
      </span>
      {!notification.read && <span className="mt-2 size-2 shrink-0 rounded-full bg-brand" />}
    </>
  )
}

export default NotificationItem
