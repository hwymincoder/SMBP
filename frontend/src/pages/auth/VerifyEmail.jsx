import { useState } from 'react'
import { Mail, KeyRound } from 'lucide-react'
import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import * as authApi from '@/api/authApi'
import FormField from '@/components/common/FormField'
import AuthLayout from '@/components/layout/AuthLayout'
import { Button } from '@/components/ui/button'
import useCountdown from '@/hooks/useCountdown'
import { getErrorMessage } from '@/utils/apiError'
import { RESEND_COOLDOWN_SECONDS } from '@/utils/otp'

function VerifyEmail() {
  const [params] = useSearchParams()
  const navigate = useNavigate()
  const [email, setEmail] = useState(params.get('email') ?? '')
  const [otp, setOtp] = useState('')
  const [loading, setLoading] = useState(false)
  const [message, setMessage] = useState(null)
  const [error, setError] = useState(null)
  const [cooldown, restartCooldown] = useCountdown(RESEND_COOLDOWN_SECONDS, params.has('email'))

  const submit = async (event) => {
    event.preventDefault()
    setLoading(true)
    setError(null)
    try {
      await authApi.verifyEmail(email.trim(), otp.trim())
      navigate('/login', { replace: true, state: { email: email.trim() } })
    } catch (verifyError) {
      setError(getErrorMessage(verifyError))
    } finally {
      setLoading(false)
    }
  }

  const resend = async () => {
    setError(null)
    try {
      await authApi.resendOtp(email.trim())
      restartCooldown()
      setMessage('Nếu email hợp lệ, mã mới đã được gửi. Mỗi phút chỉ gửi được một lần.')
    } catch (resendError) {
      setError(getErrorMessage(resendError))
    }
  }

  return (
    <AuthLayout
      title="Xác thực email"
      description="Nhập mã 6 số đã gửi tới email của bạn. Mã có hiệu lực trong 5 phút."
      footer={<Link to="/login" className="font-semibold text-brand hover:underline">Quay lại đăng nhập</Link>}
    >
      <form onSubmit={submit} className="flex flex-col gap-4">
        <FormField label="Email" id="email" icon={Mail} placeholder="ban@vidu.com" type="email" autoComplete="email" required value={email} onChange={(event) => setEmail(event.target.value)} />
        <FormField label="Mã OTP" id="otp" icon={KeyRound} placeholder="6 chữ số" inputMode="numeric" autoComplete="one-time-code" pattern="[0-9]{6}" maxLength={6} required value={otp} onChange={(event) => setOtp(event.target.value)} />
        {error && <p role="alert" className="text-sm text-danger">{error}</p>}
        {message && <p role="status" className="text-sm text-muted">{message}</p>}
        <Button type="submit" size="lg" disabled={loading}>{loading ? 'Đang xác thực...' : 'Xác thực'}</Button>
        <Button variant="ghost" onClick={resend} disabled={!email.trim() || cooldown > 0}>
          {cooldown > 0 ? `Gửi lại mã sau ${cooldown} giây` : 'Gửi lại mã'}
        </Button>
      </form>
    </AuthLayout>
  )
}

export default VerifyEmail
