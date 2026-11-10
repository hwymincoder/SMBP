import { NavLink } from 'react-router-dom'
import { Bell, Home, Menu, UserRound, Users } from 'lucide-react'
import { cn } from '@/lib/utils'

const ITEMS = [
  { to: '/', label: 'Trang chủ', icon: Home, end: true },
  { to: '/friends', label: 'Bạn bè', icon: Users },
  { to: '/notifications', label: 'Thông báo', icon: Bell },
  { to: '/profile', label: 'Trang cá nhân', icon: UserRound },
  { to: '/settings', label: 'Menu', icon: Menu },
]

function MobileNav() {
  return (
    <nav className="fixed inset-x-0 bottom-0 z-20 flex h-14 border-t border-line bg-surface lg:hidden">
      {ITEMS.map(({ to, label, icon: Icon, end }) => (
        <NavLink
          key={to}
          to={to}
          end={end}
          aria-label={label}
          className={({ isActive }) => cn('grid flex-1 place-items-center', isActive ? 'text-brand' : 'text-muted')}
        >
          <Icon size={24} />
        </NavLink>
      ))}
    </nav>
  )
}

export default MobileNav
