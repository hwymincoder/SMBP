import { useState } from 'react'
import { Bell, Globe, Lock, Palette, ShieldCheck, UserRound } from 'lucide-react'
import { cn } from '@/lib/utils'

const SECTIONS = [
  { id: 'account', label: 'Tài khoản', icon: UserRound, rows: ['Hiển thị trạng thái hoạt động', 'Cho phép tìm kiếm qua email', 'Đề xuất tôi cho người khác'] },
  { id: 'privacy', label: 'Quyền riêng tư', icon: Lock, rows: ['Chỉ bạn bè xem danh sách bạn bè', 'Duyệt thẻ trước khi hiển thị', 'Ẩn ngày sinh'] },
  { id: 'security', label: 'Bảo mật', icon: ShieldCheck, rows: ['Xác thực hai lớp', 'Cảnh báo đăng nhập lạ'] },
  { id: 'notifications', label: 'Thông báo', icon: Bell, rows: ['Lời mời kết bạn', 'Bình luận về bài viết', 'Cảm xúc về bài viết', 'Gửi email tổng hợp hàng tuần'] },
  { id: 'display', label: 'Màn hình', icon: Palette, rows: ['Chế độ tối', 'Tự động phát video', 'Giảm chuyển động'] },
  { id: 'language', label: 'Ngôn ngữ và khu vực', icon: Globe, rows: ['Dùng tiếng Việt', 'Dịch bài viết tự động'] },
]

function Toggle({ label, defaultOn }) {
  const [on, setOn] = useState(defaultOn)

  return (
    <button
      type="button"
      role="switch"
      aria-checked={on}
      aria-label={label}
      onClick={() => setOn(!on)}
      className={cn('relative h-6 w-11 shrink-0 rounded-full transition-colors', on ? 'bg-brand' : 'bg-surface-2')}
    >
      <span className={cn('absolute top-0.5 size-5 rounded-full bg-white transition-all', on ? 'left-[22px]' : 'left-0.5')} />
    </button>
  )
}

function Settings() {
  const [active, setActive] = useState(SECTIONS[0].id)
  const section = SECTIONS.find((item) => item.id === active)

  return (
    <div className="mx-auto w-full max-w-[1020px] px-4 pt-6 pb-24">
      <h1 className="text-2xl font-bold">Cài đặt</h1>
      <div className="mt-4 flex flex-col gap-4 md:flex-row md:items-start">
        <nav className="card w-full p-2 md:w-[300px] md:shrink-0">
          {SECTIONS.map(({ id, label, icon: Icon }) => (
            <button
              key={id}
              type="button"
              onClick={() => setActive(id)}
              className={cn('flex w-full items-center gap-3 rounded-lg p-3 text-left font-medium transition-colors hover:bg-hover', active === id && 'bg-brand/15 text-brand')}
            >
              <Icon size={20} /> {label}
            </button>
          ))}
        </nav>
        <section className="card min-w-0 flex-1 p-5">
          <h2 className="text-lg font-semibold">{section.label}</h2>
          <ul className="mt-3 divide-y divide-line">
            {section.rows.map((row, index) => (
              <li key={row} className="flex items-center justify-between gap-4 py-3">
                <span>{row}</span>
                <Toggle key={row} label={row} defaultOn={index % 2 === 0} />
              </li>
            ))}
          </ul>
        </section>
      </div>
    </div>
  )
}

export default Settings
