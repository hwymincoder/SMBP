import { useState } from 'react'
import { Mail, LockKeyhole } from 'lucide-react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import FormField from '@/components/common/FormField'
import AuthLayout from '@/components/layout/AuthLayout'
import { Button } from '@/components/ui/button'
import useAuthStore from '@/store/authSlice'
import { getErrorCode, getErrorMessage } from '@/utils/apiError'

function Login() {
  const login = useAuthStore((s) => s.login)
  const loading = useAuthStore((s) => s.loading)
  const navigate = useNavigate()
  const { state } = useLocation()
  const [email, setEmail] = useState(state?.email ?? '')
  const [password, setPassword] = useState('')
  const [error, setError] = useState(null)

  const submit = async (event) => {
    event.preventDefault()
    setError(null)
    try {
      await login(email.trim(), password)
    } catch (loginError) {
      if (getErrorCode(loginError) === 'EMAIL_NOT_VERIFIED') {
        navigate(`/verify-email?email=${encodeURIComponent(email.trim())}`)
        return
      }
      setError(getErrorMessage(loginError))
    }
  }

  return (
    <AuthLayout
      title="Đăng nhập"
      description="Chào mừng bạn quay lại SMBP."
      footer={<>Chưa có tài khoản? <Link to="/register" className="font-semibold text-brand hover:underline">Đăng ký</Link></>}
    >
      <form onSubmit={submit} className="flex flex-col gap-4">
        <FormField label="Email" id="email" icon={Mail} placeholder="ban@vidu.com" type="email" autoComplete="email" required value={email} onChange={(event) => setEmail(event.target.value)} />
        <FormField label="Mật khẩu" id="password" icon={LockKeyhole} placeholder="Mật khẩu của bạn" type="password" autoComplete="current-password" required value={password} onChange={(event) => setPassword(event.target.value)} />
        {error && <p role="alert" className="text-sm text-danger">{error}</p>}
        <Button type="submit" size="lg" disabled={loading}>{loading ? 'Đang đăng nhập...' : 'Đăng nhập'}</Button>
        <Link to="/forgot-password" className="text-center text-sm text-muted hover:underline">Quên mật khẩu?</Link>
      </form>
    </AuthLayout>
  )
}

export default Login
