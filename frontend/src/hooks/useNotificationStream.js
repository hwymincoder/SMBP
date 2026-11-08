import { useEffect } from 'react'
import { openNotificationStream } from '@/lib/notificationStream'
import useAuthStore from '@/store/authSlice'
import useNotificationStore from '@/store/notificationSlice'

function onNotification(notification) {
  useNotificationStore.getState().receive(notification)
  if (notification.type === 'FRIEND_ACCEPTED') {
    useAuthStore.getState().refreshUserType().catch(() => {})
  }
}

function useNotificationStream() {
  const userId = useAuthStore((s) => s.userId)

  useEffect(() => {
    if (!userId) {
      return undefined
    }
    useNotificationStore.getState().fetchUnreadCount()
    return openNotificationStream({ onNotification })
  }, [userId])
}

export default useNotificationStream
