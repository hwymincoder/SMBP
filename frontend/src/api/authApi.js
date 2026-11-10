import axiosClient from './axiosClient'

export const register = ({ email, password, displayName }) =>
  axiosClient.post('/api/v1/auth/register', { email, password, displayName })

export const verifyEmail = (email, otp) =>
  axiosClient.post('/api/v1/auth/verify-email', { email, otp })

export const resendOtp = (email) =>
  axiosClient.post('/api/v1/auth/resend-otp', { email })

export const login = (email, password, deviceId) =>
  axiosClient.post('/api/v1/auth/login', { email, password, deviceId })

export const logout = (refreshToken) =>
  axiosClient.post('/api/v1/auth/logout', { refreshToken })

export const forgotPassword = (email) =>
  axiosClient.post('/api/v1/auth/forgot-password', { email })

export const resetPassword = ({ email, otp, newPassword }) =>
  axiosClient.post('/api/v1/auth/reset-password', { email, otp, newPassword })
