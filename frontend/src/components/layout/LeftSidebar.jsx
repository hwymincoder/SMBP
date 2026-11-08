import { Link, NavLink } from 'react-router-dom'
import UserAvatar from '@/components/common/UserAvatar'
import { FEATURE_LINKS, SHORTCUTS } from '@/data/navigation'
import useAuthStore from '@/store/authSlice'
import { cn } from '@/lib/utils'

const rowClass = 'flex h-12 items-center gap-3 rounded-lg px-2 font-medium text-ink transition-colors hover:bg-hover'

function LeftSidebar() {
  const user = useAuthStore((s) => s.user)

  return (
    <aside className="scroll-thin fixed top-14 bottom-0 left-0 z-10 hidden w-[280px] flex-col overflow-y-auto px-2 pt-4 pb-4 lg:flex">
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

      <p className="mt-auto px-2 pt-6 text-xs leading-5 text-muted">
        Quyền riêng tư · Điều khoản · Quảng cáo · Cookie · SMBP © 2026
      </p>
    </aside>
  )
}

export default LeftSidebar
