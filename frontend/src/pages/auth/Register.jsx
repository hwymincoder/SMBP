import { useState } from 'react'
import { Mail, LockKeyhole, UserRound } from 'lucide-react'
import { Link, useNavigate } from 'react-router-dom'
import * as authApi from '@/api/authApi'
import FormField from '@/components/common/FormField'
import AuthLayout from '@/components/layout/AuthLayout'
import { Button } from '@/components/ui/button'
import { getErrorMessage } from '@/utils/apiError'

function Register() {
  const navigate = useNavigate()
  const [form, setForm] = useState({ displayName: '', email: '', password: '' })
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState(null)

  const change = (event) => setForm({ ...form, [event.target.name]: event.target.value })

  const submit = async (event) => {
    event.preventDefault()
    setLoading(true)
    setError(null)
    try {
      const email = form.email.trim()
      await authApi.register({ ...form, email, displayName: form.displayName.trim() })
      navigate(`/verify-email?email=${encodeURIComponent(email)}`)
    } catch (registerError) {
      setError(getErrorMessage(registerError))
    } finally {
      setLoading(false)
    }
  }

  return (
    <AuthLayout
      title="Tạo tài khoản"
      description="Mã xác thực sẽ được gửi tới email của bạn."
      footer={<>Đã có tài khoản? <Link to="/login" className="font-semibold text-brand hover:underline">Đăng nhập</Link></>}
    >
      <form onSubmit={submit} className="flex flex-col gap-4">
        <FormField label="Tên hiển thị" id="displayName" icon={UserRound} placeholder="Tên mọi người sẽ thấy" autoComplete="name" required value={form.displayName} onChange={change} />
        <FormField label="Email" id="email" icon={Mail} placeholder="ban@vidu.com" type="email" autoComplete="email" required value={form.email} onChange={change} />
        <FormField label="Mật khẩu" id="password" icon={LockKeyhole} placeholder="Ít nhất 8 ký tự" minLength={8} type="password" autoComplete="new-password" required value={form.password} onChange={change} />
        {error && <p role="alert" className="text-sm text-danger">{error}</p>}
        <Button type="submit" size="lg" disabled={loading}>{loading ? 'Đang tạo...' : 'Đăng ký'}</Button>
      </form>
    </AuthLayout>
  )
}

export default Register
