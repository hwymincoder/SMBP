import { Link, NavLink } from 'react-router-dom'
import { Bell, Home, Plus, UserRound, Users } from 'lucide-react'
import useNotificationStore from '@/store/notificationSlice'
import { cn } from '@/lib/utils'

const ITEMS = [
  { to: '/', label: 'Trang chủ', icon: Home, end: true },
  { to: '/friends', label: 'Bạn bè', icon: Users },
  { compose: true },
  { to: '/notifications', label: 'Thông báo', icon: Bell, badge: true },
  { to: '/profile', label: 'Cá nhân', icon: UserRound },
]

function MobileNav() {
  const unread = useNotificationStore((s) => s.unreadCount)

  return (
    <nav
      aria-label="Điều hướng"
      className="fixed inset-x-0 bottom-0 z-30 flex h-16 items-stretch border-t border-line bg-surface px-1 pb-[env(safe-area-inset-bottom)] lg:hidden"
    >
      {ITEMS.map((item) =>
        item.compose ? (
          <Link key="compose" to="/?compose" aria-label="Tạo bài viết" className="grid flex-1 place-items-center">
            <span className="grid size-11 place-items-center rounded-full bg-brand text-white">
              <Plus size={22} strokeWidth={2.5} />
            </span>
          </Link>
        ) : (
          <NavLink
            key={item.to}
            to={item.to}
            end={item.end}
            className={({ isActive }) =>
              cn('flex flex-1 flex-col items-center justify-center gap-0.5 text-[11px] font-medium transition-colors', isActive ? 'text-brand' : 'text-muted')
            }
          >
            {({ isActive }) => (
              <>
                <span className="relative">
                  <item.icon size={22} strokeWidth={isActive ? 2.4 : 2} />
                  {item.badge && unread > 0 && (
                    <span className="absolute -top-1.5 -right-2 grid h-4 min-w-4 place-items-center rounded-full bg-danger px-1 text-[9px] font-bold text-white ring-2 ring-surface">
                      {unread > 9 ? '9+' : unread}
                    </span>
                  )}
                </span>
                {item.label}
              </>
            )}
          </NavLink>
        ),
      )}
    </nav>
  )
}

export default MobileNav
