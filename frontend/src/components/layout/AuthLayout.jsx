import { Link, Navigate } from 'react-router-dom'
import Logo from '@/components/common/Logo'
import useAuthStore from '@/store/authSlice'

const PHOTOS = ['/mock/685.jpg', '/mock/163.jpg', '/mock/640.jpg', '/mock/883.jpg']

function AuthLayout({ title, description, children, footer }) {
  const accessToken = useAuthStore((s) => s.accessToken)

  if (accessToken) {
    return <Navigate to="/" replace />
  }

  return (
    <main className="grid min-h-screen place-items-center bg-app px-4 py-10">
      <div className="grid w-full max-w-[980px] items-center gap-12 lg:grid-cols-[1fr_400px]">
        <div className="hidden lg:block">
          <div className="flex items-center gap-3">
            <Logo size={48} />
            <span className="text-3xl font-extrabold text-brand">SMBP</span>
          </div>
          <p className="mt-4 text-2xl leading-9 font-medium">Kết nối với bạn bè và chia sẻ những khoảnh khắc đáng nhớ mỗi ngày.</p>
          <div className="mt-6 grid grid-cols-4 gap-2">
            {PHOTOS.map((photo) => <img key={photo} src={photo} alt="" className="aspect-[3/4] rounded-xl object-cover" />)}
          </div>
        </div>

        <div className="w-full">
          <Link to="/login" className="mb-6 flex justify-center lg:hidden"><Logo size={56} /></Link>
          <div className="card p-6">
            <h1 className="text-xl font-bold">{title}</h1>
            {description && <p className="mt-1 text-sm text-muted">{description}</p>}
            <div className="mt-5">{children}</div>
          </div>
          {footer && <p className="mt-4 text-center text-sm text-muted">{footer}</p>}
        </div>
      </div>
    </main>
  )
}

export default AuthLayout
