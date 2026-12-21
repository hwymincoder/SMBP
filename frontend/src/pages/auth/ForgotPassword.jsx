import { useState } from 'react'
import { Mail } from 'lucide-react'
import { Link, useNavigate } from 'react-router-dom'
import * as authApi from '@/api/authApi'
import FormField from '@/components/common/FormField'
import AuthLayout from '@/components/layout/AuthLayout'
import { Button } from '@/components/ui/button'
import { getErrorMessage } from '@/utils/apiError'

function ForgotPassword() {
  const navigate = useNavigate()
  const [email, setEmail] = useState('')
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState(null)

  const submit = async (event) => {
    event.preventDefault()
    setLoading(true)
    setError(null)
    try {
      await authApi.forgotPassword(email.trim())
      navigate(`/reset-password?email=${encodeURIComponent(email.trim())}`)
    } catch (forgotError) {
      setError(getErrorMessage(forgotError))
    } finally {
      setLoading(false)
    }
  }

  return (
    <AuthLayout
      title="Quên mật khẩu"
      description="Nhập email để nhận mã đặt lại mật khẩu."
      footer={<Link to="/login" className="font-semibold text-brand hover:underline">Quay lại đăng nhập</Link>}
    >
      <form onSubmit={submit} className="flex flex-col gap-4">
        <FormField label="Email" id="email" icon={Mail} placeholder="ban@vidu.com" type="email" autoComplete="email" required value={email} onChange={(event) => setEmail(event.target.value)} />
        {error && <p role="alert" className="text-sm text-danger">{error}</p>}
        <Button type="submit" size="lg" disabled={loading}>{loading ? 'Đang gửi...' : 'Gửi mã'}</Button>
      </form>
    </AuthLayout>
  )
}

export default ForgotPassword
