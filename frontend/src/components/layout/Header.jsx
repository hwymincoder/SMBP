import { Link } from 'react-router-dom'
import { DropdownMenu } from 'radix-ui'
import { Check, CircleHelp, LogOut, Monitor, Moon, PenSquare, Search, Settings, Sun } from 'lucide-react'
import ChatMenu from '@/components/chat/ChatMenu'
import Logo from '@/components/common/Logo'
import UserAvatar from '@/components/common/UserAvatar'
import useAuthStore from '@/store/authSlice'
import useChatStore from '@/store/chatSlice'
import useThemeStore from '@/store/themeSlice'
import { comingSoon } from '@/store/toastSlice'
import { cn } from '@/lib/utils'
import NotificationMenu from './NotificationMenu'
import SearchBox from './SearchBox'

const menuItem = 'flex cursor-pointer items-center gap-3 rounded-lg px-2.5 py-2 text-sm font-medium outline-none transition-colors data-highlighted:bg-hover'
const menuIcon = 'grid size-8 place-items-center rounded-lg bg-soft text-ink'

const THEMES = [
  { value: 'light', label: 'Sáng', icon: Sun },
  { value: 'dark', label: 'Tối', icon: Moon },
  { value: 'system', label: 'Theo hệ thống', icon: Monitor },
]

function Header() {
  const user = useAuthStore((s) => s.user)
  const logout = useAuthStore((s) => s.logout)
  const resetChat = useChatStore((s) => s.reset)
  const preference = useThemeStore((s) => s.preference)
  const setPreference = useThemeStore((s) => s.setPreference)

  return (
    <header className="sticky top-0 z-30 bg-surface shadow-[0_1px_2px_rgb(0_0_0/0.1)]">
      <div className="mx-auto flex h-16 items-center gap-3 px-4 lg:grid lg:grid-cols-[256px_minmax(0,1fr)_auto] lg:gap-6 lg:px-6">
        <Link to="/" className="flex shrink-0 items-center rounded-lg outline-none focus-visible:ring-2 focus-visible:ring-brand">
          <Logo size={36} withText />
        </Link>

        <div className="hidden w-full max-w-[560px] lg:block"><SearchBox /></div>

        <div className="ml-auto flex items-center gap-2">
          <Link to="/users/search" aria-label="Tìm kiếm" className="icon-btn lg:hidden"><Search size={19} /></Link>

          <Link to="/?compose" className="hidden h-9 items-center gap-2 rounded-md bg-brand px-4 text-sm font-semibold text-white transition-colors hover:bg-brand-hover xl:inline-flex">
            <PenSquare size={17} /> Tạo bài viết
          </Link>

          <ChatMenu />

          <NotificationMenu />

          <DropdownMenu.Root>
            <DropdownMenu.Trigger aria-label="Tài khoản" className="rounded-full outline-none ring-offset-2 ring-offset-surface transition-shadow hover:ring-2 hover:ring-line focus-visible:ring-2 focus-visible:ring-brand">
              <UserAvatar name={user?.displayName} src={user?.avatarUrl} size={40} />
            </DropdownMenu.Trigger>
            <DropdownMenu.Portal>
              <DropdownMenu.Content align="end" sideOffset={10} className="pop z-40 w-[300px] p-2 animate-in fade-in zoom-in-95">
                <DropdownMenu.Item asChild className={cn(menuItem, 'mb-1 gap-3 p-2.5')}>
                  <Link to="/profile">
                    <UserAvatar name={user?.displayName} src={user?.avatarUrl} size={44} />
                    <span className="min-w-0">
                      <span className="block truncate font-semibold">{user?.displayName}</span>
                      <span className="block text-xs text-muted">Xem trang cá nhân</span>
                    </span>
                  </Link>
                </DropdownMenu.Item>

                <DropdownMenu.Separator className="mx-1 my-1 h-px bg-line" />

                <DropdownMenu.Label className="px-2.5 pt-1.5 pb-1 text-xs font-semibold tracking-wide text-muted uppercase">Giao diện</DropdownMenu.Label>
                <DropdownMenu.RadioGroup value={preference} onValueChange={setPreference}>
                  {THEMES.map(({ value, label, icon: Icon }) => (
                    <DropdownMenu.RadioItem key={value} value={value} onSelect={(event) => event.preventDefault()} className={menuItem}>
                      <span className={menuIcon}><Icon size={16} /></span>
                      <span className="flex-1">{label}</span>
                      <DropdownMenu.ItemIndicator><Check size={16} className="text-brand" /></DropdownMenu.ItemIndicator>
                    </DropdownMenu.RadioItem>
                  ))}
                </DropdownMenu.RadioGroup>

                <DropdownMenu.Separator className="mx-1 my-1 h-px bg-line" />

                <DropdownMenu.Item asChild className={menuItem}>
                  <Link to="/settings"><span className={menuIcon}><Settings size={16} /></span> Cài đặt và quyền riêng tư</Link>
                </DropdownMenu.Item>
                <DropdownMenu.Item onSelect={() => comingSoon('Trợ giúp và hỗ trợ')} className={menuItem}>
                  <span className={menuIcon}><CircleHelp size={16} /></span> Trợ giúp và hỗ trợ
                </DropdownMenu.Item>
                <DropdownMenu.Item onSelect={() => { resetChat(); logout() }} className={cn(menuItem, 'text-danger')}>
                  <span className={cn(menuIcon, 'text-danger')}><LogOut size={16} /></span> Đăng xuất
                </DropdownMenu.Item>
              </DropdownMenu.Content>
            </DropdownMenu.Portal>
          </DropdownMenu.Root>
        </div>
      </div>
    </header>
  )
}

export default Header
