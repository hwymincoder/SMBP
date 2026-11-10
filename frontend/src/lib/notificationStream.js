import { fetchEventSource } from '@microsoft/fetch-event-source'
import { apiBaseUrl, refreshTokens } from '@/api/axiosClient'
import { tokenStorage } from '@/lib/tokenStorage'

const STREAM_PATH = '/api/v1/notifications/stream'
const RETRY_DELAY_MS = 3000

class RetriableStreamError extends Error {}
class FatalStreamError extends Error {}

async function handleOpen(response) {
  if (response.ok) {
    return
  }
  if (response.status === 401) {
    if (!tokenStorage.getRefresh()) {
      throw new FatalStreamError('session ended')
    }
    await refreshTokens()
    throw new RetriableStreamError('token refreshed')
  }
  if (response.status >= 400 && response.status < 500) {
    throw new FatalStreamError(`stream rejected with ${response.status}`)
  }
  throw new RetriableStreamError(`stream failed with ${response.status}`)
}

export function openNotificationStream({ onNotification }) {
  const controller = new AbortController()

  fetchEventSource(`${apiBaseUrl}${STREAM_PATH}`, {
    signal: controller.signal,
    openWhenHidden: true,
    fetch: (url, init) =>
      fetch(url, {
        ...init,
        headers: { ...init.headers, Authorization: `Bearer ${tokenStorage.getAccess()}` },
      }),
    onopen: handleOpen,
    onmessage: (event) => {
      if (event.event === 'notification') {
        onNotification(JSON.parse(event.data))
      }
    },
    onclose: () => {
      throw new RetriableStreamError('stream closed')
    },
    onerror: (error) => {
      if (error instanceof FatalStreamError) {
        throw error
      }
      return RETRY_DELAY_MS
    },
  }).catch(() => {})

  return () => controller.abort()
}
