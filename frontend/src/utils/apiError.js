const FALLBACK_MESSAGE = 'Đã có lỗi xảy ra, vui lòng thử lại.'

const MESSAGES = {
  INVALID_CREDENTIALS: 'Email hoặc mật khẩu không đúng.',
  EMAIL_NOT_VERIFIED: 'Email chưa được xác thực.',
  ACCOUNT_DISABLED: 'Tài khoản đã bị khóa.',
  EMAIL_ALREADY_USED: 'Email này đã được đăng ký.',
  EMAIL_ALREADY_VERIFIED: 'Email này đã được xác thực.',
  OTP_INVALID: 'Mã OTP không đúng.',
  OTP_EXPIRED: 'Mã OTP đã hết hạn.',
  TOO_MANY_ATTEMPTS: 'Bạn đã thử quá nhiều lần, vui lòng thử lại sau.',
  SERVICE_UNAVAILABLE: 'Dịch vụ đang tạm ngưng, vui lòng thử lại sau.',
  DEPENDENCY_UNAVAILABLE: 'Dịch vụ đang tạm ngưng, vui lòng thử lại sau.',
}

export function getErrorCode(error) {
  return error?.response?.data?.code ?? null
}

export function getErrorMessage(error) {
  return MESSAGES[getErrorCode(error)] ?? error?.response?.data?.message ?? FALLBACK_MESSAGE
}
