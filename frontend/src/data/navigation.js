import {
  Bookmark,
  CalendarDays,
  Clock3,
  Flag,
  MessageCircle,
  PlaySquare,
  Settings,
  Store,
  Users,
  UsersRound,
} from 'lucide-react'

// Màu icon: bản -500 trên nền sáng, -400 trên nền tối cho đủ tương phản.
export const FEATURE_LINKS = [
  { to: '/friends', label: 'Bạn bè', icon: Users, color: 'text-sky-500 dark:text-sky-400' },
  { to: '/memories', label: 'Kỷ niệm', icon: Clock3, color: 'text-blue-500 dark:text-blue-400' },
  { to: '/saved', label: 'Đã lưu', icon: Bookmark, color: 'text-fuchsia-500 dark:text-fuchsia-400' },
  { to: '/groups', label: 'Nhóm', icon: UsersRound, color: 'text-cyan-500 dark:text-cyan-400' },
  { to: '/watch', label: 'Video', icon: PlaySquare, color: 'text-teal-500 dark:text-teal-400' },
  { to: '/marketplace', label: 'Marketplace', icon: Store, color: 'text-sky-500 dark:text-sky-300' },
  { to: '/events', label: 'Sự kiện', icon: CalendarDays, color: 'text-rose-500 dark:text-rose-400' },
  { to: '/pages', label: 'Trang', icon: Flag, color: 'text-orange-500 dark:text-orange-400' },
  { to: '/messages', label: 'Tin nhắn', icon: MessageCircle, color: 'text-violet-500 dark:text-violet-400' },
  { to: '/settings', label: 'Cài đặt', icon: Settings, color: 'text-zinc-600 dark:text-zinc-300' },
]

export const SHORTCUTS = [
  { to: '/groups', label: 'Hội phượt Việt Nam', image: '/mock/667.jpg' },
  { to: '/groups', label: 'Lập trình viên Việt', image: '/mock/370.jpg' },
  { to: '/groups', label: 'Nhiếp ảnh cho người mới', image: '/mock/91.jpg' },
  { to: '/groups', label: 'Cà phê và sách', image: '/mock/766.jpg' },
]
