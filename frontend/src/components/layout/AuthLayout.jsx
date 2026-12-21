import { Link, Navigate } from 'react-router-dom'
import Logo from '@/components/common/Logo'
import ThemeToggle from '@/components/common/ThemeToggle'
import useAuthStore from '@/store/authSlice'

const PHOTOS = [
  { src: '/mock/685.jpg', className: 'row-span-2' },
  { src: '/mock/163.jpg' },
  { src: '/mock/640.jpg' },
  { src: '/mock/883.jpg', className: 'col-span-2 aspect-[2/1]' },
]

function AuthLayout({ title, description, children, footer }) {
  const accessToken = useAuthStore((s) => s.accessToken)

  if (accessToken) {
    return <Navigate to="/" replace />
  }

  return (
    <main className="relative grid min-h-screen place-items-center bg-app px-4 py-12">
      <ThemeToggle className="absolute top-4 right-4" />

      <div className="grid w-full max-w-[1000px] items-center gap-10 lg:grid-cols-[minmax(0,1fr)_400px] lg:gap-16">
        <section className="hidden lg:block">
          <Logo size={56} withText />
          <p className="mt-5 max-w-[480px] text-[26px] leading-[1.35] font-semibold text-ink">
            Kết nối với bạn bè và chia sẻ những khoảnh khắc đáng nhớ mỗi ngày.
          </p>
          <div className="mt-8 grid max-w-[480px] grid-cols-3 gap-2">
            {PHOTOS.map(({ src, className }) => (
              <img key={src} src={src} alt="" className={`size-full min-h-0 rounded-lg object-cover ${className ?? 'aspect-square'}`} />
            ))}
          </div>
        </section>

        <section className="mx-auto w-full max-w-[400px]">
          <Link to="/login" className="mb-8 flex justify-center lg:hidden"><Logo size={48} withText /></Link>
          <div className="card p-6 shadow-[0_2px_4px_rgb(0_0_0/0.1),0_8px_16px_rgb(0_0_0/0.1)]">
            <h1 className="text-2xl font-bold">{title}</h1>
            {description && <p className="mt-1 text-[15px] text-muted">{description}</p>}
            <div className="mt-6">{children}</div>
          </div>
          {footer && <p className="mt-5 text-center text-sm text-muted">{footer}</p>}
        </section>
      </div>
    </main>
  )
}

export default AuthLayout
