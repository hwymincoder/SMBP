import { Link, NavLink } from 'react-router-dom'
import { DropdownMenu } from 'radix-ui'
import {
  CircleHelp,
  Home,
  LayoutGrid,
  LogOut,
  MessageCircle,
  Moon,
  PlaySquare,
  Search,
  Settings,
  Store,
  Users,
  UsersRound,
} from 'lucide-react'
import Logo from '@/components/common/Logo'
import UserAvatar from '@/components/common/UserAvatar'
import { FEATURE_LINKS } from '@/data/navigation'
import useAuthStore from '@/store/authSlice'
import { comingSoon } from '@/store/toastSlice'
import { cn } from '@/lib/utils'
import NotificationMenu from './NotificationMenu'
import SearchBox from './SearchBox'

const NAV_ITEMS = [
  { to: '/', label: 'Trang chủ', icon: Home, end: true },
  { to: '/friends', label: 'Bạn bè', icon: Users },
  { to: '/watch', label: 'Video', icon: PlaySquare },
  { to: '/marketplace', label: 'Marketplace', icon: Store },
  { to: '/groups', label: 'Nhóm', icon: UsersRound },
]

const roundButton = 'grid size-10 place-items-center rounded-full bg-white/10 text-ink outline-none transition-colors hover:bg-white/15 focus-visible:ring-2 focus-visible:ring-brand'
const menuItem = 'flex cursor-pointer items-center gap-3 rounded-lg px-2 py-2 outline-none data-highlighted:bg-hover'
const menuIcon = 'grid size-8 place-items-center rounded-full bg-surface-2'

function Header() {
  const user = useAuthStore((s) => s.user)
  const logout = useAuthStore((s) => s.logout)

  return (
    <header className="sticky top-0 z-20 grid h-14 grid-cols-[1fr_auto] items-center gap-2 border-b border-line bg-surface px-4 lg:grid-cols-[280px_1fr_280px]">
      <div className="flex min-w-0 items-center gap-2">
        <Link to="/"><Logo /></Link>
        <div className="hidden w-[230px] lg:block"><SearchBox /></div>
      </div>

      <nav className="hidden h-full items-center justify-center gap-1 lg:flex">
        {NAV_ITEMS.map(({ to, label, icon: Icon, end }) => (
          <NavLink
            key={to}
            to={to}
            end={end}
            aria-label={label}
            title={label}
            className={({ isActive }) =>
              cn(
                'relative grid h-full w-[88px] place-items-center text-muted transition-colors',
                isActive
                  ? 'text-brand after:absolute after:inset-x-1 after:bottom-0 after:h-[3px] after:rounded-t after:bg-brand'
                  : 'hover:text-ink',
              )
            }
          >
            <Icon size={24} />
          </NavLink>
        ))}
      </nav>

      <div className="flex items-center justify-end gap-2">
        <Link to="/users/search" aria-label="Tìm kiếm" className={cn(roundButton, 'lg:hidden')}><Search size={20} /></Link>

        <DropdownMenu.Root>
          <DropdownMenu.Trigger aria-label="Menu" className={cn(roundButton, 'hidden sm:grid')}><LayoutGrid size={20} /></DropdownMenu.Trigger>
          <DropdownMenu.Portal>
            <DropdownMenu.Content align="end" sideOffset={8} className="z-40 w-[300px] rounded-lg border border-line bg-surface p-2 shadow-xl">
              <p className="px-2 py-1 text-lg font-bold">Menu</p>
              {FEATURE_LINKS.map(({ to, label, icon: Icon, color }) => (
                <DropdownMenu.Item key={to} asChild className={menuItem}>
                  <Link to={to}><Icon size={22} className={color} /> {label}</Link>
                </DropdownMenu.Item>
              ))}
            </DropdownMenu.Content>
          </DropdownMenu.Portal>
        </DropdownMenu.Root>

        <Link to="/messages" aria-label="Tin nhắn" className={cn(roundButton, 'relative')}>
          <MessageCircle size={20} fill="currentColor" />
          <span className="absolute -top-1 -right-1 grid h-[18px] min-w-[18px] place-items-center rounded-full bg-danger px-1 text-[10px] font-bold text-white">3</span>
        </Link>

        <NotificationMenu />

        <DropdownMenu.Root>
          <DropdownMenu.Trigger aria-label="Tài khoản" className="rounded-full outline-none focus-visible:ring-2 focus-visible:ring-brand">
            <UserAvatar name={user?.displayName} src={user?.avatarUrl} />
          </DropdownMenu.Trigger>
          <DropdownMenu.Portal>
            <DropdownMenu.Content align="end" sideOffset={8} className="z-40 w-[320px] rounded-lg border border-line bg-surface p-2 shadow-xl">
              <DropdownMenu.Item asChild className={cn(menuItem, 'mb-1 bg-surface-2/40')}>
                <Link to="/profile">
                  <UserAvatar name={user?.displayName} src={user?.avatarUrl} />
                  <span className="truncate font-semibold">{user?.displayName}</span>
                </Link>
              </DropdownMenu.Item>
              <DropdownMenu.Item asChild className={menuItem}>
                <Link to="/settings"><span className={menuIcon}><Settings size={18} /></span> Cài đặt và quyền riêng tư</Link>
              </DropdownMenu.Item>
              <DropdownMenu.Item onSelect={() => comingSoon('Trợ giúp và hỗ trợ')} className={menuItem}>
                <span className={menuIcon}><CircleHelp size={18} /></span> Trợ giúp và hỗ trợ
              </DropdownMenu.Item>
              <DropdownMenu.Item onSelect={() => comingSoon('Màn hình và trợ năng')} className={menuItem}>
                <span className={menuIcon}><Moon size={18} /></span> Màn hình và trợ năng
              </DropdownMenu.Item>
              <DropdownMenu.Item onSelect={logout} className={menuItem}>
                <span className={menuIcon}><LogOut size={18} /></span> Đăng xuất
              </DropdownMenu.Item>
            </DropdownMenu.Content>
          </DropdownMenu.Portal>
        </DropdownMenu.Root>
      </div>
    </header>
  )
}

export default Header
