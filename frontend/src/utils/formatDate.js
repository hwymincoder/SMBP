const dateTime = new Intl.DateTimeFormat('vi-VN', { dateStyle: 'short', timeStyle: 'short' })
const MINUTE = 60
const HOUR = 60 * MINUTE
const DAY = 24 * HOUR
const WEEK = 7 * DAY

export function formatDateTime(value) {
  return value ? dateTime.format(new Date(value)) : ''
}

export function formatRelative(value) {
  if (!value) {
    return ''
  }
  const seconds = Math.floor((Date.now() - new Date(value).getTime()) / 1000)
  if (seconds < MINUTE) {
    return 'Vừa xong'
  }
  if (seconds < HOUR) {
    return `${Math.floor(seconds / MINUTE)} phút`
  }
  if (seconds < DAY) {
    return `${Math.floor(seconds / HOUR)} giờ`
  }
  if (seconds < WEEK) {
    return `${Math.floor(seconds / DAY)} ngày`
  }
  return formatDateTime(value)
}
