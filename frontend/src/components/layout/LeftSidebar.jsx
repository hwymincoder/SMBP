import { Link, NavLink } from 'react-router-dom'
import { Moon } from 'lucide-react'
import UserAvatar from '@/components/common/UserAvatar'
import { FEATURE_LINKS, SHORTCUTS } from '@/data/navigation'
import useAuthStore from '@/store/authSlice'
import useThemeStore from '@/store/themeSlice'
import { cn } from '@/lib/utils'

const rowClass = 'flex h-12 items-center gap-3 rounded-lg px-2 font-medium text-ink transition-colors hover:bg-hover'

function LeftSidebar() {
  const user = useAuthStore((s) => s.user)
  const dark = useThemeStore((s) => s.resolved === 'dark')
  const toggleTheme = useThemeStore((s) => s.toggle)

  return (
    <aside className="scroll-thin fixed top-16 bottom-0 left-0 z-10 hidden w-[280px] flex-col overflow-y-auto px-2 pt-4 pb-4 lg:flex">
      <nav className="flex flex-col">
        <Link to="/profile" className={rowClass}>
          <UserAvatar name={user?.displayName} src={user?.avatarUrl} size={32} />
          <span className="truncate font-semibold">{user?.displayName}</span>
        </Link>
        {FEATURE_LINKS.map(({ to, label, icon: Icon, color }) => (
          <NavLink key={to} to={to} className={({ isActive }) => cn(rowClass, isActive && 'bg-hover')}>
            <span className="grid w-8 place-items-center"><Icon size={24} className={color} /></span>
            {label}
          </NavLink>
        ))}
      </nav>

      <div className="mx-2 my-3 border-t border-line" />

      <h2 className="px-2 pb-1 font-semibold text-muted">Lối tắt của bạn</h2>
      <nav className="flex flex-col">
        {SHORTCUTS.map(({ label, image, to }) => (
          <Link key={label} to={to} className={rowClass}>
            <img src={image} alt="" className="size-8 rounded-lg object-cover" />
            <span className="truncate">{label}</span>
          </Link>
        ))}
      </nav>

      <div className="mx-2 my-3 border-t border-line" />

      {/* Bật/tắt giao diện tối */}
      <button type="button" role="switch" aria-checked={dark} onClick={toggleTheme} className={cn(rowClass, 'w-full text-left')}>
        <span className="grid w-8 place-items-center"><Moon size={22} className="text-indigo-500 dark:text-indigo-400" /></span>
        <span className="flex-1">Chế độ tối</span>
        <span className={cn('relative h-6 w-11 shrink-0 rounded-full transition-colors', dark ? 'bg-brand' : 'bg-line')}>
          <span className={cn('absolute top-0.5 size-5 rounded-full bg-white shadow transition-all', dark ? 'left-[22px]' : 'left-0.5')} />
        </span>
      </button>

      <p className="mt-auto px-2 pt-6 text-xs leading-5 text-muted">
        Quyền riêng tư · Điều khoản · Quảng cáo · Cookie · SMBP © 2026
      </p>
    </aside>
  )
}

export default LeftSidebar
