import { useCallback } from 'react'
import { useNavigate } from 'react-router-dom'
import * as commentApi from '@/api/commentApi'
import useNotificationStore from '@/store/notificationSlice'

async function targetOf(notification) {
  switch (notification.subjectType) {
    case 'POST':
      return `/posts/${notification.subjectId}`
    case 'COMMENT': {
      const { data } = await commentApi.getCommentLocation(notification.subjectId)
      return `/posts/${data.postId}`
    }
    case 'USER':
      return notification.type === 'FRIEND_REQUESTED' ? '/friends?tab=incoming' : `/users/${notification.subjectId}`
    default:
      return null
  }
}

function useOpenNotification() {
  const markAsRead = useNotificationStore((s) => s.markAsRead)
  const navigate = useNavigate()

  return useCallback(async (notification) => {
    markAsRead(notification.id).catch(() => {})
    try {
      const target = await targetOf(notification)
      if (target) {
        navigate(target)
      }
    } catch {
      navigate('/notifications')
    }
  }, [markAsRead, navigate])
}

export default useOpenNotification
